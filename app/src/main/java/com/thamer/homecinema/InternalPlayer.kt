package com.thamer.homecinema

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Text
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaWhite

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
fun PlaybackShellScreen(
    title: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Player is ready. A playback provider or direct media source still needs to be connected.",
                fontSize = 15.sp,
                color = CinemaMuted
            )
        }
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
