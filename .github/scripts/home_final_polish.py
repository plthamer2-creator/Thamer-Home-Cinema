from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
p = path.read_text(encoding='utf-8')

# Compact premium brand lockup in the top-left rail.
old_brand = '''        Text("T", fontSize = 46.sp, fontWeight = FontWeight.Light, color = CinemaWhite)
        Text("THAMER", fontSize = 15.sp, letterSpacing = 3.sp, color = CinemaSilver)
        Text("HOME CINEMA", fontSize = 8.sp, letterSpacing = 1.6.sp, color = CinemaMuted)

        Spacer(Modifier.height(46.dp))'''
new_brand = '''        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF151D25), Color(0xFF090D12))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "T",
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Light,
                    color = CinemaWhite
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(37.dp)
                    .background(Color(0x335D6975))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "THAMER",
                    fontSize = 14.sp,
                    letterSpacing = 3.1.sp,
                    fontWeight = FontWeight.Medium,
                    color = CinemaSilver
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "HOME CINEMA",
                    fontSize = 7.sp,
                    letterSpacing = 1.8.sp,
                    color = CinemaMuted
                )
            }
        }

        Spacer(Modifier.height(44.dp))'''
if old_brand not in p:
    raise SystemExit('brand block not found')
p = p.replace(old_brand, new_brand, 1)

# Reduce hero height so the first content row remains fully visible on TV.
p = p.replace(
    '.height(if (destination == Destination.Home) 342.dp else 286.dp)',
    '.height(if (destination == Destination.Home) 308.dp else 276.dp)',
    1
)

# Slightly tighten hero content to match the reduced height.
p = p.replace(
    '.padding(start = 46.dp, bottom = 42.dp)',
    '.padding(start = 44.dp, bottom = 32.dp)',
    1
)

# Slightly soften hero corners to improve proportional balance.
p = p.replace('.clip(RoundedCornerShape(28.dp))', '.clip(RoundedCornerShape(24.dp))', 1)

# More breathing room between rail branding and navigation without wasting vertical space.
p = p.replace('.padding(horizontal = 20.dp, vertical = 30.dp)', '.padding(horizontal = 20.dp, vertical = 26.dp)', 1)

path.write_text(p, encoding='utf-8')
print('Applied final home polish and compact brand lockup')
