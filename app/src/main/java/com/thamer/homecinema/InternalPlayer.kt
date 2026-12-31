@file:androidx.media3.common.util.UnstableApi

package com.thamer.homecinema

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

@Composable
fun InlineTrailerPreview(
    trailerUrl: String,
    fallbackImageUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val videoId = youtubeKey(trailerUrl) ?: return
    var playerView by remember(videoId) { mutableStateOf<YouTubePlayerView?>(null) }
    var playbackFailed by remember(videoId) { mutableStateOf(false) }

    if (playbackFailed) {
        Box(
            modifier = modifier.background(Color.Black)
        ) {
            if (fallbackImageUrl != null) {
                AsyncImage(
                    model = fallbackImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    key(videoId) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                YouTubePlayerView(context).apply {
                    enableAutomaticInitialization = false

                    val options = IFramePlayerOptions.Builder(context)
                        .controls(0)
                        .fullscreen(0)
                        .rel(0)
                        .ivLoadPolicy(3)
                        .autoplay(1)
                        .mute(1)
                        .build()

                    val listener = object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) {
                            youTubePlayer.mute()
                            youTubePlayer.loadVideo(videoId, 0f)
                        }

                        override fun onError(
                            youTubePlayer: YouTubePlayer,
                            error: PlayerConstants.PlayerError
                        ) {
                            playbackFailed = true
                        }
                    }

                    initialize(
                        youTubePlayerListener = listener,
                        handleNetworkEvents = true,
                        playerOptions = options
                    )
                    playerView = this
                }
            }
        )
    }

    DisposableEffect(videoId) {
        onDispose {
            playerView?.release()
            playerView = null
        }
    }
}

@Composable
fun InternalTrailerScreen(
    title: String,
    trailerUrl: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val videoId = youtubeKey(trailerUrl)
    var playerView by remember(videoId) { mutableStateOf<YouTubePlayerView?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (videoId != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    YouTubePlayerView(context).apply {
                        enableAutomaticInitialization = false

                        val options = IFramePlayerOptions.Builder(context)
                            .controls(1)
                            .fullscreen(1)
                            .rel(0)
                            .autoplay(1)
                            .build()

                        val listener = object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                youTubePlayer.unMute()
                                youTubePlayer.loadVideo(videoId, 0f)
                            }
                        }

                        initialize(
                            youTubePlayerListener = listener,
                            handleNetworkEvents = true,
                            playerOptions = options
                        )
                        playerView = this
                    }
                }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x77000000))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = title + " · Trailer",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Trailer source is unavailable.",
                    fontSize = 16.sp,
                    color = CinemaMuted
                )
            }
        }
    }

    DisposableEffect(videoId) {
        onDispose {
            playerView?.release()
            playerView = null
        }
    }
}

