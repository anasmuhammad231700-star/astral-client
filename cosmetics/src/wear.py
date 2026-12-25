"""Astral Collection - headwear + bodywear: geometry (Minecraft box-UV cuboids) and hand-painted atlases.
All geometry in model pixels (1/16 block), MC model space: +x = player's LEFT, +y = DOWN, -z = FRONT.
Textures: declared UV size (tw,th) in model units; PNG is painted at DENS px per unit (2x)."""
import math
from px import Canvas, hx

DENS = 2


def faces(uv, size):
    """Box-UV face rectangles in MODEL UNITS (u, v, w, h) - identical to vanilla ModelPart/ModelBox."""
    u, v = uv
    w, h, d = size
    return {
        'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
        'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
        'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h),
    }


class Face:
    """Paint inside one face at DENS px/unit; local coords 0..W-1, 0..H-1."""
    def __init__(self, c, rect):
        self.c = c
        u, v, w, h = rect
        self.x0, self.y0, self.W, self.H = int(u * DENS), int(v * DENS), int(w * DENS), int(h * DENS)

    def px(self, x, y, col):
        if 0 <= x < self.W and 0 <= y < self.H and col is not None:
            self.c.p[self.x0 + x, self.y0 + y] = col

    def fill(self, col):
        for y in range(self.H):
            for x in range(self.W):
                self.px(x, y, col)

    def clear(self, x, y):
        if 0 <= x < self.W and 0 <= y < self.H:
            self.c.p[self.x0 + x, self.y0 + y] = (0, 0, 0, 0)


def cube(name, follows, pivot, rot, origin, size, uv, inflate=0.0):
    return dict(name=name, follows=follows, pivot=list(pivot), rot=list(rot), origin=list(origin),
                size=list(size), uv=list(uv), inflate=inflate)


# =========================================================== BANDANA
BANDANA_TEX = (32, 32)
BANDANA_CUBES = [
    cube('band', 'head', (0, 0, 0), (0, 0, 0), (-4, -7.6, -4), (8, 3, 8), (0, 0), 0.55),
    cube('knot', 'head', (0, 0, 0), (0, 0, 0), (-1, -7.1, 4.1), (2, 2, 1), (0, 12), 0.45),
    cube('tail_right', 'head', (-0.6, -5.4, 5.3), (18, 0, 16), (-1.5, 0, 0), (3, 6, 0), (8, 12), 0.0),
    cube('tail_left', 'head', (0.6, -5.4, 5.3), (18, 0, -16), (-1.5, 0, 0), (3, 6, 0), (14, 12), 0.0),
]
BANDANAS = {
    'bandana_paisley': dict(en='Paisley Bandana', it='Bandana Paisley',
                            P=dict(hl=hx('f2665a'), base=hx('c9303a'), sh=hx('8c1838'), deep=hx('560f2c'),
                                   m1=hx('fff0e0'), m2=hx('f4b88e'))),
    'bandana_onyx': dict(en='Onyx Bandana', it='Bandana Onice',
                         P=dict(hl=hx('3a3a4a'), base=hx('24242f'), sh=hx('15151d'), deep=hx('0b0b10'),
                                m1=hx('e2e2ec'), m2=hx('8a8aa0'))),
    'bandana_bluecamo': dict(en='Blue Camo Bandana', it='Bandana Mimetica Blu',
                             P=dict(hl=hx('7fa9dc'), base=hx('3e6aa8'), sh=hx('274a80'), deep=hx('172c52'),
                                    m1=hx('9fc2ea'), m2=hx('1d3864'))),
    'bandana_tricolore': dict(en='Tricolore Bandana', it='Bandana Tricolore',
                              P=dict(g=hx('23a05a'), gs=hx('137048'), w=hx('f5f4ee'), ws=hx('c9ced3'),
                                     r=hx('d8343c'), rs=hx('99203a'), deep=hx('4a1028'))),
}


