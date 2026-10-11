from pathlib import Path
import re

p = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
s = p.read_text()

replacements = [
    ('.width(326.dp)', '.width(252.dp)'),
    ('.height(184.dp)', '.height(142.dp)'),
    ('.padding(12.dp)\n                    .width(31.dp)\n                    .height(31.dp)', '.padding(9.dp)\n                    .width(27.dp)\n                    .height(27.dp)'),
    ('.padding(horizontal = 13.dp, vertical = 11.dp)', '.padding(horizontal = 10.dp, vertical = 8.dp)'),
    ('Spacer(Modifier.height(7.dp))\n                Text(item.title, fontSize = 16.sp', 'Spacer(Modifier.height(5.dp))\n                Text(item.title, fontSize = 14.sp'),
    ('fontSize = 10.sp,\n                    color = Color(0xFFC0CAD4)', 'fontSize = 9.sp,\n                    color = Color(0xFFC0CAD4)'),
]

for old, new in replacements:
    if old not in s:
        raise SystemExit(f'Missing expected pattern: {old}')
    s = s.replace(old, new, 1)

pattern = re.compile(
    r'\n\s*if \(previewMedia != null\) \{\n'
    r'\s*Spacer\(Modifier\.height\(7\.dp\)\)\n'
    r'\s*Text\(\n'
    r'\s*text = listOf\(\n'
    r'\s*previewMedia\.year,\n'
    r'\s*"TMDb \$\{previewMedia\.rating\}",\n'
    r'\s*previewMedia\.genres\.ifBlank \{ if \(previewMedia\.mediaType == "tv"\) "TV Series" else "Movie" \},\n'
    r'\s*runtimeMinutesLabel\(previewMedia\.runtime\)\n'
    r'\s*\)\.joinToString\("   \\|   "\),\n'
    r'\s*fontSize = 10\.5\.sp,\n'
    r'\s*color = Color\(0xFFD2DCE5\)\n'
    r'\s*\)\n'
    r'\s*\}',
    re.MULTILINE,
)

s2, count = pattern.subn('', s, count=1)
if count != 1:
    raise SystemExit(f'Expected to remove one duplicate hero metadata block, removed {count}')

p.write_text(s2)
