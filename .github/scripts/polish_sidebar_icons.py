from pathlib import Path

main = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
gradle = Path('app/build.gradle.kts')
s = main.read_text()
g = gradle.read_text()

# Add Material icon dependency under the Compose dependencies if not already present.
dep = '    implementation("androidx.compose.material:material-icons-extended")\n'
anchor_dep = '    implementation(libs.androidx.compose.ui.tooling.preview)\n'
if 'material-icons-extended' not in g:
    if anchor_dep not in g:
        raise SystemExit('Gradle dependency anchor not found')
    g = g.replace(anchor_dep, anchor_dep + dep, 1)

# Add imports needed for proper vector icons.
imports = [
    'import androidx.compose.material.icons.Icons',
    'import androidx.compose.material.icons.outlined.FavoriteBorder',
    'import androidx.compose.material.icons.outlined.Home',
    'import androidx.compose.material.icons.outlined.LiveTv',
    'import androidx.compose.material.icons.outlined.Movie',
    'import androidx.compose.material.icons.outlined.Search',
    'import androidx.compose.material.icons.outlined.Settings',
    'import androidx.compose.ui.graphics.ColorFilter',
    'import androidx.compose.ui.graphics.vector.rememberVectorPainter',
]
anchor_import = 'import androidx.compose.foundation.Image\n'
if anchor_import not in s:
    raise SystemExit('Import anchor not found')
missing = [i for i in imports if i not in s]
if missing:
    s = s.replace(anchor_import, anchor_import + ''.join(i + '\n' for i in missing), 1)

old = '''        Row(verticalAlignment = Alignment.CenterVertically) {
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
'''
new = '''        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when (label) {
                "Home" -> Icons.Outlined.Home
                "Movies" -> Icons.Outlined.Movie
                "TV Shows" -> Icons.Outlined.LiveTv
                "My List" -> Icons.Outlined.FavoriteBorder
                "Search" -> Icons.Outlined.Search
                "Settings" -> Icons.Outlined.Settings
                else -> Icons.Outlined.Home
            }
            Image(
                painter = rememberVectorPainter(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(
                    if (active) Color(0xFF91D1FF) else Color(0xFFA0B2C3)
                ),
                modifier = Modifier.width(21.dp).height(21.dp)
            )
            Spacer(Modifier.width(14.dp))
'''
if old not in s:
    raise SystemExit('Rail icon block not found exactly; aborting without changes')
s = s.replace(old, new, 1)

main.write_text(s)
gradle.write_text(g)
