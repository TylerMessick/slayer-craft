#!/usr/bin/env python3
"""The Nichirin katana and its scabbard as real curved meshes (OBJ, loaded by NeoForge), plus their pixel textures.
Model space in blocks: blade along +Y, spine +Z, edge -Z. y=0 sits 0.13 ahead of the right fist (Epic Fight's hold point)."""
import json, math, os, random
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, '../../src/main/resources/assets/slayercraft')
for d in ('models/item', 'textures/item'): os.makedirs(os.path.join(A, d), exist_ok=True)
random.seed(11)
Y_KASH, Y_FUCHI, Y_TS0, Y_TS1, Y_HAB, Y_KISS, Y_TIP = -0.43, 0.0, 0.012, 0.042, 0.105, 1.09, 1.19
SORI = 0.105

def curve(y):
    t = max(0.0, (y - Y_TS1) / (Y_TIP - Y_TS1))
    return SORI * t * t

def hcurve(y):                                       # the handle leans very slightly the other way
    t = min(1.0, max(0.0, -y / 0.43))
    return 0.016 * t * t


class Mesh:
    def __init__(s): s.v, s.vt, s.vn, s.f, s.tris = [], [], [], [], 0

    def quad(s, mat, pts, uvs):
        a, b, c = pts[0], pts[1], pts[2]
        u = [b[i] - a[i] for i in range(3)]; w = [c[i] - a[i] for i in range(3)]
        n = [u[1] * w[2] - u[2] * w[1], u[2] * w[0] - u[0] * w[2], u[0] * w[1] - u[1] * w[0]]
        l = math.sqrt(sum(x * x for x in n)) or 1
        s.vn.append([x / l for x in n]); idx = []
        for p, t in zip(pts, uvs):
            s.v.append(p); s.vt.append(t); idx.append((len(s.v), len(s.vt), len(s.vn)))
        s.f.append((mat, idx)); s.tris += 1 if pts[2] == pts[3] else 2

    def loft(s, mat, rings, us, vs, caps=(True, True), capuv=None):
        """rings: closed cross-sections, counter-clockwise seen from +Y; us: (u0, u1) per side; vs: v per ring."""
        n = len(rings[0])
        for r in range(len(rings) - 1):
            lo, hi = rings[r], rings[r + 1]
            for i in range(n):
                j = (i + 1) % n; u0, u1 = us[i]
                s.quad(mat, [lo[i], lo[j], hi[j], hi[i]], [(u0, vs[r]), (u1, vs[r]), (u1, vs[r + 1]), (u0, vs[r + 1])])
        cu = capuv or (us[0][0], vs[0])
        for ring, on, top in ((rings[0], caps[0], False), (rings[-1], caps[1], True)):
            if on: s.fan(mat, list(ring), [cu] * n, top)

    def fan(s, mat, pts, uvs, top):
        o = list(range(len(pts)))
        if not top: o.reverse()
        for k in range(1, len(o) - 1, 2):
            q = [o[0], o[k], o[k + 1], o[min(k + 2, len(o) - 1)]]
            s.quad(mat, [pts[i] for i in q], [uvs[i] for i in q])

    def box(s, mat, lo, hi, uv):
        (x0, y0, z0), (x1, y1, z1) = lo, hi
        ring = lambda y: [(x0, y, z0), (x0, y, z1), (x1, y, z1), (x1, y, z0)]
        s.loft(mat, [ring(y0), ring(y1)], [(uv[0], uv[2])] * 4, [uv[1], uv[3]])

    def write(s, name):
        with open(os.path.join(A, 'models/item', name + '.obj'), 'w') as f:
            f.write('mtllib slayercraft:models/item/katana.mtl\no %s\n' % name)
            for v in s.v: f.write('v %.5f %.5f %.5f\n' % (v[0] + .5, v[1] + .5, v[2] + .5))
            for t in s.vt: f.write('vt %.5f %.5f\n' % tuple(t))
            for n in s.vn: f.write('vn %.4f %.4f %.4f\n' % tuple(n))
            cur = None
            for m, idx in sorted(s.f, key=lambda q: q[0]):
                if m != cur: f.write('usemtl %s\n' % m); cur = m
                f.write('f ' + ' '.join('%d/%d/%d' % i for i in idx) + '\n')
        print(name, s.tris, 'triangles')