def _band_strip(kind, P, W=64, H=6):
    """Continuous strip that wraps the head (west|north|east|south). Returns 2D list of colours."""
    g = [[None] * W for _ in range(H)]
    if kind == 'bandana_tricolore':
        for x in range(W):
            g[0][x] = P['g']; g[1][x] = P['g']
            g[2][x] = P['w']; g[3][x] = P['w']
            g[4][x] = P['r']; g[5][x] = P['rs']
        shade = {P['g']: P['gs'], P['w']: P['ws'], P['r']: P['rs']}
        for (x, y) in ((51, 1), (52, 2), (53, 3), (54, 4), (60, 1), (59, 2), (58, 3), (57, 4)):
            g[y][x] = shade.get(g[y][x], g[y][x])
        return g
    for x in range(W):
        g[0][x] = P['hl']
        for y in range(1, 5):
            g[y][x] = P['base']
        g[5][x] = P['sh']
    if kind == 'bandana_paisley':
        # original "teardrop curl" motif, 8 px period, alternating up/down rows
        tile = ["..n.....",
                ".nm...o.",
                ".nn..o.o",
                "..nn..o."]
        for k in range(0, W, 8):
            for j, row in enumerate(tile):
                for i, ch in enumerate(row):
                    if ch != '.':
                        yy = 1 + j
                        g[yy][(k + i) % W] = {'n': P['m2'], 'm': P['m1'], 'o': P['m2']}[ch]
        for k in range(0, W, 8):   # tiny dots on the edges
            g[5][(k + 6) % W] = P['deep']
    elif kind == 'bandana_onyx':
        # interlocking chevrons (no skulls): rows 1..4, 8 px period, plus pinstripe edges
        tile = ["........",
                "mm...mm.",
                "..m.m..m",
                "...n...."]
        tile = ["m......m",
                ".m....m.",
                "..m..m..",
                "...mm..."]
        for k in range(0, W, 8):
            for j, row in enumerate(tile):
                for i, ch in enumerate(row):
                    if ch != '.':
                        g[1 + j][(k + i) % W] = P['m1'] if j < 2 else P['m2']
            g[2][(k + 0) % W] = P['m2']; g[3][(k + 3) % W] = P['base']; g[3][(k + 4) % W] = P['base']
            g[4][(k + 3) % W] = P['m1']; g[4][(k + 4) % W] = P['m1']
    elif kind == 'bandana_bluecamo':
        # hand-placed camo blobs on a 32 px repeat (no noise): (x,y,w) runs
        light = [(1, 1, 4), (0, 2, 3), (9, 3, 5), (10, 4, 3), (19, 1, 3), (18, 2, 5), (27, 3, 4), (28, 1, 2)]
        dark = [(5, 3, 4), (6, 4, 2), (13, 1, 4), (14, 2, 2), (23, 3, 4), (22, 4, 3), (30, 2, 2)]
        for rep in (0, 32):
            for (x, y, w) in light:
                for i in range(w):
                    g[y][(rep + x + i) % W] = P['m1']
            for (x, y, w) in dark:
                for i in range(w):
                    g[y][(rep + x + i) % W] = P['m2']
            for x in (2, 11, 20, 29):
                g[0][(rep + x) % W] = P['m1']
            for x in (7, 15, 25):
                g[5][(rep + x) % W] = P['deep']
    # gather creases toward the knot (back = south face: strip x 48..63, centre 56)
    for (x, y) in ((51, 1), (52, 2), (53, 3), (54, 4), (60, 1), (59, 2), (58, 3), (57, 4)):
        if g[y][x] == P['base']:
            g[y][x] = P['sh']
    return g


