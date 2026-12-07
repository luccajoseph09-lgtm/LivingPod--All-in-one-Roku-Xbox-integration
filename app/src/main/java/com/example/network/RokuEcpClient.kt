package com.example.network

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Xml
import com.example.data.RokuApp
import com.example.data.RokuDevice
import com.example.data.RokuMediaState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real Roku External Control Protocol (ECP) client using SSDP multicast discovery
 * and local LAN HTTP commands on port 8060.
 */
class RokuEcpClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .writeTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    fun appIconUrl(ip: String, appId: String): String =
        "http://${ip.trim()}:8060/query/icon/$appId"

    suspend fun discoverRokuDevices(context: Context): List<RokuDevice> = withContext(Dispatchers.IO) {
        val discoveredIps = LinkedHashSet<String>()
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("LivingPodRokuDiscovery")?.apply {
            setReferenceCounted(true)
            runCatching { acquire() }
        }

        try {
            val mSearch = buildString {
                append("M-SEARCH * HTTP/1.1\r\n")
                append("HOST: 239.255.255.250:1900\r\n")
                append("MAN: \"ssdp:discover\"\r\n")
                append("ST: roku:ecp\r\n")
                append("MX: 2\r\n\r\n")
            }.toByteArray(Charsets.UTF_8)

            DatagramSocket().use { socket ->
                socket.reuseAddress = true
                socket.soTimeout = 450
                val group = InetAddress.getByName("239.255.255.250")
                val sendPacket = DatagramPacket(mSearch, mSearch.size, group, 1900)

                // Send two SSDP search probes for higher reliability on home Wi-Fi
                repeat(2) {
                    runCatching { socket.send(sendPacket) }
                    delay(120)
                }

                val deadline = System.currentTimeMillis() + 2000L
                val buffer = ByteArray(2048)
                while (System.currentTimeMillis() < deadline) {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(receivePacket)
                        val response = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                        val locationIp = extractIpFromSsdp(response) ?: receivePacket.address?.hostAddress
                        if (!locationIp.isNullOrBlank() && response.contains("roku", ignoreCase = true)) {
                            discoveredIps.add(locationIp)
                        }
                    } catch (_: SocketTimeoutException) {
                        // Continue until discovery window elapses
                    }
                }
            }
        } catch (_: Exception) {
            // Gracefully return any devices found so far
        } finally {
            if (multicastLock?.isHeld == true) {
                runCatching { multicastLock.release() }
            }
        }

        discoveredIps.mapNotNull { ip ->
            fetchDeviceInfo(ip).getOrElse {
                RokuDevice(ip = ip, name = "Roku TV ($ip)", isOnline = true)
            }
        }
    }

    suspend fun fetchDeviceInfo(ip: String): Result<RokuDevice> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP is empty"))

        runCatching {
            val request = Request.Builder()
                .url("http://$cleanIp:8060/query/device-info")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}")
                }
                val xml = response.body?.string().orEmpty()
                parseDeviceInfoXml(cleanIp, xml)
            }
        }
    }

    suspend fun fetchInstalledApps(ip: String): Result<List<RokuApp>> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP is empty"))

        runCatching {
            val request = Request.Builder()
                .url("http://$cleanIp:8060/query/apps")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}")
                }
                val xml = response.body?.string().orEmpty()
                parseAppsXml(xml)
            }
        }
    }

    suspend fun fetchActiveState(ip: String): Result<RokuMediaState> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP is empty"))

        runCatching {
            val activeReq = Request.Builder()
                .url("http://$cleanIp:8060/query/active-app")
                .get()
                .build()
            val (appId, appName) = httpClient.newCall(activeReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                parseActiveAppXml(resp.body?.string().orEmpty())
            }

            val playerReq = Request.Builder()
                .url("http://$cleanIp:8060/query/media-player")
                .get()
                .build()
            val playerState = runCatching {
                httpClient.newCall(playerReq).execute().use { resp ->
                    if (resp.isSuccessful) parsePlayerStateXml(resp.body?.string().orEmpty()) else ""
                }
            }.getOrDefault("")

            RokuMediaState(
                activeAppId = appId,
                activeAppName = appName,
                playerState = playerState,
                isPlaying = playerState.equals("play", ignoreCase = true)
            )
        }
    }

    suspend fun sendKeypress(ip: String, key: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP not configured"))

        runCatching {
            val request = Request.Builder()
                .url("http://$cleanIp:8060/keypress/$key")
                .post("".toRequestBody(null))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Roku returned HTTP ${response.code}")
                }
            }
        }
    }

    suspend fun sendText(ip: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP not configured"))

        runCatching {
            for (ch in text) {
                val encoded = URLEncoder.encode(ch.toString(), "UTF-8").replace("+", "%20")
                val request = Request.Builder()
                    .url("http://$cleanIp:8060/keypress/Lit_$encoded")
                    .post("".toRequestBody(null))
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Roku returned HTTP ${response.code}")
                    }
                }
                delay(45)
            }
        }
    }

    suspend fun launchApp(ip: String, appId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Roku IP not configured"))

        runCatching {
            val request = Request.Builder()
                .url("http://$cleanIp:8060/launch/$appId")
                .post("".toRequestBody(null))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Roku returned HTTP ${response.code}")
                }
            }
        }
    }

    private fun extractIpFromSsdp(response: String): String? {
        val regex = Regex("""LOCATION:\s*http://([^:/\r\n]+):8060""", RegexOption.IGNORE_CASE)
        return regex.find(response)?.groupValues?.getOrNull(1)
    }

    private fun parseDeviceInfoXml(ip: String, xml: String): RokuDevice {
        var userDeviceName = ""
        var friendlyName = ""
        var modelName = "Roku TV"
        var serialNumber = ""

        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var currentTag = ""
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> currentTag = parser.name.orEmpty()
                    XmlPullParser.TEXT -> {
                        val value = parser.text?.trim().orEmpty()
                        if (value.isNotEmpty()) {
                            when (currentTag) {
                                "user-device-name" -> userDeviceName = value
                                "friendly-device-name" -> friendlyName = value
                                "model-name" -> modelName = value
                                "serial-number" -> serialNumber = value
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> currentTag = ""
                }
                eventType = parser.next()
            }
        }

        val resolvedName = userDeviceName.ifBlank { friendlyName.ifBlank { modelName } }
        return RokuDevice(
            ip = ip,
            name = resolvedName,
            modelName = modelName,
            serialNumber = serialNumber,
            isOnline = true
        )
    }

    private fun parseAppsXml(xml: String): List<RokuApp> {
        val apps = mutableListOf<RokuApp>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            var currentId = ""
            var currentType = ""
            var currentVersion = ""
            var insideApp = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "app") {
                            insideApp = true
                            currentId = parser.getAttributeValue(null, "id").orEmpty()
                            currentType = parser.getAttributeValue(null, "type").orEmpty()
                            currentVersion = parser.getAttributeValue(null, "version").orEmpty()
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideApp && currentId.isNotEmpty()) {
                            val title = parser.text?.trim().orEmpty()
                            if (title.isNotEmpty()) {
                                apps.add(
                                    RokuApp(
                                        id = currentId,
                                        name = title,
                                        type = currentType,
                                        version = currentVersion
                                    )
                                )
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "app") {
                            insideApp = false
                            currentId = ""
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return apps
    }

    private fun parseActiveAppXml(xml: String): Pair<String, String> {
        var id = ""
        var name = "Roku Home"
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            var insideApp = false
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "app") {
                            insideApp = true
                            id = parser.getAttributeValue(null, "id").orEmpty()
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideApp) {
                            val text = parser.text?.trim().orEmpty()
                            if (text.isNotEmpty()) name = text
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "app") insideApp = false
                    }
                }
                eventType = parser.next()
            }
        }
        return id to name
    }

    private fun parsePlayerStateXml(xml: String): String {
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "player") {
                    return parser.getAttributeValue(null, "state").orEmpty()
                }
                eventType = parser.next()
            }
        }
        return ""
    }
}
