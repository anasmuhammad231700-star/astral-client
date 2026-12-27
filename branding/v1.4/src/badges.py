"""Astral rank badge glyphs (v1.4). White, tintable Astral 'A' mark.
Outputs (into branding/v1.4/out/):
  badge.png       32x32  plain white mark (tinted per rank in game)
  badge_glow.png  40x40  same mark + soft halo (founder)
Run: python3 branding/v1.4/src/badges.py
"""
import os
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "..", "out")
SS = 16  # supersampling

def bez(p0, p1, p2, p3, n=24):
    pts = []
    for i in range(n + 1):
        t = i / n
        a = (1 - t) ** 3; b = 3 * (1 - t) ** 2 * t; c = 3 * (1 - t) * t ** 2; d = t ** 3
        pts.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return pts

def mark(size_px, canvas_px):
    """White Astral mark (512-unit master) scaled to size_px, centred on a canvas_px square, RGBA."""
    S = canvas_px * SS
    im = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(im)
    k = size_px * SS / 432.0      # master glyph spans y 48..464 / x 44..468
    ox = (S - 424 * k) / 2 - 44 * k
    oy = (S - 416 * k) / 2 - 48 * k
    tr = lambda p: (ox + p[0] * k, oy + p[1] * k)
    d.polygon([tr(p) for p in [(256, 48), (468, 464), (360, 464), (202, 153.96)]], fill=255)
    d.polygon([tr(p) for p in [(189, 179.47), (243, 285.43), (152, 464), (44, 464)]], fill=255)
    star = []
    star += bez((256, 328), (258.43, 373.25), (263.3, 380.42), (294, 384))
    star += bez((294, 384), (263.3, 387.58), (258.43, 394.75), (256, 440))
    star += bez((256, 440), (253.57, 394.75), (248.7, 387.58), (218, 384))
    star += bez((218, 384), (248.7, 380.42), (253.57, 373.25), (256, 328))
    # the sparkle is a cut-out in the badge so it reads at 8 px
    d.polygon([tr(p) for p in star], fill=0)
    a = im.resize((canvas_px, canvas_px), Image.LANCZOS)
    out = Image.new("RGBA", (canvas_px, canvas_px), (255, 255, 255, 0))
    out.putalpha(a)
    return out

def glow(size_px, canvas_px):
    m = mark(size_px, canvas_px)
    a = m.getchannel("A")
    halo = a.filter(ImageFilter.GaussianBlur(canvas_px / 14)).point(lambda v: int(v * 0.55))
    comb = Image.new("RGBA", m.size, (255, 255, 255, 0))
    comb.putalpha(halo)
    comb.alpha_composite(m)
    return comb

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    mark(30, 32).save(os.path.join(OUT, "badge.png"))
    glow(30, 40).save(os.path.join(OUT, "badge_glow.png"))
    mark(240, 256).save(os.path.join(OUT, "badge-256.png"))
    print("ok")
