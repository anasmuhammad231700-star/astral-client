"""Astral Collection - tiny hand-pixel toolkit + orthographic cuboid preview renderer.
Everything is placed pixel by pixel (no filters, no resampling except nearest upscales)."""
import math
from PIL import Image, ImageDraw


def hx(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


class Canvas:
    def __init__(self, w, h, bg=(0, 0, 0, 0)):
        self.im = Image.new('RGBA', (w, h), bg)
        self.p = self.im.load()
        self.w, self.h = w, h
        self.clip = None  # (x0,y0,x1,y1) exclusive, absolute
        self.ox = self.oy = 0  # drawing origin offset

    def ok(self, x, y):
        if self.clip:
            x0, y0, x1, y1 = self.clip
            if not (x0 <= x < x1 and y0 <= y < y1):
                return False
        return 0 <= x < self.w and 0 <= y < self.h

    def px(self, x, y, c):
        x, y = int(x) + self.ox, int(y) + self.oy
        if c is not None and self.ok(x, y):
            self.p[x, y] = c

    def get(self, x, y):
        return self.p[int(x) + self.ox, int(y) + self.oy]

    def rect(self, x, y, w, h, c):
        for j in range(y, y + h):
            for i in range(x, x + w):
                self.px(i, j, c)

    def hline(self, x0, x1, y, c):
        for i in range(min(x0, x1), max(x0, x1) + 1):
            self.px(i, y, c)

    def vline(self, x, y0, y1, c):
        for j in range(min(y0, y1), max(y0, y1) + 1):
            self.px(x, j, c)

    def line(self, x0, y0, x1, y1, c):
        """Bresenham - clean 1px pixel-art line."""
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx + dy
        while True:
            self.px(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy; x0 += sx
            if e2 <= dx:
                err += dx; y0 += sy

    def disc(self, cx, cy, r, c):
        """Filled circle on pixel centres (cx,cy may be .5 for even sizes)."""
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + 0.25 * r:
                    self.px(x, y, c)

    def ring(self, cx, cy, r0, r1, c):
        for y in range(int(cy - r1 - 1), int(cy + r1 + 2)):
            for x in range(int(cx - r1 - 1), int(cx + r1 + 2)):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if r0 * r0 + 0.25 * r0 < d <= r1 * r1 + 0.25 * r1:
                    self.px(x, y, c)

    def sprite(self, x, y, rows, pal):
        """rows: list of strings; '.' or ' ' transparent; other chars keys of pal."""
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch not in '. ':
                    self.px(x + i, y + j, pal[ch])

    def poly(self, pts, c):
        """Scanline polygon fill on pixel centres (crisp, no AA)."""
        ys = [p[1] for p in pts]
        for y in range(int(math.floor(min(ys))), int(math.ceil(max(ys))) + 1):
            yc = y + 0.5
            xs = []
            n = len(pts)
            for k in range(n):
                (xa, ya), (xb, yb) = pts[k], pts[(k + 1) % n]
                if (ya <= yc < yb) or (yb <= yc < ya):
                    xs.append(xa + (yc - ya) * (xb - xa) / (yb - ya))
            xs.sort()
            for a, b in zip(xs[0::2], xs[1::2]):
                for x in range(int(math.ceil(a - 0.5)), int(math.floor(b - 0.5)) + 1):
                    self.px(x, y, c)

    def replace(self, src, dst, region=None):
        x0, y0, x1, y1 = region or (0, 0, self.w, self.h)
        for y in range(y0, y1):
            for x in range(x0, x1):
                if self.p[x, y] == src:
                    self.p[x, y] = dst

    def outline(self, mask_col, out_col, region=None, diag=False):
        """Draw out_col on transparent/other pixels 4-adjacent to pixels == mask_col."""
        x0, y0, x1, y1 = region or (0, 0, self.w, self.h)
        pts = []
        nb = [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (-1, -1), (1, -1), (-1, 1)] if diag else [])
        for y in range(y0, y1):
            for x in range(x0, x1):
                if self.p[x, y] != mask_col:
                    for dx, dy in nb:
                        X, Y = x + dx, y + dy
                        if x0 <= X < x1 and y0 <= Y < y1 and self.p[X, Y] == mask_col:
                            pts.append((x, y)); break
        for x, y in pts:
            self.p[x, y] = out_col

    def save(self, path):
        self.im.save(path)


def up(im, k):
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


def colors(im):
    return sorted(set(im.convert('RGBA').getdata()))


# ---------------------------------------------------------------- 3D preview
def _rot(v, rx, ry, rz):
    x, y, z = v
    # MC order: poseStack.mulPose(Z) * Y * X  -> applied to vertex as Rz*Ry*Rx*v
    c, s = math.cos(rx), math.sin(rx); y, z = y * c - z * s, y * s + z * c
    c, s = math.cos(ry), math.sin(ry); x, z = x * c + z * s, -x * s + z * c
    c, s = math.cos(rz), math.sin(rz); x, y = x * c - y * s, x * s + y * c
    return (x, y, z)


class Box:
    """A Minecraft cuboid (ModelPart cube). Coordinates in model pixels, y down, front = -z.
    uv=(u,v) texOffs in model units; tex = PIL image; dens = texture px per model unit.
    part = (pivot(x,y,z), rot(rx,ry,rz) radians) of the owning ModelPart (in body space).
    local = optional (pivot, rot) of a child part (applied first)."""

    def __init__(self, origin, size, uv, tex, dens=1, inflate=0.0, part=((0, 0, 0), (0, 0, 0)),
                 local=None, mirror=False):
        self.o, self.s, self.uv, self.tex, self.d = origin, size, uv, tex, dens
        self.inf, self.part, self.local, self.mirror = inflate, part, local, mirror

    def faces(self):
        (x, y, z), (w, h, d) = self.o, self.s
        i = self.inf
        x0, y0, z0, x1, y1, z1 = x - i, y - i, z - i, x + w + i, y + h + i, z + d + i
        u, v = self.uv
        W, H, D = w, h, d
        # name: (tex rect u,v,w,h in model units, fn(s,t)->3D, normal)
        F = {
            'north': ((u + D, v + D, W, H), lambda s, t: (x0 + s * (x1 - x0), y0 + t * (y1 - y0), z0), (0, 0, -1)),
            'south': ((u + 2 * D + W, v + D, W, H), lambda s, t: (x1 - s * (x1 - x0), y0 + t * (y1 - y0), z1), (0, 0, 1)),
            'west': ((u, v + D, D, H), lambda s, t: (x0, y0 + t * (y1 - y0), z1 - s * (z1 - z0)), (-1, 0, 0)),
            'east': ((u + D + W, v + D, D, H), lambda s, t: (x1, y0 + t * (y1 - y0), z0 + s * (z1 - z0)), (1, 0, 0)),
            'up': ((u + D, v, W, D), lambda s, t: (x0 + s * (x1 - x0), y0, z1 - t * (z1 - z0)), (0, -1, 0)),
            'down': ((u + D + W, v, W, D), lambda s, t: (x0 + s * (x1 - x0), y1, z0 + t * (z1 - z0)), (0, 1, 0)),
        }
        return F

    def xf(self, p):
        if self.local:
            (lx, ly, lz), (a, b, c) = self.local
            q = _rot(p, a, b, c); p = (q[0] + lx, q[1] + ly, q[2] + lz)
        (px_, py, pz), (a, b, c) = self.part
        q = _rot(p, a, b, c)
        return (q[0] + px_, q[1] + py, q[2] + pz)


def render(boxes, yaw=30, pitch=12, scale=12, size=(420, 520), center=(0, 6, 0), bg=(38, 40, 52, 255),
           light=(-0.45, -0.75, -0.5), blend=False):
    """Orthographic painter render of textured cuboids; per-texel quads sorted far->near."""
    ya, pa = math.radians(yaw), math.radians(pitch)
    L = light; ln = math.sqrt(sum(a * a for a in L)); L = tuple(a / ln for a in L)

    def cam(p):
        x, y, z = p[0] - center[0], p[1] - center[1], p[2] - center[2]
        c, s = math.cos(ya), math.sin(ya); x, z = x * c + z * s, -x * s + z * c
        c, s = math.cos(pa), math.sin(pa); y, z = y * c - z * s, y * s + z * c
        return x, y, z

    quads = []
    for b in boxes:
        px_ = b.tex.load(); TW, TH = b.tex.size
        for name, (rect, fn, n) in b.faces().items():
            ru, rv, rw, rh = rect
            nw, nh = int(round(rw * b.d)), int(round(rh * b.d))
            if nw == 0 or nh == 0:
                continue
            o = b.xf((0, 0, 0)); nn = b.xf(n); nrm = (nn[0] - o[0], nn[1] - o[1], nn[2] - o[2])
            cn = cam((nrm[0] + center[0], nrm[1] + center[1], nrm[2] + center[2]))
            cn0 = cam(center)
            facing = (cn[2] - cn0[2])  # camera looks along +z: visible if normal z < 0
            if facing > 0.01:
                continue
            dl = -(nrm[0] * L[0] + nrm[1] * L[1] + nrm[2] * L[2])
            shade = 0.62 + 0.38 * max(0.0, dl)
            for j in range(nh):
                for i in range(nw):
                    tu = int(ru * b.d) + (nw - 1 - i if b.mirror else i); tv = int(rv * b.d) + j
                    if not (0 <= tu < TW and 0 <= tv < TH):
                        continue
                    c = px_[tu, tv]
                    if c[3] < 8:
                        continue
                    cs = [cam(b.xf(fn(a / nw, bb / nh))) for a, bb in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                    zc = sum(q[2] for q in cs) / 4
                    col = (int(c[0] * shade), int(c[1] * shade), int(c[2] * shade), c[3] if blend else 255)
                    quads.append((zc, [(q[0], q[1]) for q in cs], col))
    quads.sort(key=lambda q: -q[0])
    im = Image.new('RGBA', size, bg)
    if blend:  # draw on RGB so semi-transparent texels really blend
        im = im.convert('RGB')
    dr = ImageDraw.Draw(im, 'RGBA') if blend else ImageDraw.Draw(im)
    cx, cy = size[0] / 2, size[1] / 2
    for _, pts, col in quads:
        P = [(cx + x * scale, cy + y * scale) for x, y in pts]
        dr.polygon(P, fill=col, outline=col if col[3] == 255 else None)
    return im.convert('RGBA') if blend else im


# ---------------------------------------------------------------- mannequin
def mannequin_skin():
    """Neutral 64x64 skin (original, flat) used only for previews."""
    c = Canvas(64, 64)
    skin, skin_d, hair, hair_d = hx('c99a78'), hx('a87a5c'), hx('3b2a24'), hx('2a1d19')
    shirt, shirt_d, pants, pants_d, shoe = hx('4c5f86'), hx('3c4b6e'), hx('2f3346'), hx('252838'), hx('1c1c24')
    # head 0,0 8x8x8
    c.rect(0, 8, 32, 8, skin); c.rect(8, 0, 8, 8, hair); c.rect(16, 0, 8, 8, skin_d)
    c.rect(0, 8, 32, 2, hair); c.rect(24, 8, 8, 6, hair); c.rect(0, 8, 2, 4, hair); c.rect(22, 8, 2, 4, hair)
    c.rect(10, 12, 1, 1, hx('ffffff')); c.rect(11, 12, 1, 1, hx('3d5a8a'))
    c.rect(13, 12, 1, 1, hx('3d5a8a')); c.rect(14, 12, 1, 1, hx('ffffff')); c.rect(11, 14, 3, 1, skin_d)
    # body 16,16 8x12x4
    c.rect(16, 16, 24, 16, shirt); c.rect(20, 16, 16, 4, shirt_d)
    # right arm 40,16 4x12x4 ; left arm 32,48
    for (u, v) in ((40, 16), (32, 48)):
        c.rect(u, v, 16, 16, shirt); c.rect(u, v + 12, 16, 4, skin); c.rect(u + 4, v, 8, 4, shirt_d)
    # legs 0,16 and 16,48
    for (u, v) in ((0, 16), (16, 48)):
        c.rect(u, v, 16, 16, pants); c.rect(u, v + 13, 16, 3, shoe); c.rect(u + 4, v, 8, 4, pants_d)
    return c.im


def player_boxes(skin, arms_rot=0.0):
    P = lambda piv, rot=(0, 0, 0): (piv, rot)
    return [
        Box((-4, -8, -4), (8, 8, 8), (0, 0), skin, part=P((0, 0, 0))),
        Box((-4, 0, -2), (8, 12, 4), (16, 16), skin, part=P((0, 0, 0))),
        Box((-3, -2, -2), (4, 12, 4), (40, 16), skin, part=P((-5, 2, 0), (0, 0, arms_rot))),
        Box((-1, -2, -2), (4, 12, 4), (32, 48), skin, part=P((5, 2, 0), (0, 0, -arms_rot))),
        Box((-2, 0, -2), (4, 12, 4), (0, 16), skin, part=P((-1.9, 12, 0))),
        Box((-2, 0, -2), (4, 12, 4), (16, 48), skin, part=P((1.9, 12, 0))),
    ]


def cape_box(tex, dens, tilt_deg=9):
    # vanilla: cape ModelPart pivot (0,0,2) relative to body, box (-5,0,-1,10,16,1) after a 180deg Y turn
    return Box((-5, 0, -1), (10, 16, 1), (0, 0), tex, dens=dens,
               part=((0, 0, 2.6), (math.radians(tilt_deg), math.pi, 0)))