@Composable
fun SourceSelectionScreen(
    title: String,
    backdropUrl: String?,
    mediaType: String,
    imdbId: String?,
    tmdbId: Int? = null,
    seasonNumber: Int? = null,
    episodeNumber: Int? = null,
    providers: TmdbWatchProviders?,
    startPositionMs: Long = 0L,
    autoPlayBestSource: Boolean = false,
    nextEpisodeLabel: String? = null,
    onNextEpisode: (() -> Unit)? = null,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val installedAddons = remember {
        AppStorage.loadAddons(context)
            .filter { it.enabled }
            .sortedByDescending { it.priority }
    }
    var realDebridSession by remember { mutableStateOf(AppStorage.loadRealDebridSession(context)) }
    var realDebridConnected by remember { mutableStateOf(realDebridSession != null) }
    var resolvedExternalId by remember(imdbId, tmdbId, seasonNumber, episodeNumber) {
        mutableStateOf(imdbId)
    }
    var addonStreams by remember(imdbId, mediaType, tmdbId, seasonNumber, episodeNumber) { mutableStateOf<List<AddonStream>>(emptyList()) }
    var addonSubtitles by remember(imdbId, mediaType, tmdbId, seasonNumber, episodeNumber) { mutableStateOf<List<AddonSubtitle>>(emptyList()) }
    var addonLoading by remember(imdbId, mediaType, tmdbId, seasonNumber, episodeNumber) { mutableStateOf(false) }
    var directPlayback by remember(imdbId, tmdbId, seasonNumber, episodeNumber) { mutableStateOf<AddonStream?>(null) }
    var resolvingLink by remember { mutableStateOf(false) }
    var resolveMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(realDebridSession) {
        val current = realDebridSession
        if (current == null) {
            realDebridConnected = false
            return@LaunchedEffect
        }

        var active: RealDebridSession = current
        if (
            active.expiresAtMs > 0L &&
            System.currentTimeMillis() >= active.expiresAtMs - 60_000L
        ) {
            RealDebridService.refreshSession(active)?.let { refreshed ->
                active = refreshed
                realDebridSession = refreshed
                AppStorage.saveRealDebridSession(context, refreshed)
            }
        }

        realDebridConnected = RealDebridService.user(active) != null
    }

    LaunchedEffect(imdbId, tmdbId, mediaType, seasonNumber, episodeNumber) {
        if (!imdbId.isNullOrBlank()) {
            resolvedExternalId = imdbId
        } else if (tmdbId != null) {
            val baseImdb = TmdbService.imdbId(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = mediaType,
                id = tmdbId
            )
            resolvedExternalId = if (
                mediaType == "tv" &&
                !baseImdb.isNullOrBlank() &&
                seasonNumber != null &&
                episodeNumber != null
            ) {
                "$baseImdb:$seasonNumber:$episodeNumber"
            } else {
                baseImdb
            }
        }
    }

    LaunchedEffect(resolvedExternalId, mediaType, installedAddons) {
        val externalId = resolvedExternalId
        if (externalId.isNullOrBlank() || installedAddons.isEmpty()) {
            addonStreams = emptyList()
            addonSubtitles = emptyList()
            addonLoading = false
        } else {
            addonLoading = true

            val result = coroutineScope {
                val streamsDeferred = installedAddons.map { addon ->
                    async { AddonService.fetchStreams(addon, mediaType, externalId) }
                }
                val subtitlesDeferred = installedAddons.map { addon ->
                    async { AddonService.fetchSubtitles(addon, mediaType, externalId) }
                }

                streamsDeferred.awaitAll().flatten() to
                    subtitlesDeferred.awaitAll().flatten()
            }

            val rawStreams = result.first
                .distinctBy { it.url ?: it.externalUrl ?: it.youtubeId ?: it.title }

            // Links are no longer sent to Real-Debrid up front: debrid-configured
            // addons already return direct URLs, and a hoster link is unrestricted
            // only when the user actually picks it (see resolveAndPlay).
            addonStreams = rawStreams
                .sortedWith(
                    compareByDescending<AddonStream> { it.rdCached && it.playableInApp }
                        .thenByDescending { it.playableInApp }
                        .thenByDescending { it.rdCached }
                        .thenByDescending { it.resolution }
                        .thenByDescending { it.hdr != null }
                        .thenByDescending { it.sizeBytes ?: 0L }
                        .thenBy { it.rdDownload }
                )

            addonSubtitles = result.second
                .distinctBy { subtitle ->
                    subtitle.url
                        .substringBefore("?")
                        .lowercase()
                }
                .sortedWith(
                    compareBy<AddonSubtitle> { subtitle ->
                        when (subtitle.language.lowercase()) {
                            "ar", "ara", "arabic" -> 0
                            "en", "eng", "english" -> 1
                            else -> 2
                        }
                    }.thenBy { subtitle ->
                        when {
                            "subsource" in subtitle.addonName.lowercase() -> 0
                            "opensubtitles" in subtitle.addonName.lowercase() -> 1
                            "subdl" in subtitle.addonName.lowercase() -> 2
                            else -> 3
                        }
                    }.thenBy { it.label.lowercase() }
                )
                .take(60)

            addonLoading = false
        }
    }

    LaunchedEffect(addonStreams, autoPlayBestSource) {
        if (autoPlayBestSource && directPlayback == null) {
            directPlayback = addonStreams.firstOrNull { it.playableInApp }
        }
    }

    if (directPlayback != null) {
        val stream = directPlayback!!

        if (!stream.youtubeId.isNullOrBlank()) {
            InternalTrailerScreen(
                title = title,
                trailerUrl = "https://www.youtube.com/watch?v=${stream.youtubeId}",
                onBack = { directPlayback = null }
            )
            return
        }

        val directUrl = stream.url
        if (!directUrl.isNullOrBlank()) {
            Media3PlayerScreen(
                title = title,
                mediaUrl = directUrl,
                requestHeaders = stream.requestHeaders,
                subtitles = addonSubtitles,
                startPositionMs = startPositionMs,
                nextEpisodeLabel = nextEpisodeLabel,
                onNextEpisode = onNextEpisode,
                onProgress = onProgress,
                onBack = {
                    directPlayback = null
                    onBack()
                }
            )
            return
        }

        directPlayback = null
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBlack)
    ) {
        if (backdropUrl != null) {
            AsyncImage(
                model = backdropUrl,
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x14000000),
                        0.70f to Color(0x26000000),
                        1f to Color(0x8F000000)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
                .padding(horizontal = 64.dp, vertical = 48.dp)
        ) {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (title.length > 48) 26.sp else 34.sp,
                lineHeight = if (title.length > 48) 30.sp else 38.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite,
                modifier = Modifier.width(960.dp)
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.width(960.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Smart Sources",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaSilver
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = resolveMessage
                        ?: if (realDebridConnected) "Real-Debrid connected" else "Real-Debrid not connected",
                    fontSize = 12.sp,
                    color = if (resolveMessage != null || realDebridConnected) CinemaWhite else CinemaMuted
                )
                Spacer(Modifier.weight(1f))
                if (!addonLoading && addonStreams.isNotEmpty()) {
                    Text(
                        text = "${addonStreams.size} sources",
                        fontSize = 12.sp,
                        color = CinemaMuted
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            if (addonLoading) {
                Text(
                    text = "Checking installed addons...",
                    fontSize = 14.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(12.dp))
            } else if (addonStreams.isNotEmpty()) {
                Text(
                    text = "Available sources",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Providers: " + addonStreams
                        .map { it.addonName }
                        .distinct()
                        .joinToString(" · "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    color = CinemaMuted,
                    modifier = Modifier.width(940.dp)
                )
                Spacer(Modifier.height(9.dp))

                LazyColumn(
                    modifier = Modifier
                        .width(960.dp)
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(addonStreams) { stream ->
                        SourceButton(
                            stream = stream,
                            emphasized = false,
                            onClick = {
                                when {
                                    stream.playableInApp -> directPlayback = stream
                                    !stream.externalUrl.isNullOrBlank() -> {
                                        val rdSession = realDebridSession
                                        if (rdSession != null && !resolvingLink) {
                                            resolvingLink = true
                                            resolveMessage = "Opening link via Real-Debrid…"
                                            scope.launch {
                                                val resolved = RealDebridService.unrestrictLink(
                                                    session = rdSession,
                                                    link = stream.externalUrl.orEmpty()
                                                )
                                                resolvingLink = false
                                                if (resolved != null) {
                                                    resolveMessage = null
                                                    directPlayback = stream.copy(
                                                        url = resolved.downloadUrl,
                                                        title = resolved.filename ?: stream.title,
                                                        sizeBytes = resolved.fileSize ?: stream.sizeBytes,
                                                        sourceKind = "rd-resolved"
                                                    )
                                                } else {
                                                    resolveMessage = "Real-Debrid could not open this link. Try another source."
                                                }
                                            }
                                        } else if (rdSession == null) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse(stream.externalUrl)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                if (addonSubtitles.isNotEmpty()) {
                    val arabicCount = addonSubtitles.count {
                        it.language.lowercase() in setOf("ar", "ara", "arabic")
                    }
                    val englishCount = addonSubtitles.count {
                        it.language.lowercase() in setOf("en", "eng", "english")
                    }
                    val subtitleProviders = addonSubtitles
                        .map { it.addonName }
                        .distinct()
                        .take(4)
                        .joinToString(" · ")

                    Text(
                        text = buildString {
                            append("Subtitles · ")
                            if (arabicCount > 0) append("AR $arabicCount")
                            if (englishCount > 0) {
                                if (arabicCount > 0) append(" · ")
                                append("EN $englishCount")
                            }
                            if (subtitleProviders.isNotBlank()) {
                                append(" · ")
                                append(subtitleProviders)
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp,
                        color = CinemaMuted,
                        modifier = Modifier.width(940.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
            } else if (installedAddons.isNotEmpty()) {
                Text(
                    text = if (resolvedExternalId.isNullOrBlank()) {
                        "No external ID is available for addon lookup."
                    } else {
                        "No playable source was returned for this title."
                    },
                    fontSize = 13.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(16.dp))
            }

            Text(
                text = "Streaming services in Saudi Arabia",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )

            Spacer(Modifier.height(9.dp))

            if (providers?.providers.isNullOrEmpty()) {
                Text(
                    text = "No streaming provider is currently listed for Saudi Arabia.",
                    fontSize = 14.sp,
                    color = CinemaMuted
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    providers!!.providers.take(5).forEach { provider ->
                        TvActionButton(
                            label = "${provider.name} · ${provider.type}",
                            onClick = {
                                providers.link?.let { link ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(link))
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            providers?.link?.let { link ->
                TvActionButton(
                    label = "Open watch options",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                        }
                    }
                )
                Spacer(Modifier.height(16.dp))
            }

            if (installedAddons.isEmpty()) {
                Text(
                    text = "No addons installed. Add a compatible manifest URL from Settings → Addons.",
                    fontSize = 13.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(16.dp))
            }

            TvActionButton(
                label = "Back",
                compact = true,
                onClick = onBack
            )
        }
    }
}

@Composable
private fun SourceButton(
    stream: AddonStream,
    emphasized: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .width(940.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                when {
                    focused -> CinemaWhite
                    emphasized -> Color(0xE62A323B)
                    else -> Color(0xD91A222B)
                }
            )
            .onFocusChanged { focused = it.isFocused }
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
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildString {
                    if (stream.rdCached && stream.playableInApp) append("READY · ")
                    append(stream.sourceTypeLabel)
                    append(" · ")
                    append(stream.addonName)
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (focused) CinemaBlack else CinemaWhite
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stream.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp,
                color = if (focused) Color(0xFF313841) else CinemaSilver
            )
        }

        Spacer(Modifier.width(14.dp))

        Text(
            text = buildString {
                append(stream.technicalLabel)
                if (stream.sourceKind != "direct") {
                    if (isNotBlank()) append(" · ")
                    append(
                        when (stream.sourceKind) {
                            "youtube" -> "YouTube"
                            "external" -> "External"
                            "rd-resolved" -> "RD resolved"
                            else -> stream.sourceKind
                        }
                    )
                }
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) CinemaBlack else CinemaSilver
        )
    }
}

@Composable
fun Media3PlayerScreen(
    title: String,
    mediaUrl: String,
    requestHeaders: Map<String, String> = emptyMap(),
    subtitles: List<AddonSubtitle> = emptyList(),
    startPositionMs: Long = 0L,
    nextEpisodeLabel: String? = null,
    onNextEpisode: (() -> Unit)? = null,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var playbackEnded by remember(mediaUrl) { mutableStateOf(false) }
    var nearEndPrompt by remember(mediaUrl) { mutableStateOf(false) }
    var countdown by remember(mediaUrl) { mutableIntStateOf(8) }
    var autoNextCancelled by remember(mediaUrl) { mutableStateOf(false) }
    var currentPositionMs by remember(mediaUrl) { mutableStateOf(startPositionMs) }
    var durationMs by remember(mediaUrl) { mutableStateOf(0L) }
    var isPlaying by remember(mediaUrl) { mutableStateOf(true) }
    var subtitlesEnabled by remember(mediaUrl) { mutableStateOf(true) }
    var isMuted by remember(mediaUrl) { mutableStateOf(false) }
    var qualityMode by remember(mediaUrl) { mutableStateOf("Auto") }
    var detectedVideoHeight by remember(mediaUrl) { mutableIntStateOf(0) }
    var pictureSummary by remember(mediaUrl) { mutableStateOf("Detecting") }
    var audioSummary by remember(mediaUrl) { mutableStateOf("Detecting") }
    var subtitleSummary by remember(mediaUrl) { mutableStateOf("Auto") }
    var showSubtitlePicker by remember(mediaUrl) { mutableStateOf(false) }
    var showAudioPicker by remember(mediaUrl) { mutableStateOf(false) }
    var showPicturePicker by remember(mediaUrl) { mutableStateOf(false) }
    var isBuffering by remember(mediaUrl) { mutableStateOf(false) }
    var subtitleSize by remember(mediaUrl) { mutableStateOf("Medium") }
    var subtitleColor by remember(mediaUrl) { mutableStateOf("White") }
    var subtitleBackground by remember(mediaUrl) { mutableStateOf("Off") }
    var subtitleFont by remember(mediaUrl) { mutableStateOf("Sans") }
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
    var controlsVisible by remember(mediaUrl) { mutableStateOf(true) }
    var controlsPulse by remember(mediaUrl) { mutableIntStateOf(0) }
    val playerFocusRequester = remember { FocusRequester() }
    val playerScope = rememberCoroutineScope()

    val player = remember(mediaUrl, subtitles) {
        val orderedSubtitles = subtitles.sortedWith(
            compareBy<AddonSubtitle> {
                when (normalizeLanguage(it.language)) {
                    "ar" -> 0
                    "en" -> 1
                    else -> 2
                }
            }.thenBy { it.addonName.lowercase() }
                .thenBy { it.label.lowercase() }
        )

        val subtitleConfigs = orderedSubtitles.mapIndexed { index, subtitle ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                .setMimeType(subtitleMimeType(subtitle.url))
                .setLanguage(normalizeLanguage(subtitle.language))
                .setLabel(subtitle.label)
                .setSelectionFlags(
                    if (index == 0 && normalizeLanguage(subtitle.language) == "ar") {
                        C.SELECTION_FLAG_DEFAULT
                    } else {
                        0
                    }
                )
                .build()
        }

        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("ThamerHomeCinema/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(requestHeaders)

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000,
                120_000,
                1_500,
                3_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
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
            setHandleAudioBecomingNoisy(true)
            trackSelectionParameters = trackSelectionParameters
                .buildUpon()
                .setPreferredTextLanguages("ar", "en")
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
            setMediaItem(
                MediaItem.Builder()
                    .setUri(mediaUrl)
                    .setSubtitleConfigurations(subtitleConfigs)
                    .build()
            )
            prepare()
            if (startPositionMs > 0L) seekTo(startPositionMs)
            playWhenReady = true
        }
    }

    fun applySubtitleTiming(newOffsetMs: Long) {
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

    LaunchedEffect(
        playerViewRef,
        subtitleSize,
        subtitleColor,
        subtitleBackground,
        subtitleFont
    ) {
        playerViewRef?.subtitleView?.apply {
            setApplyEmbeddedStyles(false)
            setApplyEmbeddedFontSizes(false)
            setFractionalTextSize(
                when (subtitleSize) {
                    "Small" -> 0.040f
                    "Large" -> 0.062f
                    else -> 0.050f
                }
            )
            setBottomPaddingFraction(0.08f)

            val foreground = when (subtitleColor) {
                "Yellow" -> android.graphics.Color.YELLOW
                else -> android.graphics.Color.WHITE
            }
            val background = when (subtitleBackground) {
                "Soft" -> 0x66000000
                "Black" -> 0xCC000000.toInt()
                else -> android.graphics.Color.TRANSPARENT
            }
            val typeface = when (subtitleFont) {
                "Serif" -> Typeface.SERIF
                else -> Typeface.SANS_SERIF
            }

            setStyle(
                CaptionStyleCompat(
                    foreground,
                    background,
                    android.graphics.Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                    android.graphics.Color.BLACK,
                    typeface
                )
            )
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(value: Boolean) {
                isPlaying = value
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    playbackEnded = true
                    val duration = player.duration.coerceAtLeast(0L)
                    onProgress(duration, duration)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                pictureSummary = currentPictureSummary(player, qualityMode)
                audioSummary = currentAudioSummary(player, isMuted)
                subtitleSummary = currentSubtitleSummary(player, subtitlesEnabled)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                detectedVideoHeight = videoSize.height
                pictureSummary = currentPictureSummary(player, qualityMode)
            }
        }
        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            val duration = player.duration.coerceAtLeast(0L)
            onProgress(player.currentPosition.coerceAtLeast(0L), duration)
            player.release()
        }
    }

    // Pause and save progress when the app goes to the background (Home button,
    // input switch, screensaver). Previously playback kept running unseen.
    DisposableEffect(player) {
        val lifecycle = (context as? androidx.activity.ComponentActivity)?.lifecycle
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                val duration = player.duration.coerceAtLeast(0L)
                if (duration > 0L) onProgress(player.currentPosition.coerceAtLeast(0L), duration)
                player.playWhenReady = false
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(controlsVisible, controlsPulse, showSubtitlePicker, showAudioPicker, showPicturePicker) {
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

    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            runCatching { playerFocusRequester.requestFocus() }
        }
    }

    BackHandler {
        when {
            showSubtitlePicker -> showSubtitlePicker = false
            showAudioPicker -> showAudioPicker = false
            showPicturePicker -> showPicturePicker = false
            nearEndPrompt -> {
                nearEndPrompt = false
                autoNextCancelled = true
            }
            else -> {
                val duration = player.duration.coerceAtLeast(0L)
                onProgress(player.currentPosition.coerceAtLeast(0L), duration)
                onBack()
            }
        }
    }

    LaunchedEffect(player) {
        var progressTick = 0
        while (true) {
            delay(1500)
            val duration = player.duration
            val position = player.currentPosition.coerceAtLeast(0L)

            currentPositionMs = position
            durationMs = duration.coerceAtLeast(0L)
            detectedVideoHeight = player.videoSize.height

            progressTick += 1
            if (duration > 0L && progressTick >= 4) {
                onProgress(position, duration)
                progressTick = 0
            }

            if (duration > 0L) {
                val remaining = duration - position
                val watchedRatio = position.toDouble() / duration.toDouble()

                if (
                    onNextEpisode != null &&
                    !autoNextCancelled &&
                    watchedRatio >= 0.80 &&
                    remaining in 1..20_000
                ) {
                    nearEndPrompt = true
                }
            }
        }
    }

    LaunchedEffect(nearEndPrompt, playbackEnded, autoNextCancelled, onNextEpisode) {
        if ((nearEndPrompt || playbackEnded) && !autoNextCancelled && onNextEpisode != null) {
            countdown = if (playbackEnded) 3 else 8
            while (countdown > 0 && !autoNextCancelled) {
                delay(1000)
                countdown -= 1
            }
            if (!autoNextCancelled) {
                onNextEpisode()
            }
        }
    }

    Box(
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
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    controllerAutoShow = false
                    this.player = player
                    keepScreenOn = true
                    playerViewRef = this
                }
            }
        )

        if (controlsVisible) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 34.dp, vertical = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaWhite,
                        modifier = Modifier.width(760.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "THAMER HOME CINEMA",
                        fontSize = 9.sp,
                        letterSpacing = 2.2.sp,
                        color = CinemaMuted
                    )
                }

                PlayerStatusBadge(pictureSummary)
                Spacer(Modifier.width(8.dp))
                PlayerStatusBadge(audioSummary)
            }
        }

        if (!playbackEnded && controlsVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.28f to Color(0x22000000),
                            0.58f to Color(0xA6000000),
                            1f to Color(0xFA000000)
                        )
                    )
                    .padding(horizontal = 44.dp, vertical = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatPlayerTime(currentPositionMs) +
                            " / " + formatPlayerTime(durationMs),
                        fontSize = 13.sp,
                        color = CinemaSilver
                    )
                }

                Spacer(Modifier.height(10.dp))

                val fraction = if (durationMs > 0L) {
                    (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0x66FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(7.dp)
                            .background(CinemaWhite)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerControlButton(
                        label = if (isPlaying) "❚❚" else "▶",
                        emphasized = true,
                        onClick = {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    PlayerControlButton(
                        label = "↶ 10",
                        onClick = {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    PlayerControlButton(
                        label = "10 ↷",
                        onClick = {
                            val target = player.currentPosition + 10_000L
                            val limit = player.duration.takeIf { it > 0L } ?: target
                            player.seekTo(target.coerceAtMost(limit))
                        }
                    )

                    Spacer(Modifier.width(8.dp))
                    PlayerControlButton(
                        label = "♫  Audio",
                        onClick = { showAudioPicker = true }
                    )

                    Spacer(Modifier.width(8.dp))
                    PlayerControlButton(
                        label = "▣  Quality",
                        onClick = { showPicturePicker = true }
                    )

                    if (subtitles.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        PlayerControlButton(
                            label = "CC  " + subtitleSummary,
                            onClick = { showSubtitlePicker = true }
                        )
                    }

                    Spacer(Modifier.weight(1f))
                }
            }
        }

        if (isBuffering && !playbackEnded) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Buffering...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
            }
        }

        if (showAudioPicker) {
            PlayerAudioPicker(
                player = player,
                currentSummary = audioSummary,
                isMuted = isMuted,
                onMutedChange = { muted ->
                    isMuted = muted
                    player.volume = if (muted) 0f else 1f
                    audioSummary = currentAudioSummary(player, muted)
                },
                onSelected = {
                    audioSummary = currentAudioSummary(player, isMuted)
                    showAudioPicker = false
                },
                onDismiss = { showAudioPicker = false }
            )
        }

        if (showPicturePicker) {
            PlayerPicturePicker(
                currentMode = qualityMode,
                currentSummary = pictureSummary,
                onSelect = { mode ->
                    qualityMode = mode
                    applyVideoQuality(player, mode)
                    pictureSummary = currentPictureSummary(player, mode)
                    showPicturePicker = false
                },
                onDismiss = { showPicturePicker = false }
            )
        }

        if (showSubtitlePicker) {
            val orderedChoices = subtitles.sortedWith(
                compareBy<AddonSubtitle> {
                    when (normalizeLanguage(it.language)) {
                        "ar" -> 0
                        "en" -> 1
                        else -> 2
                    }
                }.thenBy { it.addonName.lowercase() }
                    .thenBy { it.label.lowercase() }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(620.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xF511151A))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = "Subtitles",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Arabic is preferred, then English",
                        fontSize = 12.sp,
                        color = CinemaMuted
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleOptionChip(
                            label = "Size: $subtitleSize",
                            onClick = {
                                subtitleSize = when (subtitleSize) {
                                    "Small" -> "Medium"
                                    "Medium" -> "Large"
                                    else -> "Small"
                                }
                            }
                        )
                        SubtitleOptionChip(
                            label = "Color: $subtitleColor",
                            onClick = {
                                subtitleColor = if (subtitleColor == "White") "Yellow" else "White"
                            }
                        )
                        SubtitleOptionChip(
                            label = "BG: $subtitleBackground",
                            onClick = {
                                subtitleBackground = when (subtitleBackground) {
                                    "Off" -> "Soft"
                                    "Soft" -> "Black"
                                    else -> "Off"
                                }
                            }
                        )
                        SubtitleOptionChip(
                            label = "Font: $subtitleFont",
                            onClick = {
                                subtitleFont = if (subtitleFont == "Sans") "Serif" else "Sans"
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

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
                        selected = !subtitlesEnabled,
                        onClick = {
                            subtitlesEnabled = false
                            player.trackSelectionParameters =
                                player.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                            subtitleSummary = "Off"
                            showSubtitlePicker = false
                        }
                    )

                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(orderedChoices.take(30)) { subtitle ->
                            val lang = normalizeLanguage(subtitle.language)
                            val languageLabel = when (lang) {
                                "ar" -> "Arabic"
                                "en" -> "English"
                                else -> subtitle.language.uppercase()
                            }

                            SubtitleChoiceButton(
                                label = "$languageLabel · ${subtitle.addonName} · ${subtitle.label}",
                                selected = subtitlesEnabled &&
                                    subtitleSummary.contains(subtitle.label, ignoreCase = true),
                                onClick = {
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
                            )
                        }
                    }
                }
            }
        }

        if (playbackEnded || nearEndPrompt) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE611151A))
                    .padding(horizontal = 34.dp, vertical = 26.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (playbackEnded) "Playback finished" else "Episode ending",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaWhite
                    )

                    if (onNextEpisode != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (autoNextCancelled) {
                                "Auto-play cancelled"
                            } else {
                                "Next episode in $countdown"
                            },
                            fontSize = 14.sp,
                            color = CinemaMuted
                        )

                        Spacer(Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TvActionButton(
                                label = nextEpisodeLabel ?: "Next Episode",
                                emphasized = true,
                                onClick = onNextEpisode
                            )
                            TvActionButton(
                                label = "Cancel",
                                onClick = { autoNextCancelled = true }
                            )
                        }
                    } else {
                        Spacer(Modifier.height(16.dp))
                        TvActionButton(label = "Back", onClick = onBack)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerAudioPicker(
    player: ExoPlayer,
    currentSummary: String,
    isMuted: Boolean,
    onMutedChange: (Boolean) -> Unit,
    onSelected: () -> Unit,
    onDismiss: () -> Unit
) {
    val audioTracks = buildList {
        player.currentTracks.groups
            .filter { it.type == C.TRACK_TYPE_AUDIO }
            .forEach { group ->
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    add(Triple(group, i, format))
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(620.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF511151A))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "Audio",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Current: $currentSummary",
                    fontSize = 12.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(12.dp))

                SubtitleChoiceButton(
                    label = if (isMuted) "Unmute" else "Mute",
                    selected = isMuted,
                    onClick = { onMutedChange(!isMuted) }
                )

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(audioTracks) { item ->
                        val group = item.first
                        val index = item.second
                        val format = item.third
                        val language = format.language?.uppercase()?.takeIf { it.isNotBlank() } ?: "AUTO"
                        val channels = when (format.channelCount) {
                            8 -> "7.1"
                            6 -> "5.1"
                            2 -> "2.0"
                            1 -> "1.0"
                            else -> if (format.channelCount > 0) "${format.channelCount}ch" else ""
                        }
                        val mime = format.sampleMimeType.orEmpty().lowercase()
                        val codecs = format.codecs.orEmpty().lowercase()
                        val formatName = when {
                            "eac3-joc" in mime || "joc" in codecs -> "Dolby Atmos"
                            "true-hd" in mime || "truehd" in codecs -> "Dolby TrueHD"
                            "eac3" in mime || "ec-3" in codecs -> "Dolby Digital Plus"
                            "ac3" in mime || "ac-3" in codecs -> "Dolby Digital"
                            "dts" in mime && ("hd" in mime || "dts-hd" in codecs) -> "DTS-HD"
                            "dts" in mime -> "DTS"
                            "aac" in mime -> "AAC"
                            else -> format.sampleMimeType
                        }
                        val label = listOfNotNull(
                            format.label,
                            language,
                            formatName,
                            channels.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")

                        SubtitleChoiceButton(
                            label = label,
                            selected = group.isTrackSelected(index),
                            onClick = {
                                player.trackSelectionParameters =
                                    player.trackSelectionParameters
                                        .buildUpon()
                                        .setOverrideForType(
                                            TrackSelectionOverride(group.mediaTrackGroup, index)
                                        )
                                        .build()
                                onSelected()
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                SubtitleChoiceButton(
                    label = "Close",
                    selected = false,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun PlayerPicturePicker(
    currentMode: String,
    currentSummary: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF511151A))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "Picture Quality",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Current: $currentSummary",
                    fontSize = 12.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(12.dp))

                listOf("Auto", "2160p", "1080p", "720p").forEach { mode ->
                    SubtitleChoiceButton(
                        label = mode,
                        selected = currentMode == mode,
                        onClick = { onSelect(mode) }
                    )
                    Spacer(Modifier.height(7.dp))
                }

                SubtitleChoiceButton(
                    label = "Close",
                    selected = false,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun SubtitleOptionChip(
    label: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) CinemaWhite else Color(0xFF252D35))
            .onFocusChanged { focused = it.isFocused }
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
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) CinemaBlack else CinemaWhite
        )
    }
}

@Composable
private fun SubtitleChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    focused -> CinemaWhite
                    selected -> Color(0xFF303944)
                    else -> Color(0xFF1D252D)
                }
            )
            .onFocusChanged { focused = it.isFocused }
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
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = if (selected) "✓ $label" else label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) CinemaBlack else CinemaWhite
        )
    }
}