# ------------------------------------------------------------------ textures: one 64x64 atlas
W = 64
img = Image.new('RGBA', (W, W), (0, 0, 0, 255)); px = img.load()
clamp = lambda c: tuple(max(0, min(255, int(v))) for v in c) + (255,)
def P(x, y, c): px[x % W, y % W] = clamp(c)
def uv(x, y): return (x / W, 1 - y / W)
r = lambda k: random.randint(-k, k)
for y in range(64):                                  # blade: x 0..15 = spine to edge, y = along the length, 0 at the tip
    ham = 9.2 + 1.3 * math.sin(y * 0.62) + 0.7 * math.sin(y * 1.31 + 1)
    for x in range(16):
        g = r(2) + 2 * math.sin(x * .9 + y * .35)
        if x <= 1: c = (34 + g, 36 + g, 46 + g)
        elif x <= 4: c = (22 + g, 23 + g, 31 + g)
        elif x == 5: c = (74 + g, 82 + g, 104 + g)   # the ridge catches the light
        elif x < ham: c = (27 + g, 28 + g, 38 + g)
        elif x < ham + 1: c = (92 + g, 104 + g, 128 + g)
        elif x < 14: c = (54 + g, 62 + g, 82 + g)
        else: c = (206 + g, 220 + g, 236 + g)        # polished edge
        P(x, y, c)
def patch(x0, y0, w, h, fn):
    for y in range(h):
        for x in range(w): P(x0 + x, y0 + y, fn(x, y))
metal = lambda b: lambda x, y: tuple(v + (26 if y == 0 else -18 if y == 7 else 0) + r(5) for v in b)
patch(16, 0, 8, 8, metal((214, 170, 72))); patch(24, 0, 8, 8, metal((62, 64, 74))); patch(32, 0, 8, 8, metal((44, 46, 58)))
patch(16, 8, 8, 8, lambda x, y: tuple(v + r(6) - (24 if (x * 3 + y * 5) % 7 == 0 else 0) for v in (232, 228, 214)))
patch(24, 8, 8, 8, lambda x, y: tuple(v + r(4) for v in (222, 212, 190)))
def guard(x, y):                                     # dark iron with a ring of wave crests inlaid in gold
    dx, dy = x - 11.5, y - 11.5; d = math.hypot(dx, dy); a = math.atan2(dy, dx)
    crest = 8.0 + 1.5 * abs(math.sin(a * 4)); c = (50, 52, 64)
    if abs(d - crest) < 0.75: c = (216, 172, 78)
    elif d > crest: c = (34, 36, 46)
    elif abs(d - 5.0) < 0.5: c = (78, 82, 98)
    return tuple(v + r(4) for v in c)
patch(40, 0, 24, 24, guard)
def lacquer(x, y):
    b = 17 + (30 if x in (5, 6) else 8 if x in (4, 7) else 0) + (6 if (y + int(2 * math.sin(x))) % 9 == 0 else 0)
    return (b + r(2), b + 1 + r(2), b + 9 + r(2))
