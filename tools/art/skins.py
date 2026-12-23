#!/usr/bin/env python3
"""Pixel skins (64x64, player layout) for the demon and the water teacher, their glow maps, and the 3D parts worn on
top (horns, claws, hat...), which the game and the previewer both read from assets/slayercraft/parts/*.json."""
import json, math, os, random
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, '../../src/main/resources/assets/slayercraft')
for d in ('textures/entity', 'parts'): os.makedirs(os.path.join(A, d), exist_ok=True)
random.seed(5)
# part: (u, v, w, h, d) of the box; faces laid out like every Minecraft box
BOX = {'head': (0, 0, 8, 8, 8), 'hat': (32, 0, 8, 8, 8), 'body': (16, 16, 8, 12, 4), 'jacket': (16, 32, 8, 12, 4),
       'arm_r': (40, 16, 4, 12, 4), 'sleeve_r': (40, 32, 4, 12, 4), 'arm_l': (32, 48, 4, 12, 4), 'sleeve_l': (48, 48, 4, 12, 4),
       'leg_r': (0, 16, 4, 12, 4), 'pant_r': (0, 32, 4, 12, 4), 'leg_l': (16, 48, 4, 12, 4), 'pant_l': (0, 48, 4, 12, 4)}
def face(p, f):
    u, v, w, h, d = BOX[p]
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}[f]
SIDES = ('right', 'front', 'left', 'back')

class Skin:
    def __init__(s): s.im = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); s.p = s.im.load(); s.g = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); s.gp = s.g.load()
    def dot(s, p, f, x, y, c, a=255):
        fx, fy, w, h = face(p, f)
        if 0 <= x < w and 0 <= y < h: s.p[fx + x, fy + y] = tuple(max(0, min(255, int(v))) for v in c) + (a,)
    def glow(s, p, f, x, y, c):
        s.dot(p, f, x, y, c); fx, fy, w, h = face(p, f); s.gp[fx + x, fy + y] = tuple(c) + (255,)
    def fill(s, p, fn, faces=SIDES + ('top', 'bottom')):
        for f in faces:
            _, _, w, h = face(p, f)
            for y in range(h):
                for x in range(w):
                    c = fn(f, x, y, w, h)
                    if c is not None: s.dot(p, f, x, y, c)
    def save(s, n):
        s.im.save(os.path.join(A, 'textures/entity/%s.png' % n)); s.g.save(os.path.join(A, 'textures/entity/%s_glow.png' % n))

def shade(base, k=5, drop=0.16):
    """Soft top-left light: brighter near the top and the middle of a face, darker at the edges."""
    def fn(f, x, y, w, h):
        l = 1.06 - drop * (y / max(1, h - 1)) - (0.07 if x in (0, w - 1) else 0) - (0.10 if f == 'back' else 0.05 if f in ('left', 'right') else 0)
        if f == 'top': l = 1.12
        if f == 'bottom': l = 0.72
        n = random.randint(-k, k)
        return tuple(v * l + n for v in base)
    return fn
mix = lambda a, b, t: tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

# ============================================================ the demon
d = Skin(); SKIN = (158, 150, 172); BRUISE = (112, 92, 132); VEIN = (150, 34, 58); CLAW = (54, 30, 46)
for p in ('head', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l'): d.fill(p, shade(SKIN, 6, .24))
def vein(p, f, pts):
    for x, y in pts:
        d.dot(p, f, x, y, VEIN)
        for dx in (-1, 1):
            if random.random() < .45: d.dot(p, f, x + dx, y, mix(SKIN, VEIN, .38))
# skull: sunken eyes, split mouth, no nose
for x in range(8):
    for y in (2, 3, 4): d.dot('head', 'front', x, y, mix(SKIN, BRUISE, .45 if 0 < x < 7 else .25))
for x, y in ((1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (6, 4)): d.dot('head', 'front', x, y, (34, 8, 20))
for x, c in ((1, (255, 214, 70)), (2, (255, 120, 30)), (5, (255, 120, 30)), (6, (255, 214, 70))): d.glow('head', 'front', x, 3, c)
for x in range(1, 7): d.dot('head', 'front', x, 6, (46, 6, 18))
for x in range(1, 7): d.dot('head', 'front', x, 7, (92, 14, 30) if x % 2 else (236, 228, 210))
for x in (1, 3, 4, 6): d.dot('head', 'front', x, 6, (240, 232, 214))
d.dot('head', 'front', 3, 5, BRUISE); d.dot('head', 'front', 4, 5, BRUISE)
vein('head', 'front', [(0, 1), (1, 1), (7, 2), (7, 3), (0, 5)]); vein('head', 'right', [(6, 2), (5, 3), (5, 4), (4, 5)]); vein('head', 'left', [(1, 2), (2, 3), (3, 3), (3, 4)])
HAIR = (30, 24, 40)
for f in ('back', 'right', 'left', 'top'):
    _, _, w, h = face('head', f)
    for x in range(w):
        ln = h if f == 'top' else (6 if f == 'back' else 3) + random.randint(0, 2)
        if f == 'right' and x > 4 or f == 'left' and x < 3: ln = min(ln, 2)
        for y in range(ln): d.dot('head', f, x, y, tuple(v * (0.8 + .5 * random.random()) for v in HAIR))
for x in range(8):
    if x not in (3, 4): d.dot('head', 'front', x, 0, HAIR)
# ribs, collar bones, a blackened heart-wound of veins
for y in (3, 5, 7):
    for x in (1, 2, 5, 6): d.dot('body', 'front', x, y, mix(SKIN, BRUISE, .75))
for x in range(1, 7): d.dot('body', 'front', x, 0, mix(SKIN, (230, 224, 240), .3))
vein('body', 'front', [(3, 1), (3, 2), (4, 3), (4, 4), (5, 4), (3, 5), (2, 6), (4, 6)]); vein('body', 'back', [(2, 1), (3, 2), (3, 3), (4, 4), (4, 5), (5, 6)])
for y in range(1, 9): d.dot('body', 'back', 3, y, mix(SKIN, BRUISE, .8)); d.dot('body', 'back', 4, y, mix(SKIN, (220, 214, 236), .25))
# forearms darken to black claws
for p in ('arm_r', 'arm_l'):
    for f in SIDES:
        for y in range(12):
            for x in range(4):
                if y >= 6: d.dot(p, f, x, y, mix(mix(SKIN, BRUISE, .4), CLAW, min(1, (y - 5) / 5 + random.random() * .16)))
    for x in range(4):
        for y in range(4): d.dot(p, 'bottom', x, y, CLAW)
    vein(p, 'front', [(1, 1), (1, 2), (2, 3), (2, 4), (1, 5), (1, 6)]); vein(p, 'right' if p == 'arm_r' else 'left', [(2, 2), (2, 3), (1, 4), (1, 5), (2, 6), (2, 7)])
# torn hakama and a rope belt
CLOTH = (46, 40, 58)
for p in ('leg_r', 'leg_l'):
    d.fill(p, lambda f, x, y, w, h: None if f == 'bottom' or y > 7 + ((x * 7 + len(f)) % 3) else shade(CLOTH, 5, .3)(f, x, y, w, h))
    for f in SIDES: d.dot(p, f, 2, 5, (30, 24, 40)); d.dot(p, f, 1, 6, (30, 24, 40)); [d.dot(p, f, x, 11, CLAW) for x in range(4)]
for f in SIDES:
    _, _, w, _ = face('body', f)
    for x in range(w):
        for y in (9, 10, 11): d.dot('body', f, x, y, tuple(v * (1.2 if y == 9 else .9) + random.randint(-4, 4) for v in CLOTH))
        d.dot('body', f, x, 9, (132, 100, 62) if x % 2 else (104, 76, 46))
def torn(f, x, y, w, h):                             # loose scraps on the outer layer
    if f in ('top', 'bottom') or y > 6 + (x * 5 + len(f)) % 4: return None
    return shade((60, 50, 74), 5, .3)(f, x, y, w, h)
for p in ('pant_r', 'pant_l'): d.fill(p, torn)
d.save('demon')
json.dump({'parts': [
    {'joint': 'Head', 'boxes': [
        *[b for s in (-1, 1) for b in (
            {'f': [-.045, 0, -.045], 't': [.045, .15, .045], 'at': [s * .15, .46, -.17], 'rot': [-24, 0, -s * 14], 'c': '#3a2132'},
            {'f': [-.034, 0, -.034], 't': [.034, .13, .034], 'at': [s * .185, .585, -.232], 'rot': [2, 0, -s * 24], 'c': '#5a2f42'},
            {'f': [-.020, 0, -.020], 't': [.020, .11, .020], 'at': [s * .238, .70, -.226], 'rot': [28, 0, -s * 8], 'c': '#a8485a'},
            {'f': [-.02, -.05, -.03], 't': [.02, .05, .12], 'at': [s * .262, .22, .02], 'rot': [18, s * 24, 0], 'c': '#8d849e'})],
        {'f': [-.23, -.05, -.02], 't': [.23, .03, .02], 'at': [0, .02, -.255], 'rot': [8, 0, 0], 'c': '#8a8098'}]},
    *[{'joint': 'Hand_' + S, 'boxes': [
        *[{'f': [-.022, 0, -.026], 't': [.022, .15, .026], 'at': [x, .31, z], 'rot': [rx, 0, x * 60], 'c': '#3d2030'} for x, z, rx in ((-.085, .06, 14), (0, .085, 18), (.085, .06, 14))],
        *[{'f': [-.013, 0, -.018], 't': [.013, .13, .018], 'at': [x * 1.18, .445, z + .035], 'rot': [rx + 24, 0, x * 40], 'c': '#c9505f', 'glow': .35} for x, z, rx in ((-.085, .06, 14), (0, .085, 18), (.085, .06, 14))],
        {'f': [-.02, 0, -.02], 't': [.02, .12, .02], 'at': [0, .26, -.12], 'rot': [-34, 0, 0], 'c': '#3d2030'},
        {'f': [-.03, -.02, -.02], 't': [.03, .09, .02], 'at': [0, .02, -.13], 'rot': [-150, 0, 0], 'c': '#4a3146'}]} for S in 'RL'],
    {'joint': 'Chest', 'boxes': [{'f': [-.03, 0, -.03], 't': [.03, h, .03], 'at': [0, y, .115], 'rot': [118, 0, 0], 'c': '#5d4a68'} for y, h in ((.32, .13), (.18, .16), (.04, .13))]},
    {'joint': 'Torso', 'boxes': [{'f': [-.026, 0, -.026], 't': [.026, .10, .026], 'at': [0, .14, .115], 'rot': [122, 0, 0], 'c': '#5d4a68'}]},
]}, open(os.path.join(A, 'parts/demon.json'), 'w'), indent=1)

# ============================================================ three more demons, each its own shape and face
def base(skin, dark, claw, cloth, belt, claw_from=6):
    k = Skin()
    for p in ('head', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l'): k.fill(p, shade(skin, 6, .24))
    for p in ('arm_r', 'arm_l'):
        for f in SIDES:
            for y in range(claw_from, 12):
                for x in range(4): k.dot(p, f, x, y, mix(mix(skin, dark, .4), claw, min(1, (y - claw_from + 1) / 5 + random.random() * .16)))
        for x in range(4):
            for y in range(4): k.dot(p, 'bottom', x, y, claw)
    for p in ('leg_r', 'leg_l'):
        k.fill(p, lambda f, x, y, w, h: None if f == 'bottom' or y > 6 + ((x * 5 + len(f)) % 4) else shade(cloth, 5, .3)(f, x, y, w, h))
        for f in SIDES: [k.dot(p, f, x, 11, claw) for x in range(4)]
    for f in SIDES:
        for x in range(face('body', f)[2]):
            for y in (9, 10, 11): k.dot('body', f, x, y, tuple(v * (.93 + (x + y) % 2 * .06) for v in cloth))
            k.dot('body', f, x, 9, belt if x % 2 else tuple(v * .75 for v in belt))
    return k
def crop(k, col, back=6, side=3):
    for f in ('back', 'right', 'left', 'top'):
        _, _, w, h = face('head', f)
        for x in range(w):
            for y in range(h if f == 'top' else (back if f == 'back' else side) + random.randint(0, 2)): n = .8 + .4 * random.random(); k.dot('head', f, x, y, tuple(v * n for v in col))
def box(f, t, at, rot, c, **o): return {'f': f, 't': t, 'at': at, 'rot': rot, 'c': c, **o}
def out(n, parts): json.dump({'parts': parts}, open(os.path.join(A, 'parts/%s.json' % n), 'w'), indent=1)

# ---- the Brute: brick-red, bull-horned, stone in its fists
RED, REDD, STONE = (150, 82, 72), (92, 40, 42), (84, 78, 80); b = base(RED, REDD, STONE, (58, 46, 40), (150, 118, 72), 5)
crop(b, (34, 22, 20), 3, 1)
for x in range(8):
    b.dot('head', 'front', x, 2, REDD); b.dot('head', 'front', x, 1, mix(RED, REDD, .5))
for x in (1, 2, 5, 6): b.dot('head', 'front', x, 3, (30, 6, 8))
for x in (2, 5): b.glow('head', 'front', x, 3, (255, 236, 150))
for x in range(1, 7): b.dot('head', 'front', x, 6, (44, 10, 12)); b.dot('head', 'front', x, 7, mix(RED, REDD, .6))
for x in (2, 3, 4, 5): b.dot('head', 'front', x, 6, (214, 200, 168) if x % 2 else (44, 10, 12))
b.dot('head', 'front', 3, 4, REDD); b.dot('head', 'front', 4, 4, REDD); b.dot('head', 'front', 3, 5, (40, 12, 14)); b.dot('head', 'front', 4, 5, (40, 12, 14))
for x, y in ((1, 2), (2, 3), (3, 4), (4, 5), (5, 6), (6, 7)):                    # one long stitched scar
    b.dot('body', 'front', x, y, (214, 150, 132))
    if x % 2: b.dot('body', 'front', x, y - 1, (48, 20, 22)); b.dot('body', 'front', x, y + 1, (48, 20, 22))
for x in (0, 1, 2, 5, 6, 7): b.dot('body', 'front', x, 4 if x in (1, 2, 5, 6) else 3, mix(RED, REDD, .7))
for y in range(9): b.dot('body', 'back', 3 + y % 2, y, REDD)
for p in ('arm_r', 'arm_l'):
    for f in SIDES:
        for x, y in ((0, 6), (2, 7), (1, 9), (3, 10), (0, 11)): b.dot(p, f, x, y, (128, 120, 118))
        for x, y in ((1, 7), (2, 9), (0, 10)): b.dot(p, f, x, y, (48, 42, 46))
b.save('demon_brute')
out('demon_brute', [
    {'joint': 'Head', 'boxes': [*[q for s in (-1, 1) for q in (
        box([-.075, -.075, -.075], [.075, .075, .075], [s * .27, .37, -.06], [0, 0, 0], '#2c2226'),
        box([-.062, 0, -.062], [.062, .19, .062], [s * .30, .37, -.06], [0, 0, -s * 88], '#3a2c2e'),
        box([-.050, 0, -.050], [.050, .19, .050], [s * .46, .37, -.07], [-44, 0, -s * 46], '#57423e'),
        box([-.034, 0, -.034], [.034, .17, .034], [s * .55, .47, -.20], [-72, 0, -s * 8], '#8d7462'),
        box([-.016, 0, -.016], [.016, .12, .016], [s * .55, .52, -.35], [-58, 0, s * 4], '#d9c7a0'),
        box([-.024, 0, -.024], [.024, .13, .024], [s * .13, .03, -.275], [-10, 0, s * 8], '#dccfac'))],
        box([-.255, -.07, -.05], [.255, .055, .04], [0, .03, -.245], [6, 0, 0], '#7f4038'), box([-.265, -.035, -.03], [.265, .035, .03], [0, .345, -.255], [-14, 0, 0], '#6d332f')]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.155, .16, -.155], [.155, .36, .155], [0, 0, 0], [0, 0, 0], '#5b5557'), box([-.165, .20, -.05], [.165, .30, .06], [0, 0, 0], [0, 45, 0], '#6d6668'),
        *[box([-.03, 0, -.03], [.03, .07, .03], [x, .35, z], [0, 45, 0], '#8b8382') for x in (-.08, .08) for z in (-.06, .08)]]} for S in 'RL'],
    *[{'joint': 'Arm_' + S, 'boxes': [box([-.17, -.10, -.17], [.17, .05, .17], [0, 0, 0], [0, 0, 0], '#cdbf9c'), box([-.13, -.17, -.13], [.13, -.08, .13], [0, 0, 0], [0, 45, 0], '#b7a682'), box([-.03, -.30, -.03], [.03, -.14, .03], [0, 0, 0], [0, 45, 0], '#e2d6b6')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.285, -.02, -.16], [.285, .07, .16], [0, 0, 0], [0, 0, 0], '#a8864f'), *[box([-.035, -.20, -.03], [.035, 0, .03], [x, .0, -.165], [-6, 0, r], '#c8a566') for x, r in ((-.10, 6), (.02, -4))]]}])

