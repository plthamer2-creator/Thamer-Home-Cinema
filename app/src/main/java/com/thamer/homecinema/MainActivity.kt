package com.thamer.homecinema

import android.content.Context
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaFocus
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import com.thamer.homecinema.ui.theme.ThamerHomeCinemaTheme
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThamerHomeCinemaTheme {
                ThamerHomeCinemaApp()
            }
        }
    }
}

private enum class Destination(val label: String) {
    Home("Home"),
    Movies("Movies"),
    TvShows("TV Shows"),
    MyList("My List"),
    Search("Search"),
    Settings("Settings")
}

private data class MediaCard(
    val title: String,
    val meta: String,
    val badge: String,
    val accent: Color,
    val year: String = "2026",
    val runtime: String = "2h 08m",
    val rating: String = "8.4",
    val genres: String = "Drama • Thriller",
    val overview: String = "A cinematic story prepared as sample content for the Thamer Home Cinema interface.",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val tmdbId: Int? = null,
    val mediaType: String = "movie",
    val imdbId: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val progressPercent: Int = 0
)

private data class MediaRow(
    val title: String,
    val items: List<MediaCard>
)

private data class PlaybackRequest(
    val media: MediaCard,
    val providers: TmdbWatchProviders?,
    val imdbId: String?,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val autoPlayBestSource: Boolean = false
)

private fun MediaCard.toStoredMedia(
    progressPercent: Int = 0,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    imdbIdOverride: String? = imdbId,
    seasonNumberOverride: Int? = seasonNumber,
    episodeNumberOverride: Int? = episodeNumber,
    episodeTitleOverride: String? = episodeTitle
): StoredMedia =
    StoredMedia(
        title = title,
        meta = meta,
        badge = badge,
        year = year,
        runtime = runtime,
        rating = rating,
        genres = genres,
        overview = overview,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        tmdbId = tmdbId,
        mediaType = mediaType,
        imdbId = imdbIdOverride,
        seasonNumber = seasonNumberOverride,
        episodeNumber = episodeNumberOverride,
        episodeTitle = episodeTitleOverride,
        progressPercent = progressPercent,
        positionMs = positionMs,
        durationMs = durationMs
    )

private fun StoredMedia.toMediaCard(): MediaCard {
    val seed = ((tmdbId ?: title.hashCode()) * 37) and 0xFFFFFF
    return MediaCard(
        title = title,
        meta = when {
            progressPercent > 0 && seasonNumber != null && episodeNumber != null ->
                "Resume • S" + seasonNumber.toString().padStart(2, '0') +
                    "E" + episodeNumber.toString().padStart(2, '0') +
                    (episodeTitle?.let { " · $it" } ?: "") +
                    " • $progressPercent%"
            progressPercent > 0 -> "Resume • $progressPercent%"
            seasonNumber != null && episodeNumber != null && meta.startsWith("Next episode") ->
                "S" + seasonNumber.toString().padStart(2, '0') +
                    "E" + episodeNumber.toString().padStart(2, '0') +
                    (episodeTitle?.let { " · $it" } ?: "") +
                    " · Next"
            else -> meta
        },
        badge = badge,
        accent = Color(0xFF000000 or (seed.toLong() and 0x00FFFFFF)),
        year = year,
        runtime = runtime,
        rating = rating,
        genres = genres,
        overview = overview,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        tmdbId = tmdbId,
        mediaType = mediaType,
        imdbId = imdbId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        episodeTitle = episodeTitle,
        progressPercent = progressPercent
    )
}

private fun TmdbMedia.toMediaCard(): MediaCard {
    val year = releaseDate.take(4).ifBlank { "—" }
    val score = String.format(Locale.US, "%.1f", rating)
    val colorSeed = (id * 37) and 0xFFFFFF
    val accent = Color(0xFF000000 or (colorSeed.toLong() and 0x00FFFFFF))
    return MediaCard(
        title = title,
        meta = "$year • TMDb $score",
        badge = "TMDb $score",
        accent = accent,
        year = year,
        rating = score,
        genres = if (mediaType == "tv") "TV Series" else "Movie",
        overview = overview.ifBlank { "No overview is currently available." },
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        tmdbId = id,
        mediaType = mediaType
    )
}

private fun runtimeMinutesLabel(value: String): String {
    val text = value.trim()
    if (text.isBlank()) return "— min"
    if (text.endsWith("min", ignoreCase = true)) return text
    val hours = Regex("(\\d+)h").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val mins = Regex("(\\d+)m").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val total = hours * 60 + mins
    return if (total > 0) "$total min" else text
}

private suspend fun enrichStoredCardMetadata(item: MediaCard): MediaCard {
    val id = item.tmdbId ?: return item
    val details = TmdbService.mediaDetails(
        token = BuildConfig.TMDB_READ_TOKEN,
        mediaType = item.mediaType,
        id = id
    )
    var runtime = details?.runtimeMinutes
    if (item.mediaType == "tv" && item.seasonNumber != null && item.episodeNumber != null) {
        runtime = TmdbService.episodeRuntime(
            token = BuildConfig.TMDB_READ_TOKEN,
            tvId = id,
            seasonNumber = item.seasonNumber,
            episodeNumber = item.episodeNumber
        ) ?: runtime
    }
    return item.copy(
        genres = details?.genres?.takeIf { it.isNotBlank() } ?: item.genres,
        runtime = runtime?.let { "$it min" } ?: item.runtime
    )
}

