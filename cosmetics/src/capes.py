"""Astral Collection capes. Vanilla 64x32 cape layout authored at 4x (256x128) like the shipped capes.
Front face = (1,1)-(11,17) in layout units = 40x64 px art canvas at (4,4)."""
import math
from px import Canvas, hx

S = 4  # px per layout unit
FW, FH = 40, 64
FX, FY = 4, 4


# ------------------------------------------------------------------ motifs
def spark(c, x, y, size, col_core, col_arm, col_tip=None):
    """Hand-built 4-point sparkle. size 0=dot, 1=plus, 2=long plus, 3=big."""
    c.px(x, y, col_core)
    if size >= 1:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            c.px(x + dx, y + dy, col_arm)
    if size >= 2:
        for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            c.px(x + dx, y + dy, col_tip or col_arm)
    if size >= 3:
        for dx, dy in ((3, 0), (-3, 0), (0, 3), (0, -3)):
            c.px(x + dx, y + dy, col_tip or col_arm)
        for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
            c.px(x + dx, y + dy, col_tip or col_arm)


def bands(c, x, y, w, h, stops, dither=True):
    """Vertical stepped gradient. stops: list of (row_from, color). 1-row checker seam between bands."""
    for j in range(h):
        col = stops[0][1]
        for r, cc in stops:
            if j >= r:
                col = cc
        for i in range(w):
            c.px(x + i, y + j, col)
    if dither:
        for k in range(1, len(stops)):
            r = stops[k][0]; a = stops[k - 1][1]; b = stops[k][1]
            for i in range(w):
                if i % 4 == 0:
                    c.px(x + i, y + r - 2, b)
                if i % 2 == 1:
                    c.px(x + i, y + r - 1, b)
                if i % 4 == 2:
                    c.px(x + i, y + r, a)


def fill_edges(c, top, side, bottom, lining, trim=None, lining_mark=None):
    """Edges + lining (back face) of the cape box, plus elytra region (22,0) copied from the front."""
    c.rect(1 * S, 0, 10 * S, S, top)          # top
    c.rect(11 * S, 0, 10 * S, S, bottom)      # bottom
    c.rect(0, S, S, 16 * S, side)             # left side
    c.rect(11 * S, S, S, 16 * S, side)        # right side
    c.rect(12 * S, S, 10 * S, 16 * S, lining)  # back (faces the player)
    if trim:
        # thin piping on the lining edges
        c.rect(12 * S, S, 10 * S, 1, trim); c.rect(12 * S, 17 * S - 1, 10 * S, 1, trim)
        c.rect(12 * S, S, 1, 16 * S, trim); c.rect(22 * S - 1, S, 1, 16 * S, trim)
    if lining_mark:
        a, b = lining_mark
        cx, cy = 12 * S + 20, S + 9
        spark(c, cx, cy, 2, a, b)


def copy_elytra(c):
    """Elytra (texOffs 22,0 box 10x20x2) reuses the cape art: front 40x80 at (96,8)."""
    src = c.im.crop((FX, FY, FX + FW, FY + FH))
    e = c.im
    # wing front (24,2)-(34,22) => (96,8) 40x80 ; back (36,2)-(46,22) => (144,8)
    for (dx, dy) in ((96, 8), (144, 8)):
        e.paste(src, (dx, dy))
        last = src.crop((0, FH - 16, FW, FH))
        e.paste(last, (dx, dy + FH))
    # sides / top / bottom of elytra: edge colours sampled from the front
    edge = c.get(FX, FY + FH - 1)
    for x in range(88, 96):
        for y in range(8, 88):
            c.px(x, y, edge)
    for x in range(136, 144):
        for y in range(8, 88):
            c.px(x, y, edge)
    for x in range(96, 176):
        for y in range(0, 8):
            c.px(x, y, edge)


def frame(c, outer, inner=None, corner=None):
    """1px outer frame on the front face, optional inset line + corner notch ornaments."""
    x0, y0, x1, y1 = FX, FY, FX + FW - 1, FY + FH - 1
    c.hline(x0, x1, y0, outer); c.hline(x0, x1, y1, outer); c.vline(x0, y0, y1, outer); c.vline(x1, y0, y1, outer)
    if inner:
        c.hline(x0 + 2, x1 - 2, y0 + 2, inner); c.hline(x0 + 2, x1 - 2, y1 - 2, inner)
        c.vline(x0 + 2, y0 + 2, y1 - 2, inner); c.vline(x1 - 2, y0 + 2, y1 - 2, inner)
    if corner:
        for (cx, cy, sx, sy) in ((x0 + 2, y0 + 2, 1, 1), (x1 - 2, y0 + 2, -1, 1), (x0 + 2, y1 - 2, 1, -1), (x1 - 2, y1 - 2, -1, -1)):
            c.px(cx + sx, cy + sy, corner); c.px(cx + 2 * sx, cy + sy, corner); c.px(cx + sx, cy + 2 * sy, corner)