@Composable
private fun PlayerStatusBadge(label: String) {
    if (label.isBlank() || label == "Detecting" || label == "Auto") return
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0x990A0D11))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaSilver
        )
    }
}

@Composable
private fun PlayerControlButton(
    label: String,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    focused -> CinemaWhite
                    emphasized -> Color(0xE62A323B)
                    else -> Color(0xD9222A32)
                }
            )
            .onFocusChanged { focused = it.isFocused }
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
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) CinemaBlack else CinemaWhite
        )
    }
}

private fun currentPictureSummary(
    player: ExoPlayer,
    qualityMode: String
): String {
    var best: androidx.media3.common.Format? = null

    player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
        .forEach { group ->
            for (i in 0 until group.length) {
                if (group.isTrackSelected(i)) {
                    val format = group.getTrackFormat(i)
                    if (best == null || format.height > (best?.height ?: 0)) {
                        best = format
                    }
                }
            }
        }

    val format = best
    val height = when {
        player.videoSize.height > 0 -> player.videoSize.height
        format?.height != null && format.height > 0 -> format.height
        else -> 0
    }

    val resolution = when {
        height >= 2160 -> "4K"
        height >= 1440 -> "1440p"
        height >= 1080 -> "1080p"
        height >= 720 -> "720p"
        height > 0 -> "${height}p"
        else -> qualityMode
    }

    val mime = format?.sampleMimeType.orEmpty().lowercase()
    val codecs = format?.codecs.orEmpty().lowercase()
    val hdr = when {
        "dolby-vision" in mime || "dvhe" in codecs || "dvh1" in codecs -> "Dolby Vision"
        format?.colorInfo?.colorTransfer == C.COLOR_TRANSFER_ST2084 -> "HDR10"
        format?.colorInfo?.colorTransfer == C.COLOR_TRANSFER_HLG -> "HLG"
        else -> null
    }

    val codec = when {
        "hevc" in mime || "h265" in codecs || "hev1" in codecs || "hvc1" in codecs -> "HEVC"
        "av01" in codecs || "av1" in mime -> "AV1"
        "avc" in mime || "h264" in codecs || "avc1" in codecs -> "H.264"
        "vp9" in mime || "vp09" in codecs -> "VP9"
        else -> null
    }

    return listOfNotNull(resolution, hdr, codec).joinToString(" ")
        .ifBlank { qualityMode }
}

