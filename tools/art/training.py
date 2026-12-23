#!/usr/bin/env python3
"""Things to train with: the boulder (parts/boulder.json, in two halves, with its rope and the cracks that open in it), the gourds and the sitting mat."""
import json, math, os, random
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, '../../src/main/resources/assets/slayercraft')
random.seed(11)
def w(p, d): p = os.path.join(A, p); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(d, open(p, 'w'), indent=None, separators=(',', ':'))
def hexc(c): return '#%02x%02x%02x' % tuple(max(0, min(255, int(v))) for v in c)
def box(f, t, at=(0, 0, 0), rot=(0, 0, 0), c='#ffffff', **o): return {'f': [round(v, 4) for v in f], 't': [round(v, 4) for v in t], 'at': [round(v, 4) for v in at], 'rot': list(rot), 'c': c, **o}

# ---------------------------------------------------------------- the boulder: voxels of a rounded block of stone, merged into bars
V = .23; NX, NY, NZ = 11, 10, 10                 # it is cut between x < 0 and x > 0
def field(x, y, z):
    """Below 1: stone. A squarish egg, leaning a little, with a shoulder knocked off."""
    u, v, q = x / 1.22, (y - .98) / 1.20, z / 1.10
    r = (abs(u) ** 2.6 + abs(v) ** 2.7 + abs(q) ** 2.5) ** (1 / 2.55)
    r += .05 * math.sin(x * 3.1 + 1) * math.cos(z * 2.7) + .04 * math.sin(y * 4.3 + x * 1.7)
    if x + y * .8 > 2.05: r += (x + y * .8 - 2.05) * .9
    if y < .12: r *= .97
    return r
