from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
p = path.read_text(encoding='utf-8')

# Add top-right technical badges and cleaner title treatment.
old_top = '''        if (controlsVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 32.dp, vertical = 26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x52000000))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaWhite,
                    modifier = Modifier.width(760.dp)
                )
            }
        }
'''
new_top = '''        if (controlsVisible) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 34.dp, vertical = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaWhite,
                        modifier = Modifier.width(760.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "THAMER HOME CINEMA",
                        fontSize = 9.sp,
                        letterSpacing = 2.2.sp,
                        color = CinemaMuted
                    )
                }

                PlayerStatusBadge(pictureSummary)
                Spacer(Modifier.width(8.dp))
                PlayerStatusBadge(audioSummary)
            }
        }
'''
if old_top not in p:
    raise SystemExit('top player block not found')
p = p.replace(old_top, new_top, 1)

# Make bottom overlay more cinematic and compact.
p = p.replace('''                            0.35f to Color(0x33000000),
                            1f to Color(0xF2000000)''','''                            0.28f to Color(0x22000000),
                            0.58f to Color(0xA6000000),
                            1f to Color(0xFA000000)''',1)
p = p.replace('.padding(horizontal = 42.dp, vertical = 28.dp)', '.padding(horizontal = 44.dp, vertical = 24.dp)', 1)
p = p.replace('.height(5.dp)\n                        .clip(RoundedCornerShape(4.dp))', '.height(7.dp)\n                        .clip(RoundedCornerShape(5.dp))', 1)
p = p.replace('.fillMaxWidth(fraction)\n                            .height(5.dp)', '.fillMaxWidth(fraction)\n                            .height(7.dp)', 1)

# Replace text-heavy action labels with shorter TV-player style controls.
p = p.replace('label = if (isPlaying) "❚❚  Pause" else "▶  Play"', 'label = if (isPlaying) "❚❚" else "▶"', 1)
p = p.replace('label = "↶ 10"', 'label = "↶ 10"', 1)
p = p.replace('label = "10 ↷"', 'label = "10 ↷"', 1)
p = p.replace('label = "Audio  ·  " + audioSummary', 'label = "♫  Audio"', 1)
p = p.replace('label = "Video  ·  " + pictureSummary', 'label = "▣  Quality"', 1)
p = p.replace('label = "CC  ·  " + subtitleSummary', 'label = "CC  " + subtitleSummary', 1)

# Add a hint when controls are visible.
needle = '''                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerControlButton('''
replace = '''                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerControlButton('''
if needle not in p:
    raise SystemExit('controls row anchor not found')
# no structural change here; keep anchor stable

# Add status badge composable before PlayerControlButton.
anchor = '''@Composable
private fun PlayerControlButton(
'''
badge = '''@Composable
private fun PlayerStatusBadge(label: String) {
    if (label.isBlank() || label == "Detecting" || label == "Auto") return
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0x990A0D11))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaSilver
        )
    }
}

@Composable
private fun PlayerControlButton(
'''
if 'private fun PlayerStatusBadge(' not in p:
    if anchor not in p:
        raise SystemExit('control button anchor not found')
    p = p.replace(anchor, badge, 1)

# Make player controls more compact and circular-feeling.
p = p.replace('.clip(RoundedCornerShape(10.dp))\n            .background(', '.clip(RoundedCornerShape(14.dp))\n            .background(', 1)
p = p.replace('.padding(horizontal = 15.dp, vertical = 10.dp)', '.padding(horizontal = 16.dp, vertical = 11.dp)', 1)

# Improve audio picker labels to expose immersive formats clearly.
old_audio_label = '''                        val label = listOfNotNull(
                            format.label,
                            language,
                            channels.takeIf { it.isNotBlank() },
                            format.sampleMimeType
                        ).joinToString(" · ")
'''
new_audio_label = '''                        val mime = format.sampleMimeType.orEmpty().lowercase()
                        val codecs = format.codecs.orEmpty().lowercase()
                        val formatName = when {
                            "eac3-joc" in mime || "joc" in codecs -> "Dolby Atmos"
                            "true-hd" in mime || "truehd" in codecs -> "Dolby TrueHD"
                            "eac3" in mime || "ec-3" in codecs -> "Dolby Digital Plus"
                            "ac3" in mime || "ac-3" in codecs -> "Dolby Digital"
                            "dts" in mime && ("hd" in mime || "dts-hd" in codecs) -> "DTS-HD"
                            "dts" in mime -> "DTS"
                            "aac" in mime -> "AAC"
                            else -> format.sampleMimeType
                        }
                        val label = listOfNotNull(
                            format.label,
                            language,
                            formatName,
                            channels.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
'''
if old_audio_label in p:
    p = p.replace(old_audio_label, new_audio_label, 1)

# Spell out Dolby Vision in the visible picture summary.
p = p.replace('-> "DV"', '-> "Dolby Vision"', 1)
p = p.replace('-> "Atmos"', '-> "Dolby Atmos"', 1)

path.write_text(p, encoding='utf-8')
print('Player v2 polish applied')