private fun currentAudioSummary(
    player: ExoPlayer,
    muted: Boolean
): String {
    if (muted) return "Muted"

    var selected: androidx.media3.common.Format? = null
    player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
        .forEach { group ->
            for (i in 0 until group.length) {
                if (group.isTrackSelected(i)) {
                    selected = group.getTrackFormat(i)
                    return@forEach
                }
            }
        }

    val format = selected ?: return "Auto"
    val mime = format.sampleMimeType.orEmpty().lowercase()
    val codecs = format.codecs.orEmpty().lowercase()

    val audioType = when {
        "eac3-joc" in mime || "joc" in codecs -> "Dolby Atmos"
        "true-hd" in mime || "truehd" in codecs -> "TrueHD"
        "dts" in mime && ("hd" in mime || "dts-hd" in codecs) -> "DTS-HD"
        "dts" in mime -> "DTS"
        "eac3" in mime || "ec-3" in codecs -> "DD+"
        "ac3" in mime || "ac-3" in codecs -> "DD"
        "aac" in mime -> "AAC"
        "opus" in mime -> "Opus"
        else -> "Audio"
    }

    val channels = when (format.channelCount) {
        8 -> "7.1"
        6 -> "5.1"
        2 -> "2.0"
        1 -> "1.0"
        else -> if (format.channelCount > 0) "${format.channelCount}ch" else null
    }

    return listOfNotNull(audioType, channels).joinToString(" ")
}

