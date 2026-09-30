package com.thamer.homecinema

import android.annotation.SuppressLint
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Text
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InternalTrailerScreen(
    title: String,
    trailerUrl: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val key = youtubeKey(trailerUrl)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (key != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        loadUrl(
                            "https://www.youtube.com/embed/$key" +
                                "?autoplay=1&controls=1&rel=0&modestbranding=1"
                        )
                    }
                }
            )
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
}

@Composable
fun SourceSelectionScreen(
    title: String,
    providers: TmdbWatchProviders?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBlack)
            .padding(64.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
        ) {
            Text(
                text = title,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Choose a legal playback source",
                fontSize = 16.sp,
                color = CinemaMuted
            )

            Spacer(Modifier.height(28.dp))

            if (providers?.providers.isNullOrEmpty()) {
                Text(
                    text = "No streaming provider is currently listed for Saudi Arabia.",
                    fontSize = 15.sp,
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

            Spacer(Modifier.height(20.dp))

            providers?.link?.let { link ->
                TvActionButton(
                    label = "Open watch options",
                    emphasized = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                        }
                    }
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Media3 / ExoPlayer is ready for direct HLS, DASH or MP4 playback when a licensed stream URL is connected.",
                fontSize = 13.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )

            Spacer(Modifier.height(28.dp))

            TvActionButton(
                label = "Back",
                onClick = onBack
            )
        }
    }
}

@Composable
fun Media3PlayerScreen(
    title: String,
    mediaUrl: String,
    startPositionMs: Long = 0L,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(mediaUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(mediaUrl))
            prepare()
            if (startPositionMs > 0L) seekTo(startPositionMs)
            playWhenReady = true
        }
    }

    BackHandler {
        val duration = player.duration.coerceAtLeast(0L)
        onProgress(player.currentPosition.coerceAtLeast(0L), duration)
        onBack()
    }

    LaunchedEffect(player) {
        while (true) {
            delay(5000)
            val duration = player.duration
            if (duration > 0L) {
                onProgress(player.currentPosition.coerceAtLeast(0L), duration)
            }
        }
    }

    DisposableEffect(player) {
        onDispose {
            val duration = player.duration.coerceAtLeast(0L)
            onProgress(player.currentPosition.coerceAtLeast(0L), duration)
            player.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = true
                    this.player = player
                    keepScreenOn = true
                }
            },
            update = { it.player = player }
        )

        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(22.dp)
        )
    }
}

@Composable
private fun TvActionButton(
    label: String,
    emphasized: Boolean = false,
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
            .onKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyUp &&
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
            .padding(horizontal = 20.dp, vertical = 12.dp)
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