def new_cape():
    return Canvas(256, 128)


def F(c, x, y, col):
    """Plot in front-face coordinates."""
    if 0 <= x < FW and 0 <= y < FH:
        c.px(FX + x, FY + y, col)


def Front(c):
    """Switch the canvas to front-face coordinates (40x64, clipped). Call .done() to restore."""
    c.clip = (FX, FY, FX + FW, FY + FH); c.ox, c.oy = FX, FY
    def done():
        c.clip = None; c.ox = c.oy = 0
    c.done = done
    return c


def stamp_star_field(f, stars):
    for (x, y, s, a, b) in stars:
        spark(f, x, y, s, a, b)


# ------------------------------------------------------------------ 1 ECLIPSE
def eclipse():
    c = new_cape(); f = Front(c)
    P = dict(void=hx('0a0918'), d1=hx('131130'), d2=hx('1f1844'), d3=hx('2f2056'), d4=hx('472a5f'),
             moon=hx('0a0918'), rim=hx('fff4cf'), gold=hx('ffc65a'), orange=hx('e0763a'), red=hx('9c3d4e'),
             star=hx('cfc6ff'), star2=hx('472a5f'))
    cx, cy = 19.5, 21.5
    # stepped radial glow (hand tuned radii, slight vertical squash)
    for y in range(FH):
        for x in range(FW):
            d = math.hypot((x - cx), (y - cy) * 0.92)
            col = P['void']
            for r, k in ((30, 'd1'), (22, 'd2'), (16.5, 'd3'), (13.2, 'd4')):
                if d < r:
                    col = P[k]
            f.px(x, y, col)
    # checker seam between d1/void and d2/d1 rings (1 px, sparse) to soften without blur
    for y in range(FH):
        for x in range(FW):
            d = math.hypot((x - cx), (y - cy) * 0.92)
            if 29.4 < d < 30.6 and (x + y) % 2 == 0:
                f.px(x, y, P['d1'])
            if 21.4 < d < 22.6 and (x + y) % 2 == 0:
                f.px(x, y, P['d2'])
    # corona streamers: hand-picked angles/lengths
    for ang, ln, col in ((200, 15, 'red'), (25, 14, 'red'), (110, 13, 'red'), (300, 14, 'red'),
                         (160, 12, 'orange'), (340, 12, 'orange'), (65, 11, 'orange'), (250, 11.5, 'orange')):
        a = math.radians(ang)
        for k in range(int(9.5 * 10), int(ln * 10)):
            r = k / 10
            x = round(cx + math.cos(a) * r); y = round(cy - math.sin(a) * r)
            f.px(x, y, P[col])
    # corona ring
    f.ring(cx, cy, 9.6, 11.2, P['orange'])
    f.ring(cx, cy, 8.6, 9.6, P['gold'])
    f.ring(cx, cy, 7.9, 8.6, P['rim'])
    f.disc(cx, cy, 7.9, P['moon'])
    # faint earthshine crescent inside the disc (lower-right, away from the bead)
    for y in range(FH):
        for x in range(FW):
            d = math.hypot(x - cx, y - cy); d2 = math.hypot(x - cx - 1.6, y - cy - 1.6)
            if d < 7.9 and d2 > 7.0 and d > 6.2 and x > cx - 2 and y > cy - 2:
                f.px(x, y, P['d1'])
    # diamond-ring bead, top-left (our light direction)
    bx, by = 13, 15
    spark(f, bx, by, 3, P['rim'], P['rim'], P['gold'])
    f.px(bx + 1, by + 1, P['rim']); f.px(bx - 1, by - 1, P['gold']); f.px(bx + 1, by - 1, P['gold']); f.px(bx - 1, by + 1, P['gold'])
    f.px(bx - 4, by, P['orange']); f.px(bx, by - 4, P['orange'])
    # planet horizon
    pcx, pcy, pr = 19.5, 82.0, 29.0
    for y in range(FH):
        for x in range(FW):
            d = math.hypot(x - pcx, y - pcy)
            if d < pr:
                f.px(x, y, P['void'])
            if pr - 1 <= d < pr:
                ax = abs(x - 19.5); f.px(x, y, P["orange"] if ax < 4 else (P["red"] if ax < 9 else (P["d4"] if ax < 14 else P["d3"])))
            if pr <= d < pr + 1 and abs(x - 19.5) < 12:
                f.px(x, y, P['d3'])
    # city of tiny lights? no - keep clean. stars:
    stars = [(4, 5, 1, P['star'], P['star2']), (33, 7, 0, P['star'], None), (35, 40, 1, P['star'], P['star2']),
             (5, 37, 0, P['star'], None), (8, 47, 0, P['star2'], None), (30, 49, 0, P['star2'], None),
             (36, 26, 0, P['star2'], None), (2, 22, 0, P['star2'], None), (25, 3, 0, P['star2'], None),
             (14, 52, 0, P['star'], None)]
    for (x, y, s, a, b) in stars:
        spark(f, x, y, s, a, b)
    f.done()
    frame(c, P['void'], P['d2'], P['gold'])
    fill_edges(c, P['d3'], P['void'], P['void'], P['d1'], trim=P['d3'], lining_mark=(P['gold'], P['orange']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 2 COMET TRAIL
COMET = dict(n0=hx('0b0f2e'), n1=hx('121a45'), n2=hx('1b265c'), n3=hx('263273'),
             t0=hx('2d3a8f'), t1=hx('3f63c9'), t2=hx('4fb0e8'), t3=hx('9eeaff'), core=hx('ffffff'),
             star=hx('d6e4ff'), star2=hx('6d7fc8'))


def comet_trail(frame_i=0, n_frames=1):
    P = COMET
    c = new_cape(); f = Front(c)
    bands(f, 0, 0, FW, FH, [(0, P['n0']), (18, P['n1']), (38, P['n2']), (54, P['n3'])])
    ph = frame_i / n_frames
    # background stars (twinkle: size cycles with own phase)
    stars = [(5, 6, 0.1), (31, 4, 0.6), (37, 18, 0.3), (3, 24, 0.8), (26, 30, 0.45), (8, 58, 0.2),
             (34, 55, 0.7), (16, 12, 0.9), (22, 50, 0.05), (38, 40, 0.55), (2, 44, 0.35)]
    for k, (x, y, p) in enumerate(stars):
        s = 0
        if n_frames > 1:
            v = math.sin(2 * math.pi * (ph + p))
            s = 1 if v > 0.55 else 0
            col = P['star'] if v > -0.3 else P['star2']
        else:
            s = 1 if k in (1, 4, 6) else 0
            col = P['star'] if k % 3 != 2 else P['star2']
        spark(f, x, y, s, col, P['star2'])
    # comet: head bottom-left, feathered tail curving to the top-right
    Hx, Hy = 10.0, 47.0
    def axis(t):
        return Hx + 26.0 * t + 5.0 * t * t, Hy - 52.0 * t + 3.0 * t * t
    def env(t, ln, sc):
        if t < 0 or t > ln:
            return -1
        return (1.4 + 6.4 * t ** 0.7) * sc * (1 - t / ln) ** 0.55
    layers = [('t0', 1.00, 1.00), ('t1', 0.84, 0.78), ('t2', 0.62, 0.54), ('t3', 0.40, 0.34), ('core', 0.14, 0.30)]
    samples = [axis(k / 200.0) for k in range(201)]
    for colk, ln, sc in layers:
        for y in range(FH):
            for x in range(FW):
                for k in range(0, int(ln * 200) + 1):
                    t = k / 200.0
                    ax_, ay_ = samples[k]
                    w = env(t, ln, sc)
                    if w > 0 and (x - ax_) ** 2 + (y - ay_) ** 2 <= w * w:
                        f.px(x, y, P[colk]); break
    # two thin side filaments diverging from the head, dashed + scrolling
    for side, colk, off in ((1, 't2', 0.0), (-1, 't1', 0.5)):
        for k in range(16, 190):
            t = k / 200.0
            ax_, ay_ = samples[k]
            sp = side * (3.0 + 7.0 * t)
            x = round(ax_ + 0.88 * sp); y = round(ay_ + 0.47 * sp)
            step = k - int(round((ph + off) * 24))
            if (step // 6) % 2 == 0 and 0 <= x < FW and 0 <= y < FH:
                f.px(x, y, P[colk])
    # travelling glint along the core of the tail
    gk = int(((ph if n_frames > 1 else 0.35) * 0.9 + 0.05) * 200)
    for d in range(-3, 4):
        k = min(200, max(0, gk + d))
        ax_, ay_ = samples[k]
        f.px(round(ax_), round(ay_), P['core'] if abs(d) < 2 else P['t3'])
    # head
    f.disc(Hx, Hy, 2.6, P['t3'])
    f.disc(Hx, Hy, 1.4, P['core'])
    pulse = 3 if (n_frames == 1 or (frame_i % 4) < 2) else 2
    spark(f, int(Hx), int(Hy), pulse, P['core'], P['t3'], P['t2'])
    f.done()
    frame(c, P['n0'], P['n2'], P['t2'])
    fill_edges(c, P['n2'], P['n0'], P['n0'], P['n1'], trim=P['t0'], lining_mark=(P['t3'], P['t1']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 3 ROYAL CREST
def royal_crest():
    c = new_cape(); f = Front(c)
    P = dict(b0=hx('081236'), b1=hx('0e1d52'), b2=hx('16307a'), b3=hx('2346a0'),
             g0=hx('6b3a1c'), g1=hx('b9792a'), g2=hx('eab64a'), g3=hx('fff0a8'), gem=hx('c8304e'))
    f.rect(0, 0, FW, FH, P['b1'])
    # damask lattice: diamonds of b0 lines with b2 dots
    for y in range(FH):
        for x in range(FW):
            if (x + y) % 8 == 0 or (x - y) % 8 == 0:
                f.px(x, y, P['b0'])
            if (x % 8 == 4) and (y % 8 == 0):
                f.px(x, y, P['b2'])
    # shield (heater) geometry
    sx0, sx1, sy0, sy1 = 9, 30, 21, 47
    def inside(x, y, inset=0):
        if y < sy0 + inset or x < sx0 + inset or x > sx1 - inset:
            return False
        mid = (sx0 + sx1) / 2
        if y <= sy0 + 12:
            return True
        # curved point
        k = (y - (sy0 + 12)) / (sy1 - (sy0 + 12))
        half = ((sx1 - sx0) / 2 - inset) * math.sqrt(max(0, 1 - k ** 1.6))
        return abs(x - mid) <= half and y <= sy1 - inset
    for y in range(sy0 - 1, sy1 + 2):
        for x in range(sx0 - 1, sx1 + 2):
            if inside(x, y):
                f.px(x, y, P['g0'])
            if inside(x, y, 1):
                f.px(x, y, P['g2'])
            if inside(x, y, 2):
                f.px(x, y, P['g1'])
            if inside(x, y, 3):
                # field: per-pale blue, lit left
                f.px(x, y, P['b3'] if x < (sx0 + sx1) / 2 else P['b2'])
    # gold rim light (top + left lit) / shadow (right + bottom)
    for y in range(sy0, sy1 + 1):
        for x in range(sx0, sx1 + 1):
            if inside(x, y) and not inside(x, y, 1):
                if y == sy0 or x == sx0:
                    f.px(x, y, P['g3'] if x < 22 else P['g2'])
                elif x > (sx0 + sx1) / 2 and y > sy0 + 6:
                    f.px(x, y, P['g0'])
    # central 8-point star
    cx, cy = 19, 32
    f.rect(cx, cy - 5, 2, 11, P['g2']); f.rect(cx - 5, cy, 12, 2, P['g2'])
    for d in range(1, 4):
        f.px(cx - d, cy - d, P['g1']); f.px(cx + 1 + d, cy - d, P['g1']); f.px(cx - d, cy + 1 + d, P['g1']); f.px(cx + 1 + d, cy + 1 + d, P['g1'])
    f.rect(cx - 1, cy - 1, 4, 4, P['g2'])
    f.px(cx, cy - 5, P['g3']); f.px(cx - 5, cy, P['g3']); f.rect(cx, cy, 1, 1, P['g3']); f.px(cx - 1, cy - 1, P['g3'])
    f.px(cx + 1, cy + 5, P['g1']); f.px(cx + 6, cy + 1, P['g1'])
    # crown above shield
    crown = [
        "....3.....3.....3....",
        "...323...323...323...",
        "....2.....2.....2....",
        "....22...222...22....",
        "....222.22222.222....",
        "....2222222222222....",
        "....2g221222122g2....",
        "....2222222222221....",
        "....3333333333331....",
        "....1111111111110....",
    ]
    f.sprite(9, 9, crown, {'3': P['g3'], '2': P['g2'], '1': P['g1'], '0': P['g0'], 'g': P['gem']})
    # laurel sprigs flanking the shield
    leaf = {'a': P['g2'], 'b': P['g1'], 'c': P['g0']}
    lau = [
        ".a..",
        "ab..",
        ".b.a",
        "..ab",
        ".a.b",
        "ab.c",
        ".b..",
        "..b.",
        ".a.b",
        "ab.c",
        ".bc.",
        "..c.",
    ]
    f.sprite(4, 27, lau, leaf)
    f.sprite(32, 27, [r[::-1] for r in lau], {'a': P['g1'], 'b': P['g0'], 'c': P['g0']})
    # ribbon under shield
    rib = [
        "1222222222222222221.",
        "01g333333333333332..",
        ".1222222222222222210",
        ".0111111111111111110",
    ]
    f.sprite(10, 50, rib, {'1': P['g1'], '2': P['g2'], '3': P['g2'], '0': P['g0'], 'g': P['g3']})
    for k in range(4):
        f.px(15 + k * 3, 51, P['g1'])  # embossed dots instead of lettering
    f.done()
    frame(c, P['g0'], P['g2'], P['g3'])
    # second gold line just inside the outer frame for a heavier, regal border
    for x in range(FX + 1, FX + FW - 1):
        c.px(x, FY + 1, P['g1']); c.px(x, FY + FH - 2, P['g0'])
    for y in range(FY + 1, FY + FH - 1):
        c.px(FX + 1, y, P['g1']); c.px(FX + FW - 2, y, P['g0'])
    fill_edges(c, P['g2'], P['g1'], P['g0'], P['b0'], trim=P['g1'], lining_mark=(P['g3'], P['g1']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 4 EMBER
EMB = dict(k0=hx('120709'), k1=hx('22090c'), k2=hx('3a0f0e'), f0=hx('7d1d16'), f1=hx('c4391a'),
           f2=hx('f2822a'), f3=hx('ffc95a'), f4=hx('fff3bf'))
TONGUES = [  # cx, half width at base, height, lean, phase
    (2, 5, 30, 2, 0.0), (9, 6, 40, -1, 0.3), (17, 6, 50, 2, 0.6), (24, 6, 44, -2, 0.15),
    (31, 6, 38, 1, 0.45), (38, 5, 32, -2, 0.8), (13, 4, 28, 1, 0.9), (28, 4, 26, -1, 0.7)]


def ember(frame_i=0, n_frames=1):
    P = EMB
    c = new_cape(); f = Front(c)
    bands(f, 0, 0, FW, FH, [(0, P['k0']), (22, P['k1']), (42, P['k2'])])
    ph = frame_i / max(1, n_frames)
    layers = [('f0', 1.0, 0), ('f1', 0.74, 0), ('f2', 0.5, 0), ('f3', 0.30, 0), ('f4', 0.14, 0)]
    for col, hs, _ in layers:
        for (cx, hw, h, lean, p) in TONGUES:
            wob = math.sin(2 * math.pi * (ph + p)) if n_frames > 1 else math.sin(2 * math.pi * p)
            H = h * hs * (1 + 0.10 * wob)
            W = hw * (0.55 + 0.45 * hs) + 1
            lx = lean * (1 + 0.5 * wob)
            if H < 2:
                continue
            for j in range(int(H) + 1):
                k = j / H
                half = W * (1 - k) ** 0.75
                ox = lx * k * k
                y = FH - 1 - j
                for x in range(int(cx + ox - half - 1), int(cx + ox + half + 2)):
                    if abs(x - (cx + ox)) <= half - 0.25:
                        f.px(x, y, P[col])
    # floating embers rising with the animation
    sparks = [(6, 30, 0.0), (21, 18, 0.25), (34, 25, 0.5), (14, 10, 0.75), (29, 8, 0.1), (3, 16, 0.6), (37, 12, 0.35), (25, 34, 0.85)]
    for (x, y, p) in sparks:
        rise = int(((ph + p) % 1.0) * 14) if n_frames > 1 else 0
        yy = y - rise
        drift = int(round(math.sin(2 * math.pi * (ph + p) * 2) * 1)) if n_frames > 1 else 0
        f.px(x + drift, yy, P['f3'])
        f.px(x + drift, yy + 1, P['f1'])
        if p > 0.5:
            f.px(x + drift + 1, yy, P['f2'])
    f.done()
    frame(c, P['k0'], P['k2'], P['f2'])
    fill_edges(c, P['k2'], P['k0'], P['f0'], P['k1'], trim=P['f0'], lining_mark=(P['f3'], P['f1']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 5 GLACIER
def glacier():
    c = new_cape(); f = Front(c)
    P = dict(s0=hx('0b1a36'), s1=hx('12294f'), s2=hx('1b3d6b'), i0=hx('283a7a'), i1=hx('3f74b8'),
             i2=hx('86c3e8'), i3=hx('dcf6ff'), ol=hx('0a1430'), w=hx('ffffff'))
    bands(f, 0, 0, FW, FH, [(0, P['s0']), (18, P['s1']), (36, P['s2'])])
    def shard(tip, bl, br, ridge_bottom, sh):
        """tip, base-left, base-right, ridge foot; sh = shoulder drop. Lit left facet, dark right facet."""
        (tx, ty), (lx, ly), (rx, ry) = tip, bl, br
        sl = (lx, ty + sh); sr = (rx, ty + sh)
        rbx, rby = ridge_bottom
        f.poly([(tx, ty - 0.6), (sr[0] + 0.7, sr[1]), (rx + 0.7, ry + 1), (lx - 0.7, ly + 1), (sl[0] - 0.7, sl[1])], P['ol'])
        f.poly([(tx, ty + 0.6), (sl[0] + 0.3, sl[1] + 0.3), (lx + 0.3, ly + 1), (rbx, rby + 1), (rbx, ty + 2)], P['i2'])
        f.poly([(tx, ty + 0.6), (sr[0] - 0.3, sr[1] + 0.3), (rx - 0.3, ry + 1), (rbx, rby + 1), (rbx, ty + 2)], P['i1'])
        # cap facet (top-left catches the light)
        f.poly([(tx, ty + 0.6), (sl[0] + 0.3, sl[1] + 0.3), (rbx, ty + sh + 2.5)], P['i3'])
        f.poly([(tx, ty + 0.6), (sr[0] - 0.3, sr[1] + 0.3), (rbx, ty + sh + 2.5)], P['i2'])
        # inner fracture line on the lit face
        f.line(int(lx + 1), int(ty + sh + 6), int(rbx - 1), int(ty + sh + 9), P['i3'])
        f.line(int(rbx + 1), int(ty + sh + 13), int(rx - 1), int(ty + sh + 11), P['i2'])
        f.vline(int(lx + 1), int(ty + sh + 8), int(ty + sh + 16), P['i3'])
        # depth: lower part of the shadow facet shifts toward violet
        f.poly([(rbx, ty + sh + 10), (rx - 0.3, ty + sh + 6), (rx - 0.3, ry + 1), (rbx, rby + 1)], P['i0'])
    # back row
    shard((3, 28), (-2, 64), (9, 64), (4, 64), 6)
    shard((36, 22), (29, 64), (41, 64), (35, 64), 7)
    shard((28, 35), (23, 64), (33, 64), (28, 64), 6)
    # front row
    shard((9, 37), (4, 64), (15, 64), (10, 64), 6)
    shard((19, 9), (12, 64), (27, 64), (19, 64), 9)
    # icy floor
    for x in range(FW):
        h = 59 + (1 if (x // 5) % 2 else 0)
        f.vline(x, h, FH - 1, P['i0'])
        f.px(x, h, P['i1'])
    for x in (3, 4, 13, 24, 25, 34):
        f.px(x, 59 + (1 if (x // 5) % 2 else 0), P['i3'])
    # sparkles / stars
    for (x, y, s_, a, b) in ((6, 7, 1, 'i3', 'i1'), (33, 9, 0, 'i2', None), (26, 5, 0, 'i3', None), (12, 20, 0, 'i2', None),
                             (3, 18, 0, 'i2', None), (16, 15, 2, 'w', 'i3'), (8, 44, 0, 'w', None), (36, 31, 1, 'w', 'i3')):
        spark(f, x, y, s_, P[a], P[b] if b else None)
    f.done()
    frame(c, P['ol'], P['s1'], P['i3'])
    fill_edges(c, P['i2'], P['i0'], P['ol'], P['s0'], trim=P['i1'], lining_mark=(P['i3'], P['i1']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 6 SAKURA NIGHT
def sakura_night():
    c = new_cape(); f = Front(c)
    P = dict(n0=hx('150c24'), n1=hx('211336'), n2=hx('321b48'), m0=hx('fff2e3'), m1=hx('f1c9c2'),
             br0=hx('3a1830'), br1=hx('6e3550'), p0=hx('a8437a'), p1=hx('ef86ad'), p2=hx('ffd0e2'))
    bands(f, 0, 0, FW, FH, [(0, P['n0']), (30, P['n1'])])
    # moon (lit from top-left: shadow lower-right)
    mcx, mcy = 27.5, 14.5
    f.disc(mcx, mcy, 7.2, P['m1'])
    for y in range(FH):
        for x in range(FW):
            if math.hypot(x - mcx, y - mcy) <= 7.2 and math.hypot(x - mcx + 1.4, y - mcy + 1.4) <= 6.4:
                f.px(x, y, P['m0'])
    for (x, y) in ((25, 12), (26, 12), (29, 17), (24, 17)):
        f.px(x, y, P['m1'])
    # distant hill silhouette
    for x in range(FW):
        h = 56 + round(2.2 * math.sin(x * 0.23) + 1.4 * math.sin(x * 0.61 + 1))
        f.vline(x, h, FH - 1, P['n0'])
    # distant pagoda silhouette with one warm window
    pag = [
        "....0....",
        "...000...",
        ".0000000.",
        "...000...",
        "..00000..",
        "0000w0000",
        "...000...",
        "..00000..",
        "000000000",
        "..00000..",
        "..00w00..",
        "..00000..",
    ]
    f.sprite(24, 45, pag, {'0': P['n0'], 'w': P['p1']})
    # second, smaller branch entering from the right
    for (x0, y0, x1, y1) in ((40, 41, 33, 43), (33, 43, 29, 42)):
        f.line(x0, y0, x1, y1, P['br0']); f.line(x0, y0 - 1, x1, y1 - 1, P['br1'])
    f.line(36, 42, 35, 46, P['br0'])
    for (x, y) in ((34, 40), (30, 41)):
        f.sprite(x - 2, y - 2, [".22..", "2221.", ".2y1.", "1210.", ".11.."], {'2': P['p2'], '1': P['p1'], '0': P['p0'], 'y': P['m0']})
    for (x, y) in ((37, 44), (35, 47)):
        f.sprite(x - 1, y - 1, [".2.", "2y1", ".1."], {'2': P['p2'], '1': P['p1'], 'y': P['p0']})
    # branch: polyline from left edge, thickness tapering
    path = [(-2, 22, 3), (5, 24, 3), (11, 23, 2), (16, 26, 2), (21, 27, 2), (26, 31, 1), (31, 33, 1)]
    for (x0, y0, t0), (x1, y1, t1) in zip(path, path[1:]):
        for th in range(t0):
            f.line(x0, y0 + th, x1, y1 + th, P['br0'])
        f.line(x0, y0 - 1, x1, y1 - 1, P['br1'])  # lit top edge
    twigs = [((11, 23), (13, 18)), ((16, 26), (18, 33)), ((5, 24), (7, 30)), ((21, 27), (23, 22))]
    for (a, b) in twigs:
        f.line(a[0], a[1], b[0], b[1], P['br0'])
    # blossom sprite 5x5 (5 petals, notch, light from top-left)
    bl = [".22..", "2221.", ".2y1.", "1210.", ".11.."]
    bl2 = [".2.", "2y1", ".1."]
    big = [(9, 19), (14, 15), (17, 30), (4, 27), (22, 19), (27, 28), (12, 25)]
    for (x, y) in big:
        f.sprite(x - 2, y - 2, bl, {'2': P['p2'], '1': P['p1'], '0': P['p0'], 'y': P['m0']})
    for (x, y) in ((19, 24), (7, 31), (30, 31), (24, 33), (2, 21), (17, 21)):
        f.sprite(x - 1, y - 1, bl2, {'2': P['p2'], '1': P['p1'], 'y': P['p0']})
    # falling petals
    petal = [(8, 40, 0), (19, 43, 1), (14, 51, 1), (5, 50, 1), (21, 37, 0), (10, 58, 0), (18, 56, 1), (3, 44, 0)]
    for (x, y, k) in petal:
        if k:
            f.px(x, y, P['p2']); f.px(x + 1, y, P['p1']); f.px(x + 1, y + 1, P['p0'])
        else:
            f.px(x, y, P['p1']); f.px(x, y + 1, P['p0'])
    for (x, y) in ((4, 5), (14, 4), (36, 30), (2, 40), (10, 10), (35, 3)):
        f.px(x, y, P['m1'])
    f.done()
    frame(c, P['n0'], P['n2'], P['p1'])
    fill_edges(c, P['n2'], P['n0'], P['n0'], P['n1'], trim=P['p0'], lining_mark=(P['p2'], P['p1']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 7 CIRCUIT
def circuit():
    c = new_cape(); f = Front(c)
    P = dict(b0=hx('061012'), b1=hx('0a1a1e'), b2=hx('10292e'), d=hx('17484c'), t=hx('25a59c'),
             t2=hx('5ff2dc'), w=hx('d8fff6'), chip=hx('0d1418'), chip1=hx('24343c'))
    f.rect(0, 0, FW, FH, P['b1'])
    # subtle grid of pcb
    for y in range(0, FH, 4):
        for x in range(0, FW, 4):
            f.px(x, y, P['b2'])
    def trace(pts, col):
        for a, b in zip(pts, pts[1:]):
            f.line(a[0], a[1], b[0], b[1], col)
    def via(x, y, col):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            f.px(x + dx, y + dy, col)
        f.px(x, y, P['b0'])
    dim = [
        [(3, 0), (3, 8), (7, 12), (7, 20)], [(36, 0), (36, 6), (32, 10), (32, 16)],
        [(0, 46), (6, 46), (10, 42)], [(39, 50), (33, 50), (29, 54), (29, 60)],
        [(14, 63), (14, 56), (11, 53)], [(24, 0), (24, 5), (21, 8)], [(0, 30), (4, 30)],
    ]
    for pth in dim:
        trace(pth, P['d']); via(*pth[-1], P['d'])
    lit = [
        [(13, 24), (13, 16), (9, 12), (9, 3)], [(26, 24), (26, 18), (30, 14), (34, 14), (34, 3)],
        [(13, 38), (13, 44), (5, 52), (5, 60)], [(26, 38), (26, 45), (32, 51), (36, 51), (36, 60)],
        [(11, 31), (2, 31), (2, 40)], [(28, 31), (37, 31), (37, 22)], [(19, 38), (19, 59)],
    ]
    for pth in lit:
        trace(pth, P['t']); via(*pth[-1], P['t2'])
    # current pulses (bright dashes) on two lit traces
    for (x, y) in ((9, 8), (9, 9), (34, 8), (34, 9), (19, 50), (19, 51), (5, 56)):
        f.px(x, y, P['t2'])
    # chip
    f.rect(12, 24, 16, 15, P['chip'])
    f.hline(12, 27, 24, P['chip1']); f.vline(12, 24, 38, P['chip1'])
    f.hline(13, 27, 38, P['b0']); f.vline(27, 25, 38, P['b0'])
    for k in range(14, 27, 3):  # pins
        f.px(k, 23, P['t']); f.px(k, 39, P['t'])
    for k in range(26, 38, 3):
        f.px(11, k, P['t']); f.px(28, k, P['t'])
    # pin 1 dot
    f.px(14, 26, P['chip1'])
    # star glyph on chip
    spark(f, 20, 31, 3, P['w'], P['t2'], P['t'])
    f.px(20, 31, P['w'])
    f.done()
    frame(c, P['b0'], P['d'], P['t2'])
    fill_edges(c, P['d'], P['b0'], P['b0'], P['b1'], trim=P['d'], lining_mark=(P['t2'], P['t']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 8 ASTRAL MONOGRAM
def astral_monogram():
    c = new_cape(); f = Front(c)
    P = dict(v0=hx('0d0820'), v1=hx('170f36'), v2=hx('22164d'), v3=hx('34206e'),
             a0=hx('6a48e0'), a1=hx('4c8cff'), a2=hx('59d8ff'), a3=hx('d6f7ff'), w=hx('ffffff'))
    bands(f, 0, 0, FW, FH, [(0, P['v0']), (16, P['v1']), (38, P['v2'])])
    ocx, ocy, rx, ry = 19.5, 39.0, 16.5, 3.6
    def orbit(front):
        pts = set()
        for i in range(720):
            a = math.radians(i / 2)
            if (math.sin(a) > 0) != front:
                continue
            x = round(ocx + rx * math.cos(a)); y = round(ocy + ry * math.sin(a) - 2.0 * math.cos(a))
            pts.add((x, y))
        return pts
    for (x, y) in orbit(False):
        f.px(x, y, P['v3'])
    # soft stepped glow behind the apex
    for y in range(FH):
        for x in range(FW):
            if math.hypot(x - 19.5, (y - 30) * 0.55) < 9 and f.get(x, y) in (P['v1'], P['v2']):
                f.px(x, y, P['v3'] if math.hypot(x - 19.5, (y - 30) * 0.55) < 6 else P['v2'])
    # the A: two tapered legs meeting at a sharp apex; the star replaces the crossbar
    apex = (19.5, 8.0)
    for side in (-1, 1):
        foot = (19.5 + side * 14.5, 56.0)
        for y in range(7, 57):
            k = (y - apex[1]) / (foot[1] - apex[1])
            if k < 0:
                continue
            xc = apex[0] + (foot[0] - apex[0]) * k
            half = 0.7 + 2.4 * min(1, k * 2.4)
            for x in range(int(xc - half - 1), int(xc + half + 2)):
                if abs(x - xc) > half:
                    continue
                d = (x - xc) * side   # >0 = outer side of the leg
                col = P['a2'] if y < 22 else (P['a1'] if y < 44 else P['a0'])
                if side == -1 and d > half - 1.1:          # left leg outer edge faces the light
                    col = P['a3'] if y < 34 else P['a2']
                if side == 1 and d < -half + 1.1 and y > 10:  # right leg inner edge: secondary light
                    col = P['a2'] if y < 30 else P['a1']
                if side == 1 and d > half - 1.1:           # right leg outer edge in shadow
                    col = P['a1'] if y < 22 else P['a0']
                f.px(x, y, col)
    f.px(19, 7, P['w']); f.px(20, 7, P['a3'])
    for (x, y) in orbit(True):
        f.px(x, y, P['a3'] if x < 14 else (P['a2'] if x < 30 else P['a1']))
    # the star crossbar
    sx, sy = 19, 36
    spark(f, sx, sy, 3, P['w'], P['a3'], P['a2'])
    f.px(sx + 1, sy, P['w']); f.px(sx, sy + 1, P['a3']); f.px(sx + 1, sy + 1, P['a3'])
    f.px(sx - 4, sy, P['a2']); f.px(sx + 5, sy, P['a2']); f.px(sx, sy - 4, P['a2'])
    for (x, y, s_) in ((5, 7, 1), (34, 12, 0), (31, 4, 0), (7, 22, 0), (35, 29, 1), (3, 48, 0), (36, 58, 0), (9, 60, 0)):
        spark(f, x, y, s_, P['a3'], P['a0'])
    f.done()
    frame(c, P['v0'], P['v2'], P['a2'])
    fill_edges(c, P['a1'], P['v0'], P['v0'], P['v1'], trim=P['a0'], lining_mark=(P['a3'], P['a1']))
    copy_elytra(c)
    return c


CAPES = [
    ('eclipse', eclipse, 'Eclipse', 'Eclissi'),
    ('comet_trail', comet_trail, 'Comet Trail', 'Scia di Cometa'),
    ('royal_crest', royal_crest, 'Royal Crest', 'Stemma Reale'),
    ('ember', ember, 'Ember', 'Brace'),
    ('glacier', glacier, 'Glacier', 'Ghiacciaio'),
    ('sakura_night', sakura_night, 'Sakura Night', 'Notte di Sakura'),
    ('circuit', circuit, 'Circuit', 'Circuito'),
    ('astral_monogram', astral_monogram, 'Astral Monogram', 'Monogramma Astral'),
]
