package com.thamer.homecinema

import android.content.Intent
import android.net.Uri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.thamer.homecinema.ui.theme.CinemaBlack
import com.thamer.homecinema.ui.theme.CinemaFocus
import com.thamer.homecinema.ui.theme.CinemaMuted
import com.thamer.homecinema.ui.theme.CinemaSilver
import com.thamer.homecinema.ui.theme.CinemaWhite
import com.thamer.homecinema.ui.theme.ThamerHomeCinemaTheme
import java.util.Locale
import kotlinx.coroutines.delay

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
    val accent: Color,
    val year: String = "2026",
    val runtime: String = "2h 08m",
    val rating: String = "8.4",
    val genres: String = "Drama • Thriller",
    val overview: String = "A cinematic story prepared as sample content for the Thamer Home Cinema interface.",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val tmdbId: Int? = null,
    val mediaType: String = "movie"
)

private data class MediaRow(
    val title: String,
    val items: List<MediaCard>
)

private fun TmdbMedia.toMediaCard(): MediaCard {
    val year = releaseDate.take(4).ifBlank { "—" }
    val score = String.format(Locale.US, "%.1f", rating)
    val colorSeed = (id * 37) and 0xFFFFFF
    val accent = Color(0xFF000000 or (colorSeed.toLong() and 0x00FFFFFF))
    return MediaCard(
        title = title,
        meta = "$year • TMDb $score",
        badge = "TMDb $score",
        accent = accent,
        year = year,
        rating = score,
        genres = if (mediaType == "tv") "TV Series" else "Movie",
        overview = overview.ifBlank { "No overview is currently available." },
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        tmdbId = id,
        mediaType = mediaType
    )
}

