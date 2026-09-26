package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TmdbMedia(
    val id: Int,
    val mediaType: String,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String,
    val rating: Double
)

object TmdbService {
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"
    private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun trendingMovies(token: String): List<TmdbMedia> =
        fetchList("/trending/movie/day", token, "movie")

    suspend fun trendingTv(token: String): List<TmdbMedia> =
        fetchList("/trending/tv/day", token, "tv")

    suspend fun popularMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/popular", token, "movie")

    suspend fun popularTv(token: String): List<TmdbMedia> =
        fetchList("/tv/popular", token, "tv")

    suspend fun searchMulti(token: String, query: String): List<TmdbMedia> =
        fetchList(
            path = "/search/multi",
            token = token,
            fallbackType = "movie",
            extraQuery = "&query=" + java.net.URLEncoder.encode(query, "UTF-8")
        )

    private suspend fun fetchList(
        path: String,
        token: String,
        fallbackType: String,
        extraQuery: String = ""
    ): List<TmdbMedia> = withContext(Dispatchers.IO) {
        val normalizedToken = token
            .trim()
            .trim('"')
            .removePrefix("Bearer ")
            .trim()

        if (normalizedToken.isBlank()) return@withContext emptyList()

        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "&api_key=$normalizedToken" else ""

        val requestBuilder = Request.Builder()
            .url("$BASE_URL$path?language=en-US&page=1$extraQuery$authQuery")
            .header("accept", "application/json")

        if (!isV3ApiKey) {
            requestBuilder.header("Authorization", "Bearer $normalizedToken")
        }

        val request = requestBuilder.build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@withContext emptyList()

            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return@withContext emptyList()

            buildList {
                for (i in 0 until minOf(results.length(), 12)) {
                    val item = results.optJSONObject(i) ?: continue
                    val type = item.optString("media_type").ifBlank { fallbackType }
                    if (type != "movie" && type != "tv") continue
                    val title = when (type) {
                        "tv" -> item.optString("name")
                        else -> item.optString("title")
                    }.ifBlank { "Untitled" }
                    val date = when (type) {
                        "tv" -> item.optString("first_air_date")
                        else -> item.optString("release_date")
                    }
                    val posterPath = item.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                    val backdropPath = item.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }

                    add(
                        TmdbMedia(
                            id = item.optInt("id"),
                            mediaType = type,
                            title = title,
                            overview = item.optString("overview"),
                            posterUrl = posterPath?.let { IMAGE_BASE + it },
                            backdropUrl = backdropPath?.let { BACKDROP_BASE + it },
                            releaseDate = date,
                            rating = item.optDouble("vote_average", 0.0)
                        )
                    )
                }
            }
        }
    }
}
