package com.example.network

import com.example.data.XboxFriend
import com.example.data.XboxGameClip
import com.example.data.XboxLiveProfile
import com.example.data.XboxLiveSessionTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed interface XboxOAuthRedirectResult {
    data class AuthCode(val code: String) : XboxOAuthRedirectResult
    data class AccessToken(val accessToken: String, val refreshToken: String = "") : XboxOAuthRedirectResult
    data class AuthError(val error: String, val description: String) : XboxOAuthRedirectResult
}

/**
 * Official Xbox Live REST client for Microsoft Live OAuth (Authorization Code flow) ->
 * XBL User Auth -> XSTS -> Profile, PeopleHub (Friends + Online Presence), and
 * GameClipsMetadata (DVR Game Clips).
 */
class XboxLiveClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val OAUTH_CLIENT_ID = "000000004C12AE6F"
        const val OAUTH_REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf"
        const val OAUTH_SCOPE = "service::user.auth.xboxlive.com::MBI_SSL"
        const val OAUTH_TOKEN_URL = "https://login.live.com/oauth20_token.srf"

        const val OAUTH_AUTHORIZE_URL =
            "https://login.live.com/oauth20_authorize.srf" +
                "?client_id=$OAUTH_CLIENT_ID" +
                "&redirect_uri=https%3A%2F%2Flogin.live.com%2Foauth20_desktop.srf" +
                "&response_type=code" +
                "&display=touch" +
                "&scope=service%3A%3Auser.auth.xboxlive.com%3A%3AMBI_SSL"

        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val EXACT_JSON_MEDIA: MediaType = "application/json".toMediaType()

        private val ALLOWED_AUTH_DOMAIN_SUFFIXES = listOf(
            "login.live.com",
            "account.live.com",
            "live.com",
            "login.microsoftonline.com",
            "microsoftonline.com",
            "microsoft.com",
            "msftauth.net",
            "msauth.net",
            "xboxlive.com",
            "xbox.com"
        )

        /**
         * Creates a RequestBody that sends the exact `Content-Type: application/json` header
         * without OkHttp appending `; charset=utf-8` (which Xbox Live auth endpoints can reject).
         */
        private fun rawJsonRequestBody(json: String): RequestBody {
            val bytes = json.toByteArray(Charsets.UTF_8)
            return object : RequestBody() {
                override fun contentType(): MediaType = EXACT_JSON_MEDIA
                override fun contentLength(): Long = bytes.size.toLong()
                override fun writeTo(sink: BufferedSink) {
                    sink.write(bytes)
                }
            }
        }

        /**
         * Restricts OAuth WebView navigation exclusively to official HTTPS Microsoft / Xbox domains.
         */
        fun isAllowedAuthUrl(rawUrl: String): Boolean {
            val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            return ALLOWED_AUTH_DOMAIN_SUFFIXES.any { allowed ->
                host == allowed || host.endsWith(".$allowed")
            }
        }

        /**
         * RFC 3986 percent-decoding that preserves literal '+' characters (unlike URLDecoder,
         * which corrupts Base64/RPS tokens by turning '+' into space).
         */
        fun decodePercentPreservingPlus(encoded: String): String {
            if (!encoded.contains('%')) return encoded
            val out = ByteArrayOutputStream(encoded.length)
            var i = 0
            while (i < encoded.length) {
                val ch = encoded[i]
                if (ch == '%' && i + 2 < encoded.length) {
                    val hi = Character.digit(encoded[i + 1], 16)
                    val lo = Character.digit(encoded[i + 2], 16)
                    if (hi >= 0 && lo >= 0) {
                        out.write((hi shl 4) or lo)
                        i += 3
                        continue
                    }
                }
                val bytes = ch.toString().toByteArray(Charsets.UTF_8)
                out.write(bytes)
                i++
            }
            return out.toString(Charsets.UTF_8.name())
        }

        private fun parseParamPairs(raw: String?): Map<String, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw.split("&").mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to decodePercentPreservingPlus(pair.substring(idx + 1))
            }.toMap()
        }

        /**
         * Parses the official https://login.live.com/oauth20_desktop.srf redirect for either
         * an authorization `?code=...`, an implicit `#access_token=...`, or an OAuth error.
         */
        fun parseRedirectUrl(url: String): XboxOAuthRedirectResult? {
            val uri = runCatching { URI(url) }.getOrNull() ?: return null
            if (!uri.scheme.equals("https", ignoreCase = true)) return null
            if (!uri.host.equals("login.live.com", ignoreCase = true)) return null
            if (uri.path != "/oauth20_desktop.srf") return null

            val params = LinkedHashMap<String, String>()
            params.putAll(parseParamPairs(uri.rawQuery))
            params.putAll(parseParamPairs(uri.rawFragment))

            val error = params["error"]
            if (!error.isNullOrBlank()) {
                val desc = params["error_description"].orEmpty().replace('+', ' ')
                return XboxOAuthRedirectResult.AuthError(error, desc)
            }

            val code = params["code"]?.takeIf { it.isNotBlank() }
            if (code != null) {
                return XboxOAuthRedirectResult.AuthCode(code)
            }

            val token = params["access_token"]?.takeIf { it.isNotBlank() }
            if (token != null) {
                return XboxOAuthRedirectResult.AccessToken(
                    accessToken = token,
                    refreshToken = params["refresh_token"].orEmpty()
                )
            }

            return null
        }

        /**
         * Convenience helper for callers/tests inspecting an implicit redirect URL.
         */
        fun extractAccessTokenFromRedirectUrl(url: String): String? {
            return (parseRedirectUrl(url) as? XboxOAuthRedirectResult.AccessToken)?.accessToken
        }

        fun extractAuthCodeFromRedirectUrl(url: String): String? {
            return (parseRedirectUrl(url) as? XboxOAuthRedirectResult.AuthCode)?.code
        }

        fun sanitizeHttpsUrl(rawUrl: String?): String {
            if (rawUrl.isNullOrBlank()) return ""
            val trimmed = rawUrl.trim()
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return ""
            return if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                trimmed
            } else {
                ""
            }
        }

        fun parseFriendsJson(jsonText: String): List<XboxFriend> {
            val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
            val people = root.optJSONArray("people") ?: return emptyList()
            val list = mutableListOf<XboxFriend>()

            for (i in 0 until people.length()) {
                val p = people.optJSONObject(i) ?: continue
                val xuid = p.optString("xuid", "").trim()
                val gamertag = p.optString("gamertag", "")
                    .ifBlank { p.optString("modernGamertag", "") }
                    .ifBlank { p.optString("displayName", "") }
                if (xuid.isBlank() || gamertag.isBlank()) continue

                val presenceState = p.optString("presenceState", "Offline")
                val isOnline = presenceState.equals("Online", ignoreCase = true)
                val rawPresenceText = p.optString("presenceText", "").trim()
                val presenceText = when {
                    rawPresenceText.isNotBlank() -> rawPresenceText
                    isOnline -> "Online"
                    else -> "Offline"
                }

                list.add(
                    XboxFriend(
                        xuid = xuid,
                        gamertag = gamertag,
                        displayName = p.optString("realName", "").ifBlank { p.optString("displayName", gamertag) },
                        gamerpicUrl = sanitizeHttpsUrl(p.optString("displayPicRaw", "")),
                        isOnline = isOnline,
                        presenceState = presenceState,
                        presenceText = presenceText,
                        isFavorite = p.optBoolean("isFavorite", false)
                    )
                )
            }

            return list.sortedWith(
                compareByDescending<XboxFriend> { it.isOnline }
                    .thenByDescending { it.isFavorite }
                    .thenBy { it.gamertag.lowercase(Locale.US) }
            )
        }

        fun parseGameClipsJson(jsonText: String): List<XboxGameClip> {
            val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
            val clips = root.optJSONArray("gameClips") ?: return emptyList()
            val list = mutableListOf<XboxGameClip>()

            for (i in 0 until clips.length()) {
                val c = clips.optJSONObject(i) ?: continue
                val id = c.optString("gameClipId", "").ifBlank { "clip_$i" }
                val titleName = c.optString("titleName", "").ifBlank { "Xbox Game Clip" }
                val clipName = c.optString("clipName", "").trim()
                val dateRecorded = c.optString("dateRecorded", "")
                val duration = c.optInt("durationInSeconds", 0)
                val views = c.optInt("views", 0)

                val thumbUrl = extractBestThumbnail(c.optJSONArray("thumbnails"))
                val videoUrl = extractBestClipVideoUrl(c.optJSONArray("gameClipUris"))
                if (videoUrl.isBlank()) continue

                list.add(
                    XboxGameClip(
                        id = id,
                        titleName = titleName,
                        clipName = clipName,
                        dateRecorded = dateRecorded,
                        durationSeconds = duration,
                        thumbnailUrl = thumbUrl,
                        videoUrl = videoUrl,
                        views = views
                    )
                )
            }
            return list
        }

        private fun extractBestThumbnail(thumbnails: JSONArray?): String {
            if (thumbnails == null || thumbnails.length() == 0) return ""
            var bestLarge = ""
            var fallback = ""
            for (i in 0 until thumbnails.length()) {
                val item = thumbnails.optJSONObject(i) ?: continue
                val url = sanitizeHttpsUrl(item.optString("uri", ""))
                if (url.isBlank()) continue
                if (fallback.isBlank()) fallback = url
                if (item.optString("thumbnailType", "").equals("Large", ignoreCase = true)) {
                    bestLarge = url
                }
            }
            return bestLarge.ifBlank { fallback }
        }

        private fun extractBestClipVideoUrl(uris: JSONArray?): String {
            if (uris == null || uris.length() == 0) return ""
            var downloadUrl = ""
            var fallback = ""
            for (i in 0 until uris.length()) {
                val item = uris.optJSONObject(i) ?: continue
                val url = sanitizeHttpsUrl(item.optString("uri", ""))
                if (url.isBlank()) continue
                if (fallback.isBlank()) fallback = url
                if (item.optString("uriType", "").equals("Download", ignoreCase = true)) {
                    downloadUrl = url
                }
            }
            return downloadUrl.ifBlank { fallback }
        }

        private fun parseIsoTimestampMillis(iso: String): Long {
            if (iso.isBlank()) return System.currentTimeMillis() + 12 * 3600_000L
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
            )
            for (p in patterns) {
                val parsed = runCatching {
                    val sdf = SimpleDateFormat(p, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    sdf.parse(iso)?.time
                }.getOrNull()
                if (parsed != null) return parsed
            }
            return System.currentTimeMillis() + 12 * 3600_000L
        }
    }

    /**
     * Exchanges an OAuth authorization code from login.live.com/oauth20_desktop.srf
     * for Microsoft Live tokens, then authenticates with XBL User Auth and XSTS.
     */
    suspend fun exchangeAuthCodeForXboxSession(
        authCode: String
    ): Result<XboxLiveSessionTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("client_id", OAUTH_CLIENT_ID)
                .add("code", authCode)
                .add("redirect_uri", OAUTH_REDIRECT_URI)
                .add("scope", OAUTH_SCOPE)
                .build()

            val (accessToken, refreshToken) = requestLiveToken(form)
            val (xblToken, _) = authenticateXblUser(accessToken)
            authorizeXsts(xblToken, refreshToken)
        }
    }

    /**
     * Silently refreshes an expired Xbox Live session using the stored Microsoft refresh token.
     */
    suspend fun refreshXboxSession(
        refreshToken: String
    ): Result<XboxLiveSessionTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("client_id", OAUTH_CLIENT_ID)
                .add("refresh_token", refreshToken)
                .add("scope", OAUTH_SCOPE)
                .build()

            val (accessToken, nextRefreshToken) = requestLiveToken(form)
            val (xblToken, _) = authenticateXblUser(accessToken)
            authorizeXsts(xblToken, nextRefreshToken.ifBlank { refreshToken })
        }
    }

    /**
     * Exchanges a Microsoft Live OAuth access_token directly for an Xbox User Token + XSTS Token.
     */
    suspend fun exchangeMicrosoftTokenForXboxSession(
        msAccessToken: String,
        refreshToken: String = ""
    ): Result<XboxLiveSessionTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val (xblToken, _) = authenticateXblUser(msAccessToken)
            authorizeXsts(xblToken, refreshToken)
        }
    }

    private fun requestLiveToken(form: FormBody): Pair<String, String> {
        val req = Request.Builder()
            .url(OAUTH_TOKEN_URL)
            .header("Accept", "application/json")
            .header("User-Agent", BROWSER_USER_AGENT)
            .post(form)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                val errDesc = runCatching {
                    val j = JSONObject(body)
                    j.optString("error_description", "").ifBlank { j.optString("error", "") }
                }.getOrDefault("")
                val msg = if (errDesc.isNotBlank()) {
                    "Microsoft token exchange failed: $errDesc"
                } else {
                    "Microsoft token exchange failed (HTTP ${resp.code})"
                }
                throw IllegalStateException(msg)
            }
            val json = JSONObject(body)
            val accessToken = json.optString("access_token", "")
            val refreshToken = json.optString("refresh_token", "")
            if (accessToken.isBlank()) {
                throw IllegalStateException("Microsoft sign-in did not return an access token")
            }
            return accessToken to refreshToken
        }
    }

    private fun authenticateXblUser(msAccessToken: String): Pair<String, String> {
        // MBI_SSL tickets typically accept 't=' or raw ticket; standard OAuth tokens accept 'd='
        val prefixes = listOf("t=", "d=", "")
        val attemptCodes = mutableListOf<String>()

        for (prefix in prefixes) {
            val payload = JSONObject().apply {
                put("RelyingParty", "http://auth.xboxlive.com")
                put("TokenType", "JWT")
                put(
                    "Properties",
                    JSONObject().apply {
                        put("AuthMethod", "RPS")
                        put("SiteName", "user.auth.xboxlive.com")
                        put("RpsTicket", "$prefix$msAccessToken")
                    }
                )
            }.toString()

            val req = Request.Builder()
                .url("https://user.auth.xboxlive.com/user/authenticate")
                .header("Accept", "application/json")
                .header("x-xbl-contract-version", "1")
                .header("User-Agent", BROWSER_USER_AGENT)
                .post(rawJsonRequestBody(payload))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && body.isNotBlank()) {
                    val json = JSONObject(body)
                    val token = json.optString("Token", "")
                    val uhs = json.optJSONObject("DisplayClaims")
                        ?.optJSONArray("xui")
                        ?.optJSONObject(0)
                        ?.optString("uhs", "")
                        .orEmpty()
                    if (token.isNotBlank() && uhs.isNotBlank()) {
                        return token to uhs
                    }
                } else {
                    val xErr = runCatching { JSONObject(body).optLong("XErr", 0L) }.getOrDefault(0L)
                    if (xErr == 2148916233L) {
                        throw IllegalStateException("This Microsoft account doesn't have an Xbox profile yet — sign in at xbox.com first")
                    }
                    if (xErr == 2148916238L) {
                        throw IllegalStateException("Child Xbox account needs parent approval in Microsoft Family")
                    }
                    val tag = if (prefix.isEmpty()) "raw" else prefix.trimEnd('=')
                    attemptCodes.add("$tag:${resp.code}")
                }
            }
        }
        throw IllegalStateException(
            "Xbox Live sign-in rejected (${attemptCodes.joinToString(", ")}) — ensure this Microsoft account has an active Xbox profile"
        )
    }

    private fun authorizeXsts(xblUserToken: String, refreshToken: String): XboxLiveSessionTokens {
        val payload = JSONObject().apply {
            put("RelyingParty", "http://xboxlive.com")
            put("TokenType", "JWT")
            put(
                "Properties",
                JSONObject().apply {
                    put("SandboxId", "RETAIL")
                    put("UserTokens", JSONArray().put(xblUserToken))
                }
            )
        }.toString()

        val req = Request.Builder()
            .url("https://xsts.auth.xboxlive.com/xsts/authorize")
            .header("Accept", "application/json")
            .header("x-xbl-contract-version", "1")
            .header("User-Agent", BROWSER_USER_AGENT)
            .post(rawJsonRequestBody(payload))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val xErr = runCatching { JSONObject(body).optLong("XErr", 0L) }.getOrDefault(0L)
                val friendly = when (xErr) {
                    2148916233L -> "This Microsoft account doesn't have an Xbox profile yet"
                    2148916238L -> "Xbox child account requires parent approval in Microsoft Family"
                    else -> "Xbox authorization failed (HTTP ${resp.code})"
                }
                throw IllegalStateException(friendly)
            }

            val json = JSONObject(body)
            val token = json.optString("Token", "")
            val notAfter = json.optString("NotAfter", "")
            val xui = json.optJSONObject("DisplayClaims")
                ?.optJSONArray("xui")
                ?.optJSONObject(0)
                ?: throw IllegalStateException("Xbox response missing profile claims")

            val uhs = xui.optString("uhs", "")
            val xuid = xui.optString("xid", "")
            val gamertag = xui.optString("gtg", "")
            if (token.isBlank() || uhs.isBlank()) {
                throw IllegalStateException("Incomplete Xbox security token returned")
            }

            return XboxLiveSessionTokens(
                userHash = uhs,
                xstsToken = token,
                xuid = xuid,
                gamertag = gamertag,
                expiresAtMillis = parseIsoTimestampMillis(notAfter),
                refreshToken = refreshToken
            )
        }
    }

    suspend fun fetchProfile(session: XboxLiveSessionTokens): Result<XboxLiveProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://profile.xboxlive.com/users/me/profile/settings?settings=Gamertag,GameDisplayPicRaw,Gamerscore")
                    .header("Authorization", session.authHeader())
                    .header("x-xbl-contract-version", "3")
                    .header("Accept", "application/json")
                    .header("Accept-Language", Locale.getDefault().toLanguageTag())
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Profile request failed (HTTP ${resp.code})")
                    }
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val user = root.optJSONArray("profileUsers")?.optJSONObject(0)
                    val settings = user?.optJSONArray("settings")
                    var gamertag = session.gamertag
                    var picUrl = ""
                    var gamerscore = ""
                    if (settings != null) {
                        for (i in 0 until settings.length()) {
                            val s = settings.optJSONObject(i) ?: continue
                            when (s.optString("id")) {
                                "Gamertag" -> gamertag = s.optString("value", gamertag)
                                "GameDisplayPicRaw" -> picUrl = sanitizeHttpsUrl(s.optString("value", ""))
                                "Gamerscore" -> gamerscore = s.optString("value", "")
                            }
                        }
                    }
                    XboxLiveProfile(
                        xuid = user?.optString("id", session.xuid).orEmpty().ifBlank { session.xuid },
                        gamertag = gamertag.ifBlank { "Xbox Player" },
                        gamerpicUrl = picUrl,
                        gamerscore = gamerscore
                    )
                }
            }
        }

    suspend fun fetchFriends(session: XboxLiveSessionTokens): Result<List<XboxFriend>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://peoplehub.xboxlive.com/users/me/people/social/decoration/presenceDetail,detail")
                    .header("Authorization", session.authHeader())
                    .header("x-xbl-contract-version", "5")
                    .header("Accept", "application/json")
                    .header("Accept-Language", Locale.getDefault().toLanguageTag())
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 401) {
                        throw IllegalStateException("Xbox session expired — tap Sign in with Xbox again")
                    }
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Couldn't load Xbox friends (HTTP ${resp.code})")
                    }
                    parseFriendsJson(resp.body?.string().orEmpty())
                }
            }
        }

    suspend fun fetchGameClips(session: XboxLiveSessionTokens): Result<List<XboxGameClip>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://gameclipsmetadata.xboxlive.com/users/me/clips?maxItems=25")
                    .header("Authorization", session.authHeader())
                    .header("x-xbl-contract-version", "1")
                    .header("Accept", "application/json")
                    .header("Accept-Language", Locale.getDefault().toLanguageTag())
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 401) {
                        throw IllegalStateException("Xbox session expired — tap Sign in with Xbox again")
                    }
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Couldn't load Xbox game clips (HTTP ${resp.code})")
                    }
                    parseGameClipsJson(resp.body?.string().orEmpty())
                }
            }
        }
}
