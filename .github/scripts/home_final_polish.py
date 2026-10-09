from pathlib import Path
import re

main_path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
tmdb_path = Path('app/src/main/java/com/thamer/homecinema/TmdbService.kt')
main = main_path.read_text(encoding='utf-8')
tmdb = tmdb_path.read_text(encoding='utf-8')

# ---------------- TMDb details enrichment ----------------
if 'data class TmdbMediaDetails' not in tmdb:
    marker = '''data class TmdbWatchProvider(\n'''
    details_class = '''data class TmdbMediaDetails(\n    val genres: String,\n    val runtimeMinutes: Int?\n)\n\n'''
    tmdb = tmdb.replace(marker, details_class + marker, 1)

if 'suspend fun mediaDetails(' not in tmdb:
    insert_before = '    suspend fun diagnose(token: String): TmdbDiagnostic = withContext(Dispatchers.IO) {'
    details_fun = r'''    suspend fun mediaDetails(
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

'''
    if insert_before not in tmdb:
        raise SystemExit('TMDb insert marker not found')
    tmdb = tmdb.replace(insert_before, details_fun + insert_before, 1)

# ---------------- Main UI helpers ----------------
if 'private fun runtimeMinutesLabel(' not in main:
    helper_marker = '@Composable\nprivate fun ThamerHomeCinemaApp()'
    helper = r'''private fun runtimeMinutesLabel(value: String): String {
    val text = value.trim()
    if (text.isBlank()) return "— min"
    if (text.endsWith("min", ignoreCase = true)) return text
    val hours = Regex("(\\d+)h").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val mins = Regex("(\\d+)m").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val total = hours * 60 + mins
    return if (total > 0) "$total min" else text
}

'''
    if helper_marker not in main:
        raise SystemExit('runtime helper marker not found')
    main = main.replace(helper_marker, helper + helper_marker, 1)

# Enrich focused hero item with real genre/runtime from TMDb before trailer begins.
preview_pattern = re.compile(r'''    LaunchedEffect\(previewMedia\?\.tmdbId, previewMedia\?\.mediaType\) \{.*?\n    \}\n\n    BackHandler\(''', re.S)
preview_replacement = r'''    LaunchedEffect(previewMedia?.tmdbId, previewMedia?.mediaType) {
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

    BackHandler('''
main, count = preview_pattern.subn(preview_replacement, main, count=1)
if count != 1:
    raise SystemExit('preview effect block not replaced')

# ---------------- Premium sidebar ----------------
nav_pattern = re.compile(r'''@Composable\nprivate fun NavigationRail\(.*?\n\}\n\n@Composable\nprivate fun RailItem''', re.S)
nav_block = r'''@Composable
private fun NavigationRail(
    selected: Destination,
    onSelected: (Destination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(202.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF07111B),
                        Color(0xFF050A10),
                        Color(0xFF07121D)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF18304A), Color(0xFF08111B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("T", fontSize = 31.sp, fontWeight = FontWeight.Light, color = CinemaWhite)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.width(112.dp)) {
                Text(
                    "THAMER",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp,
                    color = CinemaWhite,
                    maxLines = 1
                )
                Text(
                    "HOME CINEMA",
                    fontSize = 7.sp,
                    letterSpacing = 1.8.sp,
                    color = CinemaMuted,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(42.dp))

        Destination.entries.forEach { item ->
            RailItem(
                label = item.label,
                selected = selected == item,
                onClick = { onSelected(item) }
            )
            Spacer(Modifier.height(7.dp))
        }
    }
}

@Composable
private fun RailItem'''
main, count = nav_pattern.subn(nav_block, main, count=1)
if count != 1:
    raise SystemExit('NavigationRail block not replaced')

rail_pattern = re.compile(r'''@Composable\nprivate fun RailItem\(.*?\n\}\n\n@Composable\nprivate fun HeroHeader''', re.S)
rail_block = r'''@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused
    val scale by animateFloatAsState(if (focused) 1.025f else 1f, label = "railScale")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) {
                    Brush.horizontalGradient(
                        listOf(Color(0xFF244D78), Color(0xFF142B44), Color(0xFF102033))
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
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
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) Color(0xFF85C7FF) else CinemaMuted
            )
            Spacer(Modifier.width(13.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) CinemaWhite else CinemaMuted
            )
        }
    }
}

@Composable
private fun HeroHeader'''
main, count = rail_pattern.subn(rail_block, main, count=1)
if count != 1:
    raise SystemExit('RailItem block not replaced')

