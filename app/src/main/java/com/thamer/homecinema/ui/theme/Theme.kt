package com.thamer.homecinema.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ThamerHomeCinemaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = CinemaSilver,
            onPrimary = CinemaBlack,
            secondary = CinemaAccent,
            onSecondary = CinemaWhite,
            background = CinemaBlack,
            onBackground = CinemaWhite,
            surface = CinemaGraphite,
            onSurface = CinemaWhite,
            surfaceVariant = CinemaPanel,
            onSurfaceVariant = CinemaMuted
        ),
        typography = Typography,
        content = content
    )
}