@Composable
private fun ThamerHomeCinemaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedDestination by remember { mutableStateOf(Destination.Home) }
    var selectedMedia by remember { mutableStateOf<MediaCard?>(null) }
    var trailerPlayback by remember { mutableStateOf<Pair<String, String>?>(null) }
    var episodeBrowser by remember { mutableStateOf<PlaybackRequest?>(null) }
    var moviePlayback by remember { mutableStateOf<PlaybackRequest?>(null) }
    var myList by remember {
        mutableStateOf(AppStorage.loadMyList(context).map { it.toMediaCard() })
    }
    var continueWatchingItems by remember {
        mutableStateOf(AppStorage.loadContinueWatching(context).map { it.toMediaCard() })
    }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(listOf<MediaCard>()) }
    var searchLoading by remember { mutableStateOf(false) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var previewMedia by remember { mutableStateOf<MediaCard?>(null) }
    var previewTrailerUrl by remember { mutableStateOf<String?>(null) }
    var processedCompletionKeys by remember { mutableStateOf(setOf<String>()) }
    var providerSetupUrl by remember { mutableStateOf<String?>(null) }

    var rows by remember {
        mutableStateOf(
            listOf(
                MediaRow("Continue Watching", continueWatchingItems),
                MediaRow("New Movies", emptyList()),
                MediaRow("Trending Movies", emptyList()),
                MediaRow("Popular Movies", emptyList()),
                MediaRow("Top Rated Movies", emptyList()),
                MediaRow("Action Movies", emptyList()),
                MediaRow("Adventure Movies", emptyList()),
                MediaRow("Comedy Movies", emptyList()),
                MediaRow("Crime Movies", emptyList()),
                MediaRow("Drama Movies", emptyList()),
                MediaRow("Horror Movies", emptyList()),
                MediaRow("Sci-Fi Movies", emptyList()),
                MediaRow("Thriller Movies", emptyList()),
                MediaRow("New TV Shows", emptyList()),
                MediaRow("Trending TV Shows", emptyList()),
                MediaRow("Popular TV Shows", emptyList()),
                MediaRow("Top Rated TV Shows", emptyList()),
                MediaRow("Action & Adventure TV", emptyList()),
                MediaRow("Comedy TV", emptyList()),
                MediaRow("Crime TV", emptyList()),
                MediaRow("Drama TV", emptyList()),
                MediaRow("Mystery TV", emptyList()),
                MediaRow("Sci-Fi & Fantasy TV", emptyList())
            )
        )
    }

    LaunchedEffect(Unit) {
        val token = BuildConfig.TMDB_READ_TOKEN
        catalogLoading = true
        catalogError = null

        if (token.isBlank()) {
            catalogLoading = false
            catalogError = "TMDb token is missing. Check local.properties and rebuild the app."
        } else {
            val loaded = coroutineScope {
                val jobs = listOf(
                    "New Movies" to async { TmdbService.nowPlayingMovies(token).map { it.toMediaCard() } },
                    "Trending Movies" to async { TmdbService.trendingMovies(token).map { it.toMediaCard() } },
                    "Popular Movies" to async { TmdbService.popularMovies(token).map { it.toMediaCard() } },
                    "Top Rated Movies" to async { TmdbService.topRatedMovies(token).map { it.toMediaCard() } },
                    "Action Movies" to async { TmdbService.discoverMoviesByGenre(token, 28).map { it.toMediaCard() } },
                    "Adventure Movies" to async { TmdbService.discoverMoviesByGenre(token, 12).map { it.toMediaCard() } },
                    "Comedy Movies" to async { TmdbService.discoverMoviesByGenre(token, 35).map { it.toMediaCard() } },
                    "Crime Movies" to async { TmdbService.discoverMoviesByGenre(token, 80).map { it.toMediaCard() } },
                    "Drama Movies" to async { TmdbService.discoverMoviesByGenre(token, 18).map { it.toMediaCard() } },
                    "Horror Movies" to async { TmdbService.discoverMoviesByGenre(token, 27).map { it.toMediaCard() } },
                    "Sci-Fi Movies" to async { TmdbService.discoverMoviesByGenre(token, 878).map { it.toMediaCard() } },
                    "Thriller Movies" to async { TmdbService.discoverMoviesByGenre(token, 53).map { it.toMediaCard() } },
                    "New TV Shows" to async { TmdbService.onTheAirTv(token).map { it.toMediaCard() } },
                    "Trending TV Shows" to async { TmdbService.trendingTv(token).map { it.toMediaCard() } },
                    "Popular TV Shows" to async { TmdbService.popularTv(token).map { it.toMediaCard() } },
                    "Top Rated TV Shows" to async { TmdbService.topRatedTv(token).map { it.toMediaCard() } },
                    "Action & Adventure TV" to async { TmdbService.discoverTvByGenre(token, 10759).map { it.toMediaCard() } },
                    "Comedy TV" to async { TmdbService.discoverTvByGenre(token, 35).map { it.toMediaCard() } },
                    "Crime TV" to async { TmdbService.discoverTvByGenre(token, 80).map { it.toMediaCard() } },
                    "Drama TV" to async { TmdbService.discoverTvByGenre(token, 18).map { it.toMediaCard() } },
                    "Mystery TV" to async { TmdbService.discoverTvByGenre(token, 9648).map { it.toMediaCard() } },
                    "Sci-Fi & Fantasy TV" to async { TmdbService.discoverTvByGenre(token, 10765).map { it.toMediaCard() } }
                )
                jobs.map { (name, deferred) ->
                    MediaRow(name, runCatching { deferred.await() }.getOrDefault(emptyList()))
                }
            }
            rows = listOf(MediaRow("Continue Watching", continueWatchingItems)) + loaded
            catalogLoading = false
            if (loaded.none { it.items.isNotEmpty() }) {
                val diagnostic = TmdbService.diagnose(token)
                catalogError = "TMDb connection failed. " + diagnostic.message
            }
        }
    }

    // Enrich continue-watching metadata with real TMDb genres and episode runtimes.
    LaunchedEffect(Unit) {
        if (continueWatchingItems.isNotEmpty() && BuildConfig.TMDB_READ_TOKEN.isNotBlank()) {
            val enriched = coroutineScope {
                continueWatchingItems.map { item ->
                    async { runCatching { enrichStoredCardMetadata(item) }.getOrDefault(item) }
                }.map { it.await() }
            }
            continueWatchingItems = enriched
        }
    }

    LaunchedEffect(continueWatchingItems) {
        rows = rows.map {
            if (it.title == "Continue Watching") {
                MediaRow("Continue Watching", continueWatchingItems)
            } else {
                it
            }
        }
    }

    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.length < 2) {
            searchLoading = false
            searchResults = emptyList()
        } else {
            searchLoading = true
            delay(350)
            searchResults = runCatching {
                TmdbService
                    .searchMulti(BuildConfig.TMDB_READ_TOKEN, query)
                    .map { it.toMediaCard() }
            }.getOrDefault(emptyList())
            searchLoading = false
        }
    }

    LaunchedEffect(selectedDestination) {
        previewMedia = null
        previewTrailerUrl = null
    }

    LaunchedEffect(previewMedia?.tmdbId, previewMedia?.mediaType) {
        previewTrailerUrl = null
        val item = previewMedia ?: return@LaunchedEffect
        val id = item.tmdbId ?: return@LaunchedEffect

        val details = TmdbService.mediaDetails(
            token = BuildConfig.TMDB_READ_TOKEN,
            mediaType = item.mediaType,
            id = id
        )
        if (previewMedia?.tmdbId == id && details != null) {
            previewMedia = previewMedia?.copy(
                genres = details.genres.ifBlank { item.genres },
                runtime = details.runtimeMinutes?.let { "$it min" } ?: item.runtime
            )
        }

        delay(1400)
        if (
            previewMedia?.tmdbId == id &&
            selectedDestination in setOf(
                Destination.Home,
                Destination.Movies,
                Destination.TvShows
            )
        ) {
            previewTrailerUrl = TmdbService.trailerUrl(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = item.mediaType,
                id = id
            )
        }
    }

    BackHandler(
        enabled = selectedMedia != null &&
            trailerPlayback == null &&
            episodeBrowser == null &&
            moviePlayback == null
    ) {
        selectedMedia = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0f to Color(0xFF02070D),
                    0.20f to Color(0xFF06131F),
                    0.48f to Color(0xFF07111B),
                    0.78f to Color(0xFF081522),
                    1f to Color(0xFF02070C)
                )
            )
    ) {
        when {
            providerSetupUrl != null -> {
                ProviderSetupWebScreen(
                    url = providerSetupUrl!!,
                    onManifestDetected = { manifestUrl ->
                        scope.launch {
                            val addon = AddonService.loadManifest(manifestUrl)
                            if (addon != null && "stream" in addon.resources) {
                                val current = AppStorage.loadAddons(context)
                                AppStorage.saveAddons(
                                    context,
                                    (current.filterNot { it.id == addon.id } + addon)
                                        .sortedBy { it.name.lowercase() }
                                )
                                providerSetupUrl = null
                            }
                        }
                    },
                    onBack = { providerSetupUrl = null }
                )
            }

            trailerPlayback != null -> {
                val (title, url) = trailerPlayback!!
                InternalTrailerScreen(
                    title = title,
                    trailerUrl = url,
                    onBack = { trailerPlayback = null }
                )
            }

            episodeBrowser != null -> {
                val request = episodeBrowser!!
                val current = request.media
                val tvId = current.tmdbId

                if (tvId != null) {
                    EpisodeBrowserScreen(
                        seriesTitle = current.title,
                        backdropUrl = current.backdropUrl,
                        tvId = tvId,
                        onEpisodeSelected = { seasonNumber, episode ->
                            episodeBrowser = null
                            moviePlayback = request.copy(
                                seasonNumber = seasonNumber,
                                episodeNumber = episode.episodeNumber,
                                episodeTitle = episode.name
                            )
                        },
                        onBack = { episodeBrowser = null }
                    )
                } else {
                    episodeBrowser = null
                }
            }

            moviePlayback != null -> {
                val request = moviePlayback!!
                val current = request.media
                val savedProgress = AppStorage.findContinueWatching(
                    context = context,
                    tmdbId = current.tmdbId,
                    mediaType = current.mediaType,
                    title = current.title,
                    seasonNumber = request.seasonNumber,
                    episodeNumber = request.episodeNumber
                )

                val playbackTitle = if (
                    request.seasonNumber != null && request.episodeNumber != null
                ) {
                    current.title + " · S" +
                        request.seasonNumber.toString().padStart(2, '0') +
                        "E" + request.episodeNumber.toString().padStart(2, '0') +
                        (request.episodeTitle?.let { " · $it" } ?: "")
                } else {
                    current.title
                }

                val addonContentId = if (
                    current.mediaType == "tv" &&
                    request.imdbId != null &&
                    request.seasonNumber != null &&
                    request.episodeNumber != null
                ) {
                    request.imdbId + ":" + request.seasonNumber + ":" + request.episodeNumber
                } else {
                    request.imdbId
                }

                SourceSelectionScreen(
                    title = playbackTitle,
                    backdropUrl = current.backdropUrl,
                    mediaType = current.mediaType,
                    imdbId = addonContentId,
                    tmdbId = current.tmdbId,
                    seasonNumber = request.seasonNumber,
                    episodeNumber = request.episodeNumber,
                    providers = request.providers,
                    startPositionMs = savedProgress?.positionMs ?: 0L,
                    autoPlayBestSource = request.autoPlayBestSource,
                    nextEpisodeLabel = if (
                        request.seasonNumber != null && request.episodeNumber != null
                    ) "Next Episode" else null,
                    onNextEpisode = if (
                        current.mediaType == "tv" &&
                        current.tmdbId != null &&
                        request.seasonNumber != null &&
                        request.episodeNumber != null
                    ) {
                        {
                            scope.launch {
                                val next = TvMetadataService.nextEpisode(
                                    token = BuildConfig.TMDB_READ_TOKEN,
                                    tvId = current.tmdbId,
                                    seasonNumber = request.seasonNumber,
                                    episodeNumber = request.episodeNumber
                                )
                                if (next != null) {
                                    moviePlayback = request.copy(
                                        seasonNumber = next.first,
                                        episodeNumber = next.second.episodeNumber,
                                        episodeTitle = next.second.name,
                                        autoPlayBestSource = true
                                    )
                                } else {
                                    moviePlayback = null
                                }
                            }
                        }
                    } else null,
                    onProgress = { positionMs, durationMs ->
                        if (durationMs > 0L) {
                            val percent = ((positionMs * 100L) / durationMs)
                                .toInt()
                                .coerceIn(0, 100)

                            val isEpisode = current.mediaType == "tv" &&
                                current.tmdbId != null &&
                                request.seasonNumber != null &&
                                request.episodeNumber != null

                            if (isEpisode && percent >= 90) {
                                val completionKey =
                                    current.tmdbId.toString() + ":" +
                                        request.seasonNumber + ":" +
                                        request.episodeNumber

                                if (completionKey !in processedCompletionKeys) {
                                    processedCompletionKeys = processedCompletionKeys + completionKey

                                    WatchHistoryStorage.markWatched(
                                        context = context,
                                        tmdbId = current.tmdbId!!,
                                        seasonNumber = request.seasonNumber!!,
                                        episodeNumber = request.episodeNumber!!
                                    )

                                    val completedItem = current.toStoredMedia(
                                        progressPercent = 100,
                                        positionMs = durationMs,
                                        durationMs = durationMs,
                                        imdbIdOverride = request.imdbId,
                                        seasonNumberOverride = request.seasonNumber,
                                        episodeNumberOverride = request.episodeNumber,
                                        episodeTitleOverride = request.episodeTitle
                                    )

                                    AppStorage.removeContinueWatching(context, completedItem)

                                    scope.launch {
                                        val next = TvMetadataService.nextEpisode(
                                            token = BuildConfig.TMDB_READ_TOKEN,
                                            tvId = current.tmdbId!!,
                                            seasonNumber = request.seasonNumber!!,
                                            episodeNumber = request.episodeNumber!!
                                        )

                                        if (next != null) {
                                            AppStorage.upsertContinueWatching(
                                                context,
                                                current.toStoredMedia(
                                                    progressPercent = 0,
                                                    positionMs = 0L,
                                                    durationMs = 0L,
                                                    imdbIdOverride = request.imdbId,
                                                    seasonNumberOverride = next.first,
                                                    episodeNumberOverride = next.second.episodeNumber,
                                                    episodeTitleOverride = next.second.name
                                                ).copy(
                                                    meta = "Next episode • S" +
                                                        next.first.toString().padStart(2, '0') +
                                                        "E" + next.second.episodeNumber.toString().padStart(2, '0') +
                                                        " • " + next.second.name
                                                )
                                            )
                                        } else {
                                            AppStorage.upsertContinueWatching(
                                                context,
                                                completedItem.copy(
                                                    meta = "Series completed • S" +
                                                        request.seasonNumber.toString().padStart(2, '0') +
                                                        "E" + request.episodeNumber.toString().padStart(2, '0')
                                                )
                                            )
                                        }

                                        continueWatchingItems = AppStorage
                                            .loadContinueWatching(context)
                                            .map { it.toMediaCard() }
                                    }
                                }
                            } else if (!isEpisode && percent >= 95) {
                                AppStorage.removeContinueWatching(
                                    context,
                                    current.toStoredMedia()
                                )
                            } else if (positionMs > 0L) {
                                AppStorage.upsertContinueWatching(
                                    context,
                                    current.toStoredMedia(
                                        progressPercent = percent,
                                        positionMs = positionMs,
                                        durationMs = durationMs,
                                        imdbIdOverride = request.imdbId,
                                        seasonNumberOverride = request.seasonNumber,
                                        episodeNumberOverride = request.episodeNumber,
                                        episodeTitleOverride = request.episodeTitle
                                    )
                                )
                            }

                            continueWatchingItems = AppStorage
                                .loadContinueWatching(context)
                                .map { it.toMediaCard() }
                        }
                    },
                    onBack = { moviePlayback = null }
                )
            }

            selectedMedia != null -> {
            val currentMedia = selectedMedia!!
            val isInMyList = myList.any {
                (it.tmdbId != null && it.tmdbId == currentMedia.tmdbId && it.mediaType == currentMedia.mediaType) ||
                    (it.tmdbId == null && currentMedia.tmdbId == null && it.title == currentMedia.title)
            }
            MovieDetailsScreen(
                media = currentMedia,
                isInMyList = isInMyList,
                onPlay = { providers, imdbId, saved ->
                    val request = PlaybackRequest(
                        media = currentMedia,
                        providers = providers,
                        imdbId = imdbId,
                        seasonNumber = saved?.seasonNumber,
                        episodeNumber = saved?.episodeNumber,
                        episodeTitle = saved?.episodeTitle
                    )

                    if (
                        currentMedia.mediaType == "tv" &&
                        saved?.seasonNumber != null &&
                        saved.episodeNumber != null
                    ) {
                        moviePlayback = request
                    } else if (currentMedia.mediaType == "tv") {
                        episodeBrowser = request
                    } else {
                        moviePlayback = request
                    }
                },
                onBrowseEpisodes = { providers, imdbId ->
                    episodeBrowser = PlaybackRequest(
                        media = currentMedia,
                        providers = providers,
                        imdbId = imdbId
                    )
                },
                onPlayTrailer = { url ->
                    trailerPlayback = currentMedia.title to url
                },
                onToggleMyList = {
                    myList = if (isInMyList) {
                        myList.filterNot {
                            (it.tmdbId != null && it.tmdbId == currentMedia.tmdbId && it.mediaType == currentMedia.mediaType) ||
                                (it.tmdbId == null && currentMedia.tmdbId == null && it.title == currentMedia.title)
                        }
                    } else {
                        myList + currentMedia
                    }
                    AppStorage.saveMyList(context, myList.map { it.toStoredMedia() })
                },
                onBack = { selectedMedia = null }
            )
            }

            else -> {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    selected = selectedDestination,
                    onSelected = { selectedDestination = it }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 18.dp, end = 22.dp, top = 14.dp)
                ) {
                    HeroHeader(
                        destination = selectedDestination,
                        previewMedia = previewMedia,
                        previewTrailerUrl = previewTrailerUrl
                    )
                    Spacer(Modifier.height(18.dp))

                    when (selectedDestination) {
                        Destination.Home,
                        Destination.Movies,
                        Destination.TvShows -> {
                            val visibleRows = when (selectedDestination) {
                                Destination.Home -> rows.filter {
                                    it.title in setOf(
                                        "Continue Watching", "New Movies", "Trending Movies",
                                        "Action Movies", "Drama Movies", "Horror Movies",
                                        "New TV Shows", "Trending TV Shows", "Drama TV",
                                        "Sci-Fi & Fantasy TV"
                                    )
                                }
                                Destination.Movies -> rows.filter { it.title.endsWith("Movies") }
                                Destination.TvShows -> rows.filter {
                                    it.title.endsWith("TV Shows") || it.title.endsWith(" TV")
                                }
                                else -> emptyList()
                            }

                            val hasCatalogItems = visibleRows.any { it.items.isNotEmpty() }

                            if (catalogLoading && !hasCatalogItems) {
                                CatalogStatus(
                                    title = "Loading TMDb catalog...",
                                    detail = "Fetching movies and TV metadata."
                                )
                            } else if (!hasCatalogItems && catalogError != null) {
                                CatalogStatus(
                                    title = "Catalog unavailable",
                                    detail = catalogError ?: "Unknown error"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(26.dp)
                                ) {
                                    items(visibleRows.filter { it.items.isNotEmpty() }) { row ->
                                        MediaShelf(
                                            row = row,
                                            onMediaFocus = { item ->
                                                previewMedia = item
                                            },
                                            onMediaClick = { item ->
                                                if (row.title == "Continue Watching") {
                                                    moviePlayback = PlaybackRequest(
                                                        media = item,
                                                        providers = null,
                                                        imdbId = item.imdbId,
                                                        seasonNumber = item.seasonNumber,
                                                        episodeNumber = item.episodeNumber,
                                                        episodeTitle = item.episodeTitle
                                                    )
                                                } else {
                                                    selectedMedia = item
                                                }
                                            }
                                        )
                                    }
                                    item { Spacer(Modifier.height(56.dp)) }
                                }
                            }
                        }

                        Destination.MyList -> {
                            if (myList.isEmpty()) {
                                EmptyMyListScreen()
                            } else {
                                MediaShelf(
                                    row = MediaRow("My List", myList),
                                    onMediaClick = { selectedMedia = it }
                                )
                            }
                        }

                        Destination.Search -> {
                            SearchScreen(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                results = searchResults,
                                loading = searchLoading,
                                onMediaClick = { selectedMedia = it }
                            )
                        }

                        Destination.Settings -> SettingsScreen(
                            continueCount = continueWatchingItems.size,
                            myListCount = myList.size,
                            onClearContinueWatching = {
                                AppStorage.clearContinueWatching(context)
                                continueWatchingItems = emptyList()
                            },
                            onConfigureProvider = { providerSetupUrl = it }
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun NavigationRail(
    selected: Destination,
    onSelected: (Destination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(196.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071421),
                        Color(0xFF030A11),
                        Color(0xFF071827)
                    )
                )
            )
            .padding(horizontal = 13.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.dp, Color(0x774A87B6), RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF163451), Color(0xFF07111B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "T",
                    fontFamily = FontFamily.Serif,
                    fontSize = 39.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFFE5F2FF)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "THAMER",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "HOME CINEMA",
                    fontSize = 7.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFF91A5B8)
                )
            }
        }

        Spacer(Modifier.height(19.dp))

        Destination.entries.forEach { item ->
            RailItem(
                label = item.label,
                selected = selected == item,
                onClick = { onSelected(item) }
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused
    val scale by animateFloatAsState(if (focused) 1.025f else 1f, label = "railScale")
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(
                if (active) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF1D527F),
                            Color(0xFF173954),
                            Color(0xFF102437)
                        )
                    )
                } else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .then(
                if (active) Modifier.border(1.dp, Color(0xFF69BFFF), shape)
                else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick(); true
                } else false
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (label) {
                    "Home" -> "⌂"
                    "Movies" -> "▣"
                    "TV Shows" -> "▤"
                    "My List" -> "♡"
                    "Search" -> "⌕"
                    "Settings" -> "⚙"
                    else -> "•"
                },
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) Color(0xFF91D1FF) else Color(0xFFA0B2C3)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) CinemaWhite else Color(0xFFA0B2C3)
            )
        }
    }
}

