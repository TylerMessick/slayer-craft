"""Building kit for Japanese villages. Front faces north (-z). y=0 is the ground layer (replaces grass); people walk on y=1."""
import random, os
import nbtlib
from nbtlib import Compound, List, Int, String, File
OPP = dict(north='south', south='north', east='west', west='east')

class Mat:                                                       # one biome's look
    base, base2 = 'stone_bricks', 'cobblestone'
    post, beam, plank = 'dark_oak_log', 'stripped_dark_oak_log', 'spruce'
    wall, foot = 'calcite', 'spruce_planks'
    tile, ridge = 'deepslate_tile', 'polished_blackstone'
    floor = 'bamboo_mosaic'

class S:
    def __init__(s, mat=Mat, seed=1): s.b, s.m, s.r = {}, mat, random.Random(seed)
    def put(s, x, y, z, n, **p): s.b[(x, y, z)] = (n if ':' in n else 'minecraft:' + n, {k: str(v).lower() for k, v in p.items()})
    def has(s, x, y, z): return (x, y, z) in s.b
    def cut(s, *c): s.b.pop(c, None)
    def fill(s, x0, y0, z0, x1, y1, z1, n, **p):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): s.put(x, y, z, s.r.choice(n) if isinstance(n, (list, tuple)) else n, **p)
    def slab(s, x, y, z, n, top=False): s.put(x, y, z, n + '_slab', type='top' if top else 'bottom')
    def stair(s, x, y, z, n, f, flip=False): s.put(x, y, z, n + '_stairs', facing=f, half='top' if flip else 'bottom')
    # ---- foundations
    def deck(s, x0, z0, x1, z1, floor=None, rim=1):
        """Stone footing with a timber veranda round it; rooms stand on it at y=2."""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                e = min(x - x0, x1 - x, z - z0, z1 - z)
                s.put(x, 0, z, s.r.choice([s.m.base, s.m.base, s.m.base2, 'andesite']))
                if e == 0 and rim: s.slab(x, 1, z, s.m.plank, True)
                else: s.put(x, 1, z, s.m.plank + '_planks')
        if rim:
            for x in (x0, x1):
                for z in (z0, z1): s.put(x, 1, z, s.m.base)
    def steps(s, x, z, w=1, n='stone_brick', f='south'):
        for i in range(w): s.stair(x + i, 1, z, n, f)
    # ---- walls
    def room(s, x0, z0, x1, z1, y, h, n='s', so='w', e='w', w='w', bay=3, floor=True):
        """h rows of wall from y; the last is a beam. Each side is a string, one letter per bay:
        w plaster, s paper screen, n window with sill, l dark lattice, d door, o open."""
        m, top = s.m, y + h - 1
        if floor: s.fill(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, m.floor)
        def side(cells, spec, face, ax):
            for i, (x, z) in enumerate(cells):
                last = i == len(cells) - 1
                if i % bay == 0 or last:
                    for yy in range(y, top + 1): s.put(x, yy, z, m.post, axis='y')
                    continue
                k = spec[min(i // bay, len(spec) - 1)]; pos = i % bay; mid = pos == bay // 2 if bay % 2 == 0 else pos == 1
                for yy in range(y, top):
                    r = yy - y
                    if k == 'o': continue
                    if k == 'd':
                        if mid and r < 2: s.put(x, yy, z, 'bamboo_door', facing=OPP[face], half='upper' if r else 'lower', hinge='left', open=False); continue
                        s.put(x, yy, z, 'slayercraft:shoji' if r < 2 else m.wall); continue
                    if k == 's': s.put(x, yy, z, 'slayercraft:shoji')
                    elif k == 'n': s.put(x, yy, z, m.foot if r == 0 else 'slayercraft:shoji' if r == 1 else m.wall)
                    elif k == 'l': s.put(x, yy, z, 'dark_oak_trapdoor', facing=face, half='bottom', open=True) if r < h - 2 else s.put(x, yy, z, m.wall)
                    else: s.put(x, yy, z, m.foot if r == 0 else m.wall)
                s.put(x, top, z, m.beam, axis=ax)
        side([(x, z0) for x in range(x0, x1 + 1)], n, 'north', 'x'); side([(x, z1) for x in range(x0, x1 + 1)], so, 'south', 'x')
        side([(x0, z) for z in range(z0, z1 + 1)], w, 'west', 'z'); side([(x1, z) for z in range(z0, z1 + 1)], e, 'east', 'z')
    # ---- roofs
    def roof(s, x0, z0, x1, z1, y, g=3, axis='x', maxk=99, tile=None, ridge=None, wall=None, steep=False, curl=True):
        """Hip-and-gable roof over the given eave outline: shallow at the eave, steeper above, corners curled up.
        g rings run all the way round, above that it is a gable. maxk stops it early so a storey can stand on it."""
        t, rd, wl = tile or s.m.tile, ridge or s.m.ridge, wall or s.m.wall
        U, V = (x1 - x0, z1 - z0) if axis == 'x' else (z1 - z0, x1 - x0)
        P = (lambda u, v: (x0 + u, z0 + v)) if axis == 'x' else (lambda u, v: (x0 + v, z0 + u))
        FB = ('south', 'north') if axis == 'x' else ('east', 'west'); FA = ('east', 'west') if axis == 'x' else ('south', 'north')
        full = 'hay_block' if t == 'hay' else t + 's' if not t.endswith('mosaic') else t
        lift = lambda k: y + k - 1 if not steep else y + 2 * k - 3
        def cell(u, v, k, f, mid):
            x, z = P(u, v)
            if t == 'hay':                                                  # thatch: thick, blunt courses
                for q in range(2 if k else 1): s.put(x, y + k * (2 if steep else 1) - (k > 0) + q - (0 if k else 0), z, 'hay_block', axis='x' if axis == 'x' else 'z')
                return
            if k == 0: s.slab(x, y, z, t)
            elif k == 1: s.slab(x, y, z, t, True)
            elif mid: s.put(x, y + k - 1, z, full)
            else: s.stair(x, y + k - 1, z, t, f)
        for u in range(U + 1):
            for v in range(V + 1):
                a, b = min(u, U - u), min(v, V - v); hip = a < g and a < b
                k = a if hip else b
                if k > maxk: continue
                mid = 2 * v == V and not hip and a >= min(g, V // 2)
                cell(u, v, k, (FA[u > U / 2] if hip else FB[v > V / 2]), mid or (a == b and 2 * u == U and 2 * v == V))
                if curl and t != 'hay' and a + b <= 1:
                    x, z = P(u, v); s.slab(x, y, z, t, True)
                    if a + b == 0: s.slab(x, y + 1, z, t)
        if maxk < 99 or g > V // 2: 
            if maxk == 99:                                                  # a finial on a pyramid
                cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
                yy = max(q[1] for q in s.b if q[0] == cx and q[2] == cz); s.put(cx, yy + 1, cz, rd + '_wall' if False else 'polished_blackstone_wall'); s.put(cx, yy + 2, cz, 'lightning_rod', facing='up')
            return
        top = {}
        for u in (g, U - g):                                                # gable walls, set one block back under the roof edge
            for v in range(g, V - g + 1):
                b = min(v, V - v); x, z = P(u, v); hi = y + b - 1 if not (t == 'hay' and steep) else y + 2 * b - 2
                lo = y + g - 1 if not (t == 'hay' and steep) else y + 2 * g - 2
                for yy in range(lo, hi):
                    q = (x, yy, z); s.put(*q, wl if (v - V // 2) % 3 or yy == hi - 1 else s.m.beam, **({} if (v - V // 2) % 3 or yy == hi - 1 else {'axis': 'y'}))
            o = u - 1 if u < U / 2 else u + 1
            for v in range(g, V - g + 1):
                b = min(v, V - v)
                if b > g - 1: cell(o, v, b, FB[v > V / 2], 2 * v == V)
        if V % 2 == 0:
            for u in range(g - 1, U - g + 2):
                x, z = P(u, V // 2); yy = max(q[1] for q in s.b if q[0] == x and q[2] == z and not s.b[q][0].endswith('lantern'))
                if t == 'hay': s.put(x, yy + 1, z, 'spruce_slab', type='bottom'); continue
                s.put(x, yy + 1, z, rd if u in (g - 1, U - g + 1) else rd + '_slab', **({} if u in (g - 1, U - g + 1) else {'type': 'bottom'}))
                if u in (g - 1, U - g + 1): s.stair(x, yy + 2, z, rd, FA[u < U / 2])
    def close(s, x0, z0, x1, z1, y):
        """Carries the walls up to the roof underside."""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1):
                    up = [yy for yy in range(y, y + 9) if s.has(x, yy, z)]
                    if up:
                        for yy in range(y, up[0]): s.put(x, yy, z, s.m.wall)
    # ---- details
    def posts(s, pts, y, h, n='dark_oak_fence'):
        for x, z in pts:
            for yy in range(y, y + h): s.put(x, yy, z, n)
    def hang(s, x, y, z):
        """Hangs a lantern from the first block above that can hold one, looking inward a little if the eave cannot."""
        for dx, dz in ((0, 0), (0, 1), (0, -1), (1, 0), (-1, 0), (1, 1), (-1, 1), (1, -1), (-1, -1)):
            for yy in range(y, y + 14):
                if s.has(x + dx, yy, z + dz):
                    n, p = s.b[(x + dx, yy, z + dz)]
                    if yy > y and p.get('type') != 'top' and not n.endswith('fence'): [s.put(x + dx, c, z + dz, 'chain', axis='y') for c in range(y + 1, yy)]; s.put(x + dx, y, z + dz, 'lantern', hanging=True); return
                    break
        raise ValueError('nothing to hang from at %s' % ((x, y, z),))
    def toro(s, x, z, y=1):                                                 # stone garden lantern
        s.put(x, y, z, 'stone_brick_wall'); s.put(x, y + 1, z, 'ochre_froglight', axis='y'); s.slab(x, y + 2, z, 'stone_brick')
    def path(s, x0, z0, x1, z1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1): s.put(x, 0, z, s.r.choice(['dirt_path', 'dirt_path', 'gravel', 'dirt_path', 'cobblestone']))
    def cherry(s, x, z, y=1, h=5, rad=3.3):
        for yy in range(y, y + h): s.put(x, yy, z, 'cherry_log', axis='y')
        s.put(x + 1, y + h - 1, z, 'cherry_log', axis='x'); s.put(x - 1, y + h - 2, z, 'cherry_log', axis='x')
        R = int(rad) + 1
        for dx in range(-R, R + 1):
            for dy in range(-1, 4):
                for dz in range(-R, R + 1):
                    if dx * dx + dz * dz + (dy - .4) ** 2 * 2.6 < rad * rad - s.r.random() * 2.4 and not s.has(x + dx, y + h - 1 + dy, z + dz):
                        s.put(x + dx, y + h - 1 + dy, z + dz, 'cherry_leaves', persistent=True, distance=1)
        for _ in range(14):
            px, pz = x + s.r.randint(-3, 3), z + s.r.randint(-3, 3)
            if not s.has(px, y, pz) and s.b.get((px, y - 1, pz), ('minecraft:grass_block',))[0].endswith('grass_block'): s.put(px, y, pz, 'pink_petals', flower_amount=s.r.randint(1, 4), facing='north')
    def lawn(s, x0, z0, x1, z1):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if not s.has(x, 0, z): s.put(x, 0, z, 'grass_block')
    def garden_wall(s, x0, z0, x1, z1, gate=()):
        """White plaster wall with a tiled cap."""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if (x in (x0, x1) or z in (z0, z1)) and (x, z) not in gate:
                    s.put(x, 1, z, 'stone_bricks'); s.put(x, 2, z, s.m.post if (x in (x0, x1) and z in (z0, z1)) or ((x + z) % 5 == 0) else s.m.wall, **({'axis': 'y'} if (x in (x0, x1) and z in (z0, z1)) or ((x + z) % 5 == 0) else {})); s.slab(x, 3, z, s.m.tile)
    def bed(s, x, z, y, c='white', f='south'):
        dx, dz = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[f]
        s.put(x, y, z, c + '_bed', facing=f, part='foot'); s.put(x + dx, y, z + dz, c + '_bed', facing=f, part='head')
    def save(s, path):
        mn = [min(q[i] for q in s.b) for i in range(3)]; mn[1] = 0; mx = [max(q[i] for q in s.b) for i in range(3)]
        pal, idx, blocks = [], {}, []
        for q, (n, p) in sorted(s.b.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
            key = (n, tuple(sorted(p.items())))
            if key not in idx:
                idx[key] = len(pal); c = Compound({'Name': String(n)})
                if p: c['Properties'] = Compound({k: String(v) for k, v in p.items()})
                pal.append(c)
            blocks.append(Compound({'pos': List[Int]([Int(q[i] - mn[i]) for i in range(3)]), 'state': Int(idx[key])}))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        File({'DataVersion': Int(3955), 'size': List[Int]([Int(mx[i] - mn[i] + 1) for i in range(3)]), 'palette': List[Compound](pal), 'blocks': List[Compound](blocks), 'entities': List[Compound]([])}, gzipped=True).save(path)
        return [mx[i] - mn[i] + 1 for i in range(3)], len(blocks)