# ---- the Stalker: tall and starved, a bone-white face between curtains of hair
PALE, GREY, INK = (206, 206, 214), (142, 144, 162), (22, 20, 30); k = base(PALE, GREY, (52, 48, 64), (48, 50, 66), (104, 104, 124), 7)
crop(k, (24, 23, 32), 8, 8)
for f in ('right', 'left'):                       # cheek shows in front of the hair
    for y in range(2, 8):
        x = 7 if f == 'right' else 0
        k.dot('head', f, x, y, mix(PALE, GREY, .35))
for x in range(8): k.dot('head', 'front', x, 0, (24, 23, 32))
for x in (0, 1, 6, 7): k.dot('head', 'front', x, 1, (24, 23, 32))
for x in (0, 7):
    for y in range(2, 8): k.dot('head', 'front', x, y, mix(PALE, GREY, .5 + y * .05))
for x in (1, 2, 5, 6):                            # hollow sockets, one point of light deep in each
    for y in (3, 4): k.dot('head', 'front', x, y, INK)
    k.dot('head', 'front', x, 5, mix(PALE, GREY, .8))
for x in (2, 5): k.dot('head', 'front', x, 4, (150, 255, 214)); k.glow('head', 'front', x, 4, (150, 255, 214))
for x in (3, 4): k.dot('head', 'front', x, 5, mix(PALE, GREY, .6))
for x in range(1, 7): k.dot('head', 'front', x, 6, INK if x in (1, 6) or x % 2 else (226, 222, 206)); k.dot('head', 'front', x, 7, mix(PALE, GREY, .3) if x in (1, 6) else (226, 222, 206) if x % 2 else INK)
for y in (2, 4, 6):                               # ribs
    for x in (1, 2, 5, 6): k.dot('body', 'front', x, y, mix(PALE, GREY, .75))
    for x in (0, 7): k.dot('body', 'front', x, y, mix(PALE, GREY, .4))
for y in (7, 8):
    for x in (2, 3, 4, 5): k.dot('body', 'front', x, y, mix(PALE, GREY, .9))   # sunken belly
for y in range(9): k.dot('body', 'back', 3, y, GREY); k.dot('body', 'back', 4, y, (230, 230, 238))
for p in ('arm_r', 'arm_l'):
    for f in SIDES: k.dot(p, f, 1, 3, mix(PALE, GREY, .7)); k.dot(p, f, 2, 5, mix(PALE, GREY, .7))
k.save('demon_stalker')
out('demon_stalker', [
    {'joint': 'Head', 'boxes': [box([-.258, .455, -.20], [.258, .53, .258], [0, 0, 0], [0, 0, 0], '#1c1b25'), box([-.12, -.03, -.05], [.12, .02, .07], [0, .50, -.20], [-20, 0, 0], '#1c1b25'),
        *[q for s in (-1, 1) for q in (box([-.018, -l, -.04], [.018, 0, .04], [s * .262, .50, z], [r, 0, s * 2], c) for z, l, r, c in ((-.13, .54, -3, '#22212c'), (-.04, .70, -1, '#1a1923'), (.05, .62, 1, '#201f2a'), (.14, .80, 3, '#191821'), (.22, .70, 5, '#1f1e28')))],
        *[box([-.052, -l, -.02], [.052, 0, .02], [x, .50, .262], [r, 0, 0], c) for x, l, r, c in ((-.20, .86, 6, '#1f1e28'), (-.10, 1.02, 8, '#191821'), (0, .94, 9, '#21202b'), (.10, 1.06, 7, '#191821'), (.20, .90, 6, '#1f1e28'))],
        *[q for s in (-1, 1) for q in (box([-.030, 0, -.030], [.030, .13, .030], [s * .15, .50, -.13], [22, 0, -s * 16], '#a9a5b4'), box([-.019, 0, -.019], [.019, .13, .019], [s * .183, .615, -.085], [48, 0, -s * 20], '#d9d6dd'))]]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.016, 0, -.020], [.016, l, .020], [x, .33, z], [rx, 0, x * 60], '#2b2836') for x, z, rx, l in ((-.085, .05, 6, .17), (-.03, .08, 9, .21), (.03, .08, 9, .21), (.085, .05, 6, .17))] + [box([-.010, 0, -.013], [.010, .10, .013], [x * 1.15, .33 + l * .97, z + .02], [rx + 16, 0, x * 40], '#c9d8d6') for x, z, rx, l in ((-.085, .05, 6, .17), (-.03, .08, 9, .21), (.03, .08, 9, .21), (.085, .05, 6, .17))]} for S in 'RL'],
    {'joint': 'Chest', 'boxes': [box([-.020, 0, -.026], [.020, h, .026], [0, y, .115], [104, 0, 0], '#dddce4') for y, h in ((.32, .11), (.22, .14), (.12, .13), (.03, .11))]},
    {'joint': 'Torso', 'boxes': [box([-.020, 0, -.024], [.020, .08, .024], [0, .17, .115], [106, 0, 0], '#cfced8'), box([-.268, .01, -.143], [.268, .075, .143], [0, 0, 0], [0, 0, 0], '#6b6a80'), *[box([-.06, -l, -.010], [.06, 0, .010], [x, .03, z], [r, 0, 0], '#3a3c50') for x, z, r, l in ((-.10, -.15, -5, .34), (.09, -.15, -7, .26), (-.06, .15, 6, .30), (.11, .15, 5, .36))]]}])

# ---- the Howler: bog-green, antlered, wearing what is left of a funeral kimono
BOG, BOGD, KIM = (122, 140, 108), (70, 88, 72), (108, 44, 46); h_ = base(BOG, BOGD, (44, 40, 34), (62, 54, 48), (168, 150, 104), 7)
crop(h_, (120, 118, 112), 8, 5)
for x in (1, 2, 5, 6): h_.dot('head', 'front', x, 2, BOGD); h_.dot('head', 'front', x, 3, (24, 20, 18))
for x in (2, 5): h_.glow('head', 'front', x, 2, (255, 246, 214))
for y in (4, 5, 6, 7):
    for x in range(1, 7): h_.dot('head', 'front', x, y, (52, 10, 14) if 1 < x < 6 else (34, 24, 20))
for x in (3, 4):
    for y in (5, 6): h_.glow('head', 'front', x, y, (222, 74, 40))
for x in (2, 3, 4, 5): h_.dot('head', 'front', x, 4, (230, 222, 196) if x % 2 == 0 else (52, 10, 14)); h_.dot('head', 'front', x, 7, (230, 222, 196) if x % 2 else (52, 10, 14))
def kimono(hem):
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem + (x * 5 + len(f)) % 3: return None
        if f == 'front' and w == 8 and x == 3 + (y > 4): return (214, 206, 186)
        if f == 'front' and w == 8 and y < 3 and x in (3, 4): return None
        return shade(KIM if (x * 7 + y * 3) % 13 else (186, 160, 108), 6, .3)(f, x, y, w, h)
    return fn
h_.fill('jacket', kimono(9)); [h_.fill(p, kimono(7)) for p in ('sleeve_r', 'sleeve_l')]; [h_.fill(p, kimono(5)) for p in ('pant_r', 'pant_l')]
h_.save('demon_howler')
def antler(s):
    return [box([-.034, 0, -.034], [.034, .20, .034], [s * .13, .47, -.02], [10, 0, -s * 30], '#b9a98a'), box([-.028, 0, -.028], [.028, .20, .028], [s * .225, .635, .015], [18, 0, -s * 52], '#c7b898'),
            box([-.022, 0, -.022], [.022, .22, .022], [s * .37, .75, .07], [4, 0, -s * 14], '#d6c9ab'), box([-.013, 0, -.013], [.013, .14, .013], [s * .42, .955, .085], [-8, 0, s * 6], '#efe6cf'),
            box([-.018, 0, -.018], [.018, .15, .018], [s * .20, .60, .0], [-34, 0, -s * 4], '#cbbd9e'), box([-.018, 0, -.018], [.018, .16, .018], [s * .32, .71, .05], [-30, 0, s * 2], '#d6c9ab'), box([-.014, 0, -.014], [.014, .12, .014], [s * .395, .84, .08], [6, 0, -s * 62], '#e2d8bd')]
out('demon_howler', [
    {'joint': 'Head', 'boxes': [*antler(-1), *antler(1), box([-.16, -.13, -.045], [.16, .03, .045], [0, .0, -.225], [16, 0, 0], '#66745a'), *[box([-.012, 0, -.012], [.012, .07, .012], [x, .02, -.262], [-6, 0, 0], '#e8e0c6') for x in (-.12, -.04, .04, .12)],
        *[box([-.04, -l, -.015], [.04, 0, .015], [x, .34, .262], [5, 0, 0], '#8f8d86') for x, l in ((-.17, .50), (-.06, .62), (.06, .56), (.17, .48))]]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.020, 0, -.024], [.020, .16, .024], [x, .31, z], [rx, 0, x * 60], '#39342b') for x, z, rx in ((-.085, .06, 14), (0, .085, 18), (.085, .06, 14))] + [box([-.17, -.02, -.17], [.17, .16, .17], [0, 0, 0], [0, 0, 0], '#6f2d30'), box([-.176, .13, -.176], [.176, .165, .176], [0, 0, 0], [0, 0, 0], '#a88d5a')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.275, .02, -.15], [.275, .15, .15], [0, 0, 0], [0, 0, 0], '#4a4238'), box([-.10, -.02, 0], [.10, .18, .06], [0, 0, .14], [0, 0, 0], '#5a5044'), *[box([-.05, -.34, -.012], [.05, 0, .012], [x, .02, .17], [8, 0, r], '#7c3336') for x, r in ((-.07, 4), (.07, -5))]]}])

