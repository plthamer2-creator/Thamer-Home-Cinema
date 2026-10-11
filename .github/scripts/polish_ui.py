from pathlib import Path

p = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
s = p.read_text()

replacements = [
    ('.width(326.dp)', '.width(260.dp)'),
    ('.height(184.dp)', '.height(146.dp)'),
    ('.padding(12.dp)\n                    .width(31.dp)\n                    .height(31.dp)', '.padding(9.dp)\n                    .width(27.dp)\n                    .height(27.dp)'),
    ('.padding(horizontal = 13.dp, vertical = 11.dp)', '.padding(horizontal = 10.dp, vertical = 8.dp)'),
    ('Spacer(Modifier.height(7.dp))\n                Text(item.title, fontSize = 16.sp', 'Spacer(Modifier.height(5.dp))\n                Text(item.title, fontSize = 14.sp'),
    ('fontSize = 10.sp,\n                    color = Color(0xFFC0CAD4)', 'fontSize = 9.sp,\n                    color = Color(0xFFC0CAD4)'),
]

for old, new in replacements:
    if old not in s:
        raise SystemExit(f'Missing expected pattern: {old}')
    s = s.replace(old, new, 1)

duplicate_block = '''            if (previewMedia != null) {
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
'''

if duplicate_block not in s:
    raise SystemExit('Duplicate hero metadata block not found')
s = s.replace(duplicate_block, '', 1)

p.write_text(s)