def cell(i, j, k): return ((i + .5) * V, (j + .5) * V, (k + .5) * V)
solid = {(i, j, k) for i in range(-NX // 2 - 1, NX // 2 + 2) for j in range(0, NY + 1) for k in range(-NZ // 2 - 1, NZ // 2 + 2) if field(*cell(i, j, k)) < 1}
def open_(i, j, k): return any((i + a, j + b, k + c) not in solid for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)) if not (b == -1 and j == 0))
def color(i, j, k):
    x, y, z = cell(i, j, k); n = random.Random(i * 7919 + j * 104729 + k * 1299709); top = (i, j + 1, k) not in solid
    base = (118, 116, 120) if y > 1.2 else (104, 102, 108) if y > .55 else (88, 86, 94)
    if math.sin(x * 2.2 + y * 3.1 + z * 1.4) > .72: base = (134, 130, 128)
    m = .90 + .2 * n.random()
    moss = top and y > .9 and math.sin(x * 2.9 + 1.3) + math.cos(z * 2.3 + .4) + n.random() * .8 > .55 or y < .45 and n.random() < .22 and math.sin(z * 3 + x) > 0
    if moss: base = (92, 116, 62) if n.random() < .6 else (112, 134, 70)
    return tuple(int(v * m) // 6 * 6 for v in base)
halves = {'L': [], 'R': []}
for side, rng in (('L', [i for i in sorted({c[0] for c in solid}) if i < 0]), ('R', [i for i in sorted({c[0] for c in solid}) if i >= 0])):
    done = set()
    for (i, j, k) in sorted(c for c in solid if c[0] in rng):
        inner = i == (-1 if side == 'L' else 0)
        if (i, j, k) in done or not (open_(i, j, k) or inner): continue
        c = color(i, j, k); e = k
        while (i, j, e + 1) in solid and (i, j, e + 1) not in done and (open_(i, j, e + 1) or inner) and color(i, j, e + 1) == c and e - k < 3: e += 1
        for q in range(k, e + 1): done.add((i, j, q))
        n = random.Random(i * 31 + j * 57 + k * 91); s = n.random() * .035            # no two faces quite level
        x0, x1 = i * V - (s if i < 0 else 0), (i + 1) * V + (s if i >= 0 else 0)
        halves[side].append(box((x0, j * V - (0 if j else .1), k * V - s), (x1, (j + 1) * V + (s if (i, j + 1, k) not in solid else 0), (e + 1) * V + s), c=hexc(c), hide=[q for q, n_ in enumerate((((i, j, k - 1),), ((i, j, e + 1),), tuple((i - 1, j, r) for r in range(k, e + 1)), tuple((i + 1, j, r) for r in range(k, e + 1)), tuple((i, j + 1, r) for r in range(k, e + 1)), tuple((i, j - 1, r) for r in range(k, e + 1)))) if all(c_ in solid for c_ in n_)]))
    # the fresh stone inside, seen only once it has been cut
    x = .006 if side == 'L' else -.006
    col = {}
    for (i, j, k) in solid:
        if i == (-1 if side == 'L' else 0): col.setdefault(j, []).append(k)
    for j, ks in col.items():
        c = (176 + 6 * (j % 3), 172 + 5 * (j % 2), 168); halves[side].append(box((min(x, 0), j * V + .02, min(ks) * V + .02), (max(x, 0), (j + 1) * V, (max(ks) + 1) * V - .02), c=hexc(c)))
def skin(x, y, back=False):
    """How far out the stone goes at this height, on the face the cut runs down."""
    j = int(y / V); ks = [k for (i, jj, k) in solid if i in (-1, 0) and jj == j]
    return (min(ks) * V - .05 if back else (max(ks) + 1) * V + .05) if ks else 0
# ---------------------------------------------------------------- the rope round it, with paper folded into lightning
rope, H = [], 1.30
def rim(a):
    r = .3
    while r < 2 and field(math.cos(a) * r, H, math.sin(a) * r) < 1: r += .02
    return r + .13
N = 34
for i in range(N):
    a, b = i * math.tau / N, (i + 1) * math.tau / N; p, q = (math.cos(a) * rim(a), math.sin(a) * rim(a)), (math.cos(b) * rim(b), math.sin(b) * rim(b)); l = math.dist(p, q)
    yaw = -math.degrees(math.atan2(q[1] - p[1], q[0] - p[0])); at = ((p[0] + q[0]) / 2, H, (p[1] + q[1]) / 2)
    for s, c in ((1, '#d8b878'), (-1, '#b99858')): rope.append(box((-l * .62, -.052, -.052), (l * .62, .052, .052), (at[0], at[1] + s * .034, at[2]), (0, yaw, s * 0 + 24), c))
for a in (90, 34, 146, 214, 326, 270):
    a = math.radians(a); r = rim(a) + .055; yaw = 90 - math.degrees(a)
    for n, (dx, y0, y1) in enumerate(((0, -.20, -.04), (.055, -.34, -.18), (-.01, -.48, -.32), (.055, -.62, -.46))):
        rope.append(box((dx - .06, y0, -.008), (dx + .06, y1, .008), (math.cos(a) * r, H, math.sin(a) * r), (0, yaw, 0), '#f6f2e8' if n % 2 == 0 else '#dcd6ca'))
    rope.append(box((-.03, -.06, -.03), (.03, .07, .03), (math.cos(a) * r, H, math.sin(a) * r), (0, yaw, 0), '#b8323a'))
# ---------------------------------------------------------------- the crack: eight steps, from the crown down the face to the ground
cracks = [[] for _ in range(8)]
topy = (max(j for (i, j, k) in solid if i in (-1, 0)) + 1) * V
pts = [(0, topy + .045, -.35), (.03, topy + .045, .05), (-.03, topy + .045, .42)]
y = topy - .08
while y > .1:
    pts.append((random.choice((-1, 1)) * (.02 + random.random() * .05), y, skin(0, y))); y -= .135
def bar(p, q, wd, c, **o):
    d = [q[i] - p[i] for i in range(3)]; l = math.sqrt(sum(v * v for v in d)); yaw = math.degrees(math.atan2(d[0], d[2])); pit = -math.degrees(math.asin(d[1] / l))
    return box((-wd, -wd, -l / 2), (wd, wd, l / 2), [(p[i] + q[i]) / 2 for i in range(3)], (pit, yaw, 0), c, **o)
seg = list(zip(pts, pts[1:]))
for n, (p, q) in enumerate(seg):
    s = min(7, n * 8 // len(seg)); cracks[s].append(bar(p, q, .034, '#ffffff', glow=1)); b_ = [(v[0], v[1] - (.03 if i_ < 3 else 0), v[2] - (0 if i_ < 3 else .03)) for v, i_ in ((p, n), (q, n))]; cracks[s].append(bar(b_[0], b_[1], .056, '#1c1a20'))
    if n % 2:
        o = (q[0] + random.choice((-1, 1)) * (.16 + .1 * random.random()), q[1] - .05 - .1 * random.random(), q[2] - .015); cracks[s].append(bar(q, o, .014, '#ffffff', glow=1))
w('parts/boulder.json', {'parts': [{'joint': 'L', 'boxes': halves['L']}, {'joint': 'R', 'boxes': halves['R']}, {'joint': 'Rope', 'boxes': rope}] + [{'joint': 'C%d' % i, 'boxes': c} for i, c in enumerate(cracks)]})
print('boulder', len(halves['L']) + len(halves['R']), 'boxes, rope', len(rope), 'crack', sum(map(len, cracks)))

# ---------------------------------------------------------------- gourds, held round the waist with the mouth up. k: how big the belly is
def tiers(k): return [(-1.5 - 9.0 * k, -1.5 - 7.9 * k, 2.4 * k, 1), (-1.5 - 7.9 * k, -1.5 - 6.2 * k, 4.2 * k, 0), (-1.5 - 6.2 * k, -1.5 - 1.8 * k, 5.3 * k, 0), (-1.5 - 1.8 * k, 1.6, 4.4 * k, 0), (1.6, 3.1, 2.5 + .7 * k, 0), (3.1, 6.6, 1.9, 1), (6.6, 7.7, 2.7, 0), (7.7, 9.9, 3.2, 0), (9.9, 10.9, 2.3, 0), (10.9, 12.6, 1.0, 2)]
SKINS = ['#c98a3e', '#a86c2c', '#5b3a1e']
def gourd(k):
    out = []
    for y0, y1, r, m in tiers(k):
        for a, b in ((r, r * .5), (r * .5, r), (r * .80, r * .80)): out.append(((8 - a, y0, 8 - b), (8 + a, y1, 8 + b), ('skin', 'dark', 'stem')[m]))
    for y, r in ((3.7, 2.25), (4.7, 2.25), (5.7, 2.25)): out += [((8 - r, y, 8 - r * .62), (8 + r, y + .62, 8 + r * .62), 'cord'), ((8 - r * .62, y, 8 - r), (8 + r * .62, y + .62, 8 + r), 'cord')]
    out += [((9.6, -.4, 5.1), (10.3, 4.6, 5.7), 'cord'), ((9.3, -3.4, 4.8), (10.6, -.4, 6.0), 'cord'), ((11.0, .8, 5.6), (11.6, 4.6, 6.2), 'cord'), ((10.7, -2.0, 5.3), (11.9, .8, 6.5), 'cord')]
    return out
def element(f, t, tex):
    faces = {}
    for n, (a, b) in dict(north=(0, 1), south=(0, 1), east=(2, 1), west=(2, 1), up=(0, 2), down=(0, 2)).items():
        u0, v0 = (f[a] + 16) % 9, (-t[b] + 32) % 9 if b == 1 else (f[b] + 16) % 9; faces[n] = {'uv': [round(u0, 2), round(v0, 2), round(min(16, u0 + t[a] - f[a]), 2), round(min(16, v0 + t[b] - f[b]), 2)], 'texture': '#' + tex}
    return {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in t], 'faces': faces}
NAMES = ['training_gourd', 'training_gourd_big', 'training_gourd_great']
hold = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
for i, k in enumerate((.82, 1.12, 1.45)):
    g = gourd(k); size = 12.6 + 1.5 + 9 * k; s = 13.4 / size; mid = (12.6 - 1.5 - 9 * k) / 2
    m = {'textures': {'skin': 'slayercraft:item/gourd', 'dark': 'slayercraft:item/gourd_dark', 'stem': 'slayercraft:item/gourd_stem', 'cord': 'slayercraft:item/gourd_cord', 'particle': 'slayercraft:item/gourd'}, 'gui_light': 'side', 'elements': [element(*e) for e in g],
         'display': {'thirdperson_righthand': hold, 'thirdperson_lefthand': hold, 'gui': {'rotation': [16, 32, -28], 'translation': [round((mid - 8) * -s * -.47, 2) * -1 * 0 + round((8 - mid) * s * .46, 2), round((8 - mid) * s * .84, 2), 0], 'scale': [round(s, 3)] * 3},
                     'ground': {'rotation': [0, 0, 0], 'translation': [0, round(6 * k, 1), 0], 'scale': [.6] * 3}, 'fixed': {'rotation': [0, 0, 0], 'translation': [0, round((8 - mid) * s, 2), 0], 'scale': [round(s, 3)] * 3},
                     'firstperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [.72] * 3}, 'firstperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [.72] * 3}}}
    if i == 0: m['overrides'] = [{'predicate': {'slayercraft:size': .5}, 'model': 'slayercraft:item/' + NAMES[1]}, {'predicate': {'slayercraft:size': 1}, 'model': 'slayercraft:item/' + NAMES[2]}]
    w('models/item/%s.json' % NAMES[i], m)
