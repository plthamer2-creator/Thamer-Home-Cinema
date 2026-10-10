from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
text = path.read_text(encoding='utf-8')

old = 'else -> CinematicBrandBackdrop(Modifier.fillMaxSize())'
new = '''else -> Image(
                painter = painterResource(id = R.drawable.thamer_hero_scene),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            )'''

if old not in text:
    raise SystemExit('CinematicBrandBackdrop hero call not found')

text = text.replace(old, new, 1)
path.write_text(text, encoding='utf-8')
print('Applied photoreal local hero image')
