"""Rendered preview (mockup) of the v1.4 rank badges: nametags + tab list, drawn with the game's own
bitmap font (ascii.png from the local Minecraft client jar; preview only, not shipped) and the real badge glyphs.
Usage: python3 preview.py <ascii.png> <badge.png> <badge_glow.png> <out.png>"""
import sys, math
from PIL import Image, ImageDraw, ImageFilter

ascii_png, badge_png, glow_png, out_png = sys.argv[1:5]
FONT = Image.open(ascii_png).convert("RGBA")
BADGE = Image.open(badge_png).convert("RGBA")
GLOW = Image.open(glow_png).convert("RGBA")
S = 4  # gui scale

def char_w(c):
    o = ord(c)
    if c == " ": return 4
    cx, cy = (o % 16) * 8, (o // 16) * 8
    w = 0
    for x in range(8):
        if any(FONT.getpixel((cx + x, cy + y))[3] > 0 for y in range(8)): w = x + 1
    return w + 1

def text_w(s): return sum(char_w(c) for c in s)

def tint(im, rgb, a=1.0):
    r, g, b = rgb
    out = Image.new("RGBA", im.size, (r, g, b, 0))
    out.putalpha(im.getchannel("A").point(lambda v: int(v * a)))
    return out

def draw_text(canvas, s, x, y, rgb, shadow=True):
    for c in s:
        o = ord(c); cx, cy = (o % 16) * 8, (o // 16) * 8
        g = FONT.crop((cx, cy, cx + 8, cy + 8)).resize((8 * S, 8 * S), Image.NEAREST)
        if shadow:
            sh = tint(g, tuple(v // 4 for v in rgb))
            canvas.alpha_composite(sh, (x + S, y + S))
        canvas.alpha_composite(tint(g, rgb), (x, y))
        x += char_w(c) * S
    return x

def draw_badge(canvas, x, y, rgb, founder=False):
    if founder:
        g = GLOW.resize((10 * S, 10 * S), Image.LANCZOS)
        canvas.alpha_composite(tint(g, rgb), (x - S, y - 2 * S))
    else:
        g = BADGE.resize((8 * S, 8 * S), Image.LANCZOS)
        canvas.alpha_composite(tint(g, rgb), (x, y - S))
    return x + 12 * S

def hexrgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)

RANKS = [
    ("Founder", "Astral_Founder", 0x7C8CFF, True),
    ("Staff", "Moderatore_Luca", 0xFF4D5E, False),
    ("Astral+", "GoldenPvP", 0xF5C451, False),
    ("Creator", "StreamerNova", 0xF472D0, False),
    ("Beta tester", "BetaTester_01", 0x4FD8EB, False),
    ("Utente / User", "Steve_Astral", 0xF2F3F7, False),
    (None, "VanillaPlayer", None, False),
]

W, H = 1600, 1000
bg = Image.new("RGBA", (W, H))
d = ImageDraw.Draw(bg)
for y in range(H):  # dusk sky to dark ground
    t = y / H
    c = (int(18 + 40 * (1 - t)), int(20 + 45 * (1 - t)), int(34 + 70 * (1 - t)))
    d.line([(0, y), (W, y)], fill=c + (255,))
d.rectangle([0, 690, W, H], fill=(28, 44, 30, 255))
for i in range(0, W, 32):
    d.rectangle([i, 690, i + 30, 700], fill=(46, 74, 44, 255))

# --- nametags floating above "players" (left side) ---
title_x = 60
draw_text(bg, "NAMETAG", title_x, 40, (180, 186, 205), shadow=False)
y = 110
for label, name, col, founder in RANKS:
    tw = text_w(name) * S
    bw = (12 * S if col is not None else 0)
    total = tw + bw
    x0 = 100
    ov = Image.new("RGBA", bg.size, (0, 0, 0, 0))
    ImageDraw.Draw(ov).rectangle([x0 - S, y - S, x0 + total + S, y + 8 * S], fill=(0, 0, 0, 64))
    bg.alpha_composite(ov)
    x = x0
    if col is not None:
        c = col
        if founder:  # one frame of the animated accent
            c = 0x9AA6FF
        x = draw_badge(bg, x, y, hexrgb(c), founder)
    if founder:  # champagne-gold founder name
        n = len(name)
        for i, ch in enumerate(name):
            hi = max(0.0, 1.0 - abs(i / (n - 1) - 0.45) * 4.0)
            rgb = (int(232 + 23 * hi), int(176 + 65 * hi), int(74 + 130 * hi))
            x = draw_text(bg, ch, x, y, rgb, shadow=False)
    else:
        draw_text(bg, name, x, y, (255, 255, 255), shadow=False)
    if label:
        draw_text(bg, label, 100 + total + 40, y, hexrgb(col) if col else (150, 150, 150), shadow=True)
    else:
        draw_text(bg, "(no Astral Client: no badge)", 100 + total + 40, y, (150, 150, 150), shadow=True)
    y += 80

# --- tab list (right side) ---
tx, ty = 900, 110
draw_text(bg, "TAB", tx, 40, (180, 186, 205), shadow=False)
rows = RANKS
colw = 600
ov = Image.new("RGBA", bg.size, (0, 0, 0, 0))
od = ImageDraw.Draw(ov)
od.rectangle([tx - 2 * S, ty - 2 * S, tx + colw, ty + len(rows) * 9 * S + 2 * S], fill=(0, 0, 0, 110))
for i in range(len(rows)):
    od.rectangle([tx, ty + i * 9 * S, tx + colw - 2 * S, ty + i * 9 * S + 8 * S], fill=(255, 255, 255, 32))
bg.alpha_composite(ov)
for i, (label, name, col, founder) in enumerate(rows):
    yy = ty + i * 9 * S
    # head placeholder (8x8)
    hd = ImageDraw.Draw(bg)
    hd.rectangle([tx, yy, tx + 8 * S - 1, yy + 8 * S - 1], fill=(120, 86, 60, 255))
    hd.rectangle([tx + 2 * S, yy + 3 * S, tx + 6 * S - 1, yy + 6 * S - 1], fill=(170, 125, 95, 255))
    x = tx + 9 * S
    if col is not None:
        x = draw_badge(bg, x, yy, hexrgb(0x9AA6FF if founder else col), founder)
    draw_text(bg, name, x, yy, (255, 255, 255))
    # ping bars
    for b in range(5):
        hd.rectangle([tx + colw - 14 * S + b * 2 * S, yy + (5 - b) * S, tx + colw - 13 * S + b * 2 * S, yy + 7 * S], fill=(60, 220, 90, 255))

# --- palette strip ---
py = 760
draw_text(bg, "PALETTE", 60, py, (180, 186, 205), shadow=False)
px = 60
for label, _, col, founder in RANKS[:6]:
    g = (GLOW if founder else BADGE).resize((64, 64), Image.LANCZOS)
    bg.alpha_composite(tint(g, hexrgb(col)), (px, py + 60))
    draw_text(bg, "#%06X" % col, px, py + 140, hexrgb(col), shadow=True)
    px += 250
bg.convert("RGB").save(out_png)
print("wrote", out_png)