def paint_bandana(kind):
    P = BANDANAS[kind]['P']
    c = Canvas(BANDANA_TEX[0] * DENS, BANDANA_TEX[1] * DENS)
    strip = _band_strip(kind, P)
    F = faces((0, 0), (8, 3, 8))
    order = ['west', 'north', 'east', 'south']
    for k, name in enumerate(order):
        f = Face(c, F[name])
        for y in range(f.H):
            for x in range(f.W):
                f.px(x, y, strip[y][k * 16 + x])
    # top/bottom of the band: only a 1px rim is ever visible (inside is hidden by the head)
    rim_top = P.get('hl', P.get('g')); rim_bot = P.get('sh', P.get('rs'))
    for name, col in (('up', rim_top), ('down', rim_bot)):
        f = Face(c, F[name])
        for y in range(f.H):
            for x in range(f.W):
                if x in (0, f.W - 1) or y in (0, f.H - 1):
                    f.px(x, y, col)
    # knot 2x2x1 (+0.5): pinched cloth, light top-left
    K = faces((0, 12), (2, 2, 1))
    base = P.get('base', P.get('w')); hl = P.get('hl', P.get('g')); sh = P.get('sh', P.get('rs')); deep = P['deep']
    knot = ["hhbb", "hbbs", "bbss", "bssd"]
    if kind == 'bandana_tricolore':
        knot = ["ggww", "gwwr", "gwrr", "wrrd"]
        cm = dict(g=P['g'], w=P['w'], r=P['r'], d=P['rs'])
    else:
        cm = dict(h=hl, b=base, s=sh, d=deep)
    for name in ('south', 'north'):
        f = Face(c, K[name])
        for y in range(f.H):
            for x in range(f.W):
                f.px(x, y, cm[knot[y][x]])
    for name in ('west', 'east', 'up', 'down'):
        f = Face(c, K[name]); f.fill(sh if name != 'up' else hl)
    # tails 3x6x0: north (faces the head) + south (outside)
    for uv in ((8, 12), (14, 12)):
        T = faces(uv, (3, 6, 0))
        for name in ('north', 'south'):
            f = Face(c, T[name])
            for y in range(f.H):
                for x in range(f.W):
                    if kind == 'bandana_tricolore':
                        col = (P['g'], P['g'], P['w'], P['w'], P['r'], P['rs'])[x]
                        if y == 0:
                            col = (P['gs'], P['gs'], P['ws'], P['ws'], P['rs'], P['rs'])[x]
                    else:
                        col = base
                        if x == 0:
                            col = hl
                        if x == f.W - 1:
                            col = sh
                        if y == 0:
                            col = sh   # tucked under the knot
                        if kind == 'bandana_paisley' and (x, y) in ((2, 3), (1, 4), (2, 4), (3, 8), (2, 9), (3, 9)):
                            col = P['m2']
                        if kind == 'bandana_onyx' and y in (4, 8) and 0 < x < 5:
                            col = P['m2']
                        if kind == 'bandana_bluecamo' and (x, y) in ((1, 3), (2, 3), (2, 4), (3, 7), (4, 7), (3, 8)):
                            col = P['m1'] if y < 6 else P['m2']
                    if name == 'north':
                        # inner side is in shadow
                        col = sh if col == base else col
                    f.px(x, y, col)
                # crease line down the tail
            if kind != 'bandana_tricolore':
                for y in range(2, f.H - 2, 3):
                    f.px(3, y, P['sh'])
            # V-notched (swallowtail) end
            f.clear(2, f.H - 1); f.clear(3, f.H - 1); f.clear(2, f.H - 2) if False else None
            f.px(1, f.H - 1, deep if kind != 'bandana_tricolore' else P['rs'])
            f.px(4, f.H - 1, deep if kind != 'bandana_tricolore' else P['rs'])
    return c


# =========================================================== SNAPBACK
CAP_TEX = (32, 32)
CAP_CUBES = [
    cube('crown', 'head', (0, 0, 0), (0, 0, 0), (-4, -9, -4), (8, 3, 8), (0, 0), 0.55),
    cube('dome', 'head', (0, 0, 0), (0, 0, 0), (-3, -10, -3), (6, 1, 6), (0, 11), 0.3),
    cube('button', 'head', (0, 0, 0), (0, 0, 0), (-1, -11, -1), (2, 1, 2), (24, 11), -0.2),
    cube('brim', 'head', (0, 0, 0), (0, 0, 0), (-4.5, -6, -9.5), (9, 1, 5), (0, 18), 0.0),
]
CAPS = {
    'snapback_nightfall': dict(en='Nightfall Snapback', it='Snapback Nightfall',
                               P=dict(hl=hx('3a3550'), base=hx('24203a'), sh=hx('15122a'), deep=hx('0b0918'),
                                      b_hl=hx('8a63e8'), b_base=hx('6a44c8'), b_sh=hx('472c94'), under=hx('1d6f7a'),
                                      logo=hx('6ff0ff'), logo2=hx('d8fbff'), strap=hx('0b0918'), snap=hx('b8c0cc'))),
    'snapback_sandstone': dict(en='Sandstone Snapback', it='Snapback Sabbia',
                               P=dict(hl=hx('f3e6c8'), base=hx('dccaa2'), sh=hx('b39a72'), deep=hx('7c6246'),
                                      b_hl=hx('3f7a55'), b_base=hx('2b5f40'), b_sh=hx('1c432f'), under=hx('9a3b2e'),
                                      logo=hx('2b5f40'), logo2=hx('3f7a55'), strap=hx('5a4532'), snap=hx('e9eef2'))),
}