@Composable
private fun HeroHeader(
    destination: Destination,
    previewMedia: MediaCard? = null,
    previewTrailerUrl: String? = null
) {
    val shape = RoundedCornerShape(20.dp)

    if (destination == Destination.Home && previewMedia == null && previewTrailerUrl == null) {
        Image(
            painter = painterResource(id = R.drawable.thamer_hero_exact),
            contentDescription = "Thamer Home Cinema",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .height(282.dp)
                .clip(shape)
                .border(1.dp, Color(0xFF39AFFF), shape)
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (destination == Destination.Home) 276.dp else 258.dp)
            .clip(shape)
            .border(1.dp, Color(0xFF315F82), shape)
            .background(Color(0xFF06111B))
    ) {
        when {
            previewTrailerUrl != null -> InlineTrailerPreview(
                trailerUrl = previewTrailerUrl,
                fallbackImageUrl = previewMedia?.backdropUrl,
                modifier = Modifier.fillMaxSize()
            )
            previewMedia?.backdropUrl != null -> AsyncImage(
                model = previewMedia.backdropUrl,
                contentDescription = previewMedia.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Image(
                painter = painterResource(id = R.drawable.thamer_hero_scene),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xFA03101B),
                    0.27f to Color(0xE7071725),
                    0.47f to Color(0x90071420),
                    0.68f to Color(0x26081520),
                    1f to Color(0x07030A10)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x20091B2D),
                    0.63f to Color.Transparent,
                    1f to Color(0xC0000509)
                )
            )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(620.dp)
                .padding(start = 28.dp, bottom = 18.dp)
        ) {
            Text(
                text = if (previewMedia != null) {
                    if (previewMedia.mediaType == "tv") "TV SERIES" else "MOVIE"
                } else "THAMER HOME CINEMA",
                fontSize = 10.sp,
                letterSpacing = 4.8.sp,
                color = Color(0xFFB7C6D4)
            )
            Spacer(Modifier.height(4.dp))
            val title = previewMedia?.title
                ?: if (destination == Destination.Home) "Your cinema.\nYour way." else destination.label
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (previewMedia == null && destination == Destination.Home) 46.sp else 32.sp,
                lineHeight = if (previewMedia == null && destination == Destination.Home) 47.sp else 35.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = previewMedia?.overview?.take(145)
                    ?: "Premium picture. Powerful sound. Simple control.",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                color = Color(0xFFBCC7D2)
            )
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (previewMedia == null) {
                    HeroChip("4K")
                    HeroChip("HDR")
                    HeroChip("Dolby Vision")
                    HeroChip("Atmos")
                } else {
                    HeroChip(previewMedia.year)
                    HeroChip("TMDb ${previewMedia.rating}")
                    HeroChip(previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" })
                    HeroChip(runtimeMinutesLabel(previewMedia.runtime))
                }
            }
            if (previewMedia != null) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = listOf(
                        previewMedia.year,
                        "TMDb ${previewMedia.rating}",
                        previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" },
                        runtimeMinutesLabel(previewMedia.runtime)
                    ).joinToString("   |   "),
                    fontSize = 10.5.sp,
                    color = Color(0xFFD2DCE5)
                )
            }
        }

        if (previewMedia == null && destination == Destination.Home) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(4) { index ->
                    Box(
                        modifier = Modifier
                            .width(if (index == 0) 8.dp else 7.dp)
                            .height(if (index == 0) 8.dp else 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (index == 0) Color(0xFF5DC4FF) else Color(0x88596977))
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicBrandBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF07131F),
                0.55f to Color(0xFF0A1B2A),
                1f to Color(0xFF03090E)
            )
        )
        drawCircle(
            color = Color(0x55336C9A),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.78f, size.height * 0.58f)
        )
        drawCircle(
            color = Color(0x33458FC0),
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.84f, size.height * 0.38f)
        )

        val backMountain = Path().apply {
            moveTo(size.width * 0.35f, size.height)
            lineTo(size.width * 0.48f, size.height * 0.52f)
            lineTo(size.width * 0.58f, size.height * 0.78f)
            lineTo(size.width * 0.68f, size.height * 0.40f)
            lineTo(size.width * 0.80f, size.height * 0.76f)
            lineTo(size.width, size.height * 0.44f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(backMountain, color = Color(0xFF0C2234))

        val frontMountain = Path().apply {
            moveTo(size.width * 0.44f, size.height)
            lineTo(size.width * 0.57f, size.height * 0.67f)
            lineTo(size.width * 0.66f, size.height * 0.86f)
            lineTo(size.width * 0.78f, size.height * 0.59f)
            lineTo(size.width * 0.88f, size.height * 0.84f)
            lineTo(size.width, size.height * 0.70f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(frontMountain, color = Color(0xFF06111A))

        drawLine(
            color = Color(0x885EBAF0),
            start = Offset(size.width * 0.54f, size.height * 0.88f),
            end = Offset(size.width * 0.97f, size.height * 0.88f),
            strokeWidth = 2f
        )
        drawCircle(
            color = Color(0xAA9CDAFF),
            radius = 4.5f,
            center = Offset(size.width * 0.79f, size.height * 0.88f)
        )
    }
}

@Composable
private fun HeroChip(text: String) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color(0xA90A1722))
            .border(1.dp, Color(0x665287AD), shape)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
    }
}

