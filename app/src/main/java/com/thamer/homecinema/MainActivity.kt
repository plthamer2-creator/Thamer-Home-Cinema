package com.thamer.homecinema

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.thamer.homecinema.ui.theme.CinemaAccent
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaFocus
import com.thamer.homecinema.ui.theme.CinemaGraphite
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import com.thamer.homecinema.ui.theme.ThamerHomeCinemaTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThamerHomeCinemaTheme {
                ThamerHomeCinemaApp()
            }
        }
    }
}

private enum class Destination(val label: String) {
    Home("Home"),
    Movies("Movies"),
    TvShows("TV Shows"),
    MyList("My List"),
    Search("Search"),
    Settings("Settings")
}

private data class MediaCard(
    val title: String,
    val meta: String,
    val tag: String
)

private data class MediaRow(
    val title: String,
    val items: List<MediaCard>
)

@Composable
private fun ThamerHomeCinemaApp() {
    var selectedDestination by remember { mutableStateOf(Destination.Home) }

    val rows = remember {
        listOf(
            MediaRow(
                "Continue Watching",
                listOf(
                    MediaCard("The Last Horizon", "47 min left", "4K"),
                    MediaCard("Black Signal", "S1 • E6", "HDR"),
                    MediaCard("Northline", "1h 18 min left", "ATMOS")
                )
            ),
            MediaRow(
                "Trending Movies",
                listOf(
                    MediaCard("Silent Orbit", "2026 • 2h 08m", "DV"),
                    MediaCard("The Crossing", "2025 • 1h 54m", "4K"),
                    MediaCard("Atlas Night", "2026 • 2h 16m", "HDR"),
                    MediaCard("Afterlight", "2025 • 1h 47m", "4K")
                )
            ),
            MediaRow(
                "TV Shows",
                listOf(
                    MediaCard("Seven Rooms", "Drama • 8 Episodes", "4K"),
                    MediaCard("The Fourth City", "Thriller • 10 Episodes", "HDR"),
                    MediaCard("Signal House", "Mystery • 6 Episodes", "DV"),
                    MediaCard("Zero Hour", "Action • 12 Episodes", "ATMOS")
                )
            ),
            MediaRow(
                "My List",
                listOf(
                    MediaCard("Cold Meridian", "2024 • Movie", "4K"),
                    MediaCard("The Archive", "Series", "HDR"),
                    MediaCard("Nocturne", "2025 • Movie", "DV")
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0f to CinemaBlack,
                    0.58f to Color(0xFF0B0F14),
                    1f to Color(0xFF111820)
                )
            )
    ) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                selected = selectedDestination,
                onSelected = { selectedDestination = it }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 28.dp, end = 44.dp, top = 36.dp)
            ) {
                HeroHeader(selectedDestination)
                Spacer(Modifier.height(24.dp))

                if (selectedDestination == Destination.Home) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        items(rows) { row ->
                            MediaShelf(row)
                        }
                        item { Spacer(Modifier.height(48.dp)) }
                    }
                } else {
                    PlaceholderScreen(selectedDestination)
                }
            }
        }
    }
}

@Composable
private fun NavigationRail(
    selected: Destination,
    onSelected: (Destination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(188.dp)
            .fillMaxHeight()
            .background(Color(0xB307090C))
            .padding(horizontal = 18.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "T",
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
            color = CinemaSilver
        )
        Text(
            text = "THAMER",
            fontSize = 18.sp,
            letterSpacing = 4.sp,
            color = CinemaSilver
        )
        Text(
            text = "HOME CINEMA",
            fontSize = 9.sp,
            letterSpacing = 2.sp,
            color = CinemaMuted
        )

        Spacer(Modifier.height(44.dp))

        Destination.entries.forEach { item ->
            RailItem(
                label = item.label,
                selected = selected == item,
                onClick = { onSelected(item) }
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.035f else 1f, label = "railScale")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    focused -> Color(0xFF2A323B)
                    selected -> Color(0xFF1C232B)
                    else -> Color.Transparent
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected || focused) CinemaWhite else CinemaMuted
        )
    }
}

@Composable
private fun HeroHeader(destination: Destination) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(198.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF161D25),
                        Color(0xFF0D1218),
                        Color(0xFF080B0F)
                    )
                )
            )
            .padding(horizontal = 34.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = if (destination == Destination.Home) "THAMER HOME CINEMA" else destination.label.uppercase(),
            fontSize = 12.sp,
            letterSpacing = 4.sp,
            color = CinemaMuted
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (destination == Destination.Home) "Your cinema. Your way." else destination.label,
            fontSize = 34.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (destination == Destination.Home)
                "A lightweight Android TV experience built for premium picture, sound and simple remote control."
            else
                "This section is ready for its data provider and account integrations.",
            fontSize = 15.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun MediaShelf(row: MediaRow) {
    Column {
        Text(
            text = row.title,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(row.items) { item ->
                PosterCard(item)
            }
        }
    }
}

@Composable
private fun PosterCard(item: MediaCard) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.07f else 1f, label = "posterScale")

    Column(
        modifier = Modifier
            .width(190.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (focused) {
                        Brush.linearGradient(listOf(CinemaFocus, CinemaFocus))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF26313C),
                                CinemaGraphite
                            )
                        )
                    }
                )
        ) {
            Text(
                text = item.tag,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (focused) CinemaBlack else CinemaSilver
            )
        }

        Spacer(Modifier.height(9.dp))

        Text(
            text = item.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Text(
            text = item.meta,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 12.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun PlaceholderScreen(destination: Destination) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 28.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column {
            Text(
                text = destination.label,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Next: connect metadata, streaming providers and account services.",
                fontSize = 15.sp,
                color = CinemaMuted
            )
        }
    }
}
