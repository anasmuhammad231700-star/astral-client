"""Astral wings + halo (v1.1): textures, geometry constants and the animation curve, shared with the Java ports.

Original pixel art, painted feather by feather (no filters, no image models). Greyscale-pearl palette so the
wingsColor / haloColor tint (vertex colour x texel) reads cleanly in any colour.

Wing geometry (model px, 1 px = 1/16 block, body space: +x wearer's left, +y down, +z back):
  each wing = 2 hinged double-sided quads (inner "arm" panel + outer "hand" panel), textured from one 36x40 texel
  region of wings.png (64x64), 4 texels per model px (same density as the capes).
"""
import math, sys
sys.path.insert(0, '.')
from px import Canvas

# ------------------------------------------------------------------ geometry (keep in sync with the Java ports)
TEX = 64                    # wings.png is 64x64
DENS = 4                    # texels per model px
ART_W, ART_H = 36, 44       # texel region used by one wing (u 0..36, v 0..44)
HINGE_T = 16                # hinge column in texels (inner panel u 0..16, outer 16..36)
ROOT_T = 20                 # texel row of the root pivot (5 px below the top of the quad)
W_PX = ART_W / DENS         # 9 px  wing length
H_PX = ART_H / DENS         # 11 px wing height
HINGE_PX = HINGE_T / DENS   # 4 px
TOP_PX = -ROOT_T / DENS     # -5 px (quad top relative to the root)
BOT_PX = H_PX + TOP_PX      # +6 px
ROOT = (0.5, 4.5, 2.3)      # root pivot in body space (x is mirrored per side)

# animation (angles in degrees, time in ticks)
ANIM = dict(
    rest_yaw=20.0,
    min_yaw=6.0,            # never swing into the body          # inner panel swept back from the body plane
    sneak_yaw=20.0,         # extra sweep when sneaking (folded)
    rest_fold=8.0,          # outer panel bend at the hinge
    sneak_fold=14.0,
    roll=12.0,              # tip raised
    speed_idle=0.055, speed_add=0.22,   # rad/tick: idle ~5.7 s per beat, full flight ~1.1 s
    amp_idle=4.0, amp_add=13.0,          # flap amplitude (yaw); roll follows at 50 %
    lag=0.9,                # outer panel phase lag (rad) -> wave through the wing
    ease=0.08,              # per-tick easing toward the target intensity / sneak (frame-rate independent)
)
INTENSITY = dict(idle=0.0, walking=0.3, sprinting=0.55, airborne=0.75, flying=1.0)


def wing_pose(phase, I, sneak):
    """-> (yaw, fold, roll) in degrees for the current smoothed state (same formula as the Java ports)."""
    A = ANIM
    amp = (A['amp_idle'] + A['amp_add'] * I) * (1.0 - 0.6 * sneak)
    s = math.sin(phase)
    yaw = max(A['min_yaw'], A['rest_yaw'] + A['sneak_yaw'] * sneak + amp * s)
    fold = max(0.0, A['rest_fold'] + A['sneak_fold'] * sneak + amp * 0.6 * math.sin(phase - A['lag']))
    roll = A['roll'] * (1.0 - 0.5 * sneak) + amp * 0.5 * s
    return yaw, fold, roll


# ------------------------------------------------------------------ palette (pearl greyscale, faint cool shadow)
P = dict(
    hi=(255, 255, 255, 255), l1=(242, 243, 250, 255), l2=(226, 228, 240, 255), mid=(204, 207, 224, 255),
    sh=(184, 188, 208, 255), dk=(146, 150, 176, 255), ol=(98, 100, 128, 255), deep=(76, 76, 104, 255),
)
RAMP = ['deep', 'ol', 'dk', 'sh', 'mid', 'l2', 'l1', 'hi']


def _lerp(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)


def _path(pts, s):
    """point at arc-length fraction s along a polyline."""
    segs = [math.dist(pts[i], pts[i + 1]) for i in range(len(pts) - 1)]
    L = sum(segs) * max(0.0, min(1.0, s))
    for i, d in enumerate(segs):
        if L <= d or i == len(segs) - 1:
            return _lerp(pts[i], pts[i + 1], min(1.0, L / d if d else 0))
        L -= d


