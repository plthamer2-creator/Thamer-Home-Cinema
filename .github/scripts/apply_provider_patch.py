from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
text = path.read_text(encoding='utf-8')

# Keep every source returned by enabled providers; do not impose an arbitrary global cap.
text = text.replace('''                )\n                .take(30)\n\n            addonSubtitles = result.second''', '''                )\n\n            addonSubtitles = result.second''', 1)

old = '''                addonStreams.take(6).forEachIndexed { index, stream ->
                    SourceButton(
                        stream = stream,
                        emphasized = false,
                        onClick = {
                            when {
                                stream.playableInApp -> directPlayback = stream
                                !stream.externalUrl.isNullOrBlank() -> {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(stream.externalUrl)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(7.dp))
                }
'''

new = '''                LazyColumn(
                    modifier = Modifier
                        .width(960.dp)
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(addonStreams) { stream ->
                        SourceButton(
                            stream = stream,
                            emphasized = false,
                            onClick = {
                                when {
                                    stream.playableInApp -> directPlayback = stream
                                    !stream.externalUrl.isNullOrBlank() -> {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(stream.externalUrl)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
'''

if old not in text:
    raise SystemExit('Source list block not found')
text = text.replace(old, new, 1)

path.write_text(text, encoding='utf-8')