def paint_cap(kind):
    P = CAPS[kind]['P']
    c = Canvas(CAP_TEX[0] * DENS, CAP_TEX[1] * DENS)
    F = faces((0, 0), (8, 3, 8))
    # crown sides (16x6 px each): panel seams + light top-left
    for name in ('west', 'north', 'east', 'south'):
        f = Face(c, F[name])
        lit = name in ('west', 'north')
        for y in range(f.H):
            for x in range(f.W):
                col = P['base']
                if y == 0:
                    col = P['hl']
                if y >= f.H - 1:
                    col = P['sh']
                if not lit and y >= f.H - 2:
                    col = P['sh']
                f.px(x, y, col)
        if name == 'north':
            # front panels: centre seam + embroidered star badge
            for y in range(0, f.H):
                f.px(7, y, P['sh']) if y < 1 else None
            star = ["..a..", ".aba.", "abbba", ".aba.", "..a.."]
            for j, row in enumerate(star):
                for i, ch in enumerate(row):
                    if ch != '.':
                        f.px(6 + i, 0 + j, P['logo'] if ch == 'a' else P['logo2'])
        else:
            for x in (4, 11):
                f.px(x, 1, P['sh']); f.px(x, 2, P['sh'])
        if name == 'south':
            # snapback opening + strap with snaps
            for y in range(2, f.H):
                for x in range(5, 11):
                    f.px(x, y, P['deep'])
            for x in range(4, 12):
                f.px(x, 1, P['sh'])
            for x in range(3, 13):
                f.px(x, f.H - 2, P['strap']); f.px(x, f.H - 1, P['strap'])
            for x in (5, 7, 9):
                f.px(x, f.H - 2, P['snap'])
    for name in ('up',):
        f = Face(c, F[name]); f.fill(P['hl'])
        for x in range(f.W):
            f.px(x, f.H - 1, P['base']); f.px(x, 0, P['base'])
        for y in range(f.H):
            f.px(f.W - 1, y, P['base']); f.px(0, y, P['base'])
    Face(c, F['down']).fill(P['deep'])
    # dome (6x1x6): top lit with 6-panel seams meeting at the button
    D = faces((0, 11), (6, 1, 6))
    f = Face(c, D['up']); f.fill(P['hl'])
    for k in range(12):
        f.px(k, k, P['base']); f.px(11 - k, k, P['base'])
    for y in range(12):
        f.px(11, y, P['base'])
    for x in range(12):
        f.px(x, 11, P['base'])
    for name in ('west', 'north', 'east', 'south'):
        ff = Face(c, D[name]); ff.fill(P['hl'] if name in ('west', 'north') else P['base'])
    Face(c, D['down']).fill(P['base'])
    B = faces((24, 11), (2, 1, 2))
    for name, fc in B.items():
        Face(c, fc).fill(P['b_base'] if name != 'up' else P['b_hl'])
    # brim 9x1x5: top flat + stitching rows, edge, green underbrim
    R = faces((0, 18), (9, 1, 5))
    f = Face(c, R['up']); f.fill(P['b_base'])
    for x in range(f.W):
        f.px(x, f.H - 1, P['b_hl'])               # front edge (t=1 is the edge nearest the face? no: t=1 => z0 = far front)
    for y in range(f.H):
        f.px(0, y, P['b_hl']); f.px(f.W - 1, y, P['b_sh'])
    for x in range(2, f.W - 2, 2):                # stitching rows
        f.px(x, f.H - 3, P['b_hl']); f.px(x, f.H - 5, P['b_sh'])
    f = Face(c, R['down']); f.fill(P['under'])
    for name in ('north', 'west', 'east', 'south'):
        ff = Face(c, R[name]); ff.fill(P['b_sh'] if name != 'north' else P['b_base'])
        if name == 'north':
            for x in range(ff.W):
                ff.px(x, 0, P['b_hl'])
    return c


