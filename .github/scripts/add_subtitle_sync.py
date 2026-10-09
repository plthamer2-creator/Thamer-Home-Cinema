from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
p = path.read_text(encoding='utf-8')

# Imports
p = p.replace(
    'import androidx.compose.runtime.remember\n',
    'import androidx.compose.runtime.remember\nimport androidx.compose.runtime.rememberCoroutineScope\n',
    1
)
p = p.replace(
    'import androidx.media3.datasource.DefaultHttpDataSource\n',
    'import androidx.media3.datasource.DefaultDataSource\nimport androidx.media3.datasource.DefaultHttpDataSource\n',
    1
)
if 'import kotlinx.coroutines.launch\n' not in p:
    p = p.replace('import kotlinx.coroutines.async\n', 'import kotlinx.coroutines.async\nimport kotlinx.coroutines.launch\n', 1)

# State
anchor = '''    var subtitleFont by remember(mediaUrl) { mutableStateOf("Sans") }
    var playerViewRef by remember(mediaUrl) { mutableStateOf<PlayerView?>(null) }
'''
replacement = '''    var subtitleFont by remember(mediaUrl) { mutableStateOf("Sans") }
    var subtitleOffsetMs by remember(mediaUrl) { mutableStateOf(0L) }
    var subtitleSyncBusy by remember(mediaUrl) { mutableStateOf(false) }
    var selectedSubtitle by remember(mediaUrl, subtitles) {
        mutableStateOf(
            subtitles.sortedWith(
                compareBy<AddonSubtitle> {
                    when (normalizeLanguage(it.language)) {
                        "ar" -> 0
                        "en" -> 1
                        else -> 2
                    }
                }.thenBy { it.addonName.lowercase() }
            ).firstOrNull()
        )
    }
    var playerViewRef by remember(mediaUrl) { mutableStateOf<PlayerView?>(null) }
'''
if anchor not in p:
    raise SystemExit('subtitle state anchor not found')
p = p.replace(anchor, replacement, 1)

p = p.replace(
    '    val playerFocusRequester = remember { FocusRequester() }\n',
    '    val playerFocusRequester = remember { FocusRequester() }\n    val playerScope = rememberCoroutineScope()\n',
    1
)

# Data source must support both HTTP video and local shifted subtitle files.
old_ds = '''        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpFactory)
'''
new_ds = '''        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)
'''
if old_ds not in p:
    raise SystemExit('media source factory anchor not found')
p = p.replace(old_ds, new_ds, 1)

# Add local subtitle timing apply function after player creation.
anchor2 = '''    LaunchedEffect(
        playerViewRef,
'''
helper = '''    fun applySubtitleTiming(newOffsetMs: Long) {
        val subtitle = selectedSubtitle ?: return
        subtitleOffsetMs = newOffsetMs.coerceIn(-30_000L, 30_000L)
        subtitleSyncBusy = true

        playerScope.launch {
            val shiftedUri = SubtitleTiming.shiftedUri(
                context = context,
                subtitle = subtitle,
                offsetMs = subtitleOffsetMs
            )

            if (shiftedUri != null) {
                val position = player.currentPosition.coerceAtLeast(0L)
                val shouldPlay = player.playWhenReady
                val language = normalizeLanguage(subtitle.language)
                val config = MediaItem.SubtitleConfiguration.Builder(shiftedUri)
                    .setMimeType(subtitleMimeType(subtitle.url))
                    .setLanguage(language)
                    .setLabel(subtitle.label)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()

                player.setMediaItem(
                    MediaItem.Builder()
                        .setUri(mediaUrl)
                        .setSubtitleConfigurations(listOf(config))
                        .build(),
                    position
                )
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setPreferredTextLanguages(language)
                    .build()
                player.prepare()
                player.playWhenReady = shouldPlay
                subtitlesEnabled = true
                subtitleSummary = buildString {
                    append(if (language == "ar") "Arabic" else if (language == "en") "English" else language.uppercase())
                    append(" · ").append(subtitle.label)
                    if (subtitleOffsetMs != 0L) {
                        append(" · ")
                        append(if (subtitleOffsetMs > 0L) "+" else "")
                        append(String.format(java.util.Locale.US, "%.1fs", subtitleOffsetMs / 1000.0))
                    }
                }
            }
            subtitleSyncBusy = false
        }
    }

'''
if anchor2 not in p:
    raise SystemExit('player launched effect anchor not found')
p = p.replace(anchor2, helper + anchor2, 1)

# Insert Sync controls into subtitles panel after appearance controls.
anchor3 = '''                    Spacer(Modifier.height(12.dp))

                    SubtitleChoiceButton(
                        label = "Off",
'''
sync_ui = '''                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Subtitle sync  " + if (subtitleOffsetMs == 0L) {
                            "0.0s"
                        } else {
                            (if (subtitleOffsetMs > 0L) "+" else "") +
                                String.format(java.util.Locale.US, "%.1fs", subtitleOffsetMs / 1000.0)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaSilver
                    )
                    Spacer(Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleOptionChip(
                            label = "Earlier -0.5s",
                            onClick = { applySubtitleTiming(subtitleOffsetMs - 500L) }
                        )
                        SubtitleOptionChip(
                            label = "Reset",
                            onClick = { applySubtitleTiming(0L) }
                        )
                        SubtitleOptionChip(
                            label = "Later +0.5s",
                            onClick = { applySubtitleTiming(subtitleOffsetMs + 500L) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleOptionChip(
                            label = "-0.1s",
                            onClick = { applySubtitleTiming(subtitleOffsetMs - 100L) }
                        )
                        SubtitleOptionChip(
                            label = if (subtitleSyncBusy) "Applying..." else "+0.1s",
                            onClick = {
                                if (!subtitleSyncBusy) applySubtitleTiming(subtitleOffsetMs + 100L)
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    SubtitleChoiceButton(
                        label = "Off",
'''
if anchor3 not in p:
    raise SystemExit('subtitle UI anchor not found')
p = p.replace(anchor3, sync_ui, 1)

# Track selection should become the active timing target and reset offset.
old_select = '''                                onClick = {
                                    subtitlesEnabled = true
                                    selectSubtitleTrack(
                                        player = player,
                                        subtitle = subtitle
                                    )
                                    subtitleSummary = "$languageLabel · ${subtitle.label}"
                                    showSubtitlePicker = false
                                }
'''
new_select = '''                                onClick = {
                                    selectedSubtitle = subtitle
                                    subtitleOffsetMs = 0L
                                    subtitlesEnabled = true
                                    selectSubtitleTrack(
                                        player = player,
                                        subtitle = subtitle
                                    )
                                    subtitleSummary = "$languageLabel · ${subtitle.label}"
                                    showSubtitlePicker = false
                                }
'''
if old_select not in p:
    raise SystemExit('subtitle select handler not found')
p = p.replace(old_select, new_select, 1)

path.write_text(p, encoding='utf-8')
print('Subtitle sync controls added')
