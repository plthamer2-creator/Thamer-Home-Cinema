from pathlib import Path

p = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
s = p.read_text(encoding='utf-8')

# When Home is idle, show the exact authored hero as a single clean artwork.
marker = '''    Box(\n        modifier = Modifier\n            .fillMaxWidth()\n            .height(if (destination == Destination.Home)'''
if marker not in s:
    raise SystemExit('HeroHeader marker not found')

# Insert a fast-return exact hero branch immediately after shape definition.
needle = '''    val shape = RoundedCornerShape(20.dp)\n\n    Box('''
replacement = '''    val shape = RoundedCornerShape(20.dp)\n\n    if (destination == Destination.Home && previewMedia == null && previewTrailerUrl == null) {\n        Image(\n            painter = painterResource(id = R.drawable.thamer_hero_exact),\n            contentDescription = \"Thamer Home Cinema\",\n            contentScale = ContentScale.FillBounds,\n            modifier = Modifier\n                .fillMaxWidth()\n                .height(282.dp)\n                .clip(shape)\n                .border(1.dp, Color(0xFF39AFFF), shape)\n        )\n        return\n    }\n\n    Box('''
if needle not in s:
    raise SystemExit('Shape insertion point not found')
s = s.replace(needle, replacement, 1)

p.write_text(s, encoding='utf-8')
print('Applied exact Home hero image with no duplicate overlays')
