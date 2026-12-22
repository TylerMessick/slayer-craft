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
json.dump({'parts': [{'joint': 'Head', 'boxes': [
    {'f': [-.52, 0, -.52], 't': [.52, .035, .52], 'at': [0, .42, 0], 'rot': [0, 0, 0], 'c': DARKS},
    {'f': [-.50, 0, -.50], 't': [.50, .035, .50], 'at': [0, .43, 0], 'rot': [0, 45, 0], 'c': STRAW},
    {'f': [-.40, 0, -.40], 't': [.40, .05, .40], 'at': [0, .465, 0], 'rot': [0, 22.5, 0], 'c': DARKS},
    {'f': [-.28, 0, -.28], 't': [.28, .055, .28], 'at': [0, .515, 0], 'rot': [0, 45, 0], 'c': STRAW},
    {'f': [-.17, 0, -.17], 't': [.17, .055, .17], 'at': [0, .57, 0], 'rot': [0, 0, 0], 'c': DARKS},
    {'f': [-.08, 0, -.08], 't': [.08, .05, .08], 'at': [0, .625, 0], 'rot': [0, 45, 0], 'c': STRAW},
    {'f': [-.0625, 0, -.125], 't': [.0625, .22, 0], 'at': [0, .09, -.25], 'rot': [0, 0, 0], 'c': '#b98a66'},
    {'f': [-.17, -.20, -.05], 't': [.17, .02, .05], 'at': [0, .02, -.245], 'rot': [-8, 0, 0], 'c': '#e2e2de'},
    {'f': [-.09, -.14, -.035], 't': [.09, .02, .035], 'at': [0, -.17, -.225], 'rot': [-12, 0, 0], 'c': '#d2d2ce'},
    *[{'f': [-.012, -.42, -.012], 't': [.012, 0, .012], 'at': [s * .262, .43, -.10], 'rot': [-6, 0, 0], 'c': '#7c2f34'} for s in (-1, 1)]]}]},
    open(os.path.join(A, 'parts/teacher.json'), 'w'), indent=1)
print('skins ok')
