from pathlib import Path
import re

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
p = path.read_text(encoding='utf-8')

# Imports for the custom cinematic artwork and premium borders.
if 'import androidx.compose.foundation.Canvas' not in p:
    p = p.replace('import androidx.compose.foundation.Image\n', 'import androidx.compose.foundation.Image\nimport androidx.compose.foundation.Canvas\n', 1)
if 'import androidx.compose.foundation.border' not in p:
    p = p.replace('import androidx.compose.foundation.background\n', 'import androidx.compose.foundation.background\nimport androidx.compose.foundation.border\n', 1)
if 'import androidx.compose.ui.geometry.Offset' not in p:
    p = p.replace('import androidx.compose.ui.graphics.Brush\n', 'import androidx.compose.ui.geometry.Offset\nimport androidx.compose.ui.graphics.Brush\n', 1)
if 'import androidx.compose.ui.graphics.Path' not in p:
    p = p.replace('import androidx.compose.ui.graphics.Color\n', 'import androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.graphics.Path\n', 1)
if 'import androidx.compose.ui.text.font.FontFamily' not in p:
    p = p.replace('import androidx.compose.ui.text.font.FontWeight\n', 'import androidx.compose.ui.text.font.FontWeight\nimport androidx.compose.ui.text.font.FontFamily\n', 1)

# Deeper blue-black application backdrop.
p = p.replace(
'''Brush.horizontalGradient(
                    0f to Color(0xFF030507),
                    0.42f to Color(0xFF071019),
                    0.72f to Color(0xFF0A1118),
                    1f to Color(0xFF05070A)
                )''',
'''Brush.horizontalGradient(
                    0f to Color(0xFF02070D),
                    0.20f to Color(0xFF06131F),
                    0.48f to Color(0xFF07111B),
                    0.78f to Color(0xFF081522),
                    1f to Color(0xFF02070C)
                )''',
1)

nav_pattern = re.compile(r'''@Composable\nprivate fun NavigationRail\(.*?\n\}\n\n@Composable\nprivate fun RailItem''', re.S)
nav = r'''@Composable
private fun NavigationRail(
    selected: Destination,
    onSelected: (Destination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(210.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071421),
                        Color(0xFF030A11),
                        Color(0xFF071827)
                    )
                )
            )
            .padding(horizontal = 15.dp, vertical = 17.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.dp, Color(0x774A87B6), RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF163451), Color(0xFF07111B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "T",
                    fontFamily = FontFamily.Serif,
                    fontSize = 39.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFFE5F2FF)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "THAMER",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp,
                    color = CinemaWhite
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "HOME CINEMA",
                    fontSize = 7.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFF91A5B8)
                )
            }
        }

        Spacer(Modifier.height(19.dp))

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
private fun RailItem'''
p, n = nav_pattern.subn(nav, p, count=1)
if n != 1:
    raise SystemExit('NavigationRail block not found')

rail_pattern = re.compile(r'''@Composable\nprivate fun RailItem\(.*?\n\}\n\n@Composable\nprivate fun HeroHeader''', re.S)
rail = r'''@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = selected || focused
    val scale by animateFloatAsState(if (focused) 1.025f else 1f, label = "railScale")
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(
                if (active) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF1D527F),
                            Color(0xFF173954),
                            Color(0xFF102437)
                        )
                    )
                } else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .then(
                if (active) Modifier.border(1.dp, Color(0xFF69BFFF), shape)
                else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick(); true
                } else false
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (label) {
                    "Home" -> "⌂"
                    "Movies" -> "▣"
                    "TV Shows" -> "▤"
                    "My List" -> "♡"
                    "Search" -> "⌕"
                    "Settings" -> "⚙"
                    else -> "•"
                },
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) Color(0xFF91D1FF) else Color(0xFFA0B2C3)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) CinemaWhite else Color(0xFFA0B2C3)
            )
        }
    }
}

@Composable
private fun HeroHeader'''
p, n = rail_pattern.subn(rail, p, count=1)
if n != 1:
    raise SystemExit('RailItem block not found')

