from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/InternalPlayer.kt')
p = path.read_text(encoding='utf-8')

old = '''    BackHandler {
        when {
            showSubtitlePicker -> showSubtitlePicker = false
            showAudioPicker -> showAudioPicker = false
            showPicturePicker -> showPicturePicker = false
            nearEndPrompt -> {
                nearEndPrompt = false
                autoNextCancelled = true
            }
            controlsVisible -> controlsVisible = false
            else -> {
                val duration = player.duration.coerceAtLeast(0L)
                onProgress(player.currentPosition.coerceAtLeast(0L), duration)
                onBack()
            }
        }
    }
'''
new = '''    BackHandler {
        when {
            showSubtitlePicker -> showSubtitlePicker = false
            showAudioPicker -> showAudioPicker = false
            showPicturePicker -> showPicturePicker = false
            nearEndPrompt -> {
                nearEndPrompt = false
                autoNextCancelled = true
            }
            else -> {
                val duration = player.duration.coerceAtLeast(0L)
                onProgress(player.currentPosition.coerceAtLeast(0L), duration)
                onBack()
            }
        }
    }
'''
if old not in p:
    raise SystemExit('player BackHandler block not found')
p = p.replace(old, new, 1)

old_call = '''                onProgress = onProgress,
                onBack = { directPlayback = null }
            )'''
new_call = '''                onProgress = onProgress,
                onBack = {
                    directPlayback = null
                    onBack()
                }
            )'''
if old_call not in p:
    raise SystemExit('Media3PlayerScreen back callback not found')
p = p.replace(old_call, new_call, 1)

path.write_text(p, encoding='utf-8')
print('Player back navigation fixed')