@Composable
private fun ThamerHomeCinemaApp() {
    var selectedDestination by remember { mutableStateOf(Destination.Home) }
    var selectedMedia by remember { mutableStateOf<MediaCard?>(null) }
    var myList by remember { mutableStateOf(listOf<MediaCard>()) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(listOf<MediaCard>()) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogError by remember { mutableStateOf<String?>(null) }

    val continueWatching = remember {
        MediaRow(
            "Continue Watching",
            listOf(
                MediaCard("The Last Horizon", "47 min left", "4K", Color(0xFF24313A)),
                MediaCard("Black Signal", "S1 • E6", "HDR", Color(0xFF2B2835)),
                MediaCard("Northline", "1h 18 min left", "ATMOS", Color(0xFF1E3030)),
                MediaCard("The Archive", "32 min left", "DV", Color(0xFF30282A))
            )
        )
    }

    var rows by remember {
        mutableStateOf(
            listOf(
                continueWatching,
                MediaRow("Trending Movies", emptyList()),
                MediaRow("Popular Movies", emptyList()),
                MediaRow("Trending TV Shows", emptyList()),
                MediaRow("Popular TV Shows", emptyList())
            )
        )
    }

    LaunchedEffect(Unit) {
        val token = BuildConfig.TMDB_READ_TOKEN
        catalogLoading = true
        catalogError = null

        if (token.isBlank()) {
            catalogLoading = false
            catalogError = "TMDb token is missing. Check local.properties and rebuild the app."
        } else {
            val trending = runCatching {
                TmdbService.trendingMovies(token).map { it.toMediaCard() }
            }.getOrDefault(emptyList())

            val popular = runCatching {
                TmdbService.popularMovies(token).map { it.toMediaCard() }
            }.getOrDefault(emptyList())

            val tv = runCatching {
                TmdbService.trendingTv(token).map { it.toMediaCard() }
            }.getOrDefault(emptyList())

            val popularTv = runCatching {
                TmdbService.popularTv(token).map { it.toMediaCard() }
            }.getOrDefault(emptyList())

            rows = listOf(
                continueWatching,
                MediaRow("Trending Movies", trending),
                MediaRow("Popular Movies", popular),
                MediaRow("Trending TV Shows", tv),
                MediaRow("Popular TV Shows", popularTv)
            )

            catalogLoading = false
            if (trending.isEmpty() && popular.isEmpty() && tv.isEmpty() && popularTv.isEmpty()) {
                val diagnostic = TmdbService.diagnose(token)
                catalogError = buildString {
                    append("TMDb connection failed")
                    diagnostic.statusCode?.let { append(" — HTTP ").append(it) }
                    append(". ")
                    append(diagnostic.message)
                    append(" [")
                    append(diagnostic.authMode)
                    append(", credential length ")
                    append(diagnostic.tokenLength)
                    append("]")
                }
            }
        }
    }

    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.length < 2) {
            searchResults = emptyList()
        } else {
            delay(350)
            searchResults = TmdbService
                .searchMulti(BuildConfig.TMDB_READ_TOKEN, query)
                .map { it.toMediaCard() }
        }
    }

    /*
        Legacy sample rows kept below only as reference during early prototyping.
    */
    val sampleRows = remember {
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

    BackHandler(enabled = selectedMedia != null) {
        selectedMedia = null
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
        if (selectedMedia != null) {
            val currentMedia = selectedMedia!!
            val isInMyList = myList.any {
                (it.tmdbId != null && it.tmdbId == currentMedia.tmdbId && it.mediaType == currentMedia.mediaType) ||
                    (it.tmdbId == null && currentMedia.tmdbId == null && it.title == currentMedia.title)
            }
            MovieDetailsScreen(
                media = currentMedia,
                isInMyList = isInMyList,
                onToggleMyList = {
                    myList = if (isInMyList) {
                        myList.filterNot {
                            (it.tmdbId != null && it.tmdbId == currentMedia.tmdbId && it.mediaType == currentMedia.mediaType) ||
                                (it.tmdbId == null && currentMedia.tmdbId == null && it.title == currentMedia.title)
                        }
                    } else {
                        myList + currentMedia
                    }
                },
                onBack = { selectedMedia = null }
            )
        } else {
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

                    when (selectedDestination) {
                        Destination.Home,
                        Destination.Movies,
                        Destination.TvShows -> {
                            val visibleRows = when (selectedDestination) {
                                Destination.Home -> rows
                                Destination.Movies -> rows.filter {
                                    it.title == "Trending Movies" || it.title == "Popular Movies"
                                }
                                Destination.TvShows -> rows.filter {
                                    it.title == "Trending TV Shows" || it.title == "Popular TV Shows"
                                }
                                else -> emptyList()
                            }

                            val hasCatalogItems = visibleRows.any { it.items.isNotEmpty() }

                            if (catalogLoading && !hasCatalogItems) {
                                CatalogStatus(
                                    title = "Loading TMDb catalog...",
                                    detail = "Fetching movies and TV metadata."
                                )
                            } else if (!hasCatalogItems && catalogError != null) {
                                CatalogStatus(
                                    title = "Catalog unavailable",
                                    detail = catalogError ?: "Unknown error"
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(30.dp)
                                ) {
                                    items(visibleRows.filter { it.items.isNotEmpty() }) { row ->
                                        MediaShelf(
                                            row = row,
                                            onMediaClick = { selectedMedia = it }
                                        )
                                    }
                                    item { Spacer(Modifier.height(56.dp)) }
                                }
                            }
                        }

                        Destination.MyList -> {
                            if (myList.isEmpty()) {
                                EmptyMyListScreen()
                            } else {
                                MediaShelf(
                                    row = MediaRow("My List", myList),
                                    onMediaClick = { selectedMedia = it }
                                )
                            }
                        }

                        Destination.Search -> {
                            SearchScreen(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                results = searchResults,
                                onMediaClick = { selectedMedia = it }
                            )
                        }

                        Destination.Settings -> PlaceholderScreen(selectedDestination)
                    }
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
                    when (destination) {
                        Destination.Movies -> "Trending and popular movies from TMDb."
                        Destination.TvShows -> "Trending and popular TV shows from TMDb."
                        Destination.MyList -> "Your saved titles will appear here."
                        Destination.Search -> "Search movies and TV shows."
                        Destination.Settings -> "Playback, account and provider settings."
                        else -> ""
                    },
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
private fun MediaShelf(
    row: MediaRow,
    onMediaClick: (MediaCard) -> Unit
) {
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
            items(row.items) { item ->
                PosterCard(
                    item = item,
                    onClick = { onMediaClick(item) }
                )
            }
        }
    }
}

@Composable
private fun PosterCard(
    item: MediaCard,
    onClick: () -> Unit
) {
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
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = item.title.take(1),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Light,
                    color = if (focused) CinemaBlack else Color(0x66FFFFFF)
                )
            }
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
private fun MovieDetailsScreen(
    media: MediaCard,
    isInMyList: Boolean,
    onToggleMyList: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var trailerUrl by remember(media.tmdbId, media.mediaType) { mutableStateOf<String?>(null) }
    var trailerLoading by remember(media.tmdbId, media.mediaType) { mutableStateOf(media.tmdbId != null) }
    var omdbRatings by remember(media.title, media.year, media.mediaType) { mutableStateOf<OmdbRatings?>(null) }
    var omdbStatus by remember(media.title, media.year, media.mediaType) { mutableStateOf<String?>(null) }

    LaunchedEffect(media.tmdbId, media.mediaType) {
        val id = media.tmdbId
        trailerUrl = if (id != null) {
            TmdbService.trailerUrl(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = media.mediaType,
                id = id
            )
        } else {
            null
        }
        trailerLoading = false
    }

    LaunchedEffect(media.tmdbId, media.title, media.year, media.mediaType) {
        omdbStatus = "Loading OMDb..."

        val imdbId = media.tmdbId?.let { id ->
            TmdbService.imdbId(
                token = BuildConfig.TMDB_READ_TOKEN,
                mediaType = media.mediaType,
                id = id
            )
        }

        omdbRatings = if (!imdbId.isNullOrBlank()) {
            OmdbService.ratingsByImdbId(
                apiKey = BuildConfig.OMDB_API_KEY,
                imdbId = imdbId
            )
        } else {
            OmdbService.ratings(
                apiKey = BuildConfig.OMDB_API_KEY,
                title = media.title,
                year = media.year,
                mediaType = media.mediaType
            )
        }

        if (omdbRatings != null) {
            omdbStatus = null
        } else {
            val d = OmdbService.diagnose(BuildConfig.OMDB_API_KEY)
            omdbStatus = "OMDb: " + d.message + " | key length=" + d.keyLength
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090C))
    ) {
        if (media.backdropUrl != null) {
            AsyncImage(
                model = media.backdropUrl,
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

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 56.dp, vertical = 42.dp)
        ) {
        Box(
            modifier = Modifier
                .width(270.dp)
                .height(380.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(media.accent, Color(0xFF101419))
                    )
                )
        ) {
            if (media.posterUrl != null) {
                AsyncImage(
                    model = media.posterUrl,
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = media.title.take(1),
                    modifier = Modifier.align(Alignment.Center),
                    fontSize = 92.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0x66FFFFFF)
                )
            }
            Text(
                text = media.badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaSilver
            )
        }

        Spacer(Modifier.width(46.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = media.title,
                fontSize = 42.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(media.year, fontSize = 14.sp, color = CinemaMuted)
                omdbRatings?.runtime?.let {
                    Text(it, fontSize = 14.sp, color = CinemaMuted)
                }
                Text("TMDb ${media.rating}", fontSize = 14.sp, color = CinemaSilver)
                omdbRatings?.imdbRating?.let {
                    Text("IMDb $it", fontSize = 14.sp, color = CinemaSilver)
                }
                omdbRatings?.rottenTomatoes?.let {
                    Text("Rotten Tomatoes $it", fontSize = 14.sp, color = CinemaSilver)
                }
            }

            omdbStatus?.let { statusText ->
                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    color = CinemaMuted
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = media.genres,
                    fontSize = 15.sp,
                    color = CinemaSilver
                )
                omdbRatings?.rated?.let {
                    Text(
                        text = it,
                        fontSize = 15.sp,
                        color = CinemaMuted
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = media.overview,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                color = CinemaMuted,
                modifier = Modifier.width(620.dp)
            )

            Spacer(Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DetailsButton(
                    label = "Play",
                    emphasized = true,
                    onClick = { }
                )
                DetailsButton(
                    label = if (trailerLoading) "Trailer..." else "Trailer",
                    emphasized = false,
                    enabled = trailerUrl != null && !trailerLoading,
                    onClick = {
                        trailerUrl?.let { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                )
                            }
                        }
                    }
                )
                DetailsButton(
                    label = if (isInMyList) "Remove from My List" else "Add to My List",
                    emphasized = false,
                    onClick = onToggleMyList
                )
                DetailsButton(
                    label = "Back",
                    emphasized = false,
                    onClick = onBack
                )
            }
        }
    }
    }
}

