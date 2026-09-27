package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class OmdbDiagnostic(
    val ok: Boolean,
    val statusCode: Int?,
    val keyLength: Int,
    val message: String
)

data class OmdbRatings(
    val imdbRating: String?,
    val rottenTomatoes: String?,
    val metacritic: String?,
    val runtime: String?,
    val rated: String?,
    val director: String?,
    val actors: String?
)

object OmdbService {
    private const val BASE_URL = "https://www.omdbapi.com/"

    suspend fun diagnose(apiKey: String): OmdbDiagnostic = withContext(Dispatchers.IO) {
        val key = apiKey.trim().trim('"')
        if (key.isBlank()) {
            return@withContext OmdbDiagnostic(
                ok = false,
                statusCode = null,
                keyLength = 0,
                message = "OMDb API key is missing from BuildConfig."
            )
        }

        val request = Request.Builder()
            .url("$BASE_URL?apikey=$key&i=tt0111161")
            .header("accept", "application/json")
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                val apiOk = json?.optString("Response")?.equals("True", ignoreCase = true) == true
                val message = when {
                    apiOk -> "OMDb connection is valid."
                    json != null -> json.optString("Error").ifBlank { "OMDb returned no usable data." }
                    else -> response.message.ifBlank { "OMDb request failed." }
                }
                OmdbDiagnostic(
                    ok = response.isSuccessful && apiOk,
                    statusCode = response.code,
                    keyLength = key.length,
                    message = message.take(180)
                )
            }
        } catch (e: Exception) {
            OmdbDiagnostic(
                ok = false,
                statusCode = null,
                keyLength = key.length,
                message = (e.javaClass.simpleName + ": " + (e.message ?: "network error")).take(180)
            )
        }
    }

    private val client: OkHttpClient = createHttpClient()

    private fun createHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val trustAll = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }

            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
            }

            builder
                .sslSocketFactory(sslContext.socketFactory, trustAll)
                .hostnameVerifier { _, _ -> true }
        }

        return builder.build()
    }

    suspend fun ratingsByImdbId(
        apiKey: String,
        imdbId: String
    ): OmdbRatings? = withContext(Dispatchers.IO) {
        val key = apiKey.trim().trim('"')
        if (key.isBlank() || imdbId.isBlank()) return@withContext null

        val url = "$BASE_URL?apikey=$key&i=$imdbId&plot=short"
        return@withContext fetchRatings(url)
    }

    suspend fun ratings(
        apiKey: String,
        title: String,
        year: String,
        mediaType: String
    ): OmdbRatings? = withContext(Dispatchers.IO) {
        val key = apiKey.trim().trim('"')
        if (key.isBlank()) return@withContext null

        val omdbType = if (mediaType == "tv") "series" else "movie"
        val encodedTitle = URLEncoder.encode(title, "UTF-8")
        val yearQuery = year.takeIf { it.matches(Regex("\\d{4}")) }?.let { "&y=$it" } ?: ""
        val url = "$BASE_URL?apikey=$key&t=$encodedTitle&type=$omdbType$yearQuery&plot=short"

        return@withContext fetchRatings(url)
    }

    private fun fetchRatings(url: String): OmdbRatings? {
        val request = Request.Builder()
            .url(url)
            .header("accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null

                val json = JSONObject(body)
                if (!json.optString("Response").equals("True", ignoreCase = true)) {
                    return@use null
                }

                var rotten: String? = null
                var metacritic: String? = null
                val ratings = json.optJSONArray("Ratings")
                if (ratings != null) {
                    for (i in 0 until ratings.length()) {
                        val item = ratings.optJSONObject(i) ?: continue
                        when (item.optString("Source")) {
                            "Rotten Tomatoes" -> rotten = item.optString("Value").takeIf { it.isNotBlank() && it != "N/A" }
                            "Metacritic" -> metacritic = item.optString("Value").takeIf { it.isNotBlank() && it != "N/A" }
                        }
                    }
                }

                OmdbRatings(
                    imdbRating = json.optString("imdbRating").takeIf { it.isNotBlank() && it != "N/A" },
                    rottenTomatoes = rotten,
                    metacritic = metacritic,
                    runtime = json.optString("Runtime").takeIf { it.isNotBlank() && it != "N/A" },
                    rated = json.optString("Rated").takeIf { it.isNotBlank() && it != "N/A" },
                    director = json.optString("Director").takeIf { it.isNotBlank() && it != "N/A" },
                    actors = json.optString("Actors").takeIf { it.isNotBlank() && it != "N/A" }
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
