package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class XboxLiveSessionTokens(
    val userHash: String,
    val xstsToken: String,
    val xuid: String,
    val gamertag: String,
    val expiresAtMillis: Long,
    val refreshToken: String = ""
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return expiresAtMillis > 0L && nowMillis >= (expiresAtMillis - 60_000L)
    }

    fun authHeader(): String = "XBL3.0 x=$userHash;$xstsToken"
}

/**
 * Persists Xbox Live XSTS session tokens (and optional OAuth refresh token) encrypted with
 * an AndroidKeyStore AES-256-GCM key. Tokens are never logged and are wiped immediately on sign-out.
 */
class XboxLiveAuthStorage(context: Context) {

    companion object {
        private const val PREFS_NAME = "livingpod_xbl_secure_session"
        private const val KEY_PAYLOAD = "encrypted_xbl_session"
        private const val KEY_ALIAS = "livingpod_xbl_session_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val GCM_TAG_BITS = 128
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(session: XboxLiveSessionTokens) {
        val json = JSONObject().apply {
            put("uhs", session.userHash)
            put("token", session.xstsToken)
            put("xuid", session.xuid)
            put("gtg", session.gamertag)
            put("exp", session.expiresAtMillis)
            if (session.refreshToken.isNotBlank()) {
                put("rt", session.refreshToken)
            }
        }.toString()

        val encrypted = encrypt(json.toByteArray(Charsets.UTF_8)) ?: return
        prefs.edit().putString(KEY_PAYLOAD, encrypted).apply()
    }

    fun loadSession(): XboxLiveSessionTokens? {
        val encoded = prefs.getString(KEY_PAYLOAD, null) ?: return null
        val plainBytes = decrypt(encoded) ?: return null
        return runCatching {
            val obj = JSONObject(String(plainBytes, Charsets.UTF_8))
            val uhs = obj.optString("uhs", "")
            val token = obj.optString("token", "")
            val xuid = obj.optString("xuid", "")
            if (uhs.isBlank() || token.isBlank()) return null
            XboxLiveSessionTokens(
                userHash = uhs,
                xstsToken = token,
                xuid = xuid,
                gamertag = obj.optString("gtg", ""),
                expiresAtMillis = obj.optLong("exp", 0L),
                refreshToken = obj.optString("rt", "")
            )
        }.getOrNull()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_PAYLOAD).apply()
    }

    private fun getOrCreateKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            gen.init(spec)
            gen.generateKey()
        }
    }.getOrNull()

    private fun encrypt(plain: ByteArray): String? {
        val key = getOrCreateKey() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plain)
            val combined = ByteArray(1 + iv.size + cipherText.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherText, 0, combined, 1 + iv.size, cipherText.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decrypt(encoded: String): ByteArray? {
        val key = getOrCreateKey() ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 14) return null
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen < 12 || combined.size <= 1 + ivLen) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherText)
        }.getOrNull()
    }
}
