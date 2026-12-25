"""Paint cape drop 2 into ../capes and render per-cape previews (+ sheet) into ../previews."""
import sys, os; sys.path.insert(0, '.')
from px import *
from capes_extra import CAPES2
from PIL import Image, ImageDraw
OUT = '../capes'; os.makedirs(OUT, exist_ok=True); os.makedirs('../previews', exist_ok=True)
sk = mannequin_skin()
tiles = []
for cid, fn, en, it in CAPES2:
    c = fn(); c.im.save(f'{OUT}/{cid}.png')
    front = c.im.crop((4, 4, 44, 68))
    a = up(front, 6)
    b = render(player_boxes(sk) + [cape_box(c.im, 4, -9)], yaw=195, pitch=8, scale=11, size=(300, 400))
    d = render(player_boxes(sk) + [cape_box(c.im, 4, -9)], yaw=-120, pitch=8, scale=11, size=(300, 400))
    t = Image.new('RGBA', (240 + 300 + 300 + 30, 410), (28, 29, 38, 255))
    t.paste(a, (5, 5)); t.paste(b, (250, 5)); t.paste(d, (560, 5))
    ImageDraw.Draw(t).text((8, 392), f'{cid}  {len(colors(front))} colours', fill=(220, 220, 230, 255))
    t.save(f'../previews/cape_{cid}.png')
    tiles.append(t)
W = tiles[0].width; sheet = Image.new('RGBA', (W * 2, 410 * ((len(tiles) + 1) // 2)), (20, 20, 26, 255))
for i, t in enumerate(tiles): sheet.paste(t, ((i % 2) * W, (i // 2) * 410))
sheet.save('../previews/capes2_sheet.png')
