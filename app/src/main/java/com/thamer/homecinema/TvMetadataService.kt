package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class TmdbSeason(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
    val airDate: String?,
    val posterUrl: String?
)

data class TmdbEpisode(
    val episodeNumber: Int,
    val name: String,
    val overview: String,
    val airDate: String?,
    val runtime: Int?,
    val stillUrl: String?
)

object TvMetadataService {
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"
    private const val STILL_BASE = "https://image.tmdb.org/t/p/w780"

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

    suspend fun seasons(token: String, tvId: Int): List<TmdbSeason> =
        withContext(Dispatchers.IO) {
            fetchJson(token, "/tv/$tvId")?.let { root ->
                val array = root.optJSONArray("seasons") ?: return@let emptyList()
                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val number = item.optInt("season_number", -1)
                        if (number < 0) continue
                        val poster = item.optString("poster_path")
                            .takeIf { it.isNotBlank() && it != "null" }
                        add(
                            TmdbSeason(
                                seasonNumber = number,
                                name = item.optString("name").ifBlank {
                                    if (number == 0) "Specials" else "Season $number"
                                },
                                episodeCount = item.optInt("episode_count", 0),
                                airDate = item.optString("air_date")
                                    .takeIf { it.isNotBlank() && it != "null" },
                                posterUrl = poster?.let { IMAGE_BASE + it }
                            )
                        )
                    }
                }.sortedBy { it.seasonNumber }
            } ?: emptyList()
        }

    suspend fun episodes(
        token: String,
        tvId: Int,
        seasonNumber: Int
    ): List<TmdbEpisode> = withContext(Dispatchers.IO) {
        fetchJson(token, "/tv/$tvId/season/$seasonNumber")?.let { root ->
            val array = root.optJSONArray("episodes") ?: return@let emptyList()
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val still = item.optString("still_path")
                        .takeIf { it.isNotBlank() && it != "null" }
                    add(
                        TmdbEpisode(
                            episodeNumber = item.optInt("episode_number", i + 1),
                            name = item.optString("name").ifBlank { "Episode ${i + 1}" },
                            overview = item.optString("overview"),
                            airDate = item.optString("air_date")
                                .takeIf { it.isNotBlank() && it != "null" },
                            runtime = item.optInt("runtime", 0).takeIf { it > 0 },
                            stillUrl = still?.let { STILL_BASE + it }
                        )
                    )
                }
            }
        } ?: emptyList()
    }

    suspend fun nextEpisode(
        token: String,
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Pair<Int, TmdbEpisode>? {
        val currentSeason = episodes(token, tvId, seasonNumber)
        currentSeason.firstOrNull { it.episodeNumber > episodeNumber }?.let {
            return seasonNumber to it
        }

        val nextSeason = seasons(token, tvId)
            .firstOrNull { it.seasonNumber > seasonNumber && it.episodeCount > 0 }
            ?: return null

        val firstEpisode = episodes(token, tvId, nextSeason.seasonNumber).firstOrNull()
            ?: return null

        return nextSeason.seasonNumber to firstEpisode
    }

    private fun fetchJson(token: String, path: String): JSONObject? {
        val normalized = token.trim().trim('"').removePrefix("Bearer ").trim()
        if (normalized.isBlank()) return null

        val isV3Key = normalized.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val url = if (isV3Key) "$BASE_URL$path?api_key=$normalized" else "$BASE_URL$path"

        val builder = Request.Builder()
            .url(url)
            .header("accept", "application/json")

        if (!isV3Key) {
            builder.header("Authorization", "Bearer $normalized")
        }

        return try {
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                JSONObject(response.body?.string().orEmpty())
            }
        } catch (_: Exception) {
            null
        }
    }
}
