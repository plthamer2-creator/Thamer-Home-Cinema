from pathlib import Path

# ---------- TMDb catalog expansion ----------
tmdb_path = Path('app/src/main/java/com/thamer/homecinema/TmdbService.kt')
t = tmdb_path.read_text(encoding='utf-8')

anchor = '''    suspend fun popularTv(token: String): List<TmdbMedia> =
        fetchList("/tv/popular", token, "tv")
'''
insert = '''    suspend fun popularTv(token: String): List<TmdbMedia> =
        fetchList("/tv/popular", token, "tv")

    suspend fun nowPlayingMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/now_playing", token, "movie")

    suspend fun upcomingMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/upcoming", token, "movie")

    suspend fun topRatedMovies(token: String): List<TmdbMedia> =
        fetchList("/movie/top_rated", token, "movie")

    suspend fun airingTodayTv(token: String): List<TmdbMedia> =
        fetchList("/tv/airing_today", token, "tv")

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
'''
if 'suspend fun nowPlayingMovies' not in t:
    if anchor not in t:
        raise SystemExit('TMDb popularTv anchor not found')
    t = t.replace(anchor, insert, 1)

tmdb_path.write_text(t, encoding='utf-8')

# ---------- Main catalog rows ----------
main_path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
m = main_path.read_text(encoding='utf-8')

if 'import kotlinx.coroutines.async' not in m:
    m = m.replace('import kotlinx.coroutines.delay\n', 'import kotlinx.coroutines.delay\nimport kotlinx.coroutines.async\nimport kotlinx.coroutines.coroutineScope\n')

old_rows = '''            listOf(
                MediaRow("Continue Watching", continueWatchingItems),
                MediaRow("Trending Movies", emptyList()),
                MediaRow("Popular Movies", emptyList()),
                MediaRow("Trending TV Shows", emptyList()),
                MediaRow("Popular TV Shows", emptyList())
            )'''
new_rows = '''            listOf(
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
            )'''
if old_rows in m:
    m = m.replace(old_rows, new_rows, 1)

start = m.find('    LaunchedEffect(Unit) {')
end = m.find('    LaunchedEffect(continueWatchingItems) {', start)
if start < 0 or end < 0:
    raise SystemExit('Catalog launched effect not found')

new_effect = '''    LaunchedEffect(Unit) {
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
                catalogError = buildString {
                    append("TMDb connection failed")
                    diagnostic.statusCode?.let { append(" — HTTP ").append(it) }
                    append(". ").append(diagnostic.message)
                    append(" [").append(diagnostic.authMode)
                    append(", credential length ").append(diagnostic.tokenLength).append("]")
                }
            }
        }
    }

'''
m = m[:start] + new_effect + m[end:]

old_filter = '''                                Destination.Home -> rows
                                Destination.Movies -> rows.filter {
                                    it.title == "Trending Movies" || it.title == "Popular Movies"
                                }
                                Destination.TvShows -> rows.filter {
                                    it.title == "Trending TV Shows" || it.title == "Popular TV Shows"
                                }'''
new_filter = '''                                Destination.Home -> rows.filter {
                                    it.title in setOf(
                                        "Continue Watching",
                                        "New Movies",
                                        "Trending Movies",
                                        "Action Movies",
                                        "Drama Movies",
                                        "Horror Movies",
                                        "New TV Shows",
                                        "Trending TV Shows",
                                        "Drama TV",
                                        "Sci-Fi & Fantasy TV"
                                    )
                                }
                                Destination.Movies -> rows.filter {
                                    it.title.endsWith("Movies")
                                }
                                Destination.TvShows -> rows.filter {
                                    it.title.endsWith("TV Shows") || it.title.endsWith(" TV")
                                }'''
if old_filter not in m:
    raise SystemExit('Destination filter block not found')
m = m.replace(old_filter, new_filter, 1)

main_path.write_text(m, encoding='utf-8')

# ---------- Player control recovery + home theater audio ----------
player_path = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
p = player_path.read_text(encoding='utf-8')

if 'import androidx.compose.ui.focus.FocusRequester' not in p:
    p = p.replace('import androidx.compose.ui.focus.onFocusChanged\n', 'import androidx.compose.ui.focus.FocusRequester\nimport androidx.compose.ui.focus.focusRequester\nimport androidx.compose.ui.focus.onFocusChanged\n')
if 'import androidx.media3.common.AudioAttributes' not in p:
    p = p.replace('import androidx.media3.common.C\n', 'import androidx.media3.common.C\nimport androidx.media3.common.AudioAttributes\n')

state_anchor = '    var controlsPulse by remember(mediaUrl) { mutableIntStateOf(0) }\n'
if 'val playerFocusRequester = remember { FocusRequester() }' not in p:
    if state_anchor not in p:
        raise SystemExit('Player controls state anchor not found')
    p = p.replace(state_anchor, state_anchor + '    val playerFocusRequester = remember { FocusRequester() }\n', 1)

# Add cinematic audio attributes.
old_player = '''ExoPlayer.Builder(context, renderersFactory)
    .setMediaSourceFactory(mediaSourceFactory)
    .setLoadControl(loadControl)
    .build()
    .apply {
        setHandleAudioBecomingNoisy(true)'''
new_player = '''ExoPlayer.Builder(context, renderersFactory)
    .setMediaSourceFactory(mediaSourceFactory)
    .setLoadControl(loadControl)
    .build()
    .apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        setHandleAudioBecomingNoisy(true)'''
if old_player in p:
    p = p.replace(old_player, new_player, 1)

# Request focus whenever controls disappear so any remote key can bring them back.
auto_hide_anchor = '''    LaunchedEffect(controlsVisible, controlsPulse, showSubtitlePicker, showAudioPicker, showPicturePicker) {
        if (
            controlsVisible &&
            !showSubtitlePicker &&
            !showAudioPicker &&
            !showPicturePicker
        ) {
            delay(4500)
            controlsVisible = false
        }
    }
'''
focus_effect = auto_hide_anchor + '''
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }
'''
if 'LaunchedEffect(controlsVisible) {' not in p and auto_hide_anchor in p:
    p = p.replace(auto_hide_anchor, focus_effect, 1)

root_old = '''            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else if (!controlsVisible) {
                    controlsVisible = true
                    controlsPulse += 1
                    when (event.key) {
                        Key.DirectionLeft -> {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                            true
                        }
                        Key.DirectionRight -> {
                            val target = player.currentPosition + 10_000L
                            val limit = player.duration.takeIf { it > 0L } ?: target
                            player.seekTo(target.coerceAtMost(limit))
                            true
                        }
                        else -> true
                    }
                } else {
                    controlsPulse += 1
                    false
                }
            }
            .focusable()'''
root_new = '''            .focusRequester(playerFocusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else if (!controlsVisible) {
                    controlsVisible = true
                    controlsPulse += 1
                    when (event.key) {
                        Key.DirectionLeft -> player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        Key.DirectionRight -> {
                            val target = player.currentPosition + 10_000L
                            val limit = player.duration.takeIf { it > 0L } ?: target
                            player.seekTo(target.coerceAtMost(limit))
                        }
                    }
                    true
                } else {
                    controlsPulse += 1
                    false
                }
            }
            .focusable()'''
if root_old not in p:
    raise SystemExit('Player root key handler not found')
p = p.replace(root_old, root_new, 1)

player_path.write_text(p, encoding='utf-8')