# ============================================================ the water teacher
t = Skin(); FACE = (196, 148, 112); ROBE = (34, 62, 112); DEEP = (22, 40, 78); FOAM = (226, 240, 248); GI = (212, 208, 196); HAK = (48, 50, 62); WHITE = (232, 232, 228)
t.fill('head', shade(FACE, 4, .12))
for f in ('back', 'right', 'left'):
    _, _, w, _ = face('head', f)
    for x in range(w):
        for y in range(5 if f == 'back' else 3): t.dot('head', f, x, y, tuple(v - random.randint(0, 22) for v in WHITE))
for x in range(8): t.dot('head', 'front', x, 0, tuple(v - 14 for v in WHITE))
for x in (1, 2, 5, 6): t.dot('head', 'front', x, 2, WHITE); t.dot('head', 'front', x, 3, mix(FACE, (90, 54, 40), .55))
t.dot('head', 'front', 1, 3, (52, 86, 128)); t.dot('head', 'front', 6, 3, (52, 86, 128))
for x, y in ((0, 4), (7, 4), (2, 4), (5, 4)): t.dot('head', 'front', x, y, mix(FACE, (120, 78, 58), .5))
for y in (5, 6, 7):
    for x in range(8): t.dot('head', 'front', x, y, tuple(v - random.randint(0, 20) for v in WHITE))
t.dot('head', 'front', 3, 6, (128, 74, 62)); t.dot('head', 'front', 4, 6, (128, 74, 62))
for p in ('body', 'arm_r', 'arm_l'): t.fill(p, shade(GI, 4))
for y in range(9): t.dot('body', 'front', 3 if y < 3 else 4, y, (150, 146, 138))
for p in ('leg_r', 'leg_l'):
    t.fill(p, shade(HAK, 4, .2))
    for f in SIDES:
        for y in range(12): t.dot(p, f, 1, y, tuple(v * .72 for v in HAK))
        for x in range(4): t.dot(p, f, x, 10, (236, 234, 226)); t.dot(p, f, x, 11, (168, 132, 78))
for f in SIDES:
    for x in range(face('body', f)[2]): t.dot('body', f, x, 9, (70, 116, 164)); t.dot('body', f, x, 10, (52, 92, 140))
def haori(f, x, y, w, h, hem=11):
    if f == 'bottom': return None
    if f == 'front' and w == 8 and x in (3, 4): return None        # open front
    if f == 'top': return ROBE
    crest = hem - 2 - (1 if (x + (0 if f in ('front', 'right') else 2)) % 4 in (1, 2) else 0)
    if y == crest: return FOAM
    if y > crest: return mix((74, 150, 206), DEEP, (y - crest - 1) / 3)
    return shade(ROBE if (x * 3 + y) % 11 else (52, 84, 138), 4, .22)(f, x, y, w, h)
t.fill('jacket', haori)
for p in ('sleeve_r', 'sleeve_l'): t.fill(p, lambda f, x, y, w, h: None if y > 9 else haori(f, x, y, w, h, 9))
t.save('teacher')
STRAW, DARKS = '#c9a35c', '#a17f42'
def hat(rings):
    """A cone of true octagons: each ring is one box turned four ways."""
    out = []
    for n, (rad, h, y) in enumerate(rings):
        for k in range(4):
            out.append({'f': [-rad, 0, -rad * .4142], 't': [rad, h, rad * .4142], 'at': [0, round(y + k * .0012, 4), 0], 'rot': [0, 45 * k, 0], 'c': DARKS if n == 0 else ('#d2ae68' if n % 2 else '#bd9650')})
    return out
json.dump({'parts': [{'joint': 'Head', 'boxes': [
    *hat([(.54, .025, .405), (.53, .03, .425), (.44, .045, .45), (.35, .045, .49), (.26, .045, .53), (.17, .045, .57), (.08, .045, .61)]),
    {'f': [-.0625, 0, -.125], 't': [.0625, .22, 0], 'at': [0, .09, -.25], 'rot': [0, 0, 0], 'c': '#b98a66'},
    {'f': [-.17, -.20, -.05], 't': [.17, .02, .05], 'at': [0, .02, -.245], 'rot': [-8, 0, 0], 'c': '#e2e2de'},
    {'f': [-.09, -.14, -.035], 't': [.09, .02, .035], 'at': [0, -.17, -.225], 'rot': [-12, 0, 0], 'c': '#d2d2ce'},
    *[{'f': [-.012, -.42, -.012], 't': [.012, 0, .012], 'at': [s * .262, .43, -.10], 'rot': [-6, 0, 0], 'c': '#7c2f34'} for s in (-1, 1)]]}]},
    open(os.path.join(A, 'parts/teacher.json'), 'w'), indent=1)
# ============================================================ Lower Six: a spider that learned to pray. Six arms, six eyes
ASH, PLUM, OX = (188, 178, 186), (54, 42, 60), (138, 26, 38); x6 = base(ASH, PLUM, (166, 156, 165), (40, 34, 44), (150, 40, 44), 12)       # hands and wrists are plain skin
KESA = (176, 116, 44)
crop(x6, (24, 18, 28), 8, 6)
for x in range(8): x6.dot('head', 'front', x, 0, (24, 18, 28))
for x in (0, 7):
    for y in range(1, 6): x6.dot('head', 'front', x, y, mix(ASH, PLUM, .55 if y < 4 else .3))
for x, y in ((3, 1), (4, 1)): x6.dot('head', 'front', x, y, mix(ASH, PLUM, .35))
for x, y, c in ((2, 1, (190, 40, 44)), (5, 1, (190, 40, 44)), (1, 2, (226, 52, 48)), (6, 2, (226, 52, 48))): x6.glow('head', 'front', x, y, c)      # the small eyes
for x in (1, 2, 5, 6): x6.dot('head', 'front', x, 3, (26, 8, 16)); x6.dot('head', 'front', x, 4, mix(ASH, PLUM, .5))
for x in (2, 5): x6.glow('head', 'front', x, 3, (255, 226, 160)); x6.glow('head', 'front', 1 if x == 2 else 6, 3, (255, 86, 60))                      # the two that look at you
for y in (4, 5, 6): x6.dot('head', 'front', 3, y, mix(ASH, PLUM, .12)); x6.dot('head', 'front', 4, y, mix(ASH, PLUM, .22))
for x in (1, 6): x6.dot('head', 'front', x, 5, (150, 34, 44)); x6.dot('head', 'front', x, 6, (150, 34, 44))                                         # two lines run from its eyes to its jaw
for x in range(2, 6): x6.dot('head', 'front', x, 6, (36, 10, 18) if x in (3, 4) else mix(ASH, PLUM, .3)); x6.dot('head', 'front', x, 7, mix(ASH, PLUM, .4))
for y in range(9):                                    # sternum plates
    for x in range(8): x6.dot('body', 'front', x, y, mix(ASH, PLUM, .15 + .55 * (abs(x - 3.5) / 4) + (.25 if y % 3 == 2 else 0)))
    for x in range(8): x6.dot('body', 'back', x, y, mix(PLUM, (90, 70, 96), .5 if y % 3 == 0 else .1))
def kesa(f, x, y, w, h):                              # an ochre monk's robe over the left shoulder only
    if f == 'bottom' or y > 9: return None
    if f == 'front' and x < 6 - y * .9: return None
    if f == 'back' and x > 2 + y * .9: return None
    if f == 'right' and y < 7 or f == 'top' and x < 5: return None
    seam = (x + y) % 5 == 0
    return shade((112, 66, 30) if seam else KESA, 7, .34)(f, x, y, w, h)
x6.fill('jacket', kesa)
x6.fill('sleeve_l', lambda f, x, y, w, h: None if f == 'bottom' or y > 3 + (x * 3 + len(f)) % 3 else shade((112, 66, 30) if (x + y) % 4 == 0 else KESA, 7, .3)(f, x, y, w, h))
def hem(f, x, y, w, h): return None if f in ('top', 'bottom') or y > 8 + (x * 5 + len(f)) % 4 else shade((112, 66, 30) if x == 0 and y % 3 else (62, 50, 60), 6, .34)(f, x, y, w, h)
for p in ('pant_r', 'pant_l'): x6.fill(p, hem)
x6.save('lower_six')
BEAD = ('#6a1420', '#8c1c28', '#4c1420')
beads = [box([-.036, -.036, -.036], [.036, .036, .036], [math.sin(a) * .225, .315 - (1 - abs(math.cos(a / 2))) * .10 - (.115 if abs(a) < .3 else 0), -math.cos(a) * .155 - .02], [0, a * 57, 45], BEAD[i % 3], glow=.12) for i, a in enumerate(k * .42 for k in range(-7, 8))]
out('lower_six', [
    {'joint': 'Head', 'boxes': [*[q for s in (-1, 1) for q in (box([-.026, -.13, -.026], [.026, .02, .026], [s * .12, .06, -.265], [-12, 0, s * 14], '#33232f'), box([-.016, -.11, -.016], [.016, .0, .016], [s * .092, -.06, -.29], [18, 0, -s * 26], '#b8434a', glow=.2),
             box([-.02, -.05, -.10], [.02, .06, .05], [s * .262, .22, .0], [0, 0, 0], '#4a3a50'))],
        box([-.24, -.03, -.02], [.24, .035, .03], [0, .455, -.25], [-10, 0, 0], '#2a1f30')]},
    {'joint': 'Chest', 'boxes': [*beads, *[q for s in (-1, 1) for q in (box([-.10, -.07, -.12], [.10, .07, .12], [s * .26, .36, .06], [0, 0, -s * 18], '#3a2c40'), box([-.075, -.045, -.135], [.075, .06, .10], [s * .30, .41, .05], [0, 0, -s * 30], '#55405a'),
             box([-.075, -.07, -.09], [.075, .07, .09], [s * .23, .07, .10], [0, s * 20, -s * 8], '#3a2c40'))],
        *[box([-.13 + i * .015, 0, -.02], [.13 - i * .015, .085, .035], [0, .30 - i * .10, .135], [16, 0, 0], c) for i, c in enumerate(('#55405a', '#46354c', '#3a2c40', '#322638'))]]},
    {'joint': 'Torso', 'boxes': [box([-.17, -.15, -.02], [.17, .15, .22], [0, .06, .15], [-24, 0, 0], '#2c2132'), box([-.13, -.18, .0], [.13, .13, .32], [0, .05, .19], [-24, 0, 0], '#382a3e'), box([-.07, -.10, .30], [.07, .08, .40], [0, .05, .19], [-24, 0, 0], '#241a2a'),
        *[box([-w, -.012, 0], [w, .012, .05], [0, y, z], [-24, 0, 0], '#c8323c', glow=.4) for w, y, z in ((.075, .262, .30), (.045, .245, .37), (.075, .228, .44))],
        box([-.27, .0, -.145], [.27, .075, .145], [0, 0, 0], [0, 0, 0], '#8a5a26')]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.098, .33, -.098], [.098, .385, .098], [0, 0, 0], [0, 0, 0], '#b4aab2')]} for S in 'RL']])      # no fingers: every arm ends in a rounded stump
# the hands his Blood Demon Art pulls out of the ground: arm along +y, -z is the palm side
out('blood_hand', [
    {'joint': 'Fore', 'boxes': [box([-.055, -.30, -.055], [.055, .24, .055], [0, 0, 0], [0, 0, 0], '#4c0f1a'), box([-.066, -.10, .0], [.066, .28, .068], [0, 0, 0], [0, 0, 0], '#36101a'), box([-.046, .22, -.046], [.046, .40, .046], [0, 0, 0], [0, 0, 0], '#6a1422', glow=.1),
        *[box([-.014, 0, -.014], [.014, .08, .014], [0, y, .06], [58, 0, 0], '#c03a44', glow=.2) for y in (-.04, .08, .20)]]},
    {'joint': 'Palm', 'boxes': [box([-.074, -.01, -.032], [.074, .125, .032], [0, 0, 0], [0, 0, 0], '#7c1626', glow=.1)]},
    {'joint': 'Finger', 'boxes': [box([-.0175, 0, -.0175], [.0175, .088, .0175], [0, 0, 0], [0, 0, 0], '#6a1422', glow=.1)]},
    {'joint': 'Tip', 'boxes': [box([-.0145, 0, -.0145], [.0145, .062, .0145], [0, 0, 0], [0, 0, 0], '#8c1c2c', glow=.15), box([-.0095, .05, -.011], [.0095, .13, .011], [0, 0, 0], [-10, 0, 0], '#e0606a', glow=.4)]}])