patch(16, 16, 16, 32, lacquer)
img.save(os.path.join(A, 'textures/item/katana.png'))
wr = Image.new('RGBA', (32, 64), (0, 0, 0, 0))       # handle wrap, tinted in game; the diamonds show the ray skin below
for y in range(64):
    for x in range(32):
        cx = (x % 16) / 15 - .5; cy = (y % 8) / 8 - .5 + .0625; m = abs(cx) / .30 + abs(cy) / .40
        if m < 1: continue
        over = (x % 16 < 8) ^ ((y // 8) % 2 == 0)
        v = (226 if over else 186) + r(7) - (62 if m < 1.24 else 0) + (14 if (x + y) % 4 == 0 else 0)
        wr.putpixel((x, y), clamp((v, v, v)))
wr.save(os.path.join(A, 'textures/item/katana_wrap.png'))
hot = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        k = 0.5 + 0.5 * math.sin(x * .8 + y * .5) + random.random() * .35
        hot.putpixel((x, y), clamp((255, 176 + 66 * k, 84 + 130 * k)))
hot.save(os.path.join(A, 'textures/item/hot_steel.png'))
with open(os.path.join(A, 'models/item/katana.mtl'), 'w') as f:
    for name, tex, tint in (('steel', 'katana', None), ('wrap', 'katana_wrap', 0), ('hot', 'hot_steel', None)):
        f.write('newmtl %s\nKa 1 1 1\nKd 1 1 1\n%smap_Kd slayercraft:item/%s\n\n' % (name, '' if tint is None else 'forge_TintIndex %d\n' % tint, tex))

# ------------------------------------------------------------------ geometry
def octa(y, hx, hz, cz, ch):                         # chamfered box section, counter-clockwise seen from +Y
    p = [(-hx, -hz + ch), (-hx, hz - ch), (-hx + ch, hz), (hx - ch, hz), (hx, hz - ch), (hx, -hz + ch), (hx - ch, -hz), (-hx + ch, -hz)]
    return [(x, y, z + cz) for x, z in p]

def blade(m, mat, y0):
    n = 11; rings, vs = [], []
    ys = [y0 + (Y_KISS - y0) * i / n for i in range(n + 1)] + [1.125, 1.16, 1.18]
    for y in ys:
        t = (y - Y_TS1) / (Y_TIP - Y_TS1); w = 0.088 - 0.022 * t; c = curve(y); sp, ed = c + w / 2, c - w / 2
        if y > Y_KISS:
            k = (y - Y_KISS) / (Y_TIP - Y_KISS); ed += (sp - ed) * (1 - math.sqrt(max(0, 1 - k ** 1.5)))
        th = 0.0135 * (1 - 0.25 * t); half = [(0.62 * th, sp), (th, sp + (ed - sp) * .34), (0.62 * th, sp + (ed - sp) * .72), (0.0008, ed)]
        rings.append([(-x, y, z) for x, z in reversed(half)] + [(x, y, z) for x, z in half])
        vs.append((1 + 62 * (y - y0) / (Y_TIP - y0)) / 64)
    e, h, s_, sp = 15.9 / 64, 10.5 / 64, 5.5 / 64, .6 / 64
    us = [(e, h), (h, s_), (s_, sp), (sp, 1.4 / 64), (sp, s_), (s_, h), (h, e), (e, e)]
    m.loft(mat, rings, us, vs, caps=(False, False))
    a = rings[-1]; tip = (0, Y_TIP, curve(Y_TIP) + 0.031)
    for i in range(8): m.quad(mat, [a[i], a[(i + 1) % 8], tip, tip], [(us[i][0], .985), (us[i][1], .985), (us[i][1], .995), (us[i][0], .995)])

def reg(x, y, w=8, h=8): return uv(x + .2, y + h - .2) + uv(x + w - .2, y + .2)
GOLD, IRON, RIM, SAME, HORN = reg(16, 0), reg(24, 0), reg(32, 0), reg(16, 8), reg(24, 8)
WRAPU = [(0, .47), (.47, .5), (0, .03), (.5, .97), (.5, .97), (.97, 1), (0, .03), (0, .47)]
def sleeve(m, mat, y0, y1, hx, hz, R, ch=.012, seg=1, c=lambda y: 0.0, caps=(True, True), wrap=False):
    ys = [y0 + (y1 - y0) * i / seg for i in range(seg + 1)]
    us = [(0, .5), (.44, .5), (0, .5), (.44, .5), (.5, 1), (.94, 1), (.5, 1), (.94, 1)] if wrap else [(R[0], R[2])] * 8
    vs = [i / seg for i in range(seg + 1)] if wrap else [R[1] + (R[3] - R[1]) * i / seg for i in range(seg + 1)]
    m.loft(mat, [octa(y, hx, hz, c(y), ch) for y in ys], us, vs, caps, ((R[0] + R[2]) / 2, (R[1] + R[3]) / 2))

def fittings(m):
    sleeve(m, 'steel', Y_KASH - .02, Y_KASH + .035, .027, .042, IRON, c=hcurve)
    sleeve(m, 'steel', Y_KASH + .005, Y_KASH + .02, .0285, .0435, GOLD, c=hcurve)
    sleeve(m, 'steel', Y_KASH + .03, Y_FUCHI - .025, .0205, .036, SAME, seg=3, c=hcurve, caps=(False, False))
    sleeve(m, 'wrap', Y_KASH + .03, Y_FUCHI - .025, .0245, .040, SAME, seg=4, c=hcurve, caps=(False, False), wrap=True)
    sleeve(m, 'steel', Y_FUCHI - .03, Y_FUCHI, .0265, .042, IRON)
    m.box('steel', (.0225, -.17, -.010), (.0285, -.11, .012), GOLD)
    m.box('steel', (-.0285, -.31, -.010), (-.0225, -.25, .012), GOLD)
    sleeve(m, 'steel', Y_FUCHI, Y_TS0, .024, .038, GOLD); sleeve(m, 'steel', Y_TS1, Y_TS1 + .01, .024, .038, GOLD)
    n = 12
    ring = lambda y, k: [(-math.sin(2 * math.pi * i / n + .26) * .098 * k, y, -math.cos(2 * math.pi * i / n + .26) * .108 * k) for i in range(n)]
    m.loft('steel', [ring(Y_TS0, .97), ring(Y_TS0 + .006, 1), ring(Y_TS1 - .006, 1), ring(Y_TS1, .97)], [(RIM[0], RIM[2])] * n, [RIM[1], RIM[1] + .03, RIM[3] - .03, RIM[3]], (False, False))
    for y, top in ((Y_TS0, False), (Y_TS1, True)):
        pts = ring(y, .97); m.fan('steel', pts, [uv(52 + p[0] * 118, 12 + p[2] * 106) for p in pts], top)
    sleeve(m, 'steel', Y_TS1 + .008, Y_HAB, .0165, .046, GOLD, ch=.006, c=curve)

def check(m, name):
    """Every face must look outward: compare its normal with the way out from the part's own axis."""
    bad = 0
    for mat, idx in m.f:
        c = [sum(m.v[i[0] - 1][k] for i in idx) / 4 for k in range(3)]; nn = m.vn[idx[0][2] - 1]
        out = (c[0], 0, c[2] - (curve(c[1]) if c[1] > 0 else hcurve(c[1])))
        if abs(nn[1]) < .5 and out[0] * nn[0] + out[2] * nn[2] < -1e-4: bad += 1
    print('  inward faces', name, bad, 'of', len(m.f))

k = Mesh(); fittings(k); blade(k, 'steel', Y_HAB - .01); check(k, 'katana'); k.write('nichirin_katana')
h = Mesh(); blade(h, 'hot', Y_TS1); h.box('hot', (-.012, -.32, -.024), (.012, Y_TS1 + .01, .024), (.1, .1, .9, .9)); h.write('hot_blade')
s = Mesh(); y0 = Y_TS1 + .012
def rings(ys, hx, hz): return [octa(y, hx(y), hz(y), curve(y), .014) for y in ys]
ys = [y0 + .05 + (1.215 - y0 - .05) * i / 9 for i in range(10)]
L0, L1 = (16.2 / 64, 31.8 / 64), (1 - 47.8 / 64, 1 - 16.2 / 64)
s.loft('steel', rings(ys, lambda y: .031 - .003 * y, lambda y: .062 - .010 * y), [L0] * 8, [L1[0] + (L1[1] - L1[0]) * i / 9 for i in range(10)], (False, False))
def band(a, b, hx, hz, R): s.loft('steel', rings([a, b], lambda y: hx, lambda y: hz), [(R[0], R[2])] * 8, [R[1], R[3]])
band(y0, y0 + .055, .034, .066, HORN); band(1.20, 1.255, .030, .054, IRON); band(1.175, 1.19, .0305, .0545, GOLD)
yk = .30; ck = curve(yk); s.box('steel', (.028, yk, ck - .016), (.050, yk + .045, ck + .016), HORN)
for a in (.235, .265, .325, .355): s.loft('wrap', rings([a, a + .024], lambda y: .0335, lambda y: .0635), [(0, .05)] * 8, [.1, .3])
s.box('wrap', (.034, .09, ck + .004), (.050, .31, ck + .020), (.0, .1, .05, .6)); s.box('wrap', (.030, .10, ck - .024), (.044, .31, ck - .010), (.0, .1, .05, .6))
check(s, 'saya'); s.write('nichirin_saya')

one = [1, 1, 1]
disp = {'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': one},
        'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': one},
        'firstperson_righthand': {'rotation': [8, 8, 12], 'translation': [1.2, 1.6, .4], 'scale': [.8] * 3},
        'firstperson_lefthand': {'rotation': [8, -8, -12], 'translation': [1.2, 1.6, .4], 'scale': [.8] * 3},
        'gui': {'rotation': [0, 72, -45], 'translation': [-4.2, -4.2, 0], 'scale': [2.0, .80, 2.3]},
        'fixed': {'rotation': [0, 90, -45], 'translation': [-3.3, -3.3, 0], 'scale': [.78] * 3},
        'ground': {'rotation': [0, 0, 78], 'translation': [3, 1, 0], 'scale': [.7] * 3}}
for n in ('nichirin_katana', 'nichirin_saya', 'hot_blade'):
    json.dump({'loader': 'neoforge:obj', 'model': 'slayercraft:models/item/%s.obj' % n, 'flip_v': True, 'automatic_culling': False,
               'shade_quads': True, 'gui_light': 'side', 'render_type': 'minecraft:cutout',
               'textures': {'particle': 'slayercraft:item/katana'}, 'display': disp},
              open(os.path.join(A, 'models/item/%s.json' % n), 'w'), indent=1)
