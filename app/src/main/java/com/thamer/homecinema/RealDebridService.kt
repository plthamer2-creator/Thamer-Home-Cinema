package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RealDebridDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val intervalSeconds: Int,
    val expiresInSeconds: Int
)

data class RealDebridSession(
    val clientId: String,
    val clientSecret: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMs: Long
)

data class RealDebridUser(
    val username: String,
    val accountType: String,
    val expiration: String?
)

data class RealDebridLibrarySummary(
    val downloads: Int,
    val torrents: Int
)

data class RealDebridLibraryItem(
    val id: String,
    val title: String,
    val type: String,
    val status: String?,
    val directUrl: String?
)

data class RealDebridResolvedLink(
    val downloadUrl: String,
    val filename: String?,
    val mimeType: String?,
    val fileSize: Long?
)

object RealDebridService {
    private const val OAUTH_BASE = "https://api.real-debrid.com/oauth/v2"
    private const val API_BASE = "https://api.real-debrid.com/rest/1.0"
    private const val OPEN_SOURCE_CLIENT_ID = "X245A4XAIBGVM"
    private const val DEVICE_GRANT = "http://oauth.net/grant_type/device/1.0"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    suspend fun startDeviceAuth(): RealDebridDeviceCode? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$OAUTH_BASE/device/code?client_id=$OPEN_SOURCE_CLIENT_ID&new_credentials=yes")
            .header("accept", "application/json")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string().orEmpty())
                RealDebridDeviceCode(
                    deviceCode = json.getString("device_code"),
                    userCode = json.getString("user_code"),
                    verificationUrl = json.getString("verification_url"),
                    intervalSeconds = json.optInt("interval", 5),
                    expiresInSeconds = json.optInt("expires_in", 1800)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun finishDeviceAuth(device: RealDebridDeviceCode): RealDebridSession? =
        withContext(Dispatchers.IO) {
            val credentialsRequest = Request.Builder()
                .url("$OAUTH_BASE/device/credentials?client_id=$OPEN_SOURCE_CLIENT_ID&code=${device.deviceCode}")
                .header("accept", "application/json")
                .build()

            try {
                client.newCall(credentialsRequest).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val credentials = JSONObject(response.body?.string().orEmpty())
                    val clientId = credentials.optString("client_id")
                    val clientSecret = credentials.optString("client_secret")
                    if (clientId.isBlank() || clientSecret.isBlank()) return@withContext null

                    val tokenRequest = Request.Builder()
                        .url("$OAUTH_BASE/token")
                        .post(
                            FormBody.Builder()
                                .add("client_id", clientId)
                                .add("client_secret", clientSecret)
                                .add("code", device.deviceCode)
                                .add("grant_type", DEVICE_GRANT)
                                .build()
                        )
                        .header("accept", "application/json")
                        .build()

                    client.newCall(tokenRequest).execute().use { tokenResponse ->
                        if (!tokenResponse.isSuccessful) return@withContext null
                        val token = JSONObject(tokenResponse.body?.string().orEmpty())
                        val access = token.optString("access_token")
                        val refresh = token.optString("refresh_token")
                        val expires = token.optLong("expires_in", 3600L)
                        if (access.isBlank() || refresh.isBlank()) return@withContext null

                        return@withContext RealDebridSession(
                            clientId = clientId,
                            clientSecret = clientSecret,
                            accessToken = access,
                            refreshToken = refresh,
                            expiresAtMs = System.currentTimeMillis() + expires * 1000L
                        )
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun refreshSession(session: RealDebridSession): RealDebridSession? =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$OAUTH_BASE/token")
                .post(
                    FormBody.Builder()
                        .add("client_id", session.clientId)
                        .add("client_secret", session.clientSecret)
                        .add("code", session.refreshToken)
                        .add("grant_type", DEVICE_GRANT)
                        .build()
                )
                .header("accept", "application/json")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val token = JSONObject(response.body?.string().orEmpty())
                    val access = token.optString("access_token")
                    val refresh = token.optString("refresh_token")
                    val expires = token.optLong("expires_in", 3600L)
                    if (access.isBlank() || refresh.isBlank()) return@withContext null

                    RealDebridSession(
                        clientId = session.clientId,
                        clientSecret = session.clientSecret,
                        accessToken = access,
                        refreshToken = refresh,
                        expiresAtMs = System.currentTimeMillis() + expires * 1000L
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun user(session: RealDebridSession): RealDebridUser? =
        withContext(Dispatchers.IO) {
            authedGet(session.accessToken, "$API_BASE/user")?.let { body ->
                runCatching {
                    val json = JSONObject(body)
                    RealDebridUser(
                        username = json.optString("username"),
                        accountType = json.optString("type"),
                        expiration = json.optString("expiration").takeIf { it.isNotBlank() }
                    )
                }.getOrNull()
            }
        }

    suspend fun librarySummary(session: RealDebridSession): RealDebridLibrarySummary? =
        withContext(Dispatchers.IO) {
            val downloadsBody = authedGet(session.accessToken, "$API_BASE/downloads?limit=100")
            val torrentsBody = authedGet(session.accessToken, "$API_BASE/torrents?limit=100")

            if (downloadsBody == null && torrentsBody == null) return@withContext null

            RealDebridLibrarySummary(
                downloads = downloadsBody?.let { runCatching { JSONArray(it).length() }.getOrDefault(0) } ?: 0,
                torrents = torrentsBody?.let { runCatching { JSONArray(it).length() }.getOrDefault(0) } ?: 0
            )
        }

    suspend fun libraryItems(
        session: RealDebridSession,
        limit: Int = 8
    ): List<RealDebridLibraryItem> = withContext(Dispatchers.IO) {
        val output = mutableListOf<RealDebridLibraryItem>()

        authedGet(session.accessToken, "$API_BASE/downloads?limit=$limit")?.let { body ->
            runCatching {
                val array = JSONArray(body)
                for (i in 0 until minOf(array.length(), limit)) {
                    val item = array.optJSONObject(i) ?: continue
                    output.add(
                        RealDebridLibraryItem(
                            id = item.optString("id"),
                            title = item.optString("filename").ifBlank { "Download" },
                            type = "Download",
                            status = null,
                            directUrl = item.optString("download")
                                .takeIf { it.startsWith("http://") || it.startsWith("https://") }
                        )
                    )
                }
            }
        }

        authedGet(session.accessToken, "$API_BASE/torrents?limit=$limit")?.let { body ->
            runCatching {
                val array = JSONArray(body)
                for (i in 0 until minOf(array.length(), limit)) {
                    val item = array.optJSONObject(i) ?: continue
                    output.add(
                        RealDebridLibraryItem(
                            id = item.optString("id"),
                            title = item.optString("filename").ifBlank { "Torrent" },
                            type = "Torrent",
                            status = item.optString("status").takeIf { it.isNotBlank() },
                            directUrl = null
                        )
                    )
                }
            }
        }

        output.take(limit)
    }

    suspend fun unrestrictLink(
        session: RealDebridSession,
        link: String
    ): RealDebridResolvedLink? = withContext(Dispatchers.IO) {
        if (!link.startsWith("http://") && !link.startsWith("https://")) {
            return@withContext null
        }

        val request = Request.Builder()
            .url("$API_BASE/unrestrict/link")
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("accept", "application/json")
            .post(
                FormBody.Builder()
                    .add("link", link)
                    .build()
            )
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string().orEmpty())
                val download = json.optString("download")
                    .takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    ?: return@use null

                RealDebridResolvedLink(
                    downloadUrl = download,
                    filename = json.optString("filename").takeIf { it.isNotBlank() },
                    mimeType = json.optString("mimeType").takeIf { it.isNotBlank() },
                    fileSize = json.optLong("filesize", 0L).takeIf { it > 0L }
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun authedGet(token: String, url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
