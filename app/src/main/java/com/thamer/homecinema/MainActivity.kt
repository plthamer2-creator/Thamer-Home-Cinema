package com.thamer.homecinema

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaFocus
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
    val badge: String,
    val accent: Color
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
                    MediaCard("The Last Horizon", "47 min left", "4K", Color(0xFF24313A)),
                    MediaCard("Black Signal", "S1 • E6", "HDR", Color(0xFF2B2835)),
                    MediaCard("Northline", "1h 18 min left", "ATMOS", Color(0xFF1E3030)),
                    MediaCard("The Archive", "32 min left", "DV", Color(0xFF30282A))
                )
            ),
            MediaRow(
                "Trending Movies",
                listOf(
                    MediaCard("Silent Orbit", "2026 • 2h 08m", "DV", Color(0xFF2A303B)),
                    MediaCard("The Crossing", "2025 • 1h 54m", "4K", Color(0xFF31302A)),
                    MediaCard("Atlas Night", "2026 • 2h 16m", "HDR", Color(0xFF252D37)),
                    MediaCard("Afterlight", "2025 • 1h 47m", "4K", Color(0xFF342B2B)),
                    MediaCard("Cold Meridian", "2024 • 2h 01m", "ATMOS", Color(0xFF253431))
                )
            ),
            MediaRow(
                "TV Shows",
                listOf(
                    MediaCard("Seven Rooms", "Drama • 8 Episodes", "4K", Color(0xFF2C2F38)),
                    MediaCard("The Fourth City", "Thriller • 10 Episodes", "HDR", Color(0xFF27343A)),
                    MediaCard("Signal House", "Mystery • 6 Episodes", "DV", Color(0xFF302A36)),
                    MediaCard("Zero Hour", "Action • 12 Episodes", "ATMOS", Color(0xFF303029)),
                    MediaCard("Nocturne", "Drama • 7 Episodes", "4K", Color(0xFF2D2830))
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
                    0.62f to Color(0xFF0B0F14),
                    1f to Color(0xFF10151B)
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
                    .padding(start = 34.dp, end = 44.dp, top = 26.dp)
            ) {
                HeroHeader(selectedDestination)
                Spacer(Modifier.height(22.dp))

                if (selectedDestination == Destination.Home) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(30.dp)
                    ) {
                        items(rows) { row -> MediaShelf(row) }
                        item { Spacer(Modifier.height(56.dp)) }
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
            .width(150.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEE07090C), Color(0xD907090C))
                )
            )
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text("T", fontSize = 42.sp, fontWeight = FontWeight.Light, color = CinemaSilver)
        Text("THAMER", fontSize = 15.sp, letterSpacing = 3.sp, color = CinemaSilver)
        Text("HOME CINEMA", fontSize = 8.sp, letterSpacing = 1.6.sp, color = CinemaMuted)

        Spacer(Modifier.height(42.dp))

        Destination.entries.forEach { item ->
            RailItem(
                label = item.label,
                selected = selected == item,
                onClick = { onSelected(item) }
            )
            Spacer(Modifier.height(6.dp))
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
    val scale by animateFloatAsState(if (focused) 1.04f else 1f, label = "railScale")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    focused -> Color(0xFFE3E7EA)
                    selected -> Color(0xFF151B21)
                    else -> Color.Transparent
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (focused) CinemaBlack else if (selected) CinemaWhite else CinemaMuted
        )
    }
}

@Composable
private fun HeroHeader(destination: Destination) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF080B0F))
    ) {
        Image(
            painter = painterResource(id = R.drawable.thamer_cinema_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xF20A0D11),
                        0.42f to Color(0xD90A0D11),
                        0.62f to Color(0x7A0A0D11),
                        0.82f to Color(0x220A0D11),
                        1f to Color(0x080A0D11)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(430.dp)
                .padding(start = 34.dp, bottom = 28.dp)
        ) {
            Text(
                text = if (destination == Destination.Home) "THAMER HOME CINEMA" else destination.label.uppercase(),
                fontSize = 11.sp,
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
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (destination == Destination.Home)
                    "Premium picture. Powerful sound. Simple control."
                else
                    "Ready for metadata, account and provider integrations.",
                fontSize = 14.sp,
                color = CinemaMuted
            )
            if (destination == Destination.Home) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip("4K")
                    HeroChip("HDR")
                    HeroChip("Dolby Vision")
                    HeroChip("Atmos")
                }
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x991A2026))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CinemaSilver)
    }
}

@Composable
private fun MediaShelf(row: MediaRow) {
    Column {
        Text(
            text = row.title,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(row.items) { item -> PosterCard(item) }
        }
    }
}

@Composable
private fun PosterCard(item: MediaCard) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.075f else 1f, label = "posterScale")

    Column(
        modifier = Modifier
            .width(156.dp)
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
                .height(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (focused) CinemaFocus else item.accent,
                            Color(0xFF11161B)
                        )
                    )
                )
        ) {
            Text(
                text = item.title.take(1),
                modifier = Modifier.align(Alignment.Center),
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                color = if (focused) CinemaBlack else Color(0x66FFFFFF)
            )
            Text(
                text = item.badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaSilver
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Text(
            text = item.meta,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.sp,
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
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "This section is prepared for the next development phase.",
                fontSize = 15.sp,
                color = CinemaMuted
            )
        }
    }
}