# ============================================================ the crow: black with a cold sheen, and a letter when it has word
BLK, SHEEN, DUSK = '#17161f', '#262a3c', '#0f0e15'
def feather(x, z0, l, w, c, y=0, tilt=0): return box([-w, -.006, 0], [w, .006, l], [x, y, z0], [tilt, 0, 0], c)
out('crow', [
    {'joint': 'Body', 'boxes': [box([-.062, -.058, -.12], [.062, .060, .11], [0, 0, 0], [0, 0, 0], BLK), box([-.050, .050, -.10], [.050, .074, .09], [0, 0, 0], [0, 0, 0], SHEEN), box([-.048, -.074, -.09], [.048, -.050, .06], [0, 0, 0], [0, 0, 0], DUSK),
        box([-.050, -.044, -.165], [.050, .056, -.10], [0, .012, 0], [-14, 0, 0], BLK), box([-.044, -.036, .09], [.044, .044, .155], [0, .004, 0], [6, 0, 0], BLK)]},
    {'joint': 'Head', 'boxes': [box([-.047, -.034, -.052], [.047, .050, .044], [0, 0, 0], [0, 0, 0], BLK), box([-.038, .042, -.040], [.038, .060, .036], [0, 0, 0], [0, 0, 0], SHEEN), box([-.040, -.058, -.016], [.040, -.020, .046], [0, 0, 0], [20, 0, 0], BLK),
        box([-.018, .000, -.100], [.018, .022, -.048], [0, -.004, 0], [0, 0, 0], '#3a3843'), box([-.012, -.004, -.132], [.012, .014, -.096], [0, -.004, 0], [6, 0, 0], '#4a4753'),
        *[q for s in (-1, 1) for q in (box([-.003, -.011, -.011], [.003, .011, .011], [s * .047, .016, -.022], [0, 0, 0], '#c9b27a', glow=.35), box([-.003, -.0055, -.0055], [.003, .0055, .0055], [s * .0495, .016, -.024], [0, 0, 0], '#08070b'))]]},
    {'joint': 'Jaw', 'boxes': [box([-.014, -.012, -.066], [.014, .001, .0], [0, 0, 0], [0, 0, 0], '#302e38')]},
    {'joint': 'Tail', 'boxes': [feather(0, 0, .19, .030, BLK), *[q for s in (-1, 1) for q in (box([-.020, -.005, 0], [.020, .005, .18], [s * .022, -.004, 0], [0, s * 9, 0], SHEEN), box([-.018, -.005, 0], [.018, .005, .16], [s * .036, -.008, 0], [0, s * 19, 0], DUSK))]]},
    # right wing, spread along +x; the left is its mirror. Inner half, then the hand of the wing with its fingers
    {'joint': 'Inner', 'boxes': [box([0, -.010, -.055], [.17, .012, .010], [0, 0, 0], [0, 0, 0], BLK), box([0, -.006, .005], [.17, .008, .070], [0, 0, 0], [0, 0, 0], SHEEN), *[box([-.021, -.004, .05], [.021, .004, .155 + i * .006], [.022 + i * .042, 0, 0], [0, 0, 0], (BLK, DUSK)[i % 2]) for i in range(4)]]},
    {'joint': 'Outer', 'boxes': [box([0, -.008, -.050], [.10, .010, .008], [0, 0, 0], [0, 0, 0], BLK), box([0, -.005, .0], [.11, .006, .070], [0, 0, 0], [0, 0, 0], SHEEN), *[box([-.018, -.004, .0], [.018, .004, l], [.012 + i * .024, 0, -.012 - i * .004], [0, a, 0], (BLK, DUSK)[i % 2]) for i, (a, l) in enumerate(((4, .17), (18, .19), (34, .205), (52, .21), (70, .20)))]]},
    {'joint': 'Folded', 'boxes': [box([-.013, -.045, -.10], [.013, .046, .07], [0, 0, 0], [0, 0, 0], BLK), box([-.010, -.036, .05], [.010, .030, .17], [.002, -.008, 0], [7, 0, 0], SHEEN), box([-.007, -.022, .14], [.007, .012, .25], [.004, -.018, 0], [9, 0, 0], DUSK)]},
    {'joint': 'Leg', 'boxes': [box([-.013, -.030, -.013], [.013, .02, .013], [0, 0, 0], [0, 0, 0], BLK), box([-.0065, -.078, -.0065], [.0065, -.028, .0065], [0, 0, 0], [0, 0, 0], '#3a3843'), *[box([-.006, -.004, -.046], [.006, .004, 0], [0, -.078, 0], [0, a, 0], '#3a3843') for a in (-26, 0, 26)], box([-.006, -.004, 0], [.006, .004, .028], [0, -.078, 0], [0, 0, 0], '#3a3843')]},
    {'joint': 'Letter', 'boxes': [box([-.034, -.011, -.011], [.034, .011, .011], [0, -.058, 0], [0, 0, 0], '#e8dfc6'), box([-.010, -.0125, -.0125], [.010, .0125, .0125], [0, -.058, 0], [0, 0, 0], '#3a3843')]}])

# ============================================================ the thunder teacher: an old express courier. Small, quick, sun-browned; a long white braid, a storm-blue coat with one pale bolt down the back, a letter box on her hip
c_ = Skin(); TAN, SNOW, STORM, STORM2, PALEY, WRAPS = (176, 118, 82), (226, 222, 216), (46, 58, 92), (34, 42, 70), (236, 200, 96), (214, 202, 178)
c_.fill('head', shade(TAN, 4, .12))
for f in ('back', 'right', 'left', 'top'):
    _, _, w, h = face('head', f)
    for x in range(w):
        for y in range(h if f == 'top' else 7 if f == 'back' else 4 if (x < 5 if f == 'right' else x > 2) else 2): n = .84 + .22 * random.random() - (.12 if x % 3 == 0 else 0); c_.dot('head', f, x, y, tuple(v * n for v in SNOW))
for x in range(8): c_.dot('head', 'front', x, 0, tuple(v * (.86 + .2 * random.random()) for v in SNOW))
for x in (0, 1, 6, 7): c_.dot('head', 'front', x, 1, tuple(v * .9 for v in SNOW))
for x in (1, 2, 5, 6): c_.dot('head', 'front', x, 2, (190, 184, 178))
for x in (1, 6): c_.dot('head', 'front', x, 3, (244, 240, 230))
for x in (2, 5): c_.dot('head', 'front', x, 3, (70, 46, 28))
for x, y in ((0, 4), (7, 4), (1, 5), (6, 5)): c_.dot('head', 'front', x, y, mix(TAN, (104, 62, 42), .4))
for x in (3, 4): c_.dot('head', 'front', x, 4, mix(TAN, (120, 70, 48), .22))
for x in (2, 3, 4, 5): c_.dot('head', 'front', x, 6, (112, 58, 48) if x in (3, 4, 5) else mix(TAN, (112, 58, 48), .5))         # half a grin
for p in ('body', 'arm_r', 'arm_l'): c_.fill(p, shade((232, 224, 208), 4))
for p in ('arm_r', 'arm_l'):
    for f in SIDES:
        for x in range(4):
            for y in range(5, 12): c_.dot(p, f, x, y, tuple(v + random.randint(-5, 5) for v in (TAN if y < 7 or y > 9 else WRAPS)))
