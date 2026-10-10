from pathlib import Path
import base64

src = Path('.github/assets/thamer_hero_exact.b64')
out = Path('app/src/main/res/drawable-nodpi/thamer_hero_exact.jpg')
out.parent.mkdir(parents=True, exist_ok=True)
raw = ''.join(src.read_text().split())
# The previous asset was accidentally written as a middle JPEG chunk. Fail clearly instead of creating a bad resource.
if not raw.startswith('/9j/'):
    raise SystemExit('hero asset is not a complete JPEG base64 payload')
out.write_bytes(base64.b64decode(raw, validate=True))
print('embedded', out, out.stat().st_size)
