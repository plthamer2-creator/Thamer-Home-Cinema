package com.thamer.homecinema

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite

@Composable
fun EpisodeBrowserScreen(
    seriesTitle: String,
    backdropUrl: String?,
    tvId: Int,
    onEpisodeSelected: (seasonNumber: Int, episode: TmdbEpisode) -> Unit,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val savedProgress = remember(tvId) {
        AppStorage.loadContinueWatching(context)
            .filter { it.tmdbId == tvId && it.mediaType == "tv" }
            .associateBy { (it.seasonNumber ?: -1) to (it.episodeNumber ?: -1) }
    }
    val watchedEpisodes = remember(tvId) {
        WatchHistoryStorage.watchedForSeries(context, tvId)
    }

    var seasons by remember(tvId) { mutableStateOf<List<TmdbSeason>>(emptyList()) }
    var selectedSeason by remember(tvId) { mutableStateOf<TmdbSeason?>(null) }
    var episodes by remember(tvId) { mutableStateOf<List<TmdbEpisode>>(emptyList()) }
    var loadingSeasons by remember(tvId) { mutableStateOf(true) }
    var loadingEpisodes by remember(tvId) { mutableStateOf(false) }

    LaunchedEffect(tvId) {
        loadingSeasons = true
        seasons = TvMetadataService.seasons(BuildConfig.TMDB_READ_TOKEN, tvId)
        val activeSeason = savedProgress.keys
            .map { it.first }
            .firstOrNull { it >= 0 }
        selectedSeason = seasons.firstOrNull { it.seasonNumber == activeSeason }
            ?: seasons.firstOrNull { it.seasonNumber > 0 }
            ?: seasons.firstOrNull()
        loadingSeasons = false
    }

    LaunchedEffect(selectedSeason?.seasonNumber) {
        val season = selectedSeason ?: return@LaunchedEffect
        loadingEpisodes = true
        episodes = TvMetadataService.episodes(
            BuildConfig.TMDB_READ_TOKEN,
            tvId,
            season.seasonNumber
        )
        loadingEpisodes = false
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
                        0.50f to Color(0xE607090C),
                        1f to Color(0x8A07090C)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 58.dp, vertical = 44.dp)
        ) {
            Text(
                text = seriesTitle,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Seasons & Episodes",
                fontSize = 16.sp,
                color = CinemaMuted
            )

            Spacer(Modifier.height(22.dp))

            if (loadingSeasons) {
                Text("Loading seasons...", fontSize = 14.sp, color = CinemaMuted)
                return@Column
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(seasons) { season ->
                    SeasonChip(
                        season = season,
                        selected = selectedSeason?.seasonNumber == season.seasonNumber,
                        onClick = { selectedSeason = season }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            if (loadingEpisodes) {
                Text("Loading episodes...", fontSize = 14.sp, color = CinemaMuted)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(episodes) { episode ->
                        EpisodeRow(
                            seasonNumber = selectedSeason?.seasonNumber ?: 1,
                            episode = episode,
                            progressPercent = savedProgress[
                                (selectedSeason?.seasonNumber ?: 1) to episode.episodeNumber
                            ]?.progressPercent ?: 0,
                            watched = ((selectedSeason?.seasonNumber ?: 1) to episode.episodeNumber) in watchedEpisodes,
                            onClick = {
                                onEpisodeSelected(
                                    selectedSeason?.seasonNumber ?: 1,
                                    episode
                                )
                            }
                        )
                    }
                    item { Spacer(Modifier.height(40.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SeasonChip(
    season: TmdbSeason,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    focused -> CinemaWhite
                    selected -> Color(0xFF303944)
                    else -> Color(0xCC1B232C)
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
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = if (season.seasonNumber == 0) "Specials" else "Season ${season.seasonNumber}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) CinemaBlack else if (selected) CinemaWhite else CinemaSilver
        )
    }
}

@Composable
private fun EpisodeRow(
    seasonNumber: Int,
    episode: TmdbEpisode,
    progressPercent: Int,
    watched: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) Color(0xE6D7DCE2) else Color(0xCC151C23))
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
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(160.dp)
                .height(90.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF202830))
        ) {
            if (episode.stillUrl != null) {
                AsyncImage(
                    model = episode.stillUrl,
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (watched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "✓",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaBlack
                    )
                }
            }

            if (!watched && progressPercent in 1..99) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color(0x77000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressPercent / 100f)
                            .height(5.dp)
                            .background(CinemaWhite)
                    )
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "S${seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')} · ${episode.name}",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) CinemaBlack else CinemaWhite
            )

            Spacer(Modifier.height(5.dp))

            val details = buildList {
                episode.runtime?.let { add("$it min") }
                episode.airDate?.let { add(it) }
            }.joinToString("  •  ")

            if (details.isNotBlank()) {
                Text(
                    text = details,
                    fontSize = 12.sp,
                    color = if (focused) Color(0xFF49515A) else CinemaMuted
                )
            }

            if (watched) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "✓ Watched",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (focused) Color(0xFF313841) else CinemaSilver
                )
            } else if (progressPercent > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Resume · $progressPercent%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) Color(0xFF313841) else CinemaSilver
                )
            }

            if (episode.overview.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = episode.overview,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    color = if (focused) Color(0xFF49515A) else CinemaMuted
                )
            }
        }
    }
}