def feather(c, a, b, half_w, tone, quill=True, tip_dark=True, rim_both=False, shadow=False):
    """Tapered feather from anchor a to tip b. tone = index into RAMP for the body colour.
    Flat vane with a soft lit band toward the top-left light, a 1-texel dark rim on the shadow edge (this is what
    separates overlapping feathers), a faint quill and a slightly darker tip."""
    ax, ay = b[0] - a[0], b[1] - a[1]
    L = math.hypot(ax, ay)
    ux, uy = ax / L, ay / L
    nx, ny = -uy, ux
    lit_sign = 1 if (nx * -1 + ny * -1) > 0 else -1
    x0, x1 = int(min(a[0], b[0]) - half_w - 2), int(max(a[0], b[0]) + half_w + 2)
    y0, y1 = int(min(a[1], b[1]) - half_w - 2), int(max(a[1], b[1]) + half_w + 2)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px_, py_ = x + 0.5 - a[0], y + 0.5 - a[1]
            t = (px_ * ux + py_ * uy) / L
            d = px_ * nx + py_ * ny
            if t < -0.05 or t > 1.0:
                continue
            w = half_w
            if t > 0.6:                                   # rounded, slightly pointed tip
                k = (t - 0.6) / 0.4
                w *= math.sqrt(max(0.0, 1.0 - k ** 2.2))
            if abs(d) > w:
                continue
            if shadow:                                    # cast shadow onto what is already painted
                X, Y = x + 1, y + 1
                if 0 <= X < c.w and 0 <= Y < c.h and c.p[X, Y][3]:
                    q = c.p[X, Y]
                    c.p[X, Y] = (int(q[0] * 0.8), int(q[1] * 0.8), int(q[2] * 0.86), 255)
                continue
            ds = d * lit_sign                             # >0 = lit side
            k = tone
            if ds < -(w - 1.0) or (rim_both and ds > w - 0.8) or t > 0.965:
                k = tone - 2                              # rim
            elif ds > w * 0.35:
                k = tone + 1                              # lit band
            elif quill and -0.5 < ds < 0.5 and 0.1 < t < 0.7:
                k = tone + 1
            if tip_dark and t > 0.84 and k == tone:
                k -= 1
            c.px(x, y, P[RAMP[max(0, min(len(RAMP) - 1, k))]])


def _warp(p):
    """lift the outer part of the layout: root drops ~4.5 rows, the tip stays at the top -> swept-up silhouette"""
    x, y = p
    return (x, y + 4.5 * max(0.0, 1.0 - x / 36.0) + 0.3)