private fun selectSubtitleTrack(
    player: ExoPlayer,
    subtitle: AddonSubtitle
) {
    val wantedLabel = subtitle.label.trim()
    val wantedLanguage = normalizeLanguage(subtitle.language)

    val textGroups = player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_TEXT }

    textGroups.forEach { group ->
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val sameLabel = !format.label.isNullOrBlank() &&
                format.label.equals(wantedLabel, ignoreCase = true)
            val sameLanguage = normalizeLanguage(format.language.orEmpty()) == wantedLanguage

            if (sameLabel || (sameLanguage && wantedLabel.isBlank())) {
                player.trackSelectionParameters =
                    player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, i)
                        )
                        .build()
                return
            }
        }
    }

    // Fallback if the side-loaded track has not appeared in currentTracks yet.
    player.trackSelectionParameters =
        player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setPreferredTextLanguages(wantedLanguage)
            .build()
}

private fun currentSubtitleSummary(
    player: ExoPlayer,
    enabled: Boolean
): String {
    if (!enabled) return "Off"

    player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_TEXT && it.isSelected }
        .forEach { group ->
            for (i in 0 until group.length) {
                if (group.isTrackSelected(i)) {
                    val format = group.getTrackFormat(i)
                    return format.label
                        ?: format.language?.uppercase()
                        ?: "On"
                }
            }
        }

    return "On"
}

