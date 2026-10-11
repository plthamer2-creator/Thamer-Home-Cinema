from pathlib import Path
import re

p = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
s = p.read_text()

s = re.sub(
    r'\n\s*if \(destination == Destination\.Home && previewMedia == null && previewTrailerUrl == null\) \{.*?\n\s*return\n\s*\}\n',
    '\n',
    s,
    count=1,
    flags=re.S,
)

marker = '    val shape = RoundedCornerShape(20.dp)\n'
block = '''

    if (destination == Destination.Home && previewMedia == null && previewTrailerUrl == null) {
        Image(
            painter = painterResource(id = R.drawable.thamer_hero_final),
            contentDescription = "Thamer Home Cinema",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .clip(shape)
                .border(1.dp, Color(0xFF315F82), shape)
        )
        return
    }
'''

if marker not in s:
    raise SystemExit('HeroHeader shape marker not found')

s = s.replace(marker, marker + block, 1)
p.write_text(s)
print('MainActivity static Home hero patched')
