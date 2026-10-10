package com.thamer.homecinema

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class TmdbDiagnostic(
    val ok: Boolean,
    val statusCode: Int?,
    val authMode: String,
    val tokenLength: Int,
    val message: String
)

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

data class TmdbMediaDetails(
    val genres: String,
    val runtimeMinutes: Int?
)

data class TmdbWatchProvider(
    val name: String,
    val type: String,
    val logoUrl: String?
)

data class TmdbWatchProviders(
    val link: String?,
    val providers: List<TmdbWatchProvider>
)

object TmdbService {
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"
    private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"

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

    suspend fun trendingMovies(token: String): List<TmdbMedia> =
        fetchList("/trending/movie/day", token, "movie")

    suspend fun trendingTv(token: String): List<TmdbMedia> =
        fetchList("/trending/tv/day", token, "tv")

    suspend fun popularMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/popular", token, "movie")

    suspend fun popularTv(token: String): List<TmdbMedia> =
        fetchList("/tv/popular", token, "tv")

    suspend fun nowPlayingMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/now_playing", token, "movie")

    suspend fun topRatedMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/top_rated", token, "movie")

    suspend fun onTheAirTv(token: String): List<TmdbMedia> =
        fetchList("/tv/on_the_air", token, "tv")

    suspend fun topRatedTv(token: String): List<TmdbMedia> =
        fetchList("/tv/top_rated", token, "tv")

    suspend fun discoverMoviesByGenre(token: String, genreId: Int): List<TmdbMedia> =
        fetchList(
            path = "/discover/movie",
            token = token,
            fallbackType = "movie",
            extraQuery = "&sort_by=popularity.desc&include_adult=false&with_genres=$genreId"
        )

    suspend fun discoverTvByGenre(token: String, genreId: Int): List<TmdbMedia> =
        fetchList(
            path = "/discover/tv",
            token = token,
            fallbackType = "tv",
            extraQuery = "&sort_by=popularity.desc&include_adult=false&with_genres=$genreId"
        )

    suspend fun searchMulti(token: String, query: String): List<TmdbMedia> =
        fetchList(
            path = "/search/multi",
            token = token,
            fallbackType = "movie",
            extraQuery = "&query=" + java.net.URLEncoder.encode(query, "UTF-8")
        )

    suspend fun episodeRuntime(
        token: String,
        tvId: Int,
        seasonNumber: Int,
        episodeNumber: Int
    ): Int? = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        if (normalizedToken.isBlank()) return@withContext null
        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""
        val builder = Request.Builder()
            .url("$BASE_URL/tv/$tvId/season/$seasonNumber/episode/$episodeNumber$authQuery")
            .header("accept", "application/json")
        if (!isV3ApiKey) builder.header("Authorization", "Bearer $normalizedToken")
        return@withContext try {
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                JSONObject(response.body?.string().orEmpty())
                    .optInt("runtime", 0)
                    .takeIf { it > 0 }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun imdbId(
        token: String,
        mediaType: String,
        id: Int
    ): String? = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        if (normalizedToken.isBlank()) return@withContext null

        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""

        val requestBuilder = Request.Builder()
            .url("$BASE_URL/$mediaType/$id/external_ids$authQuery")
            .header("accept", "application/json")

        if (!isV3ApiKey) {
            requestBuilder.header("Authorization", "Bearer $normalizedToken")
        }

        return@withContext try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                JSONObject(body)
                    .optString("imdb_id")
                    .takeIf { it.isNotBlank() && it != "null" }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun watchProviders(
        token: String,
        mediaType: String,
        id: Int,
        region: String = "SA"
    ): TmdbWatchProviders? = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        if (normalizedToken.isBlank()) return@withContext null

        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""

        val requestBuilder = Request.Builder()
            .url("$BASE_URL/$mediaType/$id/watch/providers$authQuery")
            .header("accept", "application/json")

        if (!isV3ApiKey) {
            requestBuilder.header("Authorization", "Bearer $normalizedToken")
        }

        return@withContext try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val regionJson = root.optJSONObject("results")?.optJSONObject(region)
                    ?: return@use TmdbWatchProviders(null, emptyList())

                val output = mutableListOf<TmdbWatchProvider>()

                fun readBucket(key: String, label: String) {
                    val array = regionJson.optJSONArray(key) ?: return
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val name = item.optString("provider_name").takeIf { it.isNotBlank() } ?: continue
                        val logoPath = item.optString("logo_path").takeIf { it.isNotBlank() && it != "null" }
                        output.add(
                            TmdbWatchProvider(
                                name = name,
                                type = label,
                                logoUrl = logoPath?.let { IMAGE_BASE + it }
                            )
                        )
                    }
                }

                readBucket("flatrate", "Stream")
                readBucket("free", "Free")
                readBucket("ads", "Ads")
                readBucket("rent", "Rent")
                readBucket("buy", "Buy")