private fun applyVideoQuality(player: ExoPlayer, mode: String) {
    val builder = player.trackSelectionParameters.buildUpon()
    when (mode) {
        "2160p" -> builder.setMaxVideoSize(3840, 2160)
        "1080p" -> builder.setMaxVideoSize(1920, 1080)
        "720p" -> builder.setMaxVideoSize(1280, 720)
        else -> builder.setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
    }
    player.trackSelectionParameters = builder.build()
}

private fun formatPlayerTime(valueMs: Long): String {
    val totalSeconds = (valueMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

private fun subtitleMimeType(url: String): String =
    when {
        url.substringBefore("?").endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
        url.substringBefore("?").endsWith(".ttml", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }

private fun normalizeLanguage(language: String): String =
    when (language.lowercase()) {
        "ara", "arabic" -> "ar"
        "eng", "english" -> "en"
        "fra", "fre", "french" -> "fr"
        else -> language.take(3)
    }

@Composable
private fun TvActionButton(
    label: String,
    emphasized: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    focused -> CinemaWhite
                    emphasized -> Color(0xFFD7DCE2)
                    else -> Color(0xFF222A32)
                }
            )
            .onFocusChanged { focused = it.isFocused }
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
            .then(if (compact) Modifier.width(110.dp) else Modifier)
            .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused || emphasized) CinemaBlack else CinemaSilver
        )
    }
}

private fun youtubeKey(url: String): String? {
    val marker = "v="
    return when {
        "youtu.be/" in url -> url.substringAfter("youtu.be/").substringBefore("?").takeIf { it.isNotBlank() }
        marker in url -> url.substringAfter(marker).substringBefore("&").takeIf { it.isNotBlank() }
        "/embed/" in url -> url.substringAfter("/embed/").substringBefore("?").takeIf { it.isNotBlank() }
        else -> null
    }
}