def paint_wing():
    c = Canvas(TEX, TEX)
    _f = feather
    feather_ = lambda c, a, b, *r, **k: _f(c, _warp(a), _warp(b), *r, **k)
    arm = [_warp(p) for p in [(0.5, 15.0), (7.0, 10.5), (16.0, 5.2), (26.0, 2.2), (34.5, 0.6)]]
    # primaries: fan out from the hand, outermost (wing tip) first
    prim_tips = [(35.6, 1.6), (35.4, 7.5), (33.6, 13.5), (30.6, 19.5), (26.8, 25.0), (22.6, 29.8)]
    prim_anc = [(27.0, 2.5), (25.0, 3.6), (22.5, 4.6), (20.0, 5.6), (17.5, 6.8), (15.0, 8.0)]
    for i, (a, t) in enumerate(zip(prim_anc, prim_tips)):
        feather_(c, a, t, 2.5 + 0.12 * i, 3)
    # secondaries: hang from the arm, inner ones shorter (rounded trailing edge toward the body)
    sec_tips = [(18.4, 33.4), (14.2, 36.2), (10.0, 38.2), (6.2, 38.6), (3.0, 36.0), (1.2, 30.5)]
    sec_anc = [(14.0, 9.0), (11.5, 10.2), (9.0, 11.6), (6.5, 12.8), (4.0, 14.0), (1.8, 15.0)]
    for a, t in zip(sec_anc, sec_tips):
        feather_(c, a, t, 2.9, 4)
    # greater coverts
    cov = [((30.0, 1.6), (33.5, 6.0)), ((27.0, 2.6), (30.0, 9.5)), ((23.5, 3.8), (25.5, 13.0)),
           ((20.0, 5.0), (21.0, 15.5)), ((16.5, 6.3), (16.6, 18.0)), ((13.0, 8.0), (12.5, 19.6)),
           ((9.5, 9.6), (8.6, 20.4)), ((6.0, 11.4), (4.8, 20.6)), ((2.8, 13.2), (1.6, 20.4))]
    for a, t in cov:
        feather_(c, a, t, 2.2, 5, quill=False, shadow=True)
    for a, t in cov:
        feather_(c, a, t, 2.2, 5, quill=False)
    # lesser coverts: small rounded scales right under the leading edge
    for i in range(10):
        s = 0.04 + i * 0.1
        ax_, ay_ = _path(arm, 1.0 - s)
        feather(c, (ax_ + 0.6, ay_ - 0.4), (ax_ - 0.4, ay_ + 4.6), 1.9, 6, quill=False, tip_dark=False, shadow=True)
    for i in range(10):
        s = 0.04 + i * 0.1
        ax_, ay_ = _path(arm, 1.0 - s)
        feather(c, (ax_ + 0.6, ay_ - 0.4), (ax_ - 0.4, ay_ + 4.6), 1.9, 6, quill=False, tip_dark=False)
    # leading edge: bright marginal line with a crisp dark edge above
    for i in range(90):
        x, y = _path(arm, i / 89)
        c.px(x, y - 0.4, P['hi'])
        if c.get(int(x), int(y - 1.4))[3] == 0:
            c.px(x, y - 1.4, P['ol'])
    for y in range(TEX):
        for x in range(TEX):
            if x >= ART_W or y >= ART_H:
                c.p[x, y] = (0, 0, 0, 0)
    return c


# ------------------------------------------------------------------ halo (64x64, quad radius 0.28 block)
HALO_TEX = 64
HALO_R_BLOCK = 0.28
HALO_RING = (19.5, 26.0)   # inner / outer radius of the solid ring in texels


def paint_halo():
    c = Canvas(HALO_TEX, HALO_TEX)
    cx = cy = 32.0
    r0, r1 = HALO_RING
    glow = [(26.0, 27.2, 110), (27.2, 28.4, 60), (28.4, 29.6, 26), (17.0, 18.3, 70), (15.8, 17.0, 26)]
    for y in range(HALO_TEX):
        for x in range(HALO_TEX):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if r0 <= r < r1:
                m = (r - r0) / (r1 - r0)                          # 0 inner .. 1 outer
                light = -(dx + dy) / (r * 1.4142)                 # top-left lit
                bevel = 1.0 - abs(m - 0.42) * 2.0                 # rounded tube profile
                v = 0.74 + 0.26 * bevel + 0.10 * light
                if m < 0.12 or m > 0.88:
                    v -= 0.16                                     # rim lines
                if 0.30 < m < 0.48 and light > 0.35:
                    v = 1.0                                       # specular streak
                g = int(255 * max(0.3, min(1.0, v)))
                c.p[x, y] = (g, g, min(255, g + 6), 255)
            else:
                for a, b, al in glow:
                    if a <= r < b:
                        c.p[x, y] = (255, 255, 255, al)
    # four sparkles on the ring (4-point stars), drawn white
    for k in range(4):
        a = math.radians(45 + 90 * k)
        sx, sy = int(cx + math.cos(a) * 22.7), int(cy + math.sin(a) * 22.7)
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            c.p[sx + dx, sy + dy] = (255, 255, 255, 255)
        for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            if 0 <= sx + dx < 64 and 0 <= sy + dy < 64:
                c.p[sx + dx, sy + dy] = (255, 255, 255, 200)
    return c


if __name__ == '__main__':
    import os
    os.makedirs('../wings', exist_ok=True)
    paint_wing().im.save('../wings/wings.png')
    paint_halo().im.save('../wings/halo.png')
    print('ok')