@Composable
private fun MediaShelf(
    row: MediaRow,
    onMediaFocus: (MediaCard) -> Unit = {},
    onMediaClick: (MediaCard) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.title,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaWhite
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "›",
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                color = CinemaMuted
            )
        }
        Spacer(Modifier.height(9.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(row.items) { item ->
                if (row.title == "Continue Watching") {
                    ContinueWatchingCard(
                        item = item,
                        onFocus = { onMediaFocus(item) },
                        onClick = { onMediaClick(item) }
                    )
                } else {
                    PosterCard(
                        item = item,
                        onFocus = { onMediaFocus(item) },
                        onClick = { onMediaClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaCard,
    onFocus: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.035f else 1f, label = "continueCardScale")

    Column(
        modifier = Modifier
            .width(326.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) { onClick(); true } else false
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
                .clip(RoundedCornerShape(13.dp))
                .border(1.dp, Color(0x554F8BB5), RoundedCornerShape(13.dp))
                .background(Color(0xFF0B131C))
        ) {
            val imageUrl = item.backdropUrl ?: item.posterUrl
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x10000000),
                        0.50f to Color(0x12000000),
                        1f to Color(0xE9000000)
                    )
                )
            )
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .width(31.dp)
                    .height(31.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xB707111B)),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", fontSize = 11.sp, color = CinemaWhite)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x667B8792))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((item.progressPercent.coerceIn(1, 100) / 100f))
                            .fillMaxHeight()
                            .background(Color(0xFF63C5FF))
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CinemaWhite, maxLines = 1)
                val episode = if (item.seasonNumber != null && item.episodeNumber != null) {
                    "S${item.seasonNumber.toString().padStart(2, '0')}E${item.episodeNumber.toString().padStart(2, '0')}"
                } else item.year
                val info = listOf(
                    episode,
                    "TMDb ${item.rating}",
                    item.genres.ifBlank { if (item.mediaType == "tv") "TV Series" else "Movie" },
                    runtimeMinutesLabel(item.runtime)
                ).joinToString("  |  ")
                Text(
                    text = info,
                    fontSize = 10.sp,
                    color = Color(0xFFC0CAD4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PosterCard(
    item: MediaCard,
    onFocus: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.075f else 1f, label = "posterScale")

    Column(
        modifier = Modifier
            .width(150.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onPreviewKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (focused) CinemaFocus else item.accent,
                            Color(0xFF11161B)
                        )
                    )
                )
        ) {
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = item.title.take(1),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Light,
                    color = if (focused) CinemaBlack else Color(0x66FFFFFF)
                )
            }
            Text(
                text = item.badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaSilver
            )

            if (
                item.mediaType == "tv" &&
                item.progressPercent == 0 &&
                item.seasonNumber != null &&
                item.episodeNumber != null
            ) {
                Text(
                    text = "NEXT",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC111820))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaWhite
                )
            }

            if (item.progressPercent in 1..99) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color(0x66000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progressPercent / 100f)
                            .height(5.dp)
                            .background(CinemaWhite)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Text(
            text = item.meta,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun MovieDetailsScreen(
    media: MediaCard,
    isInMyList: Boolean,
    onPlay: (TmdbWatchProviders?, String?, StoredMedia?) -> Unit,
    onBrowseEpisodes: (TmdbWatchProviders?, String?) -> Unit,
    onPlayTrailer: (String) -> Unit,
    onToggleMyList: () -> Unit,
    onBack: () -> Unit
) {
    var trailerUrl by remember(media.tmdbId, media.mediaType) { mutableStateOf<String?>(null) }
    var trailerLoading by remember(media.tmdbId, media.mediaType) { mutableStateOf(media.tmdbId != null) }
    var omdbRatings by remember(media.title, media.year, media.mediaType) { mutableStateOf<OmdbRatings?>(null) }
    var externalImdbId by remember(media.tmdbId, media.mediaType) { mutableStateOf<String?>(null) }
    var watchProviders by remember(media.tmdbId, media.mediaType) { mutableStateOf<TmdbWatchProviders?>(null) }
    val context = LocalContext.current
    var savedContinue by remember(media.tmdbId, media.mediaType, media.title) {
        mutableStateOf(
            AppStorage.findContinueWatching(
                context = context,
                tmdbId = media.tmdbId,
                mediaType = media.mediaType,
                title = media.title
            )
        )
    }

    LaunchedEffect(media.tmdbId, media.mediaType) {
        val id = media.tmdbId
        trailerUrl = if (id != null) {
            TmdbService.trailerUrl(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = media.mediaType,
                id = id
            )
        } else {
            null
        }
        trailerLoading = false
    }

    LaunchedEffect(media.tmdbId, media.mediaType) {
        watchProviders = media.tmdbId?.let { id ->
            TmdbService.watchProviders(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = media.mediaType,
                id = id,
                region = "SA"
            )
        }
    }

    LaunchedEffect(media.tmdbId, media.title, media.year, media.mediaType) {
        externalImdbId = media.tmdbId?.let { id ->
            TmdbService.imdbId(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = media.mediaType,
                id = id
            )
        }

        omdbRatings = if (!externalImdbId.isNullOrBlank()) {
            OmdbService.ratingsByImdbId(
                apiKey = BuildConfig.OMDB_API_KEY,
                imdbId = externalImdbId!!
            )
        } else {
            OmdbService.ratings(
                apiKey = BuildConfig.OMDB_API_KEY,
                title = media.title,
                year = media.year,
                mediaType = media.mediaType
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090C))
    ) {
        if (media.backdropUrl != null) {
            AsyncImage(
                model = media.backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFA07090C),
                        0.48f to Color(0xE607090C),
                        0.74f to Color(0x9907090C),
                        1f to Color(0x6607090C)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 56.dp, vertical = 42.dp)
        ) {
        Box(
            modifier = Modifier
                .width(270.dp)
                .height(380.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(media.accent, Color(0xFF101419))
                    )
                )
        ) {
            if (media.posterUrl != null) {
                AsyncImage(
                    model = media.posterUrl,
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = media.title.take(1),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 92.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0x66FFFFFF)
                )
            }
            Text(
                text = media.badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaSilver
            )
        }

        Spacer(Modifier.width(46.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = media.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (media.title.length > 34) 34.sp else 42.sp,
                lineHeight = if (media.title.length > 34) 39.sp else 48.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite,
                modifier = Modifier.width(700.dp)
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(media.year, fontSize = 14.sp, color = CinemaMuted)
                omdbRatings?.runtime?.let {
                    Text(it, fontSize = 14.sp, color = CinemaMuted)
                }
                omdbRatings?.rated?.let {
                    Text(it, fontSize = 14.sp, color = CinemaMuted)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("TMDb ${media.rating}", fontSize = 14.sp, color = CinemaSilver)
                omdbRatings?.imdbRating?.let {
                    Text("IMDb $it", fontSize = 14.sp, color = CinemaSilver)
                }
                omdbRatings?.rottenTomatoes?.let {
                    Text("Rotten Tomatoes $it", fontSize = 14.sp, color = CinemaSilver)
                }
                omdbRatings?.metacritic?.let {
                    Text("Metacritic $it", fontSize = 14.sp, color = CinemaSilver)
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = media.genres,
                fontSize = 15.sp,
                color = CinemaSilver
            )

            omdbRatings?.director?.let { director ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Director: $director",
                    fontSize = 13.sp,
                    color = CinemaMuted
                )
            }

            omdbRatings?.actors?.let { actors ->
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Cast: $actors",
                    fontSize = 13.sp,
                    color = CinemaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(650.dp)
                )
            }

            watchProviders?.providers?.takeIf { it.isNotEmpty() }?.let { providers ->
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Available in Saudi Arabia",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaSilver
                )
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    providers.take(5).forEach { provider ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xB31B222A))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${provider.name} · ${provider.type}",
                                fontSize = 10.sp,
                                color = CinemaSilver
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = media.overview,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                color = CinemaMuted,
                modifier = Modifier.width(620.dp)
            )

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val playLabel = when {
                    media.mediaType == "tv" &&
                        savedContinue?.seasonNumber != null &&
                        savedContinue?.episodeNumber != null &&
                        (savedContinue?.progressPercent ?: 0) > 0 ->
                        "Resume S" + savedContinue!!.seasonNumber.toString().padStart(2, '0') +
                            "E" + savedContinue!!.episodeNumber.toString().padStart(2, '0')

                    media.mediaType == "tv" &&
                        savedContinue?.seasonNumber != null &&
                        savedContinue?.episodeNumber != null ->
                        "Play S" + savedContinue!!.seasonNumber.toString().padStart(2, '0') +
                            "E" + savedContinue!!.episodeNumber.toString().padStart(2, '0')

                    media.mediaType == "tv" -> "Start S01E01"
                    else -> "Play"
                }

                DetailsButton(
                    label = playLabel,
                    emphasized = true,
                    onClick = { onPlay(watchProviders, externalImdbId, savedContinue) }
                )
                if (media.mediaType == "tv") {
                    DetailsButton(
                        label = "Episodes",
                        emphasized = false,
                        onClick = { onBrowseEpisodes(watchProviders, externalImdbId) }
                    )
                }
                DetailsButton(
                    label = if (trailerLoading) "Trailer..." else "Trailer",
                    emphasized = false,
                    enabled = trailerUrl != null && !trailerLoading,
                    onClick = {
                        trailerUrl?.let(onPlayTrailer)
                    }
                )
                DetailsButton(
                    label = if (isInMyList) "My List ✓" else "My List +",
                    emphasized = false,
                    onClick = onToggleMyList
                )
                DetailsButton(
                    label = "Back",
                    emphasized = false,
                    onClick = onBack
                )
            }
        }
    }
    }
}

