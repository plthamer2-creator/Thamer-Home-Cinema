from pathlib import Path

path = Path('app/src/main/java/com/thamer/homecinema/MainActivity.kt')
text = path.read_text(encoding='utf-8')

bad = '?: if (destination == Destination.Home) "Your cinema.\nYour way." else destination.label'
good = '?: if (destination == Destination.Home) "Your cinema.\\nYour way." else destination.label'

if bad in text:
    text = text.replace(bad, good)
else:
    # Handle indentation if the generated literal was split across lines.
    text = text.replace(
        '?: if (destination == Destination.Home) "Your cinema.\n                Your way." else destination.label',
        good,
    )

path.write_text(text, encoding='utf-8')
print('Fixed V3 hero title newline for Kotlin compilation')