# ---------------- Reference-style hero ----------------
hero_pattern = re.compile(r'''@Composable\nprivate fun HeroHeader\(.*?\n\}\n\n@Composable\nprivate fun HeroChip''', re.S)
hero_block = r'''@Composable
private fun HeroHeader(
    destination: Destination,
    previewMedia: MediaCard? = null,
    previewTrailerUrl: String? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (destination == Destination.Home) 292.dp else 274.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF07111B))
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
                painter = painterResource(id = R.drawable.thamer_cinema_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xFF06111C),
                    0.28f to Color(0xF2081624),
                    0.53f to Color(0xB6081420),
                    0.78f to Color(0x4006111B),
                    1f to Color(0x12040A10)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x220D2133),
                    0.62f to Color.Transparent,
                    1f to Color(0xC7000509)
                )
            )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(620.dp)
                .padding(start = 34.dp, bottom = 24.dp)
        ) {
            Text(
                text = if (previewMedia != null) {
                    if (previewMedia.mediaType == "tv") "TV SERIES" else "MOVIE"
                } else "THAMER HOME CINEMA",
                fontSize = 10.sp,
                letterSpacing = 4.4.sp,
                color = Color(0xFFAFBCC9)
            )
            Spacer(Modifier.height(5.dp))
            val title = previewMedia?.title
                ?: if (destination == Destination.Home) "Your cinema.\nYour way." else destination.label
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (previewMedia == null && destination == Destination.Home) 40.sp else 33.sp,
                lineHeight = if (previewMedia == null && destination == Destination.Home) 43.sp else 36.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = previewMedia?.overview?.take(155)
                    ?: "Premium picture. Powerful sound. Simple control.",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                color = Color(0xFFADB9C5)
            )
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (previewMedia == null) {
                    HeroChip("4K")
                    HeroChip("HDR")
                    HeroChip("Dolby Vision")
                    HeroChip("Atmos")
                } else {
                    HeroChip(previewMedia.year)
                    HeroChip("TMDb ${previewMedia.rating}")
                    HeroChip(runtimeMinutesLabel(previewMedia.runtime))
                    HeroChip(previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" })
                }
            }
            if (previewMedia != null) {
                Spacer(Modifier.height(9.dp))
                Text(
                    text = listOf(
                        previewMedia.year,
                        "TMDb ${previewMedia.rating}",
                        previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" },
                        runtimeMinutesLabel(previewMedia.runtime)
                    ).joinToString("   |   "),
                    fontSize = 11.sp,
                    color = Color(0xFFC1CBD5)
                )
            }
        }
    }
}

@Composable
private fun HeroChip'''
main, count = hero_pattern.subn(hero_block, main, count=1)
if count != 1:
    raise SystemExit('HeroHeader block not replaced')

# ---------------- Continue Watching cards ----------------
continue_pattern = re.compile(r'''@Composable\nprivate fun ContinueWatchingCard\(.*?\n\}\n\n@Composable\nprivate fun PosterCard''', re.S)
continue_block = r'''@Composable
private fun ContinueWatchingCard(
    item: MediaCard,
    onFocus: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.035f else 1f, label = "continueCardScale")

    Column(
        modifier = Modifier
            .width(306.dp)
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
                .height(172.dp)
                .clip(RoundedCornerShape(13.dp))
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
private fun PosterCard'''
main, count = continue_pattern.subn(continue_block, main, count=1)
if count != 1:
    raise SystemExit('ContinueWatchingCard block not replaced')

# Tighten main content to resemble the reference composition.
main = main.replace('.padding(start = 30.dp, end = 34.dp, top = 20.dp)', '.padding(start = 24.dp, end = 24.dp, top = 18.dp)', 1)
main = main.replace('verticalArrangement = Arrangement.spacedBy(34.dp)', 'verticalArrangement = Arrangement.spacedBy(26.dp)', 1)

main_path.write_text(main, encoding='utf-8')
tmdb_path.write_text(tmdb, encoding='utf-8')
print('Applied reference-style premium home UI and real TMDb genre/runtime enrichment')