for p in ('leg_r', 'leg_l'):
    c_.fill(p, shade((52, 50, 62), 4, .2))
    for f in SIDES:
        for x in range(4):
            for y in range(4, 10): c_.dot(p, f, x, y, tuple(v * (.82 if (y + x // 2) % 2 else 1.0) for v in WRAPS))
            for y in (10, 11): c_.dot(p, f, x, y, (150, 112, 62) if y == 11 else (96, 70, 44))
def coat(hem, back=False, front=False):
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem: return None
        if front and f == 'front' and x in (3, 4): return None
        if y == hem: return shade(PALEY, 4)(f, x, y, w, h)
        if y == hem - 1 and x % 2 and hem > 3: return shade(PALEY, 4)(f, x, y, w, h)
        if front and f == 'front' and x in (2, 5): return shade(PALEY, 4)(f, x, y, w, h)
        if back and f == 'back' and (x, y) in ((5, 0), (5, 1), (4, 2), (4, 3), (3, 4), (4, 4), (5, 4), (4, 5), (3, 6), (3, 7), (2, 8), (4, 0), (3, 3)): return shade(PALEY, 4)(f, x, y, w, h)
        return shade(STORM if (x * 3 + y) % 7 else STORM2, 4, .2)(f, x, y, w, h)
    return fn
c_.fill('jacket', coat(11, True, True)); [c_.fill(p, coat(4)) for p in ('sleeve_r', 'sleeve_l')]; [c_.fill(p, coat(2)) for p in ('pant_r', 'pant_l')]
for f in SIDES:
    for x in range(face('jacket', f)[2]): c_.dot('jacket', f, x, 8, (150, 48, 40) if x % 2 else (122, 36, 32)); c_.dot('jacket', f, x, 9, (166, 58, 46))
c_.save('teacher_thunder')
LACQ, LACQ2, CORD_, SNW = '#2a1d1c', '#4a2c24', '#c8a24a', '#ddd8d0'
braid = [q for k in range(6) for q in (box([-.058 + k * .005, -.075, -.050], [.058 - k * .005, .02, .050], [(-1) ** k * .012, .24 - k * .088, .285 - (.055 if k > 1 else 0) - max(0, k - 2) * .012], [10 - k * 2, 0, (-1) ** k * 9], (SNW, '#c9c4bc')[k % 2]),)]
out('teacher_thunder', [
    {'joint': 'Head', 'boxes': [*braid, box([-.05, -.02, -.045], [.05, .025, .045], [0, -.27, .185], [0, 0, 0], '#b0392e'), box([-.030, -.10, -.030], [.030, 0, .030], [0, -.28, .185], [4, 0, 0], SNW),
        box([-.258, .0, -.258], [.258, .05, .258], [0, .345, 0], [2, 0, 0], '#35508f'), box([-.03, -.13, -.012], [.03, .02, .012], [-.272, .36, .06], [10, 0, -14], '#35508f'), box([-.026, -.17, -.012], [.026, .02, .012], [-.276, .365, .10], [-8, 0, -22], '#29407a'), box([-.03, -.03, -.03], [.03, .03, .03], [-.272, .37, .08], [0, 0, 45], '#4664a8'),
        box([-.262, .40, -.262], [.262, .515, .262], [0, 0, 0], [0, 0, 0], SNW), box([-.275, .13, -.255], [-.245, .37, -.16], [0, 0, 0], [0, 0, 0], SNW), box([.245, .13, -.255], [.275, .37, -.16], [0, 0, 0], [0, 0, 0], SNW), box([-.10, .43, .20], [.10, .54, .33], [0, 0, 0], [-14, 0, 0], '#c9c4bc'), box([-.030, 0, -.04], [.030, .07, 0], [0, .15, -.25], [0, 0, 0], '#a86f4c')]},
    {'joint': 'Chest', 'boxes': [box([-.035, -.36, -.012], [.035, .40, .012], [.02, .0, -.152], [0, 0, 38], '#8a6a34'), box([-.035, -.36, -.012], [.035, .40, .012], [.02, .0, .152], [0, 0, -38], '#8a6a34'), box([-.235, .335, -.146], [.235, .395, .160], [0, 0, 0], [0, 0, 0], '#3c4c7c')]},
    {'joint': 'Torso', 'boxes': [box([-.09, -.20, -.13], [.09, .08, .13], [-.345, .02, .03], [0, 0, -5], LACQ), box([-.10, .07, -.14], [.10, .115, .14], [-.345, .02, .03], [0, 0, -5], LACQ2), box([-.096, -.10, -.136], [.096, -.07, .136], [-.345, .02, .03], [0, 0, -5], CORD_), box([-.03, -.05, -.142], [.03, .02, -.128], [-.345, .02, .03], [0, 0, -5], '#d9b45a', glow=.1),
        box([-.285, .04, -.158], [.285, .12, .158], [0, 0, 0], [0, 0, 0], '#8c2f28'), box([-.024, -.16, -.024], [.024, .0, .024], [.16, .04, -.18], [6, 0, 8], CORD_), box([-.045, -.06, -.045], [.045, .03, .045], [.17, -.13, -.195], [0, 20, 6], '#d8b04c', glow=.12), box([-.012, -.085, -.012], [.012, -.055, .012], [.17, -.13, -.195], [0, 20, 6], '#5a4218')]},
    *[{'joint': 'Leg_' + S, 'boxes': [box([-.145, .30, -.17], [.145, .392, .145], [0, 0, 0], [0, 0, 0], '#8a6a40'), box([-.148, .24, -.030], [.148, .31, .030], [0, 0, 0], [0, 0, 0], '#b08a52')]} for S in 'RL']])

# ============================================================ the insect teacher: a mountain beekeeper. Tall and stooped, a wide reed hat with its veil thrown back over the brim, a smoker at the belt, a rack of small bottles on the back
b_ = Skin(); FAIR, ASHB, WAX, WAX2, VIOL, VIOL2, REED_ = (214, 172, 140), (112, 96, 84), (222, 196, 138), (196, 164, 104), (104, 78, 150), (76, 54, 116), (178, 146, 88)
b_.fill('head', shade(FAIR, 4, .12))
for f in ('back', 'right', 'left', 'top'):
    _, _, w, h = face('head', f)
    for x in range(w):
        for y in range(h if f == 'top' else 6 if f == 'back' else 4 if (x < 5 if f == 'right' else x > 2) else 2): b_.dot('head', f, x, y, tuple(v * (.82 + .3 * random.random()) for v in ASHB))
for x in range(8): b_.dot('head', 'front', x, 0, tuple(v * (.86 + .24 * random.random()) for v in ASHB))
for x in (0, 7): b_.dot('head', 'front', x, 1, tuple(v * .92 for v in ASHB))
for x in (1, 2, 5, 6): b_.dot('head', 'front', x, 2, mix(FAIR, ASHB, .7))
for x in (1, 6): b_.dot('head', 'front', x, 3, (242, 238, 230))
for x in (2, 5): b_.dot('head', 'front', x, 3, (72, 88, 62))
for x, y in ((1, 5), (6, 4), (0, 5)): b_.dot('head', 'front', x, y, mix(FAIR, (206, 96, 84), .55))                 # stung, often, and long past minding
for x in (3, 4): b_.dot('head', 'front', x, 4, mix(FAIR, (160, 104, 78), .35))
for x in (3, 4): b_.dot('head', 'front', x, 6, (150, 84, 72))
for p in ('body', 'arm_r', 'arm_l'): b_.fill(p, shade((230, 224, 212), 4))
for p in ('arm_r', 'arm_l'):
    for f in SIDES:
        for x in range(4):
            for y in range(6, 12): b_.dot(p, f, x, y, tuple(v * (.92 + .12 * ((x + y) % 2)) for v in ((150, 116, 72) if y > 6 else (112, 82, 50))))
for p in ('leg_r', 'leg_l'):
    b_.fill(p, shade((92, 84, 78), 4, .2))
    for f in SIDES:
        for x in range(4):
            for y in (8, 9, 10, 11): b_.dot(p, f, x, y, (108, 78, 48) if y > 8 else (148, 112, 68))
def smock(hem, front=False):
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem: return None
        if front and f == 'front' and 1 < x < 6 and y > 1: return shade(WAX if (x + y) % 5 else WAX2, 4)(f, x, y, w, h)                       # the apron
        if y == hem: return shade(WAX2, 4)(f, x, y, w, h)
        hx = (x + (y // 2 % 2) * 2) % 4 == 0 and y % 2 == 0                                                                                    # a thin honeycomb woven in
        return shade((126, 98, 176) if hx else VIOL if y < hem - 2 else VIOL2, 4, .2)(f, x, y, w, h)
    return fn
b_.fill('jacket', smock(11, True)); [b_.fill(p, smock(6)) for p in ('sleeve_r', 'sleeve_l')]; [b_.fill(p, smock(5)) for p in ('pant_r', 'pant_l')]
for y in (1, 2, 3, 4):
    for p, xs in (('pant_r', (2, 3)), ('pant_l', (0, 1))):
        for x in xs: b_.dot(p, 'front', x, y, WAX if (x + y) % 3 else WAX2)
for f in SIDES:
    for x in range(face('jacket', f)[2]): b_.dot('jacket', f, x, 8, (92, 66, 40)); b_.dot('jacket', f, x, 9, (122, 88, 52))
b_.save('teacher_insect')
RD, RD2, NET, TIN, TIN2, WOOD_ = '#b2925a', '#94763f', '#d9d2c2', '#8f8a84', '#6c6863', '#5a3f28'
out('teacher_insect', [
    {'joint': 'Head', 'boxes': [
        *[box([-r, .0, -r], [r, .035, r], [0, .40 + k * .035, 0], [-4, 45 * (k % 2), 0], (RD, RD2)[k % 2]) for k, r in enumerate((.50, .46, .37, .27, .17))], box([-.05, 0, -.05], [.05, .05, .05], [0, .575, 0], [-4, 0, 0], RD2),
        # the veil, up over the brim and hanging down behind
        box([-.30, -.012, -.52], [.30, .012, .10], [0, .458, 0], [-4, 0, 0], NET), box([-.31, -.44, -.012], [.31, .02, .012], [0, .43, .47], [-8, 0, 0], NET), box([-.24, -.40, -.012], [.24, .0, .012], [0, .42, .50], [-12, 0, 0], '#c6bead'), box([-.31, -.02, -.03], [.31, .02, .03], [0, .455, -.50], [0, 0, 0], '#6a4f9a'),
        box([-.030, 0, -.045], [.030, .085, 0], [0, .15, -.25], [0, 0, 0], '#cfa07e'),
        # round glasses pushed down the nose
        *[box([-.060, -.055, -.008], [.060, .055, .008], [s * .095, .165, -.272], [0, 0, 0], '#4a4038') for s in (-1, 1)], *[box([-.046, -.041, -.012], [.046, .041, .010], [s * .095, .165, -.272], [0, 0, 0], '#d8e8e0', glow=.12) for s in (-1, 1)], box([-.04, -.008, -.008], [.04, .008, .008], [0, .175, -.272], [0, 0, 0], '#4a4038')]},
    {'joint': 'Chest', 'boxes': [
        # the rack: two shelves of little bottles
        box([-.22, -.26, -.02], [.22, .36, .02], [0, 0, .165], [0, 0, 0], WOOD_), *[box([-.24, -.02, .0], [.24, .015, .15], [0, y, .165], [0, 0, 0], '#6e4e32') for y in (-.24, .02, .30)], *[box([-.015, -.24, .13], [.015, .30, .15], [x, 0, .165], [0, 0, 0], '#6e4e32') for x in (-.225, .225)],
        *[box([-.032, 0, -.032], [.032, .10 + .02 * (k % 2), .032], [-.165 + (k % 5) * .083, -.225 if k < 5 else .035, .245], [0, 20 * k, 0], ('#8a5fc8', '#5aa89c', '#c9b8e8', '#6a3f9e', '#d8b45a')[(k * 3) % 5], glow=.15) for k in range(10)], *[box([-.016, .0, -.016], [.016, .035, .016], [-.165 + (k % 5) * .083, (-.125 if k < 5 else .135) + .02 * (k % 2), .245], [0, 0, 0], '#c8a878') for k in range(10)],
        *[box([-.03, -.34, -.010], [.03, .36, .012], [s * .165, .02, -.150], [0, 0, -s * 4], '#7a5638') for s in (-1, 1)]]},
    {'joint': 'Torso', 'boxes': [
        # the smoker: a can, a spout, and a bellows of old leather
        box([-.065, -.16, -.065], [.065, .04, .065], [-.33, -.02, -.02], [0, 0, -6], TIN), box([-.070, .02, -.070], [.070, .045, .070], [-.33, -.02, -.02], [0, 0, -6], TIN2), box([-.045, .04, -.045], [.045, .11, .045], [-.33, -.02, -.02], [-18, 0, -6], TIN), box([-.022, .09, -.022], [.022, .16, .022], [-.33, -.02, -.02], [-42, 0, -6], TIN2),
        *[box([-.055, -.13, .070 + k * .022], [.055, .02, .086 + k * .022], [-.33, -.02, -.02], [0, 0, -6], ('#7a4f30', '#5c3a24')[k % 2]) for k in range(4)],
        box([-.285, .04, -.158], [.285, .11, .158], [0, 0, 0], [0, 0, 0], '#5a4028'), box([-.05, .025, -.172], [.05, .125, -.150], [0, 0, 0], [0, 0, 0], '#c9a45c')]},
    *[{'joint': 'Leg_' + S, 'boxes': [box([-.142, .02, -.142], [.142, .10, .142], [0, 0, 0], [0, 0, 0], '#8a6a44')]} for S in 'RL']])

# ============================================================ the serpent teacher: a river ropemaker. Heavy, shaven-headed, long grey moustaches; a coil of rope over one shoulder, a rain cape of reeds, a coat woven in diamonds
v_ = Skin(); OAK, GREYM, PINE, PINE2, FERN, SAND_ = (150, 104, 74), (150, 146, 138), (44, 74, 60), (32, 54, 46), (124, 160, 108), (206, 184, 140)
v_.fill('head', shade(OAK, 4, .14))
for x in range(8):
    for y in range(8): v_.dot('head', 'top', x, y, mix(OAK, (222, 186, 150), .22 if 2 < x < 6 and 1 < y < 6 else .05))
for x in (1, 2, 5, 6): v_.dot('head', 'front', x, 2, (92, 86, 80))
for x in (1, 6): v_.dot('head', 'front', x, 3, (240, 234, 222))
for x in (2, 5): v_.dot('head', 'front', x, 3, (62, 72, 40))
for x, y in ((0, 4), (7, 4), (1, 1), (6, 1), (3, 1), (4, 1)): v_.dot('head', 'front', x, y, mix(OAK, (92, 58, 40), .45))
for x in (2, 3, 4, 5): v_.dot('head', 'front', x, 5, GREYM)
for x in (3, 4): v_.dot('head', 'front', x, 6, (118, 66, 54)); v_.dot('head', 'front', x, 7, GREYM)
for y in (2, 3, 4): v_.dot('body', 'front', 3, y, (196, 180, 150)); v_.dot('body', 'front', 4, y, (180, 162, 132))
for p in ('body', 'arm_r', 'arm_l'): v_.fill(p, shade(SAND_, 4))
for p in ('arm_r', 'arm_l'):
    for f in SIDES:
        for x in range(4):
            for y in range(5, 12): v_.dot(p, f, x, y, tuple(q + random.randint(-5, 5) for q in (OAK if y < 8 or y > 10 else (188, 150, 92))))
for p in ('leg_r', 'leg_l'):
    v_.fill(p, shade((66, 60, 52), 4, .2))
    for f in SIDES:
        for x in range(4):
            for y in (6, 7, 8, 9): v_.dot(p, f, x, y, tuple(q * (.84 if (x + y) % 2 else 1.04) for q in (176, 150, 100)))
            for y in (10, 11): v_.dot(p, f, x, y, OAK if y == 10 else (120, 88, 54))
def weave(hem, front=False):
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem: return None
        if front and f == 'front' and x in (3, 4) and y < 7: return None
        if y == hem: return shade(FERN, 4)(f, x, y, w, h)
        k = (abs((x % 4) - 1.5) + abs((y % 6) - 2.5))
        return shade(FERN if 1.6 < k < 2.4 else (72, 108, 80) if k < 1 else PINE if y % 6 else PINE2, 4, .18)(f, x, y, w, h)
    return fn
v_.fill('jacket', weave(11, True)); [v_.fill(p, weave(4)) for p in ('sleeve_r', 'sleeve_l')]; [v_.fill(p, weave(3)) for p in ('pant_r', 'pant_l')]
for f in SIDES:
    for x in range(face('jacket', f)[2]): v_.dot('jacket', f, x, 8, (150, 112, 62) if x % 2 else (182, 142, 84)); v_.dot('jacket', f, x, 9, (182, 142, 84) if x % 2 else (150, 112, 62))
v_.save('teacher_serpent')
HEMP, HEMP2, REEDC, REEDC2, STACHE = '#c29a5c', '#a07c44', '#a8935a', '#8a7746', '#a39e94'
loop = lambda j, cx, cy, cz, r1, r2, n, c, tilt: [box([-.036, -.068, -.036], [.036, .068, .036], [cx, cy + r2 * math.cos(2 * math.pi * k / n), cz + r1 * math.sin(2 * math.pi * k / n)], [math.degrees(math.atan2(r1 * math.cos(2 * math.pi * k / n), -r2 * math.sin(2 * math.pi * k / n))), 0, tilt], (c, HEMP2)[k % 2]) for k in range(n)]
out('teacher_serpent', [
    {'joint': 'Head', 'boxes': [
        box([-.035, 0, -.055], [.035, .10, 0], [0, .14, -.25], [0, 0, 0], '#8f6448'), box([-.262, .02, -.10], [-.245, .17, .06], [0, .10, 0], [0, 0, 0], '#8c6146'), box([.245, .02, -.10], [.262, .17, .06], [0, .10, 0], [0, 0, 0], '#8c6146'),
        *[q for s in (-1, 1) for q in (box([-.055, -.022, -.03], [.055, .022, .012], [s * .075, .125, -.262], [0, 0, s * 12], STACHE), box([-.022, -.12, -.022], [.022, .02, .014], [s * .135, .108, -.262], [0, 0, s * 6], STACHE), box([-.015, -.13, -.016], [.015, .01, .012], [s * .148, .0, -.258], [4, 0, s * 3], '#8e897f'))],
        box([-.035, -.12, -.03], [.035, .0, .012], [0, .02, -.248], [-6, 0, 0], STACHE), box([-.024, -.10, -.02], [.024, .0, .010], [0, -.09, -.236], [-10, 0, 0], '#8e897f')]},
    {'joint': 'Chest', 'boxes': [
        # the rain cape: three courses of reeds, each over the next
        *[q for r_, (y0, y1, z0, w_) in enumerate(((-.46, -.10, .175, .27), (-.20, .16, .195, .27), (.04, .38, .215, .26))) for q in [box([-.030, y0 + .02 * ((k * 7 + r_) % 3), -.012], [.030, y1, .012], [-w_ + k * (2 * w_ / 8), 0, z0], [4, 0, (k - 4) * 1.1], (REEDC, REEDC2, '#b8a468')[(k + r_) % 3]) for k in range(9)]],
        box([-.275, .335, -.150], [.275, .400, .225], [0, 0, 0], [0, 0, 0], REEDC2),
        # the coil, over the left shoulder and under the right arm
        *loop('c', .0, 0, 0, 0, 0, 0, HEMP, 0)]},
    {'joint': 'Chest', 'boxes': [box([-.040, -.40, -.030], [.040, .42, .030], [.02 + k * .062, .0, -.170 - .012 * (k % 2)], [0, 0, 36], (HEMP, HEMP2, '#d2ac6c')[k]) for k in range(3)] + [box([-.055, -.05, -.05], [.055, .05, .02], [-.10, -.16, -.185], [0, 0, 36], '#8a6a3a')]},
    {'joint': 'Torso', 'boxes': [
        # a spare coil at the hip, a splicing spike and a small knife
        *loop('t', .315, -.08, .02, .115, .125, 10, HEMP, 0), box([-.016, -.18, -.016], [.016, .06, .016], [-.29, .02, -.06], [10, 0, -6], '#e4dcc4'), box([-.024, .05, -.024], [.024, .09, .024], [-.29, .02, -.06], [10, 0, -6], '#6a4c2c'),
        box([-.288, .035, -.160], [.288, .115, .160], [0, 0, 0], [0, 0, 0], HEMP2), box([-.05, -.13, -.022], [.05, .10, .010], [.0, .06, -.165], [0, 0, 0], HEMP), box([-.018, -.24, -.016], [.018, -.12, .008], [-.022, .06, -.165], [0, 0, 5], HEMP2), box([-.018, -.22, -.016], [.018, -.12, .008], [.026, .06, -.165], [0, 0, -7], HEMP2)]}])
# ============================================================ four small fry of the night, each with one trick. All of them were people, and still dress like it
def person(skin, dark, nail, eye, white, mark, hair, marks, mouth='line'):
    """A face that could be anyone's until it looks at you: cat's eyes, painted-looking marks, fangs."""
    k = Skin()
    for p in ('head', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l'): k.fill(p, shade(skin, 4, .16))
    for f in ('back', 'right', 'left', 'top'):
        _, _, w_, h__ = face('head', f)
        for x in range(w_):
            ln = h__ if f == 'top' else 7 if f == 'back' else (6 if (x < 5 if f == 'right' else x > 2) else 3)
            for y in range(ln): n = .84 + .2 * random.random(); k.dot('head', f, x, y, tuple(v * n for v in hair))
    for x in range(8): n = .85 + .2 * random.random(); k.dot('head', 'front', x, 0, tuple(v * n for v in hair))
    for x in (0, 7): k.dot('head', 'front', x, 1, hair); k.dot('head', 'front', x, 2, tuple(v * .9 for v in hair))
    for x in (1, 2, 5, 6): k.dot('head', 'front', x, 2, tuple(v * .8 for v in dark))                       # brows, drawn down
    for x in (1, 6): k.glow('head', 'front', x, 3, white)
    for x in (2, 5): k.glow('head', 'front', x, 3, eye)
    for x in (0, 7): k.dot('head', 'front', x, 3, tuple(v * .5 for v in dark))
    for x in (1, 2, 5, 6): k.dot('head', 'front', x, 4, mix(skin, dark, .3))
    for x, y in marks: k.dot('head', 'front', x, y, mark); k.dot('head', 'front', 7 - x, y, mark)
    if mouth == 'line':
        for x in range(2, 6): k.dot('head', 'front', x, 6, mix(skin, (70, 20, 34), .8))
        for x in (2, 5): k.dot('head', 'front', x, 7, (250, 248, 240))
    else:
        for x in range(1, 7): k.dot('head', 'front', x, 6, (248, 244, 234) if x % 2 else (232, 224, 208))
        for x in (1, 6): k.dot('head', 'front', x, 5, (70, 14, 28))
        for x in range(2, 6): k.dot('head', 'front', x, 7, (70, 14, 28))
    for p in ('arm_r', 'arm_l'):
        for f in SIDES:
            for x in range(4):
                for y in range(8, 12): k.dot(p, f, x, y, mix(skin, nail, (y - 7) / 4.5))
        for x in range(4):
            for y in range(4): k.dot(p, 'bottom', x, y, nail)
        for x, y in ((0, 3), (1, 4), (2, 4), (3, 3), (0, 6), (1, 7), (2, 7), (3, 6)): k.dot(p, 'front', x, y, mark); k.dot(p, 'right' if p == 'arm_r' else 'left', x, y, mark)
    for x, y in ((2, 1), (3, 2), (4, 2), (5, 1), (1, 4), (2, 5), (5, 5), (6, 4)): k.dot('body', 'front', x, y, mark)
    return k
def dress(k, robe, trim, hak, sash, hem=12, sleeve=8, openf=2, pat=None, torn_=2):
    """Robe on the outer layer, wide trousers under it, a sash. openf: how far the front falls open."""
    def fn(edge, body=False):
        def g(f, x, y, w_, h__):
            if f in ('bottom', 'top') and not body and f == 'bottom': return None
            if f not in ('top', 'bottom') and y > edge - (x * 7 + len(f) * 3) % (torn_ + 1): return None
            if body and f == 'front' and y < 9 and 4 - openf <= x < 4 + openf: return None
            if body and f == 'front' and y < 9 and x in (3 - openf, 4 + openf): return trim
            c = pat(x, y) if pat and pat(x, y) else robe
            return shade(c, 4, .22)(f, x, y, w_, h__)
        return g
    k.fill('jacket', fn(hem, True)); [k.fill(p, fn(sleeve)) for p in ('sleeve_r', 'sleeve_l')]
    for p in ('leg_r', 'leg_l'): k.fill(p, lambda f, x, y, w_, h__: None if f == 'bottom' or y > 10 - (x * 5 + len(f)) % 3 else shade(tuple(v * (.86 if x % 2 else 1.06) for v in hak), 4, .22)(f, x, y, w_, h__))
    for f in SIDES:
        for x in range(face('body', f)[2]):
            for y in (9, 10): k.dot('jacket', f, x, y, tuple(v * (1.08 if y == 9 else .86) for v in sash))
def spikes(c1, c2, rows): return [box([-w_, 0, -.05], [w_, l, .05], [x, y, z], [rx, 0, rz], c1 if i % 2 else c2) for i, (x, y, z, w_, l, rx, rz) in enumerate(rows)]
def nails(c, l=.13): return [box([-.018, 0, -.022], [.018, l, .022], [x, .32, z], [rx, 0, x * 50], c) for x, z, rx in ((-.085, .05, 8), (-.03, .08, 12), (.03, .08, 12), (.085, .05, 8))]
def ears(c): return [box([-.02, -.05, -.02], [.02, .06, .15], [s * .262, .22, .0], [34, s * 22, 0], c) for s in (-1, 1)]
def collar(c): return [box([-.05, -.02, -.02], [.05, .36, .02], [s * .13, .02, -.145], [0, 0, -s * 16], c) for s in (-1, 1)]

# ---- the Lasher: a street performer once. Ash-blue, grinning, a scarf of its own tongue
q_ = person((168, 188, 206), (92, 104, 138), (40, 44, 78), (255, 196, 40), (255, 240, 190), (58, 84, 168), (226, 226, 236), [(0, 5), (3, 1), (2, 4)], 'grin')
dress(q_, (44, 46, 82), (196, 62, 74), (34, 34, 48), (196, 62, 74), hem=12, sleeve=9, openf=2, pat=lambda x, y: (86, 92, 146) if (x + y) % 5 == 0 else None)
q_.save('demon_lasher')
out('demon_lasher', [
    {'joint': 'Head', 'boxes': [*ears('#a8bcce'), *spikes('#e2e2ec', '#c4c6d8', [(-.20, .44, .05, .07, .20, 34, 34), (-.10, .49, .02, .08, .24, 26, 16), (.02, .50, .04, .08, .27, 30, -2), (.13, .48, .02, .08, .23, 26, -18), (.21, .43, .06, .07, .19, 36, -36), (-.12, .40, .22, .08, .24, 76, 14), (.10, .42, .23, .09, .26, 80, -10), (-.02, .30, .25, .09, .24, 104, 4), (-.17, .24, .24, .06, .20, 118, 16), (.17, .25, .24, .06, .21, 116, -14), (-.18, .46, -.20, .05, .12, -36, 26), (-.04, .48, -.23, .05, .13, -42, 8), (.12, .48, -.22, .06, .15, -38, -14)]),
        *[box([-.026, 0, -.026], [.026, .13, .026], [s * .13, .46, -.20], [-24, 0, -s * 14], '#4a4e86') for s in (-1, 1)], *[box([-.017, 0, -.017], [.017, .10, .017], [s * .16, .575, -.255], [6, 0, -s * 10], '#c43e4a') for s in (-1, 1)],
        # what everyone looks at
        box([-.045, -.16, -.016], [.045, .02, .016], [0, .07, -.268], [-10, 0, 0], '#e05a6e'), box([-.040, -.16, -.015], [.040, .01, .015], [.008, -.08, -.245], [10, 0, 8], '#d04a60'), box([-.03, -.09, -.013], [.03, .01, .013], [.03, -.23, -.262], [-14, 0, 22], '#e88090')]},
    {'joint': 'Chest', 'boxes': collar('#c43e4a')},
    *[{'joint': 'Hand_' + S, 'boxes': nails('#2a2e56') + [box([-.17, -.04, -.17], [.17, .10, .17], [0, 0, 0], [0, 0, 0], '#2c2e52'), box([-.174, .075, -.174], [.174, .105, .174], [0, 0, 0], [0, 0, 0], '#c43e4a')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.28, .02, -.155], [.28, .13, .155], [0, 0, 0], [0, 0, 0], '#c43e4a'), box([-.07, -.02, 0], [.07, .16, .07], [0, 0, .15], [0, 0, 0], '#a63040'), *[box([-.045, -.40, -.012], [.045, 0, .012], [x, .02, .185], [9, 0, r], '#c43e4a') for x, r in ((-.06, 5), (.06, -6))]]}])
# ---- the Sinker: one broken horn, arms folded, and no footprints. It goes into the ground as if the ground were water
u_ = person((214, 214, 222), (120, 118, 140), (24, 22, 32), (236, 30, 56), (250, 214, 220), (60, 54, 84), (30, 28, 40), [(1, 4), (1, 5)])
dress(u_, (26, 26, 34), (112, 116, 142), (56, 58, 78), (150, 152, 170), hem=11, sleeve=10, openf=3, torn_=3)
u_.save('demon_sinker')
out('demon_sinker', [
    {'joint': 'Head', 'boxes': [*ears('#d2d2dc'), box([-.262, .40, -.20], [.262, .53, .262], [0, 0, 0], [0, 0, 0], '#1e1c2a'), *spikes('#1e1c2a', '#2c2a3c', [(-.215, .50, -.215, .05, .30, 178, 5), (.215, .50, -.215, .05, .30, 178, -5), (-.262, .48, -.08, .03, .40, 178, 3), (.262, .48, -.08, .03, .40, 178, -3), (-.15, .48, .265, .09, .62, 173, 3), (.03, .48, .27, .09, .74, 172, 0), (.17, .48, .265, .08, .58, 173, -3), (-.03, .50, -.262, .045, .15, 184, 10)]),
        # the whole horn and the broken one
        box([-.055, 0, -.055], [.055, .13, .055], [.13, .49, -.15], [-16, 0, -18], '#3a3644'), box([-.042, 0, -.042], [.042, .14, .042], [.17, .605, -.185], [6, 0, -12], '#5a5468'), box([-.026, 0, -.026], [.026, .14, .026], [.198, .735, -.172], [26, 0, 4], '#a89cb4'), box([-.055, 0, -.055], [.055, .07, .055], [-.13, .49, -.15], [-16, 0, 18], '#3a3644'), box([-.030, 0, -.040], [.040, .04, .030], [-.15, .555, -.165], [-10, 30, 26], '#a89cb4')]},
    {'joint': 'Chest', 'boxes': collar('#70748e')},
    *[{'joint': 'Hand_' + S, 'boxes': nails('#16141e', .17) + [box([-.18, -.06, -.18], [.18, .14, .18], [0, 0, 0], [0, 0, 0], '#1a1a24'), box([-.184, .115, -.184], [.184, .145, .184], [0, 0, 0], [0, 0, 0], '#70748e')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.275, .02, -.15], [.275, .10, .15], [0, 0, 0], [0, 0, 0], '#9698aa'), box([-.05, -.05, -.03], [.05, .10, .02], [.14, 0, -.165], [0, 0, 6], '#b6b8c8'), *[box([-.026, -.26, -.012], [.026, 0, .012], [x, .0, -.175], [-4, 0, r], '#9698aa') for x, r in ((.11, 5), (.17, -4))]]}])
# ---- the Spitter: a sake brewer. The marks on it light up when it draws breath
g_ = person((190, 156, 184), (112, 70, 116), (66, 24, 56), (240, 60, 110), (255, 222, 232), (190, 44, 88), (92, 40, 74), [(3, 1), (0, 5), (1, 5)])
dress(g_, (120, 74, 60), (224, 206, 170), (62, 50, 56), (224, 206, 170), hem=9, sleeve=5, openf=3, pat=lambda x, y: (150, 98, 74) if x % 4 == 1 else None)
for x, y in ((3, 4), (4, 4), (3, 5), (4, 5), (3, 6), (4, 6), (2, 7), (5, 7), (3, 8), (4, 8)): g_.glow('body', 'front', x, y, (226, 60, 98))
g_.save('demon_spitter')
out('demon_spitter', [
    {'joint': 'Head', 'boxes': [*ears('#be9cb8'), *spikes('#5c284a', '#74345c', [(-.21, .40, .02, .06, .20, 40, 52), (-.13, .47, .0, .07, .20, 22, 26), (.0, .49, .06, .09, .18, 34, 0), (.13, .47, .0, .07, .20, 22, -26), (.21, .40, .02, .06, .20, 40, -52), (-.12, .38, .23, .08, .20, 86, 12), (.08, .36, .24, .09, .22, 92, -8), (-.02, .22, .25, .10, .18, 116, 0)]),
        box([-.06, .0, -.06], [.06, .09, .06], [0, .51, .10], [20, 0, 0], '#74345c'), box([-.10, .07, -.04], [.10, .13, .04], [0, .52, .12], [20, 0, 0], '#5c284a'), box([-.014, .06, -.17], [.014, .09, .20], [.02, .53, .12], [12, 26, 0], '#e0ceaa'),
        # cheeks it can fill
        *[box([-.055, -.07, -.075], [.055, .07, .075], [s * .245, .11, -.12], [0, s * 10, 0], '#c79ab8') for s in (-1, 1)], *[box([-.012, -.035, -.035], [.012, .035, .035], [s * .302, .11, -.13], [0, s * 10, 45], '#e23c62', glow=.6) for s in (-1, 1)],
        *[box([-.024, 0, -.024], [.024, .09, .024], [s * .09, .47, -.22], [-30, 0, -s * 6], '#42182e') for s in (-1, 1)]]},
    {'joint': 'Chest', 'boxes': collar('#e0ceaa')},
    *[{'joint': 'Hand_' + S, 'boxes': nails('#42182e')} for S in 'RL'],
    *[{'joint': 'Arm_' + S, 'boxes': [box([-.165, .06, -.165], [.165, .22, .165], [0, 0, 0], [0, 0, 0], '#784a3c'), box([-.17, .20, -.17], [.17, .235, .17], [0, 0, 0], [0, 0, 0], '#e0ceaa')]} for S in 'RL'],
    # a gourd of its own at the belt
    {'joint': 'Torso', 'boxes': [box([-.28, .0, -.155], [.28, .10, .155], [0, 0, 0], [0, 0, 0], '#e0ceaa'), box([-.07, -.22, -.07], [.07, -.08, .07], [-.30, .04, .03], [0, 0, -8], '#a8743a'), box([-.05, -.09, -.05], [.05, .0, .05], [-.30, .04, .03], [0, 0, -8], '#b98448'), box([-.02, .0, -.02], [.02, .04, .02], [-.30, .04, .03], [0, 0, -8], '#5b3a1e')]}])
# ---- the Gnawer: starved out of its mind. Goes on all fours, and never alone
w_k = person((226, 206, 190), (150, 104, 96), (110, 28, 36), (232, 48, 30), (255, 232, 130), (176, 44, 46), (150, 60, 36), [(0, 4), (0, 5), (3, 1)], 'grin')
dress(w_k, (118, 108, 92), (84, 74, 62), (88, 78, 66), (70, 58, 46), hem=8, sleeve=4, openf=2, torn_=4)
w_k.save('demon_gnawer')
out('demon_gnawer', [
    {'joint': 'Head', 'boxes': [*ears('#dcc4b4'), *spikes('#963c24', '#7a2e1c', [(-.22, .42, .04, .07, .26, 48, 42), (-.12, .49, .02, .08, .30, 40, 18), (.0, .50, .0, .09, .34, 44, 0), (.12, .49, .02, .08, .30, 40, -18), (.22, .42, .04, .07, .26, 48, -42), (-.18, .32, .22, .08, .32, 84, 20), (-.06, .36, .25, .09, .38, 82, 6), (.08, .34, .25, .09, .36, 86, -8), (.19, .30, .22, .07, .30, 90, -22), (-.10, .18, .25, .08, .28, 112, 8), (.08, .17, .25, .08, .30, 114, -6), (-.16, .47, -.22, .05, .14, 200, 14), (.04, .48, -.24, .05, .16, 196, -6), (.18, .46, -.21, .05, .13, 200, -18)]),
        box([-.03, 0, -.03], [.03, .12, .03], [0, .47, -.20], [-30, 0, 0], '#6e1c24'), box([-.019, 0, -.019], [.019, .10, .019], [0, .572, -.262], [2, 0, 0], '#e0483c'),
        *[box([-.020, -.09, -.014], [.020, .0, .014], [x, .125, -.262], [0, 0, 0], '#fbf8ee') for x in (-.155, .155)]]},
    {'joint': 'Chest', 'boxes': [box([-.024, 0, -.024], [.024, .10, .024], [0, y, .125], [96, 0, 0], '#cbb0a0') for y in (.30, .20, .10, .0)]},
    *[{'joint': 'Hand_' + S, 'boxes': nails('#6e1c24', .19) + [box([-.145, -.02, -.145], [.145, .03, .145], [0, 0, 0], [0, 0, 6], '#e8dcc4'), box([-.145, .06, -.145], [.145, .10, .145], [0, 0, 0], [0, 0, -5], '#d4c6ac')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.275, .02, -.15], [.275, .09, .15], [0, 0, 0], [0, 0, 2], '#5a4a3a')]}])

# ---- the Bloater: a sack of something it cannot keep down
PUTR, PUTRD, BILE = (146, 122, 150), (92, 66, 98), (214, 74, 84); g_ = base(PUTR, PUTRD, (58, 38, 60), (84, 70, 60), (120, 92, 58), 8)
for x in range(8):
    g_.dot('head', 'front', x, 1, PUTRD)
for x in (1, 2, 5, 6): g_.dot('head', 'front', x, 2, (30, 10, 24))
for x in (1, 6): g_.glow('head', 'front', x, 2, (255, 150, 160))
for y in (4, 5, 6):
    for x in range(2, 6): g_.dot('head', 'front', x, y, (52, 8, 20))
for x in (3, 4): g_.glow('head', 'front', x, 5, (238, 70, 84))
for x in range(1, 7): g_.dot('head', 'front', x, 3, mix(PUTR, PUTRD, .5)); g_.dot('head', 'front', x, 7, (196, 60, 74) if x in (2, 5) else PUTR)
for y in range(1, 9):
    for x in range(1, 7): g_.dot('body', 'front', x, y, mix((206, 160, 176), PUTR, .12 * abs(x - 3.5) + .05 * abs(y - 5)))
for x, y in ((2, 3), (5, 4), (3, 6), (4, 2), (6, 7), (1, 6)): g_.glow('body', 'front', x, y, (190, 62, 80))
vein_ = [(3, 1), (3, 3), (2, 4), (4, 5), (5, 6), (4, 7), (2, 7)]
for x, y in vein_: g_.dot('body', 'front', x, y, (150, 48, 78))
g_.save('demon_bloater')
out('demon_bloater', [
    {'joint': 'Head', 'boxes': [box([-.15, -.10, -.10], [.15, .02, .04], [0, .02, -.24], [14, 0, 0], '#7c5c82'), box([-.11, .02, -.09], [.11, .10, .02], [0, .16, -.26], [-10, 0, 0], '#8c6c92'), *[box([-.014, 0, -.014], [.014, .06, .014], [x, .0, -.33], [0, 0, 0], '#efe2c8') for x in (-.12, -.06, .06, .12)],
        *[box([-.075, -.075, -.06], [.075, .075, .06], [s * .27, .12, -.05], [0, 0, 0], '#c98096') for s in (-1, 1)], *[box([-.045, -.045, -.05], [.045, .045, .05], [s * .335, .12, -.05], [0, 0, 0], '#e0526a', glow=.5) for s in (-1, 1)],
        *[box([-.03, 0, -.03], [.03, h, .03], [x, .48, z], [r, 0, x * 40], '#6b4a70') for x, z, h, r in ((-.16, -.04, .10, -10), (.14, -.10, .13, -16), (.02, .10, .09, 14), (-.08, .16, .12, 20))]]},
    {'joint': 'Chest', 'boxes': [box([-.24, -.02, -.15], [.24, .26, 0], [0, 0, -.10], [10, 0, 0], '#b890a4'), *[box([-.045, -.045, -.03], [.045, .045, .03], [x, y, -.262], [0, 0, 20], '#e0526a', glow=.55) for x, y in ((-.12, .16), (.10, .20), (.03, .05))]]},
    {'joint': 'Torso', 'boxes': [box([-.28, .04, -.33], [.28, .34, 0], [0, 0, 0], [0, 0, 0], '#b890a4'), box([-.22, .09, -.42], [.22, .29, -.28], [0, 0, 0], [0, 0, 0], '#c49caf'), box([-.12, .14, -.455], [.12, .25, -.40], [0, 0, 0], [0, 0, 0], '#d6647c', glow=.35),
        *[box([-.05, -.05, -.03], [.05, .05, .03], [x, y, z], [0, 0, 30], '#e0526a', glow=.55) for x, y, z in ((-.17, .13, -.41), (.16, .24, -.41), (.27, .12, -.24))], box([-.29, -.03, -.30], [.29, .05, .16], [0, 0, 0], [4, 0, 0], '#7a6448')]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.018, 0, -.022], [.018, .11, .022], [x, .32, z], [rx, 0, x * 70], '#4a3050') for x, z, rx in ((-.08, .06, 14), (0, .08, 18), (.08, .06, 14))]} for S in 'RL']])
