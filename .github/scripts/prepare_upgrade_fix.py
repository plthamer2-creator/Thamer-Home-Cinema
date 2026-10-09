from pathlib import Path

path = Path('.github/scripts/upgrade_catalog_player.py')
s = path.read_text(encoding='utf-8')
old = '''if root_old not in p:
    raise SystemExit('Player root key handler not found')
p = p.replace(root_old, root_new, 1)

player_path.write_text(p, encoding='utf-8')'''
new = '''if root_old in p:
    p = p.replace(root_old, root_new, 1)
else:
    simple_root = '''"'''    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {'''"'''
    upgraded_root = '''"'''    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else if (!controlsVisible) {
                    controlsVisible = true
                    controlsPulse += 1
                    when (event.key) {
                        Key.DirectionLeft -> player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        Key.DirectionRight -> {
                            val target = player.currentPosition + 10_000L
                            val limit = player.duration.takeIf { it > 0L } ?: target
                            player.seekTo(target.coerceAtMost(limit))
                        }
                    }
                    true
                } else {
                    controlsPulse += 1
                    false
                }
            }
            .focusable()
    ) {'''"'''
    if simple_root not in p:
        raise SystemExit('Player root box not found')
    p = p.replace(simple_root, upgraded_root, 1)

player_path.write_text(p, encoding='utf-8')'''
if old not in s:
    raise SystemExit('Upgrade script tail marker not found')
path.write_text(s.replace(old, new, 1), encoding='utf-8')
