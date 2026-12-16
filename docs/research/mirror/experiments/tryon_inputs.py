"""Inspect input preparation only. Run from any directory with Pillow installed."""
from pathlib import Path
from PIL import Image, ImageChops, ImageOps

root = Path(__file__).resolve().parents[4]
im = Image.open(root / 'backend/fixtures/garment.png').convert('RGBA')
alpha = im.getchannel('A')
white = Image.new('RGBA', im.size, 'white')
flat = Image.alpha_composite(white, im).convert('RGB')
bare = im.convert('RGB')
delta = ImageChops.difference(flat, bare).convert('L')
print('source, transparent, changed:', im.size, alpha.histogram()[0],
      im.width * im.height - delta.histogram()[0])
print('corner RGB:', bare.getpixel((0, 0)), flat.getpixel((0, 0)))

target = (768, 1024)
for name, image in [('resize', alpha.resize(target, Image.Resampling.NEAREST)),
                    ('pad', ImageOps.pad(alpha, target, method=Image.Resampling.NEAREST))]:
    def aspect(mask):
        x, y, right, bottom = mask.getbbox()
        return (right-x)/(bottom-y)
    print(name, image.getbbox(), 'relative width change %',
          round(100*(aspect(image)/aspect(alpha)-1), 2))

# Published numbers have distinct meanings. Keep first output and frame lag apart.
for name, seconds in [('WearAct continuous delay', 0.537),
                      ('LiveVVT first chunk', 1.56)]:
    print(name, 'equivalent 30 Hz intervals', round(30*seconds, 2))
