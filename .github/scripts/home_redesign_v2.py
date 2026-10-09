from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
p = path.read_text(encoding='utf-8')

# Make the app background deeper and more cinematic.
p = p.replace(
'''                Brush.horizontalGradient(
                    0f to CinemaBlack,
                    0.62f to Color(0xFF0B0F14),
                    1f to Color(0xFF10151B)
                )''',
'''                Brush.horizontalGradient(
                    0f to Color(0xFF030507),
                    0.42f to Color(0xFF071019),
                    0.72f to Color(0xFF0A1118),
                    1f to Color(0xFF05070A)
                )''',1)

# Widen and stylize the rail.
p = p.replace('.width(172.dp)', '.width(188.dp)', 1)
p = p.replace('.padding(horizontal = 18.dp, vertical = 26.dp)', '.padding(horizontal = 20.dp, vertical = 30.dp)', 1)
p = p.replace('Spacer(Modifier.height(38.dp))', 'Spacer(Modifier.height(46.dp))', 1)

# Replace rail text-only item with icon + label row.
old_rail_text = '''        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (focused) CinemaBlack else if (selected) CinemaWhite else CinemaMuted
        )'''
new_rail_text = '''        Row(verticalAlignment = Alignment.CenterVertically) {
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
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) CinemaBlack else if (selected) CinemaWhite else CinemaMuted
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
                color = if (focused) CinemaBlack else if (selected) CinemaWhite else CinemaMuted
            )
        }'''
if old_rail_text not in p:
    raise SystemExit('rail text block not found')
p = p.replace(old_rail_text, new_rail_text, 1)

# Stronger hero proportions.
p = p.replace('.height(if (destination == Destination.Home) 292.dp else 262.dp)', '.height(if (destination == Destination.Home) 342.dp else 286.dp)', 1)
p = p.replace('.clip(RoundedCornerShape(22.dp))', '.clip(RoundedCornerShape(28.dp))', 1)

# Hero overlay richer and with lower vignette.
p = p.replace(
'''                    Brush.horizontalGradient(
                        0f to Color(0xFA070A0E),
                        0.34f to Color(0xEA080B10),
                        0.58f to Color(0xA60A0D12),
                        0.78f to Color(0x42080B10),
                        1f to Color(0x16070A0E)
                    )''',
'''                    Brush.horizontalGradient(
                        0f to Color(0xFF04070A),
                        0.30f to Color(0xF2070D13),
                        0.52f to Color(0xB00A1118),
                        0.74f to Color(0x480A1118),
                        1f to Color(0x18070B10)
                    )''',1)

# Reposition hero copy higher and more generous.
p = p.replace('.width(590.dp)\n                .padding(start = 38.dp, bottom = 34.dp)', '.width(650.dp)\n                .padding(start = 46.dp, bottom = 42.dp)', 1)
p = p.replace('fontSize = 10.sp,\n                letterSpacing = 4.6.sp', 'fontSize = 11.sp,\n                letterSpacing = 5.2.sp', 1)

# Home headline deliberately breaks onto two lines for a premium composition.
p = p.replace('?: if (destination == Destination.Home) "Your cinema. Your way." else destination.label', '?: if (destination == Destination.Home) "Your cinema.\\nYour way." else destination.label', 1)
p = p.replace('else -> 34.sp', 'else -> if (destination == Destination.Home) 42.sp else 34.sp', 1)
p = p.replace('else -> 39.sp', 'else -> if (destination == Destination.Home) 46.sp else 39.sp', 1)
p = p.replace('modifier = Modifier.width(560.dp)', 'modifier = Modifier.width(620.dp)', 1)

# Home chips: larger, outlined-feel via brighter background.
p = p.replace('.background(Color(0xB3181E25))\n            .padding(horizontal = 12.dp, vertical = 7.dp)', '.background(Color(0xD0121A22))\n            .padding(horizontal = 14.dp, vertical = 8.dp)', 1)
p = p.replace('Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CinemaWhite)', 'Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, color = CinemaWhite)', 1)

# Give main content more breathing room and align closer to mockup.
p = p.replace('.padding(start = 34.dp, end = 44.dp, top = 26.dp)', '.padding(start = 30.dp, end = 34.dp, top = 20.dp)', 1)
p = p.replace('Spacer(Modifier.height(22.dp))', 'Spacer(Modifier.height(26.dp))', 1)

# Continue watching more premium and landscape-like.
p = p.replace('.width(292.dp)', '.width(326.dp)', 1)
p = p.replace('.height(164.dp)', '.height(182.dp)', 1)
p = p.replace('.clip(RoundedCornerShape(14.dp))', '.clip(RoundedCornerShape(16.dp))', 1)

# Stronger focus scale and shelf spacing.
p = p.replace('if (focused) 1.035f else 1f', 'if (focused) 1.045f else 1f', 1)
p = p.replace('verticalArrangement = Arrangement.spacedBy(30.dp)', 'verticalArrangement = Arrangement.spacedBy(34.dp)', 1)

path.write_text(p, encoding='utf-8')
print('Applied stronger home redesign v2')