                TmdbWatchProviders(
                    link = regionJson.optString("link").takeIf { it.isNotBlank() },
                    providers = output.distinctBy { it.name + "|" + it.type }.take(8)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun trailerUrl(
        token: String,
        mediaType: String,
        id: Int
    ): String? = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        if (normalizedToken.isBlank()) return@withContext null

        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""

        val requestBuilder = Request.Builder()
            .url("$BASE_URL/$mediaType/$id/videos$authQuery")
            .header("accept", "application/json")

        if (!isV3ApiKey) {
            requestBuilder.header("Authorization", "Bearer $normalizedToken")
        }

        return@withContext try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                val results = JSONObject(body).optJSONArray("results") ?: return@use null

                var fallbackKey: String? = null
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val site = item.optString("site")
                    val type = item.optString("type")
                    val key = item.optString("key")
                    val official = item.optBoolean("official", false)

                    if (site.equals("YouTube", ignoreCase = true) && key.isNotBlank()) {
                        if (fallbackKey == null) fallbackKey = key
                        if (type.equals("Trailer", ignoreCase = true) && official) {
                            return@use "https://www.youtube.com/watch?v=$key"
                        }
                    }
                }

                fallbackKey?.let { "https://www.youtube.com/watch?v=$it" }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun mediaDetails(
        token: String,
        mediaType: String,
        id: Int
    ): TmdbMediaDetails? = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        if (normalizedToken.isBlank()) return@withContext null

        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""
        val builder = Request.Builder()
            .url("$BASE_URL/$mediaType/$id$authQuery")
            .header("accept", "application/json")
        if (!isV3ApiKey) builder.header("Authorization", "Bearer $normalizedToken")

        return@withContext try {
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val root = JSONObject(response.body?.string().orEmpty())
                val genreArray = root.optJSONArray("genres")
                val genres = buildList {
                    if (genreArray != null) {
                        for (i in 0 until minOf(genreArray.length(), 2)) {
                            genreArray.optJSONObject(i)?.optString("name")
                                ?.takeIf { it.isNotBlank() }
                                ?.let(::add)
                        }
                    }
                }.joinToString(" • ")

                val runtime = if (mediaType == "tv") {
                    val episodeRuns = root.optJSONArray("episode_run_time")
                    var value: Int? = null
                    if (episodeRuns != null) {
                        for (i in 0 until episodeRuns.length()) {
                            val candidate = episodeRuns.optInt(i, 0)
                            if (candidate > 0) { value = candidate; break }
                        }
                    }
                    if (value == null) {
                        root.optJSONObject("last_episode_to_air")
                            ?.optInt("runtime", 0)
                            ?.takeIf { it > 0 }
                    } else value
                } else {
                    root.optInt("runtime", 0).takeIf { it > 0 }
                }

                TmdbMediaDetails(genres = genres, runtimeMinutes = runtime)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun diagnose(token: String): TmdbDiagnostic = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)
        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))
        val authMode = if (isV3ApiKey) "v3 API key" else "v4 Read Access Token"

        if (normalizedToken.isBlank()) {
            return@withContext TmdbDiagnostic(
                ok = false,
                statusCode = null,
                authMode = "missing",
                tokenLength = 0,
                message = "TMDb credential is blank in BuildConfig."
            )
        }

        val url = if (isV3ApiKey) {
            "$BASE_URL/configuration?api_key=$normalizedToken"
        } else {
            "$BASE_URL/configuration"
        }

        val builder = Request.Builder()
            .url(url)
            .header("accept", "application/json")

        if (!isV3ApiKey) {
            builder.header("Authorization", "Bearer $normalizedToken")
        }

        return@withContext try {
            client.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val apiMessage = runCatching {
                    JSONObject(raw).optString("status_message")
                }.getOrDefault("").ifBlank {
                    if (response.isSuccessful) "TMDb connection is valid." else response.message
                }

                TmdbDiagnostic(
                    ok = response.isSuccessful,
                    statusCode = response.code,
                    authMode = authMode,
                    tokenLength = normalizedToken.length,
                    message = apiMessage.take(180)
                )
            }
        } catch (e: Exception) {
            TmdbDiagnostic(
                ok = false,
                statusCode = null,
                authMode = authMode,
                tokenLength = normalizedToken.length,
                message = (e.javaClass.simpleName + ": " + (e.message ?: "network error")).take(180)
            )
        }
    }

    private fun normalizeToken(token: String): String =
        token
            .trim()
            .trim('"')
            .removePrefix("Bearer ")
            .trim()

    private suspend fun fetchList(
        path: String,
        token: String,
        fallbackType: String,
        extraQuery: String = ""
    ): List<TmdbMedia> = withContext(Dispatchers.IO) {
        val normalizedToken = normalizeToken(token)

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