@Composable
private fun DetailsButton(
    label: String,
    emphasized: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    !enabled -> Color(0xFF171C22)
                    focused -> CinemaWhite
                    emphasized -> Color(0xFFD7DCE2)
                    else -> Color(0xFF222A32)
                }
            )
            .onFocusChanged { focused = enabled && it.isFocused }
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
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> Color(0xFF68717A)
                focused || emphasized -> CinemaBlack
                else -> CinemaWhite
            }
        )
    }
}

@Composable
private fun CatalogStatus(
    title: String,
    detail: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = detail,
            fontSize = 14.sp,
            color = CinemaMuted
        )
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<MediaCard>,
    onMediaClick: (MediaCard) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 6.dp)
    ) {
        Text(
            text = "Search",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF171D24))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = CinemaWhite,
                    fontSize = 18.sp
                ),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search movies and TV shows...",
                            fontSize = 18.sp,
                            color = CinemaMuted
                        )
                    }
                    inner()
                }
            )
        }

        Spacer(Modifier.height(24.dp))

        if (query.trim().length < 2) {
            Text(
                text = "Type at least 2 characters.",
                fontSize = 14.sp,
                color = CinemaMuted
            )
        } else if (results.isEmpty()) {
            Text(
                text = "No results yet.",
                fontSize = 14.sp,
                color = CinemaMuted
            )
        } else {
            MediaShelf(
                row = MediaRow("Results", results),
                onMediaClick = onMediaClick
            )
        }
    }
}

@Composable
private fun EmptyMyListScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp)
    ) {
        Text(
            text = "My List",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Open any movie or TV show and choose Add to My List.",
            fontSize = 15.sp,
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