@Composable
private fun DetailsButton(
    label: String,
    emphasized: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    !enabled -> Color(0xFF171C22)
                    focused -> CinemaWhite
                    emphasized -> Color(0xFF2A323B)
                    else -> Color(0xFF222A32)
                }
            )
            .onFocusChanged { focused = enabled && it.isFocused }
            .onPreviewKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> Color(0xFF68717A)
                focused -> CinemaBlack
                else -> CinemaWhite
            }
        )
    }
}

@Composable
private fun CatalogStatus(
    title: String,
    detail: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = detail,
            fontSize = 14.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<MediaCard>,
    loading: Boolean,
    onMediaFocus: (MediaCard) -> Unit = {},
    onMediaClick: (MediaCard) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 6.dp)
    ) {
        Text(
            text = "Search",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF171D24))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = CinemaWhite,
                    fontSize = 18.sp
                ),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search movies and TV shows...",
                            fontSize = 18.sp,
                            color = CinemaMuted
                        )
                    }
                    inner()
                }
            )
        }

        Spacer(Modifier.height(24.dp))

        if (query.trim().length < 2) {
            Text(
                text = "Type at least 2 characters.",
                fontSize = 14.sp,
                color = CinemaMuted
            )
        } else if (loading) {
            Text(
                text = "Searching...",
                fontSize = 14.sp,
                color = CinemaMuted
            )
        } else if (results.isEmpty()) {
            Text(
                text = "No matching movies or TV shows.",
                fontSize = 14.sp,
                color = CinemaMuted
            )
        } else {
            MediaShelf(
                row = MediaRow("Results", results),
                onMediaFocus = onMediaFocus,
                onMediaClick = onMediaClick
            )
        }
    }
}