# ---- the Biter: knee-high, all teeth, and never alone
RAT, RATD = (196, 178, 160), (132, 104, 96); w_k = base(RAT, RATD, (80, 40, 44), (96, 38, 42), (190, 156, 92), 7)
for x in range(8):
    for y in range(4, 8): w_k.dot('head', 'front', x, y, (56, 10, 18))
for x in (1, 2, 5, 6): w_k.dot('head', 'front', x, 2, (40, 14, 18)); w_k.dot('head', 'front', x, 1, RATD)
for x in (2, 5): w_k.glow('head', 'front', x, 2, (255, 96, 60))
for x in range(8): w_k.dot('head', 'front', x, 4, (238, 230, 206) if x % 2 else (56, 10, 18)); w_k.dot('head', 'front', x, 7, (238, 230, 206) if x % 2 == 0 else (56, 10, 18))
for f in ('right', 'left'):
    for x in range(8):
        if x > 3 if f == 'right' else x < 4: w_k.dot('head', f, x, 5, (56, 10, 18)); w_k.dot('head', f, x, 4, (238, 230, 206) if x % 2 else RATD)
for y in range(9):
    for x in range(8):
        if (x + y) % 5 == 0: w_k.dot('body', 'front', x, y, RATD)
w_k.save('demon_biter')
out('demon_biter', [
    {'joint': 'Head', 'boxes': [*[b_ for s in (-1, 1) for b_ in (box([-.025, 0, -.10], [.025, .26, .10], [s * .24, .34, .02], [-12, 0, -s * 52], '#b8a08e'), box([-.012, .03, -.07], [.012, .21, .07], [s * .255, .34, .005], [-12, 0, -s * 52], '#d98a80'), box([-.022, 0, -.022], [.022, .10, .022], [s * .10, .49, -.14], [-18, 0, -s * 10], '#6b3038'))],
        *[box([-.020, -l, -.018], [.020, .01, .018], [x, .245, -.262], [0, 0, 0], '#f2ead0') for x, l in ((-.20, .08), (-.12, .13), (-.04, .09), (.04, .09), (.12, .13), (.20, .08))], *[box([-.020, 0, -.018], [.020, l, .018], [x, .0, -.262], [0, 0, 0], '#e6dcbc') for x, l in ((-.16, .10), (-.08, .07), (.0, .11), (.08, .07), (.16, .10))],
        box([-.26, -.06, -.265], [.26, .02, .0], [0, 0, 0], [0, 0, 0], '#a88e80')]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.016, 0, -.020], [.016, .14, .020], [x, .31, z], [rx, 0, x * 80], '#6b3038') for x, z, rx in ((-.085, .06, 14), (0, .085, 18), (.085, .06, 14))]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.27, .0, -.145], [.27, .08, .145], [0, 0, 0], [0, 0, 0], '#8e2a30'), box([-.035, -.03, 0], [.035, .03, .22], [0, .04, .12], [-24, 0, 0], '#b8a08e'), box([-.025, -.022, 0], [.025, .022, .24], [0, .13, .31], [-4, 6, 0], '#a88e80'), box([-.015, -.014, 0], [.015, .014, .24], [.02, .145, .54], [26, 14, 0], '#98807a')]}])

