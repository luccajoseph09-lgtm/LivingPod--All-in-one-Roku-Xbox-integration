package com.example.network

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.XboxGameClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/**
 * Direct Xbox Game Clip downloader using zero-permission MediaStore (API 29+)
 * saving every clip into "Movies/Xbox Game Clips", with a ready "Xbox Game Clips"
 * directory fallback on API 24-28.
 */
class XboxClipDownloader {

    companion object {
        const val CLIP_FOLDER_NAME = "Xbox Game Clips"
        private const val BUFFER_SIZE = 32 * 1024

        fun relativeMediaStorePath(): String = "${Environment.DIRECTORY_MOVIES}/$CLIP_FOLDER_NAME"

        fun displayFolderPath(): String = "Movies/$CLIP_FOLDER_NAME"

        /**
         * Ensures the dedicated "Xbox Game Clips" directory is prepared on device storage.
         * On API 29+, MediaStore automatically creates Movies/Xbox Game Clips upon saving;
         * we also pre-create the app's Movies/Xbox Game Clips directory so it is immediately ready.
         */
        fun ensureClipDirectoryReady(context: Context): File {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                ?: File(context.filesDir, Environment.DIRECTORY_MOVIES)
            val clipsDir = File(baseDir, CLIP_FOLDER_NAME)
            if (!clipsDir.exists()) {
                runCatching { clipsDir.mkdirs() }
            }
            return clipsDir
        }

        fun buildSafeFileName(titleName: String, clipName: String, clipId: String): String {
            val baseRaw = listOf(titleName.trim(), clipName.trim())
                .filter { it.isNotBlank() }
                .joinToString("_")
                .ifBlank { "Xbox_Clip" }
            val sanitizedBase = baseRaw
                .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .trim('_', '.', '-')
                .take(48)
                .ifBlank { "Xbox_Clip" }
            val safeId = clipId
                .replace(Regex("[^A-Za-z0-9]+"), "")
                .takeLast(8)
                .ifBlank { (System.currentTimeMillis() % 100000L).toString() }
            return "${sanitizedBase}_${safeId}.mp4"
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadClip(
        context: Context,
        clip: XboxGameClip,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val safeUrl = XboxLiveClient.sanitizeHttpsUrl(clip.videoUrl)
        if (safeUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("This clip's download link is unavailable"))
        }

        ensureClipDirectoryReady(context)
        val fileName = buildSafeFileName(clip.titleName, clip.clipName, clip.id)

        runCatching {
            val request = Request.Builder()
                .url(safeUrl)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("Empty video response")
                val totalBytes = body.contentLength()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveToMediaStoreQPlus(context, fileName, body.byteStream(), totalBytes, onProgress)
                    "${displayFolderPath()}/$fileName"
                } else {
                    val savedFile = saveToAppMoviesLegacy(context, fileName, body.byteStream(), totalBytes, onProgress)
                    "$CLIP_FOLDER_NAME/${savedFile.name}"
                }
            }
        }
    }

    private fun saveToMediaStoreQPlus(
        context: Context,
        fileName: String,
        input: InputStream,
        totalBytes: Long,
        onProgress: (Float) -> Unit
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, relativeMediaStorePath())
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Couldn't create video entry in $CLIP_FOLDER_NAME")

        try {
            val out = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Couldn't open output stream for video")
            out.use { stream ->
                copyWithProgress(input, stream, totalBytes, onProgress)
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }

    private fun saveToAppMoviesLegacy(
        context: Context,
        fileName: String,
        input: InputStream,
        totalBytes: Long,
        onProgress: (Float) -> Unit
    ): File {
        val dir = ensureClipDirectoryReady(context)
        val target = File(dir, fileName)
        FileOutputStream(target).use { out ->
            copyWithProgress(input, out, totalBytes, onProgress)
        }
        runCatching {
            MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf("video/mp4"), null)
        }
        return target
    }

    private fun copyWithProgress(
        input: InputStream,
        output: OutputStream,
        totalBytes: Long,
        onProgress: (Float) -> Unit
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var copied = 0L
        var lastReported = -1f
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            copied += read
            if (totalBytes > 0L) {
                val fraction = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                if (fraction - lastReported >= 0.04f || fraction >= 1f) {
                    lastReported = fraction
                    onProgress(fraction)
                }
            }
        }
        output.flush()
        onProgress(1f)
    }
}
