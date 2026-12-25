#!/usr/bin/env python3
"""Draws the 0.5.0 module icons in the existing style: white filled glyph, transparent bg, 64x64 (4x supersampled)."""
from PIL import Image, ImageDraw
import math, os, sys
OUT = sys.argv[1] if len(sys.argv) > 1 else '../src/main/resources/assets/astralclient/textures/gui/modicons'
S = 256; W = (255, 255, 255, 255); C = (0, 0, 0, 0)
def new(): im = Image.new('RGBA', (S, S), C); return im, ImageDraw.Draw(im)
def save(im, n): im.resize((64, 64), Image.LANCZOS).save(os.path.join(OUT, n + '.png'))
def heart(d, cx, cy, r, fill=W):
    d.ellipse((cx - 2*r, cy - 1.6*r, cx, cy + 0.4*r), fill=fill); d.ellipse((cx, cy - 1.6*r, cx + 2*r, cy + 0.4*r), fill=fill)
    d.polygon([(cx - 1.93*r, cy - 0.3*r), (cx + 1.93*r, cy - 0.3*r), (cx, cy + 2.1*r)], fill=fill)
def sword(d, w=22):
    d.line((70, 186, 196, 60), fill=W, width=w); d.polygon([(186, 50), (212, 44), (206, 70)], fill=W)
    d.line((58, 146, 110, 198), fill=W, width=18); d.line((40, 216, 78, 178), fill=W, width=20); d.ellipse((26, 206, 50, 230), fill=W)
# stats: bar chart
im, d = new()
for i, h in enumerate((90, 150, 120)):
    x = 44 + i * 62; d.rounded_rectangle((x, 214 - h, x + 44, 214), 10, fill=W)
d.rounded_rectangle((30, 222, 226, 236), 7, fill=W); save(im, 'stats')
# lightlevel: torch
im, d = new()
d.rounded_rectangle((112, 112, 144, 232), 10, fill=W)
d.ellipse((92, 52, 164, 124), fill=W); d.polygon([(96, 92), (128, 18), (160, 92)], fill=W)
d.ellipse((116, 76, 140, 108), fill=C); save(im, 'lightlevel')
# vanillahud: hotbar with heart
im, d = new()
d.rounded_rectangle((20, 140, 236, 212), 14, outline=W, width=14)
for x in (92, 164): d.line((x, 146, x, 206), fill=W, width=12)
d.rounded_rectangle((26, 146, 92, 206), 8, fill=W)
heart(d, 128, 74, 34); save(im, 'vanillahud')
# lowhealth: heart with exclamation cut-out
im, d = new(); heart(d, 128, 112, 58)
d.rounded_rectangle((116, 64, 140, 150), 10, fill=C); d.ellipse((114, 162, 142, 190), fill=C); save(im, 'lowhealth')
# hitdelayfix: sword + bolt
im, d = new(); sword(d)
d.polygon([(186, 120), (150, 184), (178, 184), (160, 240), (222, 160), (192, 160), (214, 120)], fill=W); save(im, 'hitdelayfix')
# mousedelayfix: mouse
im, d = new()
d.rounded_rectangle((70, 30, 186, 226), 58, outline=W, width=16); d.line((128, 36, 128, 110), fill=W, width=12); d.line((76, 110, 180, 110), fill=W, width=12)
d.rounded_rectangle((120, 58, 136, 92), 8, fill=W); save(im, 'mousedelayfix')
# motionblur: ball with speed lines
im, d = new()
d.ellipse((120, 64, 248, 192), fill=W)
for y, x0 in ((84, 40), (128, 12), (172, 40)): d.rounded_rectangle((x0, y - 9, 104, y + 9), 9, fill=W)
save(im, 'motionblur')
# clearwater: droplet + sparkle
im, d = new()
d.ellipse((50, 104, 170, 224), fill=W); d.polygon([(56, 148), (110, 26), (164, 148)], fill=W)
d.ellipse((76, 150, 104, 196), fill=C)
for a in range(4):
    ang = a * math.pi / 2; d.polygon([(196, 64), (196 + 34*math.cos(ang), 64 + 34*math.sin(ang)), (196 + 10*math.cos(ang + 0.8), 64 + 10*math.sin(ang + 0.8))], fill=W)
d.polygon([(196, 30), (206, 54), (230, 64), (206, 74), (196, 98), (186, 74), (162, 64), (186, 54)], fill=W); save(im, 'clearwater')
# novignette: frame corners + center dot
im, d = new()
for (x, y, sx, sy) in ((28, 28, 1, 1), (228, 28, -1, 1), (28, 228, 1, -1), (228, 228, -1, -1)):
    d.line((x, y, x + sx * 64, y), fill=W, width=18); d.line((x, y, x, y + sy * 64), fill=W, width=18)
    d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=W)
d.ellipse((92, 92, 164, 164), fill=W); save(im, 'novignette')
# nopumpkin: pumpkin with slash
im, d = new()
d.ellipse((30, 70, 140, 220), fill=W); d.ellipse((116, 70, 226, 220), fill=W); d.ellipse((80, 64, 176, 224), fill=W)
d.rounded_rectangle((118, 30, 140, 76), 8, fill=W)
d.line((30, 30, 226, 226), fill=C, width=40); d.line((34, 34, 222, 222), fill=W, width=16); save(im, 'nopumpkin')
# borderless: expand arrows
im, d = new()
for (x, y, sx, sy) in ((30, 30, 1, 1), (226, 30, -1, 1), (30, 226, 1, -1), (226, 226, -1, -1)):
    d.polygon([(x, y), (x + sx * 76, y), (x, y + sy * 76)], fill=W); d.line((x + sx * 30, y + sy * 30, 128 - sx * 18, 128 - sy * 18), fill=W, width=20)
d.rounded_rectangle((96, 96, 160, 160), 12, outline=W, width=12); save(im, 'borderless')
print('ok')