print('skins ok')

# ============================================================ the mist teacher: a wanderer under a wide sedge hat, most of the face behind cloth
g_ = Skin(); SKN = (214, 176, 146); ASHR = (150, 164, 170); INKR = (70, 84, 94); LIN = (224, 228, 224); WRAP = (120, 142, 148); LOCK = (58, 54, 60); DARK = (44, 52, 62)
g_.fill('head', shade(SKN, 4, .12))
for f in ('back', 'right', 'left', 'top'):
    _, _, w, h = face('head', f)
    for x in range(w):
        for y in range(h if f in ('back', 'top') else 6 if (x < 5 if f == 'right' else x > 2) else 2): n = .85 + .3 * random.random(); g_.dot('head', f, x, y, tuple(v * n for v in LOCK))
for x in range(8): g_.dot('head', 'front', x, 0, LOCK)
for x in (0, 1, 6, 7): g_.dot('head', 'front', x, 1, LOCK)
for x in (1, 2, 5, 6): g_.dot('head', 'front', x, 2, mix(SKN, LOCK, .7)); g_.dot('head', 'front', x, 3, (236, 236, 230))
for x in (2, 5): g_.dot('head', 'front', x, 3, (62, 96, 98))
for y in (4, 5, 6, 7):                                   # the cloth, tucked behind the ears
    for f in ('front', 'right', 'left'):
        for x in range(8):
            if f == 'right' and x < 5 or f == 'left' and x > 2: continue
            g_.dot('head', f, x, y, tuple(v * (1.0 if (y + x // 3) % 3 else .88) - (8 if y == 7 else 0) for v in WRAP))
for p in ('body', 'arm_r', 'arm_l'): g_.fill(p, shade(LIN, 4))
for y in range(9): g_.dot('body', 'front', 3 if y < 3 else 4, y, (158, 164, 164))
for p in ('leg_r', 'leg_l'):
    g_.fill(p, shade(DARK, 4, .2))
    for f in SIDES:
        for x in range(4):
            for y in (8, 9, 10): g_.dot(p, f, x, y, tuple(v * (.94 if (x + y) % 2 else 1) for v in LIN))
            g_.dot(p, f, x, 11, (150, 118, 74))
for f in SIDES:
    for x in range(face('body', f)[2]): g_.dot('body', f, x, 9, INKR); g_.dot('body', f, x, 10, tuple(v * .8 for v in INKR)); g_.dot('body', f, x, 11, DARK)
CLOUDS = {(1, 7), (2, 7), (3, 7), (2, 6), (5, 9), (6, 9), (6, 8), (7, 9)}
def travel(hem, front=False):
    """A long travelling coat, darker toward the hem, with bands of drifting cloud."""
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem: return None
        if front and f == 'front' and 2 < x < 5: return None
        base_ = mix(ASHR, INKR, max(0, (y - 2) / 11))
        if (x + (3 if f == 'back' else 0), y) in CLOUDS or (y in (3,) and (x * 3 + len(f)) % 7 < 3): return shade((214, 226, 226), 4)(f, x, y, w, h)
        if y == hem: return shade(DARK, 3)(f, x, y, w, h)
        return shade(base_, 4, .12)(f, x, y, w, h)
    return fn
g_.fill('jacket', travel(11, True)); [g_.fill(p, travel(8)) for p in ('sleeve_r', 'sleeve_l')]; [g_.fill(p, travel(5)) for p in ('pant_r', 'pant_l')]
g_.save('teacher_mist')
STRAW = ('#a89468', '#b7a376', '#94815a')
out('teacher_mist', [
    {'joint': 'Head', 'boxes': [
        # the hat: five tapering courses of sedge, each turned a little against the last
        *[box([-w, 0, -w], [w, .055, w], [0, y, .0], [-4, r, 0], STRAW[i % 3]) for i, (w, y, r) in enumerate(((.50, .40, 0), (.50, .405, 45), (.41, .45, 22), (.31, .50, 0), (.31, .505, 45), (.20, .555, 22), (.10, .61, 0)))],
        *[box([-.008, -.30, -.008], [.008, 0, .008], [s * .26, .40, -.06], [6, 0, s * 4], '#cfd8d6') for s in (-1, 1)],
        box([-.06, -.62, -.02], [.06, 0, .03], [0, .28, .27], [7, 0, 0], '#3a363c'), box([-.045, -.05, -.03], [.045, .02, .04], [0, -.08, .30], [7, 0, 0], '#cfe2e0'),
        box([-.262, -.03, -.03], [.262, .045, .03], [0, .02, -.245], [10, 0, 0], '#7c959b')]},
    {'joint': 'Chest', 'boxes': [box([-.29, .30, -.17], [.29, .40, .17], [0, 0, 0], [0, 0, 0], '#8b9a9f'), box([-.12, 0, -.03], [.12, .26, .05], [0, .10, .16], [6, 0, 0], '#6f8188')]},
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.165, -.03, -.175], [.165, .13, .175], [0, 0, 0], [0, 0, 0], '#5c6c75'), box([-.170, .10, -.18], [.170, .135, .18], [0, 0, 0], [0, 0, 0], '#cfe0de')]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [box([-.280, .03, -.155], [.280, .11, .155], [0, 0, 0], [0, 0, 0], '#4a5a64'), *[box([-.03, -.22, -.012], [.03, 0, .012], [x, .05, -.165], [-5, 0, r], c) for x, r, c in ((-.16, 5, '#9cc4c4'), (-.10, -4, '#7fa6a8'))],
        box([-.045, -.10, -.045], [.045, .02, .045], [.27, .02, -.06], [0, 0, 8], '#8d6f49')]}])