# =========================================================== BACKPACK
PACK_TEX = (64, 32)
PACK_CUBES = [
    cube('pack', 'body', (0, 0, 0), (0, 0, 0), (-3, 1, 2), (6, 8, 3), (0, 0), 0.25),
    cube('lid', 'body', (0, 0, 0), (0, 0, 0), (-3, 0.8, 2), (6, 2, 3), (18, 0), 0.45),
    cube('pocket', 'body', (0, 0, 0), (0, 0, 0), (-2, 5, 5), (4, 3, 1), (18, 6), 0.1),
    cube('strap_right_front', 'body', (0, 0, 0), (0, 0, 0), (-3, 0, -2.35), (1, 8, 0), (36, 0), 0.0),
    cube('strap_left_front', 'body', (0, 0, 0), (0, 0, 0), (2, 0, -2.35), (1, 8, 0), (38, 0), 0.0),
    cube('strap_right_top', 'body', (0, 0, 0), (0, 0, 0), (-3, -0.3, -2.35), (1, 0, 5), (40, 0), 0.0),
    cube('strap_left_top', 'body', (0, 0, 0), (0, 0, 0), (2, -0.3, -2.35), (1, 0, 5), (40, 6), 0.0),
]
PACKS = {
    'backpack_trailblazer': dict(en='Trailblazer Backpack', it='Zaino Trailblazer',
                                 P=dict(hl=hx('e0bf86'), base=hx('c39a5e'), sh=hx('8f6a3e'), deep=hx('5a3f2a'),
                                        a_hl=hx('9a5f35'), a=hx('6e3f22'), a_sh=hx('46261a'), metal=hx('f0cf6a'), metal2=hx('a87d2c'))),
    'backpack_nebula': dict(en='Nebula Backpack', it='Zaino Nebula',
                            P=dict(hl=hx('4a4f8a'), base=hx('323769'), sh=hx('20234a'), deep=hx('12132e'),
                                   a_hl=hx('9d74ff'), a=hx('7650dc'), a_sh=hx('4d2f9e'), metal=hx('6ff0ff'), metal2=hx('2aa7c4'))),
}


