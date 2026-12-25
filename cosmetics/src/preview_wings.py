"""Offline previews for wings + halo on the mannequin: before/after, views, flap cycle, colour tints.
Uses the same transform chain as the Java ports (T(root) . Ry . Rz . S(side) [. T(hinge) . Ry(fold)])."""
import sys, math, os
sys.path.insert(0, '.')
from px import *
from wings import *
from PIL import Image, ImageDraw

OLD_TEX = '../wings/v1.0_wings_reference.png'  # v1.0 texture, kept only for the before/after sheet


def mat_mul(A, B):
    return [[sum(A[i][k] * B[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def T(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def S(x, y, z):
    return [[x, 0, 0, 0], [0, y, 0, 0], [0, 0, z, 0], [0, 0, 0, 1]]


def Ry(deg):  # Axis.YP.rotationDegrees
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]


def Rz(deg):  # Axis.ZP.rotationDegrees
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def Rx(deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]


def apply(M, p):
    x, y, z = p
    return tuple(M[i][0] * x + M[i][1] * y + M[i][2] * z + M[i][3] for i in range(3))


class Quad:
    """Double-sided textured quad in a local plane z=0: x0..x1, y0..y1 (model px); texels [tu0,tu1)x[tv0,tv1)."""

    def __init__(self, M, x0, x1, y0, y1, tex, tu0, tu1, tv0, tv1, tint=None, front=True):
        self.M, self.x0, self.x1, self.y0, self.y1 = M, x0, x1, y0, y1
        self.tu0, self.tv0, self.tw, self.th = tu0, tv0, tu1 - tu0, tv1 - tv0
        self.tex = tint_img(tex, tint) if tint else tex
        self.d = 1  # rect below is in texels already
        self.mirror = False
        self.n = (0, 0, 1) if front else (0, 0, -1)

    def faces(self):
        x0, x1, y0, y1 = self.x0, self.x1, self.y0, self.y1
        fn = lambda s, t: (x0 + s * (x1 - x0), y0 + t * (y1 - y0), 0.0)
        return {'f': ((self.tu0, self.tv0, self.tw, self.th), fn, self.n)}

    def xf(self, p):
        return apply(self.M, p)


_tcache = {}


def tint_img(im, rgb):
    key = (id(im), rgb)
    if key not in _tcache:
        r, g, b = rgb
        out = im.copy(); px_ = out.load()
        for y in range(out.height):
            for x in range(out.width):
                q = px_[x, y]
                px_[x, y] = (q[0] * r // 255, q[1] * g // 255, q[2] * b // 255, q[3])
        _tcache[key] = out
    return _tcache[key]


def both(M, *a, **k):
    return [Quad(M, *a, front=True, **k), Quad(M, *a, front=False, **k)]


def new_wings(tex, yaw, fold, roll, tint=None, body=None, extra_z=0.0):
    body = body or T(0, 0, 0)
    out = []
    for side in (-1, 1):
        M = mat_mul(body, T(side * ROOT[0], ROOT[1], ROOT[2] + extra_z))
        M = mat_mul(M, Ry(side * -yaw)); M = mat_mul(M, Rz(side * -roll)); M = mat_mul(M, S(side, 1, 1))
        out += both(M, 0, HINGE_PX, TOP_PX, BOT_PX, tex, 0, HINGE_T, 0, ART_H, tint=tint)
        M2 = mat_mul(M, T(HINGE_PX, 0, 0)); M2 = mat_mul(M2, Ry(-fold))
        out += both(M2, 0, W_PX - HINGE_PX, TOP_PX, BOT_PX, tex, HINGE_T, ART_W, 0, ART_H, tint=tint)
    return out


def old_wings(tex, flap=0.0):
    """v1.0 1.21.11 geometry: one 1.05 x 0.525 block quad per side, translate(.07,.36,.17), rotY 28+flap, rotZ 10."""
    out = []
    for side in (-1, 1):
        M = T(side * 0.07 * 16, 0.36 * 16, 0.17 * 16)
        M = mat_mul(M, Ry(side * -(28 + flap))); M = mat_mul(M, Rz(side * -10.0))
        if side < 0:
            M = mat_mul(M, S(-1, 1, 1))
        out += both(M, 0, 1.05 * 16, -0.42 * 16, 0.105 * 16, tex, 0, 128, 0, 64)
    return out


def halo_quads(tex, age, tint):
    bob = math.sin(age * 0.06) * 0.02 * 16
    M = mat_mul(T(0, -0.68 * 16 + bob, 0), Rx(4 * math.sin(age * 0.045)))
    M = mat_mul(M, Rz(4 * math.cos(age * 0.045)))
    M = mat_mul(M, Ry(age * 1.2))
    M = mat_mul(M, Rx(90))  # local quad plane z=0 -> horizontal
    r = HALO_R_BLOCK * 16
    return both(M, -r, r, -r, r, tex, 0, 64, 0, 64, tint=tint)


def span_px(quads):
    xs = []
    for q in quads:
        for s in (0, 1):
            for t in (0, 1):
                xs.append(q.xf((q.x0 + s * (q.x1 - q.x0), q.y0 + t * (q.y1 - q.y0), 0))[0])
    return max(xs) - min(xs)


def label(im, text):
    ImageDraw.Draw(im).text((8, im.height - 16), text, fill=(225, 225, 235, 255))
    return im


if __name__ == '__main__':
    os.makedirs('../previews', exist_ok=True)
    sk = mannequin_skin()
    newt = Image.open('../wings/wings.png').convert('RGBA')
    oldt = Image.open(OLD_TEX).convert('RGBA')
    halo = Image.open('../wings/halo.png').convert('RGBA')
    yaw, fold, roll = wing_pose(0.0, 0.0, 0.0)
    kw = dict(scale=11, size=(420, 440), center=(0, 6, 0))
    old_q, new_q = old_wings(oldt), new_wings(newt, yaw, fold, roll)
    print('span old %.1f px, new %.1f px -> %.0f %%' % (span_px(old_q), span_px(new_q), 100 * span_px(new_q) / span_px(old_q)))
    # 1) before / after
    views = [(160, 12), (200, 25), (-30, 10)]
    sheet = Image.new('RGBA', (420 * 3, 440 * 2), (20, 20, 26, 255))
    for i, (yw, pt) in enumerate(views):
        sheet.paste(label(render(player_boxes(sk) + old_q, yaw=yw, pitch=pt, **kw), 'v1.0 wings (old)'), (420 * i, 0))
        sheet.paste(label(render(player_boxes(sk) + new_q, yaw=yw, pitch=pt, **kw), 'v1.1 wings (new, %d%% span)' % round(100 * span_px(new_q) / span_px(old_q))), (420 * i, 440))
    sheet.save('../previews/wings_before_after.png')
    # 2) states: idle / sprint (mid-beat) / flying (both extremes) / sneaking
    states = [('idle', 0.0, 0.0, 0.0), ('sprint +', 0.55, math.pi / 2, 0.0), ('flying up', 1.0, math.pi / 2, 0.0),
              ('flying down', 1.0, -math.pi / 2, 0.0), ('sneaking', 0.0, 0.0, 1.0)]
    st = Image.new('RGBA', (360 * len(states), 400), (20, 20, 26, 255))
    for i, (nm, I, ph, sn) in enumerate(states):
        y_, f_, r_ = wing_pose(ph, I, sn)
        body = Rx(28.6) if sn else None   # vanilla crouch: body.xRot = 0.5 rad
        bx = player_boxes(sk)
        if sn:
            bx[1].part = ((0, 0, 0), (0.5, 0, 0))
        im = render(bx + new_wings(newt, y_, f_, r_, body=body), yaw=150, pitch=15, scale=10, size=(360, 400), center=(0, 6, 0))
        st.paste(label(im, '%s  yaw %.0f fold %.0f' % (nm, y_, f_)), (360 * i, 0))
    st.save('../previews/wings_states.png')
    # 3) tints + halo
    tints = [None, (170, 120, 255), (255, 196, 90), (90, 220, 255), (255, 110, 150)]
    ti = Image.new('RGBA', (320 * len(tints), 420), (20, 20, 26, 255))
    for i, tc in enumerate(tints):
        q = new_wings(newt, yaw, fold, roll, tint=tc) + halo_quads(halo, 10 * i, (250, 204, 21) if i % 2 == 0 else (190, 230, 255))
        im = render(player_boxes(sk) + q, yaw=170 + 12 * i, pitch=18, scale=10, size=(320, 420), center=(0, 3, 0), blend=True)
        ti.paste(label(im, 'tint ' + ('white' if tc is None else '#%02x%02x%02x' % tc)), (320 * i, 0))
    ti.save('../previews/wings_tints_halo.png')
    # 4) flap cycle gif (sprint)
    frames = []
    for k in range(16):
        ph = k / 16 * 2 * math.pi
        y_, f_, r_ = wing_pose(ph, 0.55, 0.0)
        frames.append(render(player_boxes(sk) + new_wings(newt, y_, f_, r_), yaw=160, pitch=14, scale=8, size=(280, 300), center=(0, 6, 0)))
    frames[0].save('../previews/wings_flap.gif', save_all=True, append_images=frames[1:], duration=70, loop=0)
    # 5) texture sheet
    t = Image.new('RGBA', (36 * 8 + 64 * 5 + 30, 40 * 8 + 20), (44, 44, 56, 255))
    t.alpha_composite(up(newt.crop((0, 0, 36, 40)), 8), (10, 10))
    t.alpha_composite(up(halo, 5), (36 * 8 + 20, 10))
    t.save('../previews/wings_halo_textures.png')
    print('previews written')


def halo_closeup():
    sk = mannequin_skin()
    old = Image.open('../wings/v1.0_halo_reference.png').convert('RGBA')
    new = Image.open('../wings/halo.png').convert('RGBA')
    out = Image.new('RGBA', (1200, 330), (20, 20, 26, 255))
    for i, (tex, tint, nm) in enumerate([(old, (250, 204, 21), 'v1.0 halo'), (new, (250, 204, 21), 'v1.1 halo'),
                                         (new, (190, 230, 255), 'v1.1 halo, ice tint'), (new, (255, 120, 200), 'v1.1 halo, pink')]):
        q = halo_quads(tex, 30 + i * 7, tint) if tex is new else both(mat_mul(T(0, -0.7 * 16, 0), Rx(90)), -4.8, 4.8, -4.8, 4.8, tex, 0, 64, 0, 64, tint=tint)
        im = render(player_boxes(sk) + q, yaw=20, pitch=32, scale=17, size=(300, 330), center=(0, -8, 0), blend=True)
        out.paste(label(im, nm), (300 * i, 0))
    out.save('../previews/halo_before_after.png')


if __name__ == '__main__':
    halo_closeup()


def showcase():
    """wings + halo with the rest of the collection: cape (+1.2 px), backpack (+3.5 px), hats."""
    from wear import CAP_CUBES, BANDANA_CUBES, PACK_CUBES, DENS as WD

    def boxes(cubes, tex):  # same as preview_wear.boxes (importing that script would re-run it)
        return [Box(tuple(cb['origin']), tuple(cb['size']), tuple(cb['uv']), tex.im, dens=WD, inflate=cb['inflate'],
                    local=(tuple(cb['pivot']), tuple(math.radians(a) for a in cb['rot']))) for cb in cubes]

    class Tx:
        def __init__(s, im): s.im = im
    sk = mannequin_skin()
    L = lambda p: Image.open(p).convert('RGBA')
    wt, ht = L('../wings/wings.png'), L('../wings/halo.png')
    y_, f_, r_ = wing_pose(0.0, 0.0, 0.0)
    outfits = [('royal_crest', 'snapback_nightfall', CAP_CUBES, None, (255, 214, 120), (250, 204, 21)),
               (None, 'bandana_paisley', BANDANA_CUBES, 'backpack_nebula', (150, 120, 255), None),
               ('astral_monogram', None, None, None, (110, 200, 255), (190, 230, 255)),
               ('eclipse', 'snapback_sandstone', CAP_CUBES, None, None, (255, 255, 255))]
    sh = Image.new('RGBA', (1200, 920), (20, 20, 26, 255))
    for i, (cape, hat, hc, body, wtint, htint) in enumerate(outfits):
        bx = player_boxes(sk)
        ez = 0.0
        if cape:
            bx.append(cape_box(L(f'../capes/{cape}.png'), 4, 9)); ez = 1.2
        if hat:
            bx += boxes(hc, Tx(L(f'../headwear/{hat}.png')))
        if body:
            bx += boxes(PACK_CUBES, Tx(L(f'../bodywear/{body}.png'))); ez = 3.5
        bx += new_wings(wt, y_, f_, r_, tint=wtint, extra_z=ez)
        if htint and not hat:
            bx += halo_quads(ht, 20, htint)
        a = render(bx, yaw=-35, pitch=10, scale=12, size=(300, 440), center=(0, 5, 0), blend=True)
        b = render(bx, yaw=155, pitch=12, scale=12, size=(300, 440), center=(0, 5, 0), blend=True)
        t = Image.new('RGBA', (600, 460), (30, 31, 42, 255)); t.paste(a, (0, 0)); t.paste(b, (300, 0))
        ImageDraw.Draw(t).text((8, 442), 'wings + ' + ' + '.join(x for x in (cape, hat, body) if x) + (' + halo' if htint and not hat else ''), fill=(225, 225, 235, 255))
        sh.paste(t, ((i % 2) * 600, (i // 2) * 460))
    sh.save('../previews/cosmetics_v1.1_showcase.png')


if __name__ == '__main__':
    showcase()