# ============================================================ the flame teacher: an old fire brigade captain. Quilted coat, scorched at the hem; a short iron-grey beard; one brow burnt away
k_ = Skin(); SK = (188, 132, 98); IRON = (98, 92, 92); QUILT = (46, 40, 52); SEAM = (68, 60, 74); BAND = (186, 52, 32); STRAWC = (196, 160, 98); LINEN = (222, 208, 184); BOOT = (40, 34, 38)
k_.fill('head', shade(SK, 4, .12))
for f in ('back', 'right', 'left', 'top'):
    _, _, w, h = face('head', f)
    for x in range(w):
        for y in range(h if f == 'top' else 5 if f == 'back' else 4 if (x < 5 if f == 'right' else x > 2) else 1):
            n = .82 + .34 * random.random(); k_.dot('head', f, x, y, tuple(v * n for v in IRON))
for x in range(8): k_.dot('head', 'front', x, 0, tuple(v * (.9 + .2 * random.random()) for v in IRON))
for x in (1, 2): k_.dot('head', 'front', x, 2, (70, 62, 60))
for x, y in ((5, 1), (5, 2), (6, 2), (6, 3), (7, 3), (6, 4), (7, 4), (7, 5)): k_.dot('head', 'front', x, y, mix(SK, (214, 120, 100), .62))   # the burn
for x in (1, 6): k_.dot('head', 'front', x, 3, (238, 232, 220))
for x in (2, 5): k_.dot('head', 'front', x, 3, (104, 52, 26))
for x in (0, 7): k_.dot('head', 'front', x, 4, mix(SK, (120, 78, 58), .45))
k_.dot('head', 'front', 3, 4, mix(SK, (120, 70, 50), .3)); k_.dot('head', 'front', 4, 4, mix(SK, (120, 70, 50), .3))
for y in (5, 6, 7):
    for f in ('front', 'right', 'left'):
        for x in range(8):
            if f == 'right' and x < 4 or f == 'left' and x > 3: continue
            if f == 'front' and y == 5 and x in (3, 4): continue
            k_.dot('head', f, x, y, tuple(v * (.84 + .3 * random.random()) for v in IRON))
for x in (3, 4): k_.dot('head', 'front', x, 6, (116, 58, 48))
for p in ('body', 'arm_r', 'arm_l'): k_.fill(p, shade(LINEN, 4))
for y in range(9): k_.dot('body', 'front', 3 if y < 3 else 4, y, (164, 146, 122))
for p in ('leg_r', 'leg_l'):
    k_.fill(p, shade((66, 56, 62), 4, .2))
    for f in SIDES:
        for x in range(4):
            for y in (7, 8, 9, 10, 11): k_.dot(p, f, x, y, tuple(v * (.9 if y % 2 else 1.06) for v in BOOT))
            k_.dot(p, f, x, 7, STRAWC)
for f in SIDES:
    for x in range(face('body', f)[2]):
        for y in (9, 10): k_.dot('body', f, x, y, tuple(v * (.86 if (x + y) % 2 else 1.05) for v in STRAWC))
def brigade(hem, front=False):
    """Quilting: rows of white stitches over dark cotton, one red band, the hem eaten by old fires."""
    def fn(f, x, y, w, h):
        if f == 'bottom' or y > hem: return None
        if front and f == 'front' and 2 < x < 5: return None
        if y == hem and (x * 5 + len(f)) % 3 == 0: return None
        if y >= hem - 1: return shade(mix(QUILT, (92, 44, 30), .55 if (x + y) % 2 else .3), 5)(f, x, y, w, h)
        if y in (hem - 4, hem - 3): return shade(BAND if y == hem - 4 else (150, 40, 28), 5)(f, x, y, w, h)
        if (x + (y % 4) // 2 * 2) % 4 == 1 and y % 2 == 0: return shade((132, 124, 136), 4)(f, x, y, w, h)
        return shade(SEAM if y % 4 == 3 else QUILT, 4, .16)(f, x, y, w, h)
    return fn
k_.fill('jacket', brigade(11, True)); [k_.fill(p, brigade(9)) for p in ('sleeve_r', 'sleeve_l')]; [k_.fill(p, brigade(4)) for p in ('pant_r', 'pant_l')]
k_.save('teacher_flame')
COTTON, COTTON2, REDC, ROPE, GREY = '#3a3242', '#4b4254', '#b8381f', '#c4a062', '#6b6464'
out('teacher_flame', [
    {'joint': 'Head', 'boxes': [
        # topknot, and a headband knotted at the side
        box([-.075, 0, -.075], [.075, .07, .075], [0, .50, .06], [-14, 0, 0], GREY), box([-.045, 0, -.045], [.045, .13, .045], [0, .55, .07], [-34, 0, 0], '#7d7575'), box([-.055, .02, -.055], [.055, .05, .055], [0, .55, .07], [-34, 0, 0], REDC),
        box([-.262, 0, -.262], [.262, .06, .262], [0, .355, 0], [-3, 0, 0], REDC), box([-.262, .018, -.264], [.262, .034, .264], [0, .355, 0], [-3, 0, 0], '#e0b489'),
        box([-.03, -.16, -.012], [.03, .02, .012], [.272, .37, .05], [14, 0, 12], REDC), box([-.026, -.12, -.012], [.026, .02, .012], [.276, .375, .09], [-10, 0, 20], '#9c2f1b'), box([-.03, -.03, -.03], [.03, .03, .03], [.27, .385, .06], [0, 0, 0], '#d2482a'),
        # beard, brow, nose
        box([-.19, -.10, -.05], [.19, .10, .04], [0, .03, -.235], [-7, 0, 0], GREY), box([-.12, -.11, -.04], [.12, .02, .035], [0, -.06, -.225], [-12, 0, 0], '#7a7272'), box([-.115, -.012, -.02], [.115, .018, .02], [0, .135, -.262], [0, 0, 0], '#5a5454'),
        box([-.045, 0, -.05], [.045, .10, 0], [0, .15, -.25], [0, 0, 0], '#b07a58'), box([-.075, -.014, -.02], [.075, .016, .012], [-.125, .305, -.255], [0, 0, 5], '#4c4646')]},
    {'joint': 'Chest', 'boxes': [
        # the hood of the coat, thrown back, and heavy shoulders
        box([-.24, .24, .10], [.24, .44, .25], [0, 0, 0], [6, 0, 0], COTTON), box([-.19, .30, .13], [.19, .455, .285], [0, 0, 0], [10, 0, 0], COTTON2), box([-.285, .33, -.155], [.285, .41, .16], [0, 0, 0], [0, 0, 0], COTTON),
        box([-.035, -.02, -.012], [.035, .34, .012], [-.10, .02, -.148], [0, 0, -4], REDC), box([-.035, -.02, -.012], [.035, .34, .012], [.10, .02, -.148], [0, 0, 4], REDC)]},
    *[{'joint': 'Arm_' + S, 'boxes': [box([-.162, -.10, -.162], [.162, .10, .162], [0, 0, 0], [0, 0, 0], COTTON), box([-.168, .075, -.168], [.168, .10, .168], [0, 0, 0], [0, 0, 0], '#857b8e')]} for S in 'RL'],
    *[{'joint': 'Hand_' + S, 'boxes': [box([-.150, .08, -.150], [.150, .25, .150], [0, 0, 0], [0, 0, 0], '#5b4336'), box([-.155, .12, -.155], [.155, .14, .155], [0, 0, 0], [0, 0, 0], ROPE), box([-.155, .19, -.155], [.155, .21, .155], [0, 0, 0], [0, 0, 0], ROPE)]} for S in 'RL'],
    {'joint': 'Torso', 'boxes': [
        # a straw rope for a belt, its ends hanging, and a fireman's iron hook at the back
        box([-.285, .02, -.160], [.285, .065, .160], [0, 0, 0], [0, 0, 1.5], ROPE), box([-.285, .07, -.160], [.285, .115, .160], [0, 0, 0], [0, 0, -1.5], '#b08d52'), box([-.05, .02, -.03], [.05, .12, .02], [.11, 0, -.165], [0, 0, 8], '#d3b176'),
        *[box([-.018, -.26, -.014], [.018, .02, .014], [x, .03, -.175], [-4, 0, r], c) for x, r, c in ((.09, 6, ROPE), (.14, -5, '#b08d52'))],
        box([-.020, -.30, -.020], [.020, .26, .020], [-.13, .06, .185], [4, 0, 24], '#5a3d2a'), box([-.026, .20, -.026], [.026, .30, .026], [-.13, .06, .185], [4, 0, 24], '#4c4e56'), box([-.10, .28, -.018], [.026, .32, .018], [-.13, .06, .185], [4, 0, 24], '#5c5f68'), box([-.10, .20, -.018], [-.066, .30, .018], [-.13, .06, .185], [4, 0, 24], '#6e717b')]}])
