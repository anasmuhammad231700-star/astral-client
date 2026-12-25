#!/usr/bin/env python3
"""Draws the icons of the modules added after 0.5.0 (same style as make_icons.py: white glyph, transparent, 64x64, 4x supersampled)."""
from PIL import Image, ImageDraw
import math, os, sys
OUT = sys.argv[1] if len(sys.argv) > 1 else '../src/main/resources/assets/astralclient/textures/gui/modicons'
S = 256; W = (255, 255, 255, 255); C = (0, 0, 0, 0)
def new(): im = Image.new('RGBA', (S, S), C); return im, ImageDraw.Draw(im)
def save(im, n): im.resize((64, 64), Image.LANCZOS).save(os.path.join(OUT, n + '.png'))
def star(d, cx, cy, r1, r2, fill=W):
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5; r = r1 if i % 2 == 0 else r2
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    d.polygon(pts, fill=fill)
# matchstats: two crossed swords over a small bar chart
im, d = new()
for flip in (False, True):
    def X(x): return S - x if flip else x
    d.line((X(56), 150, X(176), 30), fill=W, width=18); d.polygon([(X(168), 22), (X(194), 14), (X(186), 40)], fill=W)
    d.line((X(40), 120, X(90), 170), fill=W, width=16); d.line((X(30), 178, X(60), 148), fill=W, width=18)
for i, h in enumerate((34, 58, 46)):
    x = 78 + i * 36; d.rounded_rectangle((x, 236 - h, x + 26, 236), 6, fill=W)
save(im, 'matchstats')
# hypixelstats: star badge with a ratio bar
im, d = new()
star(d, 128, 104, 96, 42)
d.rounded_rectangle((40, 206, 216, 236), 15, fill=W); d.rounded_rectangle((132, 212, 210, 230), 9, fill=C)
save(im, 'hypixelstats')
