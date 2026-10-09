from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
p = path.read_text(encoding='utf-8')

# Main content spacing: slightly wider rail, tighter top edge, more cinematic breathing room.
p = p.replace(
'''                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 34.dp, end = 44.dp, top = 26.dp)
                ) {''',
'''                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 28.dp, end = 34.dp, top = 18.dp)
                ) {''',
1
)
p = p.replace('Spacer(Modifier.height(22.dp))', 'Spacer(Modifier.height(18.dp))', 1)
p = p.replace('verticalArrangement = Arrangement.spacedBy(30.dp)', 'verticalArrangement = Arrangement.spacedBy(26.dp)', 1)

# Premium navigation rail proportions and tonal depth.
p = p.replace('.width(150.dp)', '.width(172.dp)', 1)
p = p.replace(
'''            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEE07090C), Color(0xD907090C))
                )
            )
            .padding(horizontal = 16.dp, vertical = 28.dp),''',
'''            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF06080B),
                        Color(0xF2070A0E),
                        Color(0xD80A0E13)
                    )
                )
            )
            .padding(horizontal = 18.dp, vertical = 26.dp),''',
1
)
p = p.replace('Text("T", fontSize = 42.sp, fontWeight = FontWeight.Light, color = CinemaSilver)',
              'Text("T", fontSize = 46.sp, fontWeight = FontWeight.Light, color = CinemaWhite)', 1)
p = p.replace('Spacer(Modifier.height(42.dp))', 'Spacer(Modifier.height(38.dp))', 1)

# Rail item spacing and selection polish.
p = p.replace('.clip(RoundedCornerShape(9.dp))', '.clip(RoundedCornerShape(12.dp))', 1)
p = p.replace('focused -> Color(0xFFE3E7EA)', 'focused -> Color(0xFFF0F2F4)', 1)
p = p.replace('selected -> Color(0xFF151B21)', 'selected -> Color(0xFF171D24)', 1)
p = p.replace('.padding(horizontal = 14.dp, vertical = 10.dp)', '.padding(horizontal = 15.dp, vertical = 11.dp)', 1)

# Hero: taller, more immersive, softer corners.
p = p.replace('.height(250.dp)\n            .clip(RoundedCornerShape(18.dp))',
              '.height(if (destination == Destination.Home) 292.dp else 262.dp)\n            .clip(RoundedCornerShape(22.dp))', 1)

# Replace hero horizontal overlay with richer layered treatment.
old_overlay = '''        Box(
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
'''
new_overlay = '''        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFA070A0E),
                        0.34f to Color(0xEA080B10),
                        0.58f to Color(0xA60A0D12),
                        0.78f to Color(0x42080B10),
                        1f to Color(0x16070A0E)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x16000000),
                        0.55f to Color.Transparent,
                        1f to Color(0xC9000000)
                    )
                )
        )
'''
if old_overlay not in p:
    raise SystemExit('Hero overlay block not found')
p = p.replace(old_overlay, new_overlay, 1)

# Hero content moves a bit inward/up, wider title and stronger hierarchy.
p = p.replace('.width(520.dp)\n                .padding(start = 34.dp, bottom = 28.dp)',
              '.width(590.dp)\n                .padding(start = 38.dp, bottom = 34.dp)', 1)
p = p.replace('fontSize = 11.sp,\n                letterSpacing = 4.sp,',
              'fontSize = 10.sp,\n                letterSpacing = 4.6.sp,', 1)
p = p.replace('modifier = Modifier.width(500.dp)', 'modifier = Modifier.width(560.dp)', 1)

# Home chips: bigger, outlined-feel dark glass cards.
p = p.replace('.clip(RoundedCornerShape(5.dp))\n            .background(Color(0x991A2026))\n            .padding(horizontal = 9.dp, vertical = 5.dp)',
              '.clip(RoundedCornerShape(8.dp))\n            .background(Color(0xB3181E25))\n            .padding(horizontal = 12.dp, vertical = 7.dp)', 1)
p = p.replace('Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CinemaSilver)',
              'Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CinemaWhite)', 1)

# Section heading with a subtle chevron for browsing affordance.
old_shelf_title = '''        Text(
            text = row.title,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaWhite
        )
        Spacer(Modifier.height(12.dp))
'''
new_shelf_title = '''        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaWhite
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "›",
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                color = CinemaMuted
            )
        }
        Spacer(Modifier.height(12.dp))
'''
if old_shelf_title not in p:
    raise SystemExit('Media shelf title block not found')
p = p.replace(old_shelf_title, new_shelf_title, 1)

# Continue watching cards become wider/taller and more premium.
p = p.replace('.width(260.dp)', '.width(292.dp)', 1)
p = p.replace('.height(146.dp)\n                .clip(RoundedCornerShape(12.dp))',
              '.height(164.dp)\n                .clip(RoundedCornerShape(14.dp))', 1)
p = p.replace('if (focused) 1.045f else 1f', 'if (focused) 1.035f else 1f', 1)

# Richer card gradient and softer progress treatment.
p = p.replace(
'''                            0f to Color(0x12000000),
                            0.55f to Color(0x55000000),
                            1f to Color(0xE6000000)''',
'''                            0f to Color(0x08000000),
                            0.48f to Color(0x30000000),
                            0.76f to Color(0xA6000000),
                            1f to Color(0xF2000000)''',
1
)
p = p.replace('.height(5.dp)\n                        .background(Color(0x55000000))',
              '.height(4.dp)\n                        .background(Color(0x66000000))', 1)
p = p.replace('.height(5.dp)\n                            .background(CinemaWhite)',
              '.height(4.dp)\n                            .background(Color(0xFFDDE8F2))', 1)

# Add a subtle play indicator to Continue Watching cards.
anchor = '''            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {'''
play_overlay = '''            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x99070A0E))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "▶",
                    fontSize = 11.sp,
                    color = CinemaWhite
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {'''
if anchor not in p:
    raise SystemExit('Continue watching content anchor not found')
p = p.replace(anchor, play_overlay, 1)

# Slightly smaller poster cards so more fit per TV row.
p = p.replace('.width(156.dp)', '.width(150.dp)', 1)
p = p.replace('.height(220.dp)\n                .clip(RoundedCornerShape(12.dp))',
              '.height(214.dp)\n                .clip(RoundedCornerShape(13.dp))', 1)

path.write_text(p, encoding='utf-8')
print('Premium home redesign applied')