w('parts/gourd.json', {'parts': [{'joint': 'G%d' % i, 'boxes': [box([v / 16 - .5 for v in f], [v / 16 - .5 for v in t], c={'skin': SKINS[0], 'dark': SKINS[1], 'stem': SKINS[2], 'cord': '#b8323a'}[x]) for f, t, x in gourd(k)]} for i, k in enumerate((.82, 1.12, 1.45))]})

# ---------------------------------------------------------------- the mat: woven rush with a cloth edge, and a cushion on it
def el(f, t, tex, uv=None): return {'from': list(f), 'to': list(t), 'faces': {n: {'uv': uv or ([f[0], f[2], t[0], t[2]] if n in ('up', 'down') else [f[0] if n in ('north', 'south') else f[2], 0, t[0] if n in ('north', 'south') else t[2], max(1, t[1] - f[1])]), 'texture': '#' + tex} for n in ('north', 'south', 'east', 'west', 'up', 'down')}}
E = [el((0, 0, 0), (16, .8, 16), 'rush'), el((2, .8, 2), (14, 2.4, 14), 'cloth'), el((2.8, 2.4, 2.8), (13.2, 3, 13.2), 'cloth'), el((7.2, 3, 7.2), (8.8, 3.2, 8.8), 'knot', [0, 0, 2, 2])]
E += [el((x, .8, z), (x + 1.2, 2.0, z + 1.2), 'knot', [0, 0, 2, 2]) for x in (1.3, 13.5) for z in (1.3, 13.5)]
w('models/block/meditation_mat.json', {'parent': 'minecraft:block/block', 'textures': {'rush': 'slayercraft:block/mat_rush', 'cloth': 'slayercraft:block/mat_cloth', 'knot': 'slayercraft:block/mat_knot', 'particle': 'slayercraft:block/mat_rush'}, 'elements': E})
w('blockstates/meditation_mat.json', {'variants': {'': {'model': 'slayercraft:block/meditation_mat'}}}); w('models/item/meditation_mat.json', {'parent': 'slayercraft:block/meditation_mat'})
w('models/item/training_boulder.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'slayercraft:item/training_boulder'}})

# ---------------------------------------------------------------- textures
def tex(name, fn, n=16):
    im = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            c = fn(x, y)
            if c: im.putpixel((x, y), tuple(max(0, min(255, int(v))) for v in c[:3]) + (255,))
    p = os.path.join(A, 'textures', name + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)
def mul(c, k): return tuple(v * k for v in c)
def skinfn(base, streak): return lambda x, y: mul(streak if (x * 5 + y // 3 * 3) % 11 < 2 else base, .92 + .16 * random.random())
tex('item/gourd', skinfn((206, 146, 70), (224, 172, 98))); tex('item/gourd_dark', skinfn((166, 108, 48), (184, 126, 62))); tex('item/gourd_stem', skinfn((96, 64, 36), (112, 78, 46))); tex('item/gourd_cord', lambda x, y: mul((190, 48, 52), 1.12 if (x + y) % 3 == 0 else .86))
def rush(x, y):
    if x in (0, 15): return mul((46, 58, 96), 1.15 if y % 3 == 0 else .92)
    return mul((186, 176, 104) if (y // 2 + (x // 4)) % 2 == 0 else (164, 156, 88), (.94 if y % 2 else 1.04) * (.96 + .08 * random.random()))
tex('block/mat_rush', rush)
def cloth(x, y):
    d = (x % 8 - 3.5) ** 2 + (y % 8 - 3.5) ** 2; k = (.95 + .1 * random.random())
    return mul((92, 108, 168) if 6 < d < 11 else (56, 66, 118), k)
tex('block/mat_cloth', cloth); tex('block/mat_knot', lambda x, y: mul((214, 184, 106), .9 if (x + y) % 2 else 1.08))
def icon(x, y):
    u, v = (x - 15.5) / 14, (y - 17) / 13; r = (abs(u) ** 2.5 + abs(v) ** 2.6) ** .39
    if r > 1: return None
    if r > .92: return (44, 42, 50)
    l = 1.08 - (u + v) * .22
    if 14 <= y <= 17:
        return mul((222, 190, 126) if (x + y) % 4 < 2 else (176, 142, 84), l)
    if x in (10, 11, 20, 21) and 18 <= y <= 24 and (y // 2 + x) % 3 != 0: return (244, 240, 230)
    if v < -.55 and (x * 7 + y * 3) % 5 < 3: return mul((104, 126, 66), l)
    return mul((122, 120, 126) if (x // 3 * 5 + y // 3 * 7) % 4 else (104, 102, 110), l)
tex('item/training_boulder', icon, 32)
print('training ok')
