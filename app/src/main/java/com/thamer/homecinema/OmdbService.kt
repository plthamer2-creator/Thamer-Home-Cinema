package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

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

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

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