def paint_pack(kind):
    P = PACKS[kind]['P']
    c = Canvas(PACK_TEX[0] * DENS, PACK_TEX[1] * DENS)
    M = faces((0, 0), (6, 8, 3))
    lit = {'west': 'hl', 'north': 'sh', 'east': 'base', 'south': 'base', 'up': 'hl', 'down': 'deep'}
    for name, rc in M.items():
        f = Face(c, rc); f.fill(P[lit[name]])
        if name in ('south', 'west', 'east'):
            # fabric seams: vertical piping 1px in from each edge, darker bottom
            for y in range(f.H):
                f.px(0, y, P['sh']); f.px(f.W - 1, y, P['sh'])
            for x in range(f.W):
                f.px(x, f.H - 1, P['deep']); f.px(x, f.H - 2, P['sh'])
        if name == 'south':
            for y in range(1, f.H - 2):
                f.px(1, y, P['hl'])
            # zip line across the middle with pull
            for x in range(2, f.W - 2):
                f.px(x, 9, P['a_sh'])
            f.px(3, 10, P['metal']); f.px(3, 11, P['metal2'])
            # side compression straps
            for y in range(2, f.H - 2):
                f.px(2, y, P['a']); f.px(f.W - 3, y, P['a_sh'])
            f.px(2, 7, P['metal']); f.px(f.W - 3, 7, P['metal2'])
        if name in ('west', 'east'):
            for y in range(3, f.H - 3, 4):
                f.px(2, y, P['a']); f.px(3, y, P['a'])
    L = faces((18, 0), (6, 2, 3))
    for name, rc in L.items():
        f = Face(c, rc)
        f.fill(P['a_hl'] if name in ('up', 'west') else (P['a_sh'] if name in ('down', 'east') else P['a']))
        if name == 'south':
            for x in range(f.W):
                f.px(x, f.H - 1, P['a_sh']); f.px(x, 0, P['a_hl'])
            # lid buckle straps (trailblazer) / zip piping (nebula)
            for y in (range(1, f.H) if kind == 'backpack_trailblazer' else []):
                f.px(3, y, P['a_sh']); f.px(8, y, P['a_sh'])
            if kind == 'backpack_trailblazer':
                f.px(3, f.H - 1, P['metal']); f.px(8, f.H - 1, P['metal']); f.px(3, f.H - 2, P['metal2']); f.px(8, f.H - 2, P['metal2'])
            if kind == 'backpack_nebula':
                star = [".x.", "xyx"]
                for j, row in enumerate(star):
                    for i, ch in enumerate(row):
                        if ch != '.':
                            f.px(5 + i, 1 + j, P['metal'] if ch == 'x' else hx('ffffff'))
        if name == 'up':
            for x in range(f.W):
                f.px(x, f.H - 1, P['a'])
            # carry handle
            for x in range(4, 8):
                f.px(x, 2, P['a_sh']); f.px(x, 3, P['a_sh'])
            f.px(4, 1, P['a_sh']); f.px(7, 1, P['a_sh'])
    K = faces((18, 6), (4, 3, 1))
    for name, rc in K.items():
        f = Face(c, rc)
        f.fill(P['base'] if name == 'south' else (P['hl'] if name in ('up', 'west') else P['sh']))
        if name == 'south':
            for x in range(f.W):
                f.px(x, 0, P['a']); f.px(x, 1, P['a_sh'])  # pocket flap
            for y in range(f.H):
                f.px(0, y, P['sh']); f.px(f.W - 1, y, P['sh'])
            f.px(f.W // 2 - 1, 1, P['metal']); f.px(f.W // 2, 1, P['metal']); f.px(f.W // 2 - 1, 2, P['metal2'])
            for x in range(1, f.W - 1):
                f.px(x, f.H - 1, P['sh'])
    # straps (planes). front: 2x16 px; top: 2x10 px
    for uv, size in (((36, 0), (1, 8, 0)), ((38, 0), (1, 8, 0))):
        S = faces(uv, size)
        for name in ('north', 'south'):
            f = Face(c, S[name])
            for y in range(f.H):
                f.px(0, y, P['a_hl']); f.px(1, y, P['a'])
            for y in (9, 10):
                f.px(0, y, P['metal']); f.px(1, y, P['metal2'])
            f.px(0, f.H - 1, P['a_sh']); f.px(1, f.H - 1, P['a_sh'])
    for uv, size in (((40, 0), (1, 0, 5)), ((40, 6), (1, 0, 5))):
        S = faces(uv, size)
        for name in ('up', 'down'):
            f = Face(c, S[name])
            for y in range(f.H):
                f.px(0, y, P['a_hl']); f.px(1, y, P['a'])
    return c


# =========================================================== STAR NECKLACE
NECK_TEX = (32, 16)
NECK_CUBES = [
    cube('chain_right', 'body', (-2.2, 0.05, -2.3), (0, 0, -24), (-0.5, 0, 0), (1, 4, 0), (0, 0), 0.0),
    cube('chain_left', 'body', (2.2, 0.05, -2.3), (0, 0, 24), (-0.5, 0, 0), (1, 4, 0), (2, 0), 0.0),
    cube('chain_top_right', 'body', (0, 0, 0), (0, 0, 0), (-3, -0.32, -2.3), (1, 0, 4), (4, 0), 0.0),
    cube('chain_top_left', 'body', (0, 0, 0), (0, 0, 0), (2, -0.32, -2.3), (1, 0, 4), (4, 5), 0.0),
    cube('pendant', 'body', (0, 3.2, -2.45), (0, 0, 0), (-2, 0, 0), (4, 4, 0), (14, 0), 0.0),
]
NECKS = {'necklace_star': dict(en='Star Necklace', it='Collana Stella',
                               P=dict(g3=hx('fff2b0'), g2=hx('f2c75c'), g1=hx('c38a2e'), g0=hx('7a4a1c'), gem=hx('6ff0ff'), gem2=hx('2a8fb8')))}


def paint_neck(kind='necklace_star'):
    P = NECKS[kind]['P']
    c = Canvas(NECK_TEX[0] * DENS, NECK_TEX[1] * DENS)
    for uv in ((0, 0), (2, 0)):
        S = faces(uv, (1, 4, 0))
        for name in ('north', 'south'):
            f = Face(c, S[name])
            for y in range(f.H):           # 2 px wide chain, alternating links
                if y % 2 == 0:
                    f.px(0, y, P['g2']); f.px(1, y, P['g1'])
                else:
                    f.px(1, y, P['g2']) if y % 4 == 1 else f.px(0, y, P['g1'])
    for uv in ((4, 0), (4, 5)):
        S = faces(uv, (1, 0, 4))
        for name in ('up', 'down'):
            f = Face(c, S[name])
            for y in range(f.H):
                if y % 2 == 0:
                    f.px(0, y, P['g2']); f.px(1, y, P['g1'])
                else:
                    f.px(1, y, P['g1'])
    S = faces((14, 0), (4, 4, 0))
    star = [
        "..a...",
        "..ab..",
        "aabgbc",
        ".bgGc.",
        ".bc.c.",
        "c...cd",
    ]
    star = [
        "...33...",
        "...32...",
        "..3221..",
        "332gG110",
        "221Gg100",
        "..2110..",
        "...10...",
        "...00...",
    ]
    for name in ('north', 'south'):
        f = Face(c, S[name])
        for j, row in enumerate(star):
            for i, ch in enumerate(row):
                if ch != '.':
                    f.px(i, j, {'3': P['g3'], '2': P['g2'], '1': P['g1'], '0': P['g0'], 'g': P['gem'], 'G': P['gem2']}[ch])
    return c


# =========================================================== AURA PARTICLE SPRITES (8x8 frames)
AURAS = {
    'aura_stardust': dict(en='Stardust Aura', it='Aura Polvere di Stelle'),
    'aura_ember': dict(en='Ember Aura', it='Aura di Brace'),
}


def paint_particles():
    out = {}
    W, C, B, V = hx('ffffff'), hx('b9f4ff'), hx('6fb8ff'), hx('9a74ff')
    sd = [
        ["........", "........", "........", "...W....", "..WCW...", "...W....", "........", "........"],
        ["........", "........", "...C....", "..CWC...", ".CWWWC..", "..CWC...", "...C....", "........"],
        ["...B....", "...C....", "...W....", "BCWWWCB.", "...W....", "...C....", "...B....", "........"],
        ["........", "...V....", "........", ".V.B.V..", "........", "...V....", "........", "........"],
    ]
    Y3, O2, R1, R0 = hx('fff0b0'), hx('ffb347'), hx('e2552a'), hx('8c1f1a')
    em = [
        ["........", "........", "........", "...YO...", "...OR...", "........", "........", "........"],
        ["........", "........", "...O....", "..OYO...", "...OR...", "....R...", "........", "........"],
        ["........", "........", "........", "...OR...", "...RR...", "....0...", "........", "........"],
        ["........", "........", "........", "....R...", "...R0...", "........", "........", "........"],
    ]
    for name, frames, pal in (('aura_stardust', sd, dict(W=W, C=C, B=B, V=V)),
                              ('aura_ember', em, {'Y': Y3, 'O': O2, 'R': R1, '0': R0})):
        c = Canvas(8 * len(frames), 8)
        for k, fr in enumerate(frames):
            c.sprite(8 * k, 0, fr, pal)
        out[name] = c
    return out
