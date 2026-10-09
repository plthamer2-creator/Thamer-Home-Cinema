from pathlib import Path

# TMDb
p = Path('app/src/main/java/com/thamer/homecinema/TmdbService.kt')
s = p.read_text(encoding='utf-8')
anchor = '    suspend fun popularTv(token: String): List<TmdbMedia> =\n        fetchList("/tv/popular", token, "tv")\n'
if 'suspend fun nowPlayingMovies' not in s:
    addition = anchor + '''\n    suspend fun nowPlayingMovies(token: String): List<TmdbMedia> =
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
'''
    if anchor not in s:
        raise SystemExit('popularTv anchor not found')
    s = s.replace(anchor, addition, 1)
p.write_text(s, encoding='utf-8')

# MainActivity catalogs
p = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
s = p.read_text(encoding='utf-8')
if 'import kotlinx.coroutines.async' not in s:
    s = s.replace('import kotlinx.coroutines.delay\n', 'import kotlinx.coroutines.delay\nimport kotlinx.coroutines.async\nimport kotlinx.coroutines.coroutineScope\n')

old_init = '''            listOf(
                MediaRow("Continue Watching", continueWatchingItems),
                MediaRow("Trending Movies", emptyList()),
                MediaRow("Popular Movies", emptyList()),
                MediaRow("Trending TV Shows", emptyList()),
                MediaRow("Popular TV Shows", emptyList())
            )'''
new_init = '''            listOf(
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
if old_init in s:
    s = s.replace(old_init, new_init, 1)

start = s.find('    LaunchedEffect(Unit) {')
end = s.find('    LaunchedEffect(continueWatchingItems) {', start)
if start < 0 or end < 0:
    raise SystemExit('catalog effect not found')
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
                catalogError = "TMDb connection failed. " + diagnostic.message
            }
        }
    }

'''
s = s[:start] + new_effect + s[end:]

old_filter = '''                                Destination.Home -> rows
                                Destination.Movies -> rows.filter {
                                    it.title == "Trending Movies" || it.title == "Popular Movies"
                                }
                                Destination.TvShows -> rows.filter {
                                    it.title == "Trending TV Shows" || it.title == "Popular TV Shows"
                                }'''
new_filter = '''                                Destination.Home -> rows.filter {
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
                                }'''
if old_filter not in s:
    raise SystemExit('catalog filter not found')
s = s.replace(old_filter, new_filter, 1)
p.write_text(s, encoding='utf-8')

# InternalPlayer
p = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
s = p.read_text(encoding='utf-8')
if 'import androidx.compose.ui.focus.FocusRequester' not in s:
    s = s.replace('import androidx.compose.ui.focus.onFocusChanged\n', 'import androidx.compose.ui.focus.FocusRequester\nimport androidx.compose.ui.focus.focusRequester\nimport androidx.compose.ui.focus.onFocusChanged\n')
if 'import androidx.media3.common.AudioAttributes' not in s:
    s = s.replace('import androidx.media3.common.C\n', 'import androidx.media3.common.C\nimport androidx.media3.common.AudioAttributes\n')

anchor = '    var controlsPulse by remember(mediaUrl) { mutableIntStateOf(0) }\n'
if 'val playerFocusRequester = remember { FocusRequester() }' not in s:
    if anchor not in s:
        raise SystemExit('controlsPulse anchor not found')
    s = s.replace(anchor, anchor + '    val playerFocusRequester = remember { FocusRequester() }\n', 1)

old = '''        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
            .apply {
            setHandleAudioBecomingNoisy(true)'''
new = '''        ExoPlayer.Builder(context, renderersFactory)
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
if old in s:
    s = s.replace(old, new, 1)

auto = '''    LaunchedEffect(controlsVisible, controlsPulse, showSubtitlePicker, showAudioPicker, showPicturePicker) {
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
if 'runCatching { playerFocusRequester.requestFocus() }' not in s:
    if auto not in s:
        raise SystemExit('autohide block not found')
    s = s.replace(auto, auto + '''
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }
''', 1)

root = '''    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView('''
replacement = '''    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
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
            .focusable()
    ) {
        AndroidView('''
if root not in s:
    raise SystemExit('player root box not found')
s = s.replace(root, replacement, 1)
p.write_text(s, encoding='utf-8')
