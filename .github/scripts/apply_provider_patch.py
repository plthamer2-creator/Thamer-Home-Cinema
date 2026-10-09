from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
text = path.read_text(encoding='utf-8')

if 'import android.content.Intent' not in text:
    text = text.replace(
        'import android.content.Context\nimport android.os.Bundle',
        'import android.content.Context\nimport android.content.Intent\nimport android.net.Uri\nimport android.os.Bundle'
    )

if 'val aioStreamsInstalled = installedAddons.any' not in text:
    heading = '                text = "Recommended streaming providers",'
    start = text.find(heading)
    if start < 0:
        raise SystemExit('Recommended streaming providers heading not found')

    needle = '            Spacer(Modifier.height(8.dp))\n\n            DetailsButton(\n                label = if (addonBusy) "Loading providers..." else "Install all official streaming providers",'
    insert_at = text.find(needle, start)
    if insert_at < 0:
        raise SystemExit('Official provider button marker not found')

    provider_ui = '''            Spacer(Modifier.height(6.dp))
            Text(
                text = "Configure Real-Debrid on the provider page, copy the generated Manifest URL, paste it in the Addon field above, then install it. App Real-Debrid stays connected as a second resolver layer.",
                fontSize = 12.sp,
                color = CinemaMuted,
                modifier = Modifier.width(760.dp)
            )
            Spacer(Modifier.height(10.dp))

            val aioStreamsInstalled = installedAddons.any {
                "aiostream" in it.name.lowercase() || "aiostream" in it.id.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AIOStreams", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (aioStreamsInstalled) "Installed ✓ · provider manifest active" else "Aggregator · configure provider-side Real-Debrid",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (aioStreamsInstalled) "Reconfigure" else "Configure",
                    emphasized = !aioStreamsInstalled,
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aiostreams.elfhosted.com/stremio/configure"))
                        )
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            val mediaFusionInstalled = installedAddons.any {
                "mediafusion" in it.name.lowercase() || "mediafusion" in it.id.lowercase() || "media fusion" in it.name.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MediaFusion", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (mediaFusionInstalled) "Installed ✓ · provider manifest active" else "Multi-source provider · supports Real-Debrid",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (mediaFusionInstalled) "Reconfigure" else "Configure",
                    emphasized = !mediaFusionInstalled,
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://mediafusion.elfhosted.com/app"))
                        )
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            val cometInstalled = installedAddons.any {
                "comet" in it.name.lowercase() || "comet" in it.id.lowercase()
            }
            Row(
                modifier = Modifier.width(760.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Comet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CinemaWhite)
                    Text(
                        if (cometInstalled) "Installed ✓ · provider manifest active" else "Fast debrid provider · cached-only and quality filters",
                        fontSize = 11.sp,
                        color = CinemaMuted
                    )
                }
                DetailsButton(
                    label = if (cometInstalled) "Reconfigure" else "Configure",
                    emphasized = !cometInstalled,
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://cometnet.elfhosted.com/configure"))
                        )
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

'''
    text = text[:insert_at] + provider_ui + text[insert_at:]

path.write_text(text, encoding='utf-8')