hero_pattern = re.compile(r'''@Composable\nprivate fun HeroHeader\(.*?\n\}\n\n@Composable\nprivate fun HeroChip''', re.S)
hero = r'''@Composable
private fun HeroHeader(
    destination: Destination,
    previewMedia: MediaCard? = null,
    previewTrailerUrl: String? = null
) {
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (destination == Destination.Home) 260.dp else 252.dp)
            .clip(shape)
            .border(1.dp, Color(0xFF315F82), shape)
            .background(Color(0xFF06111B))
    ) {
        when {
            previewTrailerUrl != null -> InlineTrailerPreview(
                trailerUrl = previewTrailerUrl,
                fallbackImageUrl = previewMedia?.backdropUrl,
                modifier = Modifier.fillMaxSize()
            )
            previewMedia?.backdropUrl != null -> AsyncImage(
                model = previewMedia.backdropUrl,
                contentDescription = previewMedia.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> CinematicBrandBackdrop(Modifier.fillMaxSize())
        }

        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xF8041220),
                    0.28f to Color(0xE9071725),
                    0.50f to Color(0xA9071623),
                    0.72f to Color(0x32081520),
                    1f to Color(0x12030A10)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x20091B2D),
                    0.63f to Color.Transparent,
                    1f to Color(0xC0000509)
                )
            )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(620.dp)
                .padding(start = 31.dp, bottom = 20.dp)
        ) {
            Text(
                text = if (previewMedia != null) {
                    if (previewMedia.mediaType == "tv") "TV SERIES" else "MOVIE"
                } else "THAMER HOME CINEMA",
                fontSize = 10.sp,
                letterSpacing = 4.8.sp,
                color = Color(0xFFB7C6D4)
            )
            Spacer(Modifier.height(4.dp))
            val title = previewMedia?.title
                ?: if (destination == Destination.Home) "Your cinema.\nYour way." else destination.label
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (previewMedia == null && destination == Destination.Home) 43.sp else 31.sp,
                lineHeight = if (previewMedia == null && destination == Destination.Home) 44.sp else 34.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaWhite
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = previewMedia?.overview?.take(145)
                    ?: "Premium picture. Powerful sound. Simple control.",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                color = Color(0xFFBCC7D2)
            )
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (previewMedia == null) {
                    HeroChip("4K")
                    HeroChip("HDR")
                    HeroChip("Dolby Vision")
                    HeroChip("Atmos")
                } else {
                    HeroChip(previewMedia.year)
                    HeroChip("TMDb ${previewMedia.rating}")
                    HeroChip(previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" })
                    HeroChip(runtimeMinutesLabel(previewMedia.runtime))
                }
            }
            if (previewMedia != null) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = listOf(
                        previewMedia.year,
                        "TMDb ${previewMedia.rating}",
                        previewMedia.genres.ifBlank { if (previewMedia.mediaType == "tv") "TV Series" else "Movie" },
                        runtimeMinutesLabel(previewMedia.runtime)
                    ).joinToString("   |   "),
                    fontSize = 10.5.sp,
                    color = Color(0xFFD2DCE5)
                )
            }
        }

        if (previewMedia == null && destination == Destination.Home) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 58.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "T",
                    fontFamily = FontFamily.Serif,
                    fontSize = 78.sp,
                    color = Color(0xFFDCEBFA)
                )
                Text(
                    text = "T H A M E R",
                    fontSize = 12.sp,
                    letterSpacing = 5.sp,
                    color = Color(0xFFCFDCE8)
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "H O M E   C I N E M A",
                    fontSize = 7.sp,
                    letterSpacing = 2.8.sp,
                    color = Color(0xFFA8B8C7)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(4) { index ->
                    Box(
                        modifier = Modifier
                            .width(if (index == 0) 8.dp else 7.dp)
                            .height(if (index == 0) 8.dp else 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (index == 0) Color(0xFF5DC4FF) else Color(0x88596977))
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicBrandBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF07131F),
                0.55f to Color(0xFF0A1B2A),
                1f to Color(0xFF03090E)
            )
        )
        drawCircle(
            color = Color(0x55336C9A),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.78f, size.height * 0.58f)
        )
        drawCircle(
            color = Color(0x33458FC0),
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.84f, size.height * 0.38f)
        )

        val backMountain = Path().apply {
            moveTo(size.width * 0.35f, size.height)
            lineTo(size.width * 0.48f, size.height * 0.52f)
            lineTo(size.width * 0.58f, size.height * 0.78f)
            lineTo(size.width * 0.68f, size.height * 0.40f)
            lineTo(size.width * 0.80f, size.height * 0.76f)
            lineTo(size.width, size.height * 0.44f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(backMountain, color = Color(0xFF0C2234))

        val frontMountain = Path().apply {
            moveTo(size.width * 0.44f, size.height)
            lineTo(size.width * 0.57f, size.height * 0.67f)
            lineTo(size.width * 0.66f, size.height * 0.86f)
            lineTo(size.width * 0.78f, size.height * 0.59f)
            lineTo(size.width * 0.88f, size.height * 0.84f)
            lineTo(size.width, size.height * 0.70f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(frontMountain, color = Color(0xFF06111A))

        drawLine(
            color = Color(0x885EBAF0),
            start = Offset(size.width * 0.54f, size.height * 0.88f),
            end = Offset(size.width * 0.97f, size.height * 0.88f),
            strokeWidth = 2f
        )
        drawCircle(
            color = Color(0xAA9CDAFF),
            radius = 4.5f,
            center = Offset(size.width * 0.79f, size.height * 0.88f)
        )
    }
}

@Composable
private fun HeroChip'''
p, n = hero_pattern.subn(hero, p, count=1)
if n != 1:
    raise SystemExit('HeroHeader block not found')

chip_pattern = re.compile(r'''@Composable\nprivate fun HeroChip\(text: String\) \{.*?\n\}\n\n@Composable\nprivate fun MediaShelf''', re.S)
chip = r'''@Composable
private fun HeroChip(text: String) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color(0xA90A1722))
            .border(1.dp, Color(0x665287AD), shape)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
    }
}

@Composable
private fun MediaShelf'''
p, n = chip_pattern.subn(chip, p, count=1)
if n != 1:
    raise SystemExit('HeroChip block not found')

# More premium shelf title hierarchy and tighter gap.
p = p.replace('fontSize = 22.sp,\n                fontWeight = FontWeight.SemiBold', 'fontSize = 21.sp,\n                fontWeight = FontWeight.Bold', 1)
p = p.replace('Spacer(Modifier.height(12.dp))\n        LazyRow(', 'Spacer(Modifier.height(9.dp))\n        LazyRow(', 1)

# Thin blue edge on continue-watching cards, closer to the reference composition.
p = p.replace(
'''.clip(RoundedCornerShape(13.dp))
                .background(Color(0xFF0B131C))''',
'''.clip(RoundedCornerShape(13.dp))
                .border(1.dp, Color(0x554F8BB5), RoundedCornerShape(13.dp))
                .background(Color(0xFF0B131C))''',
1)

path.write_text(p, encoding='utf-8')
print('Applied cinematic home visual V3')
