"""Astral Collection - cape drop 2 (free for everyone): midnight_tide, solar_flare, emerald_rune, frost_star.
Same layout / helpers as capes.py: vanilla 64x32 cape layout authored at 4x (256x128), front art 40x64 at (4,4),
edges + lining + elytra region painted. Original hand-placed pixel art, top-left light."""
import math
from px import hx
from capes import new_cape, Front, frame, fill_edges, copy_elytra, bands, spark, FW, FH


# ------------------------------------------------------------------ 9 MIDNIGHT TIDE
def midnight_tide():
    c = new_cape(); f = Front(c)
    P = dict(n0=hx('060b1f'), n1=hx('0a1430'), n2=hx('0f1d45'), n3=hx('15285a'), n4=hx('1d3670'),
             s0=hx('5d6f95'), s1=hx('9aa8c4'), s2=hx('d5dcea'), w=hx('ffffff'), moon=hx('e9edf5'), mshade=hx('aeb9cf'))
    bands(f, 0, 0, FW, FH, [(0, P['n0']), (14, P['n1']), (30, P['n2']), (44, P['n3']), (56, P['n4'])])
    # crescent moon, top-left (light source)
    mx, my = 11.5, 11.5
    for y in range(FH):
        for x in range(FW):
            d = math.hypot(x - mx, y - my); d2 = math.hypot(x - mx - 2.6, y - my + 1.4)
            if d < 5.2 and d2 >= 4.6:
                f.px(x, y, P['moon'] if d < 4.4 else P['mshade'])
    f.px(8, 9, P['w']); f.px(8, 10, P['w'])
    # wave lines: each crest is a silver sine stroke with a dim echo underneath and a bright lit crest
    waves = [  # (base y, amplitude, wavelength, phase, colour ramp)
        (26, 1.0, 20, 0.0, ('s0', 's0', 's1')),
        (32, 1.2, 18, 1.4, ('s0', 's1', 's1')),
        (38, 1.4, 16, 2.6, ('s0', 's1', 's2')),
        (44, 1.5, 15, 0.7, ('s1', 's1', 's2')),
        (50, 1.6, 14, 2.0, ('s1', 's2', 's2')),
        (56, 1.7, 13, 3.3, ('s1', 's2', 'w')),
    ]
    for (by, amp, wl, ph, (_e, body, crest)) in waves:
        prev = None
        for x in range(FW):
            y = by + round(amp * math.sin(2 * math.pi * x / wl + ph))
            # fill the water just below the line slightly lighter for depth
            f.px(x, y + 2, P['n3'] if by < 44 else P['n4'])
            if prev is not None and abs(y - prev) > 1:
                f.vline(x, min(y, prev) + 1, max(y, prev) - 1, P[body])
            f.px(x, y, P[body])
            # crest highlight where the slope turns over (top of the wave)
            dy = math.cos(2 * math.pi * x / wl + ph)
            if abs(dy) < 0.35 and math.sin(2 * math.pi * x / wl + ph) < 0:
                f.px(x, y, P[crest]); f.px(x, y - 1, P['s0'])
            prev = y
    # foam dots on the bottom crests
    for (x, y) in ((6, 51), (17, 46), (29, 52), (34, 40), (3, 39), (24, 34)):
        f.px(x, y, P['s2'])
    # stars
    for (x, y, s_, a, b) in ((30, 5, 1, 's2', 's0'), (35, 13, 0, 's1', None), (23, 4, 0, 's0', None), (4, 19, 0, 's1', None),
                             (26, 15, 0, 's2', None), (36, 20, 0, 's0', None), (19, 8, 0, 's1', None)):
        spark(f, x, y, s_, P[a], P[b] if b else None)
    f.done()
    frame(c, P['n0'], P['n2'], P['s1'])
    fill_edges(c, P['n3'], P['n0'], P['n0'], P['n1'], trim=P['s0'], lining_mark=(P['s2'], P['s0']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 10 SOLAR FLARE
def solar_flare():
    c = new_cape(); f = Front(c)
    P = dict(b0=hx('2a0b0a'), b1=hx('451410'), b2=hx('6a2112'), r0=hx('9c3514'), r1=hx('c9541a'),
             r2=hx('ec7f22'), g0=hx('f7a531'), g1=hx('ffc94a'), g2=hx('ffe795'), w=hx('fff8e0'))
    cx, cy = 19.5, 24.5
    # background radial glow
    for y in range(FH):
        for x in range(FW):
            d = math.hypot(x - cx, (y - cy) * 0.85)
            col = P['b0']
            for r, k in ((34, 'b1'), (24, 'b2')):
                if d < r:
                    col = P[k]
            f.px(x, y, col)
    # sunburst rays: 16 wedges, alternating long/short, two tones (lit half = top-left)
    n = 16
    for y in range(FH):
        for x in range(FW):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if d < 9:
                continue
            a = (math.atan2(dy, dx) + 2 * math.pi) % (2 * math.pi)
            k = int(a / (2 * math.pi / n) + 0.5) % n
            centre = k * 2 * math.pi / n
            off = abs((a - centre + math.pi) % (2 * math.pi) - math.pi)
            long_ = k % 2 == 0
            reach = 30 if long_ else 19
            half = (2 * math.pi / n) * (0.30 if long_ else 0.22) * max(0.25, 1 - (d - 9) / (reach - 9))
            if d < reach and off < half:
                lit = math.cos(centre - math.radians(225)) > -0.2  # toward top-left
                if long_:
                    col = P['r2'] if lit else P['r1']
                    if d > reach - 6:
                        col = P['r1'] if lit else P['r0']
                    if off < half * 0.35 and d < reach - 3:
                        col = P['g0'] if lit else P['r2']
                else:
                    col = P['r1'] if lit else P['r0']
                f.px(x, y, col)
    # corona ring + sun disc
    f.ring(cx, cy, 8.2, 9.6, P['r2'])
    f.disc(cx, cy, 8.2, P['g0'])
    f.disc(cx - 0.8, cy - 0.8, 6.6, P['g1'])
    f.disc(cx - 2.0, cy - 2.0, 3.6, P['g2'])
    f.disc(cx - 3.0, cy - 3.0, 1.2, P['w'])
    # flare loop (prominence) off the lower-right limb
    for t in range(0, 181, 4):
        a = math.radians(t)
        x = round(cx + 8.5 + 3.5 * math.cos(a) * 0.9 - 1)
        y = round(cy + 6 - 3.5 * math.sin(a))
        f.px(x, y, P['g1'] if t < 90 else P['r2'])
    # drifting embers
    for (x, y, s_, a, b) in ((5, 4, 1, 'g1', 'r1'), (34, 6, 0, 'g0', None), (3, 44, 0, 'g0', None), (36, 47, 1, 'g1', 'r1'),
                             (10, 55, 0, 'r2', None), (29, 58, 0, 'g0', None), (20, 51, 2, 'w', 'g1'), (31, 36, 0, 'g2', None)):
        spark(f, x, y, s_, P[a], P[b] if b else None)
    # horizon band at the bottom: three stepped dunes in silhouette
    for x in range(FW):
        h = 60 + round(1.3 * math.sin(x / 5.0 + 1)) 
        f.vline(x, h, FH - 1, P['b0'])
        f.px(x, h, P['r0'])
    f.done()
    frame(c, P['b0'], P['r0'], P['g1'])
    fill_edges(c, P['r1'], P['b0'], P['b0'], P['b1'], trim=P['r0'], lining_mark=(P['g1'], P['r2']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 11 EMERALD RUNE
def emerald_rune():
    c = new_cape(); f = Front(c)
    P = dict(d0=hx('03140d'), d1=hx('062018'), d2=hx('0a2e21'), d3=hx('0f3f2c'), st=hx('1a5a3e'),
             g0=hx('1f8a52'), g1=hx('2fc46e'), g2=hx('7cf2a4'), w=hx('e6fff0'))
    bands(f, 0, 0, FW, FH, [(0, P['d0']), (12, P['d1']), (50, P['d0'])])
    cx, cy = 19.5, 30.5
    # soft glow behind the sigil (stepped)
    for y in range(FH):
        for x in range(FW):
            d = abs(x - cx) + abs(y - cy) * 0.75
            if d < 13:
                f.px(x, y, P['d3'])
            elif d < 18 and (x + y) % 2 == 0:
                f.px(x, y, P['d2'])
            elif d < 18:
                f.px(x, y, P['d2'] if d < 16 else None)

    def glow_line(x0, y0, x1, y1):
        """Glowing stroke: dim halo pixels around a bright core."""
        pts = []
        n = max(abs(x1 - x0), abs(y1 - y0)) * 2 + 1
        for k in range(n + 1):
            t = k / n
            pts.append((round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t)))
        for (x, y) in pts:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if f.get(x + dx, y + dy) not in (P['g1'], P['g2'], P['w']):
                    f.px(x + dx, y + dy, P['g0'])
        for (x, y) in pts:
            f.px(x, y, P['g1'])
        return pts

    # outer diamond frame (rotated square), with notched corners
    top, bot, lft, rgt = (19, 14), (19, 47), (5, 30), (34, 30)
    for a, b in ((top, rgt), (rgt, bot), (bot, lft), (lft, top)):
        glow_line(a[0], a[1], b[0], b[1])
    # inner hexagon-ish ring
    hexp = [(19, 21), (26, 26), (26, 35), (19, 40), (12, 35), (12, 26)]
    for k in range(6):
        a, b = hexp[k], hexp[(k + 1) % 6]
        glow_line(a[0], a[1], b[0], b[1])
    # central stave with three branches (original glyph): vertical spine, chevron up, bar, hook down
    glow_line(19, 18, 19, 43)
    glow_line(15, 27, 19, 23); glow_line(23, 27, 19, 23)          # upper chevron
    glow_line(16, 31, 22, 31)                                      # bar
    glow_line(19, 35, 23, 38)                                      # lower right tick
    glow_line(19, 35, 15, 38)                                      # lower left tick
    # bright cores (hot spots) where strokes cross
    for (x, y) in ((19, 23), (19, 31), (19, 35), (19, 14), (19, 47), (5, 30), (34, 30)):
        f.px(x, y, P['g2'])
    spark(f, 19, 31, 1, P['w'], P['g2'])
    # corner glyph stones: small carved tablets with a dot-and-bar mark
    def tablet(x, y, mark):
        f.rect(x, y, 5, 6, P['d3'])
        f.hline(x, x + 4, y, P['st']); f.vline(x, y, y + 5, P['st'])
        for (dx, dy) in mark:
            f.px(x + dx, y + dy, P['g1'])
    tablet(3, 4, ((2, 1), (2, 2), (1, 3), (3, 3), (2, 4)))
    tablet(32, 4, ((1, 1), (2, 2), (3, 3), (1, 4), (3, 1)))
    tablet(3, 54, ((1, 2), (2, 2), (3, 2), (2, 1), (2, 4)))
    tablet(32, 54, ((1, 1), (1, 2), (1, 3), (2, 3), (3, 4)))
    # floating motes
    for (x, y, s_) in ((11, 9, 0), (28, 11, 0), (7, 44, 0), (31, 46, 0), (14, 52, 0), (25, 55, 0), (36, 22, 0), (2, 22, 0)):
        spark(f, x, y, s_, P['g1'], None)
    f.done()
    frame(c, P['d0'], P['d2'], P['g1'])
    fill_edges(c, P['d3'], P['d0'], P['d0'], P['d1'], trim=P['st'], lining_mark=(P['g2'], P['g0']))
    copy_elytra(c)
    return c


# ------------------------------------------------------------------ 12 FROST STAR
def frost_star():
    c = new_cape(); f = Front(c)
    P = dict(b0=hx('2a5c8c'), b1=hx('3a78a8'), b2=hx('5294c2'), b3=hx('74b2da'), b4=hx('a3d2ee'),
             i0=hx('c9e8f8'), w=hx('ffffff'), ol=hx('1d4670'))
    bands(f, 0, 0, FW, FH, [(0, P['b0']), (10, P['b1']), (24, P['b2']), (40, P['b1']), (54, P['b0'])])
    cx, cy = 19.5, 29.5
    # halo rings behind the crystal
    f.disc(cx, cy, 15.5, P['b1'])
    f.ring(cx, cy, 14.5, 15.5, P['b3'])
    f.disc(cx, cy, 11.5, P['b2'])
    f.ring(cx, cy, 11.0, 11.6, P['b3'])
    f.disc(cx, cy, 5.5, P['b3'])
    # six-armed star crystal: each arm = shaft + two pairs of side barbs + diamond tip
    def arm(ang):
        a = math.radians(ang)
        ux, uy = math.cos(a), -math.sin(a)
        px_, py_ = -uy, ux
        lit = math.cos(a - math.radians(135)) > 0  # arms toward top-left are brighter
        core = P['w']; side = P['i0'] if lit else P['b4']
        side_b = P['b4'] if lit else P['b3']
        for k in range(0, 14 * 4):
            r = k / 4
            f.px(round(cx + ux * r), round(cy + uy * r), core)
            if r < 10:
                for s in (-1, 1):
                    f.px(round(cx + ux * r + px_ * 0.7 * s), round(cy + uy * r + py_ * 0.7 * s), side if s < 0 else side_b)
        for base, ln in ((5.5, 3.5), (9.0, 2.5)):
            for s in (-1, 1):
                bx = cx + ux * base; by = cy + uy * base
                # barb points outward at 60 deg
                ba = a + s * math.radians(55)
                for k in range(0, int(ln * 4) + 1):
                    r = k / 4
                    f.px(round(bx + math.cos(ba) * r), round(by - math.sin(ba) * r), P['i0'] if k < ln * 3 else core)
        tx, ty = cx + ux * 14.5, cy + uy * 14.5
        f.px(round(tx), round(ty), core)
    for ang in (90, 150, 210, 270, 330, 30):
        arm(ang)
    # centre gem: hexagon of white with icy facets
    f.disc(cx, cy, 2.6, P['i0'])
    f.disc(cx - 0.5, cy - 0.5, 1.4, P['w'])
    # small diagonal sparkle accents between arms
    for ang in (0, 60, 120, 180, 240, 300):
        a = math.radians(ang)
        f.px(round(cx + math.cos(a) * 6.5), round(cy - math.sin(a) * 6.5), P['i0'])
    # background sparkles + drifting snow
    for (x, y, s_, a, b) in ((5, 5, 1, 'w', 'b4'), (34, 8, 2, 'w', 'i0'), (28, 3, 0, 'i0', None), (3, 15, 0, 'b4', None),
                             (36, 49, 1, 'w', 'b4'), (4, 50, 0, 'i0', None), (12, 57, 0, 'b4', None), (27, 58, 0, 'i0', None),
                             (8, 47, 2, 'w', 'i0'), (33, 60, 0, 'b4', None), (16, 6, 0, 'b4', None)):
        spark(f, x, y, s_, P[a], P[b] if b else None)
    f.done()
    frame(c, P['ol'], P['b1'], P['i0'])
    fill_edges(c, P['b3'], P['ol'], P['ol'], P['b0'], trim=P['b2'], lining_mark=(P['w'], P['b4']))
    copy_elytra(c)
    return c


CAPES2 = [
    ('midnight_tide', midnight_tide, 'Midnight Tide', 'Marea di mezzanotte'),
    ('solar_flare', solar_flare, 'Solar Flare', 'Brillamento solare'),
    ('emerald_rune', emerald_rune, 'Emerald Rune', 'Runa smeraldo'),
    ('frost_star', frost_star, 'Frost Star', 'Stella di ghiaccio'),
]