@Composable
private fun EmptyMyListScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp)
    ) {
        Text(
            text = "My List",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Open any movie or TV show and choose Add to My List.",
            fontSize = 15.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun ProviderSetupWebScreen(
    url: String,
    onManifestDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    var webViewRef by remember(url) { mutableStateOf<WebView?>(null) }

    BackHandler {
        val view = webViewRef
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    webViewRef = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            if (target.startsWith("stremio://")) {
                                val manifest = target.replaceFirst("stremio://", "https://")
                                if (manifest.contains("manifest.json")) {
                                    onManifestDetected(manifest)
                                    return true
                                }
                            }
                            return false
                        }
                    }
                    loadUrl(url)
                }
            },
            update = { view ->
                webViewRef = view
                if (view.url.isNullOrBlank()) view.loadUrl(url)
            }
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DetailsButton(
                label = "Back",
                emphasized = false,
                onClick = {
                    val view = webViewRef
                    if (view != null && view.canGoBack()) view.goBack() else onBack()
                }
            )
            DetailsButton(
                label = "Close",
                emphasized = false,
                onClick = onBack
            )
        }
    }
}

@Composable
private fun SettingsScreen(
    continueCount: Int,
    myListCount: Int,
    onClearContinueWatching: () -> Unit,
    onConfigureProvider: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var addonUrl by remember { mutableStateOf("") }
    var installedAddons by remember { mutableStateOf(AppStorage.loadAddons(context)) }
    var addonStatus by remember { mutableStateOf<String?>(null) }
    var addonBusy by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Settings",
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(18.dp))

            Text(
                text = "Library",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "My List: $myListCount titles",
                fontSize = 14.sp,
                color = CinemaMuted
            )
            Text(
                text = "Continue Watching: $continueCount titles",
                fontSize = 14.sp,
                color = CinemaMuted
            )

            Spacer(Modifier.height(18.dp))

            DetailsButton(
                label = "Clear Continue Watching",
                emphasized = false,
                enabled = continueCount > 0,
                onClick = onClearContinueWatching
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Addons",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Install compatible addon manifests by URL. Smart Sources combines supported addon results and prioritizes ready, high-quality playback links.",
                fontSize = 13.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Recommended subtitles",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaSilver
            )
            Spacer(Modifier.height(8.dp))

            val openSubtitlesInstalled = installedAddons.any {
                it.id == "org.stremio.opensubtitlesv3"
            }

            DetailsButton(
                label = if (openSubtitlesInstalled) {
                    "OpenSubtitles v3 ✓"
                } else if (addonBusy) {
                    "Installing..."
                } else {
                    "Install OpenSubtitles v3"
                },
                emphasized = !openSubtitlesInstalled,
                enabled = !openSubtitlesInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing OpenSubtitles v3..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://opensubtitles-v3.strem.io/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Could not install OpenSubtitles v3."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: OpenSubtitles v3"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            val subSourceInstalled = installedAddons.any {
                "subsource" in it.name.lowercase() || "subsource" in it.id.lowercase()
            }
            DetailsButton(
                label = if (subSourceInstalled) "SubSource ✓" else "Install SubSource",
                emphasized = !subSourceInstalled,
                enabled = !subSourceInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing SubSource..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://subsource.strem.bar/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Could not install SubSource. This provider may require its own API configuration."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: ${addon.name}"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            val subDlInstalled = installedAddons.any {
                "subdl" in it.name.lowercase() || "subdl" in it.id.lowercase()
            }
            DetailsButton(
                label = if (subDlInstalled) "SubDL ✓" else "Install SubDL",
                emphasized = !subDlInstalled,
                enabled = !subDlInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing SubDL..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://subdl.strem.bar/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Could not install SubDL. This provider may require its own API configuration."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: ${addon.name}"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            val arabicBundleInstalled = installedAddons.any {
                "arabic" in it.name.lowercase() &&
                    ("subtitle" in it.name.lowercase() || "subs" in it.name.lowercase())
            }
            DetailsButton(
                label = if (arabicBundleInstalled) {
                    "Arabic Subtitles Bundle ✓"
                } else {
                    "Install Arabic Subtitles Bundle"
                },
                emphasized = !arabicBundleInstalled,
                enabled = !arabicBundleInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing Arabic subtitle bundle..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://arabic-subtitle-stremio.lovable.app/api/public/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Arabic subtitle bundle is currently unavailable."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: ${addon.name}"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .width(760.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF171D24))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = addonUrl,
                    onValueChange = {
                        addonUrl = it
                        addonStatus = null
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CinemaWhite,
                        fontSize = 15.sp
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (addonUrl.isBlank()) {
                            Text(
                                text = "https://example.com/manifest.json",
                                fontSize = 15.sp,
                                color = CinemaMuted
                            )
                        }
                        inner()
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            DetailsButton(
                label = if (addonBusy) "Installing..." else "Install Addon",
                emphasized = true,
                enabled = !addonBusy && addonUrl.isNotBlank(),
                onClick = {
                    val requestedUrl = addonUrl.trim()
                    addonBusy = true
                    addonStatus = "Checking manifest..."

                    scope.launch {
                        val addon = AddonService.loadManifest(requestedUrl)
                        if (addon == null) {
                            addonStatus = "Could not load a compatible manifest."
                        } else if (
                            "stream" !in addon.resources &&
                            "subtitles" !in addon.resources
                        ) {
                            addonStatus = "The addon loaded, but it has no supported stream or subtitle resource."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }

                            AppStorage.saveAddons(context, installedAddons)
                            addonUrl = ""
                            addonStatus = "Installed: ${addon.name} ${addon.version}"
                        }
                        addonBusy = false
                    }
                }
            )

            addonStatus?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = it,
                    fontSize = 13.sp,
                    color = CinemaMuted
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Recommended streaming providers",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaSilver
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Configure Real-Debrid on the provider page, copy the generated Manifest URL, paste it in the Addon field above, then install it. App Real-Debrid stays connected as a second resolver layer.",
                fontSize = 12.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )
            Spacer(Modifier.height(10.dp))

            val aioStreamsInstalled = installedAddons.any {
                "aiostream" in it.name.lowercase() || "aiostream" in it.id.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AIOStreams", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (aioStreamsInstalled) "Installed ✓ · provider manifest active" else "Aggregator · configure provider-side Real-Debrid",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (aioStreamsInstalled) "Reconfigure" else "Configure",
                    emphasized = !aioStreamsInstalled,
                    onClick = {
                        onConfigureProvider("https://aiostreams.elfhosted.com/stremio/configure")
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            val mediaFusionInstalled = installedAddons.any {
                "mediafusion" in it.name.lowercase() || "mediafusion" in it.id.lowercase() || "media fusion" in it.name.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MediaFusion", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (mediaFusionInstalled) "Installed ✓ · provider manifest active" else "Multi-source provider · supports Real-Debrid",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (mediaFusionInstalled) "Reconfigure" else "Configure",
                    emphasized = !mediaFusionInstalled,
                    onClick = {
                        onConfigureProvider("https://mediafusion.elfhosted.com/app")
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            val cometInstalled = installedAddons.any {
                "comet" in it.name.lowercase() || "comet" in it.id.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Comet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (cometInstalled) "Installed ✓ · provider manifest active" else "Fast debrid provider · cached-only and quality filters",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (cometInstalled) "Reconfigure" else "Configure",
                    emphasized = !cometInstalled,
                    onClick = {
                        onConfigureProvider("https://cometnet.elfhosted.com/configure")
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            Spacer(Modifier.height(8.dp))

            DetailsButton(
                label = if (addonBusy) "Loading providers..." else "Install all official streaming providers",
                emphasized = true,
                enabled = !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Loading official provider catalog..."
                    scope.launch {
                        val catalog = AddonService.fetchOfficialStreamingCatalog()
                        var installedCount = 0
                        var working = installedAddons

                        catalog.forEach { item ->
                            val addon = AddonService.loadManifest(item.manifestUrl)
                            if (addon != null && "stream" in addon.resources) {
                                working = (
                                    working.filterNot { it.id == addon.id } + addon
                                ).sortedBy { it.name.lowercase() }
                                installedCount += 1
                            }
                        }

                        installedAddons = working
                        AppStorage.saveAddons(context, installedAddons)
                        addonStatus = if (installedCount > 0) {
                            "Installed/updated $installedCount official streaming providers."
                        } else {
                            "No additional official streaming providers were available."
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            val watchHubInstalled = installedAddons.any {
                "watchhub" in it.id.lowercase() || "watchhub" in it.name.lowercase()
            }
            DetailsButton(
                label = if (watchHubInstalled) "WatchHub ✓" else "Install WatchHub",
                emphasized = !watchHubInstalled,
                enabled = !watchHubInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing WatchHub..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://watchhub.strem.io/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Could not install WatchHub."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: ${addon.name}"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            val publicDomainInstalled = installedAddons.any {
                it.id == "org.stremio.pubdomainmovies" ||
                    "public domain" in it.name.lowercase()
            }
            DetailsButton(
                label = if (publicDomainInstalled) {
                    "Public Domain Movies ✓"
                } else {
                    "Install Public Domain Movies"
                },
                emphasized = !publicDomainInstalled,
                enabled = !publicDomainInstalled && !addonBusy,
                onClick = {
                    addonBusy = true
                    addonStatus = "Installing Public Domain Movies..."
                    scope.launch {
                        val addon = AddonService.loadManifest(
                            "https://caching.stremio.net/publicdomainmovies.now.sh/manifest.json"
                        )
                        if (addon == null) {
                            addonStatus = "Could not install Public Domain Movies."
                        } else {
                            installedAddons = (
                                installedAddons.filterNot { it.id == addon.id } + addon
                            ).sortedBy { it.name.lowercase() }
                            AppStorage.saveAddons(context, installedAddons)
                            addonStatus = "Installed: ${addon.name}"
                        }
                        addonBusy = false
                    }
                }
            )

            Spacer(Modifier.height(18.dp))

            val streamProviders = installedAddons.filter { "stream" in it.resources }
            val subtitleProviders = installedAddons.filter { "subtitles" in it.resources }

            Text(
                text = "Streaming providers",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaSilver
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (streamProviders.isEmpty()) {
                    "No streaming providers installed."
                } else {
                    streamProviders.joinToString(" · ") { it.name }
                },
                fontSize = 12.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Subtitle providers",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaSilver
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (subtitleProviders.isEmpty()) {
                    "No subtitle providers installed."
                } else {
                    subtitleProviders.joinToString(" · ") { it.name }
                },
                fontSize = 12.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )

            Spacer(Modifier.height(18.dp))

            if (installedAddons.isEmpty()) {
                Text(
                    text = "No addons installed.",
                    fontSize = 14.sp,
                    color = CinemaMuted
                )
            } else {
                Text(
                    text = "Installed addons",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaSilver
                )

                Spacer(Modifier.height(8.dp))

                installedAddons
                    .sortedWith(
                        compareByDescending<InstalledAddon> { it.enabled }
                            .thenByDescending { it.priority }
                            .thenBy { it.name.lowercase() }
                    )
                    .forEach { addon ->
                        Row(
                            modifier = Modifier
                                .width(760.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (addon.enabled) Color(0xFF12181E)
                                    else Color(0xFF0D1115)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(addon.name)
                                        if (!addon.enabled) append(" · Disabled")
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (addon.enabled) CinemaWhite else CinemaMuted
                                )
                                Text(
                                    text = "Priority ${addon.priority} · v${addon.version} · ${addon.types.joinToString()} · ${addon.resources.joinToString()}",
                                    fontSize = 11.sp,
                                    color = CinemaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            DetailsButton(
                                label = if (addon.enabled) "Disable" else "Enable",
                                emphasized = false,
                                onClick = {
                                    installedAddons = installedAddons.map {
                                        if (it.id == addon.id) it.copy(enabled = !addon.enabled) else it
                                    }
                                    AppStorage.saveAddons(context, installedAddons)
                                    addonStatus = if (addon.enabled) {
                                        "Disabled: ${addon.name}"
                                    } else {
                                        "Enabled: ${addon.name}"
                                    }
                                }
                            )

                            Spacer(Modifier.width(8.dp))

                            DetailsButton(
                                label = "Priority +",
                                emphasized = false,
                                onClick = {
                                    installedAddons = installedAddons.map {
                                        if (it.id == addon.id) {
                                            it.copy(priority = (it.priority + 10).coerceAtMost(200))
                                        } else {
                                            it
                                        }
                                    }
                                    AppStorage.saveAddons(context, installedAddons)
                                    addonStatus = "Priority raised: ${addon.name}"
                                }
                            )

                            Spacer(Modifier.width(8.dp))

                            DetailsButton(
                                label = "Remove",
                                emphasized = false,
                                onClick = {
                                    installedAddons = installedAddons.filterNot { it.id == addon.id }
                                    AppStorage.saveAddons(context, installedAddons)
                                    addonStatus = "Removed: ${addon.name}"
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
            }

            Spacer(Modifier.height(26.dp))

            RealDebridSettingsSection()

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Playback",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Internal trailers and Media3 playback are enabled. Addon streams play inside the app when they provide a direct HTTP/HTTPS media URL.",
                fontSize = 14.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )

            Spacer(Modifier.height(50.dp))
        }
    }
}
