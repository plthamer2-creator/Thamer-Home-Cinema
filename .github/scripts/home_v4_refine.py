from pathlib import Path
import re

main_path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
tmdb_path = Path('app/src/main/java/com/thamer/homecinema/TmdbService.kt')
main = main_path.read_text(encoding='utf-8')
tmdb = tmdb_path.read_text(encoding='utf-8')

# --- Layout closer to reference image ---
main = main.replace('.padding(start = 28.dp, end = 34.dp, top = 18.dp)', '.padding(start = 18.dp, end = 22.dp, top = 14.dp)')
main = main.replace('.width(210.dp)', '.width(196.dp)', 1)
main = main.replace('.padding(horizontal = 15.dp, vertical = 17.dp)', '.padding(horizontal = 13.dp, vertical = 16.dp)', 1)

# Hero size and image presentation
main = main.replace('.height(if (destination == Destination.Home) 260.dp else 252.dp)', '.height(if (destination == Destination.Home) 276.dp else 258.dp)', 1)
main = main.replace('contentScale = ContentScale.Crop,\n                alignment = Alignment.Center,', 'contentScale = ContentScale.Crop,\n                alignment = Alignment.CenterEnd,', 1)

# Lighter, more cinematic overlay to preserve mountain artwork on the right.
main = main.replace('''Brush.horizontalGradient(\n                    0f to Color(0xF8041220),\n                    0.28f to Color(0xE9071725),\n                    0.50f to Color(0xA9071623),\n                    0.72f to Color(0x32081520),\n                    1f to Color(0x12030A10)\n                )''', '''Brush.horizontalGradient(\n                    0f to Color(0xFA03101B),\n                    0.27f to Color(0xE7071725),\n                    0.47f to Color(0x90071420),\n                    0.68f to Color(0x26081520),\n                    1f to Color(0x07030A10)\n                )''', 1)

# Keep the artwork logo; remove the extra large programmatic T lockup that duplicated it.
logo_pattern = re.compile(r'''\n        if \(previewMedia == null && destination == Destination.Home\) \{\n            Column\(.*?\n            \}\n\n            Row\(''', re.S)
match = logo_pattern.search(main)
if match:
    replacement = '''\n        if (previewMedia == null && destination == Destination.Home) {\n            Row('''
    main = main[:match.start()] + replacement + main[match.end():]

# Stronger home typography and tighter balance.
main = main.replace('fontSize = if (previewMedia == null && destination == Destination.Home) 43.sp else 31.sp', 'fontSize = if (previewMedia == null && destination == Destination.Home) 46.sp else 32.sp', 1)
main = main.replace('lineHeight = if (previewMedia == null && destination == Destination.Home) 44.sp else 34.sp', 'lineHeight = if (previewMedia == null && destination == Destination.Home) 47.sp else 35.sp', 1)
main = main.replace('.padding(start = 31.dp, bottom = 20.dp)', '.padding(start = 28.dp, bottom = 18.dp)', 1)

# Continue Watching closer to the reference: wider, taller, outlined, subtle focus.
main = main.replace('.width(306.dp)', '.width(326.dp)', 1)
main = main.replace('.height(172.dp)', '.height(184.dp)', 1)
continue_shape_old = '''.clip(RoundedCornerShape(13.dp))\n                .background(Color(0xFF0B131C))'''
continue_shape_new = '''.clip(RoundedCornerShape(13.dp))\n                .border(1.dp, if (focused) Color(0xFF65C3FF) else Color(0x664B7796), RoundedCornerShape(13.dp))\n                .background(Color(0xFF0B131C))'''
main = main.replace(continue_shape_old, continue_shape_new, 1)

# Helper to keep existing values if TMDb cannot provide them.
if 'private suspend fun enrichStoredCardMetadata' not in main:
    marker = '@Composable\nprivate fun ThamerHomeCinemaApp()'
    helper = '''private suspend fun enrichStoredCardMetadata(item: MediaCard): MediaCard {\n    val id = item.tmdbId ?: return item\n    val details = TmdbService.mediaDetails(\n        token = BuildConfig.TMDB_READ_TOKEN,\n        mediaType = item.mediaType,\n        id = id\n    )\n    var runtime = details?.runtimeMinutes\n    if (item.mediaType == "tv" && item.seasonNumber != null && item.episodeNumber != null) {\n        runtime = TmdbService.episodeRuntime(\n            token = BuildConfig.TMDB_READ_TOKEN,\n            tvId = id,\n            seasonNumber = item.seasonNumber,\n            episodeNumber = item.episodeNumber\n        ) ?: runtime\n    }\n    return item.copy(\n        genres = details?.genres?.takeIf { it.isNotBlank() } ?: item.genres,\n        runtime = runtime?.let { "$it min" } ?: item.runtime\n    )\n}\n\n'''
    main = main.replace(marker, helper + marker, 1)

# Enrich Continue Watching once on app launch so cards show genre and episode runtime.
if 'Enrich continue-watching metadata' not in main:
    marker = '    LaunchedEffect(continueWatchingItems) {'
    block = '''    // Enrich continue-watching metadata with real TMDb genres and episode runtimes.\n    LaunchedEffect(Unit) {\n        if (continueWatchingItems.isNotEmpty() && BuildConfig.TMDB_READ_TOKEN.isNotBlank()) {\n            val enriched = coroutineScope {\n                continueWatchingItems.map { item ->\n                    async { runCatching { enrichStoredCardMetadata(item) }.getOrDefault(item) }\n                }.map { it.await() }\n            }\n            continueWatchingItems = enriched\n        }\n    }\n\n'''
    main = main.replace(marker, block + marker, 1)

# TMDb episode runtime endpoint.
if 'suspend fun episodeRuntime(' not in tmdb:
    marker = '    suspend fun imdbId('
    func = '''    suspend fun episodeRuntime(\n        token: String,\n        tvId: Int,\n        seasonNumber: Int,\n        episodeNumber: Int\n    ): Int? = withContext(Dispatchers.IO) {\n        val normalizedToken = normalizeToken(token)\n        if (normalizedToken.isBlank()) return@withContext null\n        val isV3ApiKey = normalizedToken.matches(Regex("^[A-Fa-f0-9]{32}$"))\n        val authQuery = if (isV3ApiKey) "?api_key=$normalizedToken" else ""\n        val builder = Request.Builder()\n            .url("$BASE_URL/tv/$tvId/season/$seasonNumber/episode/$episodeNumber$authQuery")\n            .header("accept", "application/json")\n        if (!isV3ApiKey) builder.header("Authorization", "Bearer $normalizedToken")\n        return@withContext try {\n            client.newCall(builder.build()).execute().use { response ->\n                if (!response.isSuccessful) return@use null\n                JSONObject(response.body?.string().orEmpty())\n                    .optInt("runtime", 0)\n                    .takeIf { it > 0 }\n            }\n        } catch (_: Exception) {\n            null\n        }\n    }\n\n'''
    tmdb = tmdb.replace(marker, func + marker, 1)

main_path.write_text(main, encoding='utf-8')
tmdb_path.write_text(tmdb, encoding='utf-8')
print('Applied V4 reference-match layout and real continue-watching metadata')
