#!/usr/bin/env python3
"""The corps: twelve slayers who live in the villages, two for each breathing. Then what the king's blood does to a player's face, the marks of the pillars, the vial, and the icons of the two demon arts.
Shares its brushes with skins.py. Nobody here is anyone."""
import os, re, math
HERE = os.path.dirname(os.path.abspath(__file__)); src = open(os.path.join(HERE, 'skins.py')).read()
__file__ = os.path.join(HERE, 'skins.py')
exec(src[:src.index('# ============================================================ the demon')])
exec(src[src.index('def base(skin'):src.index('def out(n')] + src[src.index('def out(n'):].split('\n')[0])
random.seed(411)
J = lambda joint, *b: {'joint': joint, 'boxes': [x for y in b for x in (y if isinstance(y, list) else [y])]}
hx = lambda c: '#%02x%02x%02x' % tuple(max(0, min(255, int(v))) for v in c)
dk = lambda c, k=.75: tuple(v * k for v in c)
UNI, UNI2, BELT, WRAP = (44, 48, 66), (32, 35, 50), (226, 218, 200), (206, 198, 180)

def slayer(skin, hair, eye, cut, coat, trim, pat=None, hem=11, open_=2, sleeve=7, woman=False, scar=None):
    k = Skin()
    for p in ('head', 'arm_r', 'arm_l'): k.fill(p, shade(skin, 4, .14))
    shadow = mix(skin, (70, 34, 30), .30)
    H = lambda: tuple(v * (.86 + .24 * random.random()) for v in hair)
    for f in ('back', 'right', 'left', 'top'):
        _, _, w, h = face('head', f)
        for x in range(w):
            front = (x > 4) if f == 'right' else (x < 3)
            ln = h if f == 'top' else {'short': 5, 'tail': 5, 'bob': 8, 'long': 8, 'bun': 5, 'wild': 7}[cut] if f == 'back' else (3 if front else {'short': 4, 'tail': 4, 'bob': 7, 'long': 8, 'bun': 4, 'wild': 6}[cut])
            for y in range(ln): k.dot('head', f, x, y, H())
    fringe = {'short': [1, 1, 2, 1, 1, 2, 1, 1], 'tail': [2, 1, 1, 0, 0, 1, 1, 2], 'bob': [3, 2, 2, 2, 2, 2, 2, 3], 'long': [4, 2, 1, 1, 1, 1, 2, 4], 'bun': [2, 1, 1, 1, 1, 1, 1, 2], 'wild': [3, 2, 1, 2, 2, 1, 2, 3]}[cut]
    for x in range(8):
        for y in range(fringe[x]): k.dot('head', 'front', x, y, H())
    for x in (1, 2, 5, 6): k.dot('head', 'front', x, 2, (mix(skin, hair, .45) if woman else dk(hair, .8)) if fringe[x] < 3 else H())
    for x in (1, 6): k.dot('head', 'front', x, 4, (246, 244, 240))
    for x in (2, 5): k.dot('head', 'front', x, 4, eye); k.dot('head', 'front', x, 3, (40, 28, 30))
    for x in (1, 6): k.dot('head', 'front', x, 3, (52, 36, 36) if woman else mix(skin, shadow, .8))
    for x in (3, 4): k.dot('head', 'front', x, 6, mix(skin, (170, 60, 60) if woman else (120, 58, 50), .55))
    k.dot('head', 'front', 3, 5, mix(skin, shadow, .5))
    if scar:
        for x, y in scar: k.dot('head', 'front', x, y, mix(skin, (190, 92, 84), .75))
    # the uniform: high collar, two rows of buttons, a pale belt, trousers bound below the knee
    for p in ('body', 'arm_r', 'arm_l', 'leg_r', 'leg_l'): k.fill(p, shade(UNI, 4, .2), SIDES + ('top',) if 'arm' in p else SIDES + ('top', 'bottom'))
    for y in range(9):
        k.dot('body', 'front', 3, y, UNI2); k.dot('body', 'front', 4, y, dk(UNI, 1.12))
    for y in (2, 4, 6): k.dot('body', 'front', 2, y, (196, 200, 210)); k.dot('body', 'front', 5, y, (196, 200, 210))
    for f in SIDES:
        for x in range(face('body', f)[2]): k.dot('body', f, x, 0, UNI2); k.dot('body', f, x, 9, BELT); k.dot('body', f, x, 10, dk(BELT, .82))
        for p in ('arm_r', 'arm_l'):
            for x in range(4):
                k.dot(p, f, x, 8, UNI2)
                for y in (9, 10, 11): k.dot(p, f, x, y, tuple(v * (1.0 - .04 * (y - 9)) + random.randint(-4, 4) for v in skin))
        for p in ('leg_r', 'leg_l'):
            for x in range(4):
                for y in range(6, 10): k.dot(p, f, x, y, tuple(v * (.86 if (x + y) % 3 == 0 else 1.0) for v in WRAP))
                for y in (10, 11): k.dot(p, f, x, y, (92, 74, 52) if y == 10 else (60, 46, 34))
    def cloth(edge, body=False):
        def g(f, x, y, w, h):
            if f == 'bottom' or (f != 'top' and y > edge): return None
            if body and f == 'front' and 4 - open_ <= x < 4 + open_: return None
            if f != 'top' and (y == edge or body and f == 'front' and x in (3 - open_, 4 + open_)): return shade(trim, 3)(f, x, y, w, h)
            c = pat(f, x, y) if pat and f != 'top' else None
            return shade(c or coat, 4, .2)(f, x, y, w, h)
        return g
    k.fill('jacket', cloth(hem, True)); [k.fill(p, cloth(sleeve)) for p in ('sleeve_r', 'sleeve_l')]
    if hem >= 11: [k.fill(p, cloth(3)) for p in ('pant_r', 'pant_l')]
    return k
def hair3(cut, c):
    a, b = hx(c), hx(dk(c, .78)); o = [box([-.262, .40, -.262], [.262, .522, .262], [0, 0, 0], [0, 0, 0], a)]
    if cut in ('short', 'wild'):
        n = 9 if cut == 'wild' else 6
        for i in range(n):
            t = i * 2.4; r = .16; l = (.20 if cut == 'wild' else .11) + .03 * (i % 3)
            o.append(box([-.055, 0, -.055], [.055, l, .055], [math.cos(t) * r, .47, math.sin(t) * r], [math.sin(t) * 38, 0, -math.cos(t) * 38], a if i % 2 else b))
        o += [box([-.055, -.16, -.03], [.055, .02, .02], [x, .47, -.262], [-14, 0, z], a if i % 2 else b) for i, (x, z) in enumerate(((-.17, -14), (-.06, -4), (.07, 8), (.18, 16)))]
    if cut == 'tail': o += [box([-.05, -.05, -.05], [.05, .05, .05], [0, .50, .24], [0, 0, 0], '#e8e0cc')] + [box([-.065 + .008 * i, -.18, -.045], [.065 - .008 * i, 0, .045], [0, .50 - .15 * i, .30 + .03 * i], [18 - 5 * i, 0, 0], a if i % 2 else b) for i in range(4)]
    if cut == 'bun': o += [box([-.10, -.09, -.09], [.10, .10, .10], [0, .55, .13], [0, 0, 0], a), box([-.11, -.02, -.10], [.11, .02, .11], [0, .50, .12], [0, 0, 0], '#c8485a'), box([-.17, -.012, -.012], [.17, .012, .012], [0, .57, .13], [0, 0, 18], '#d8c48a')]
    if cut == 'bob': o += [box([-.268, .02, -.10], [-.252, .44, .268], [0, 0, 0], [0, 0, 0], b), box([.252, .02, -.10], [.268, .44, .268], [0, 0, 0], [0, 0, 0], b), box([-.268, .0, .252], [.268, .44, .272], [0, 0, 0], [0, 0, 0], a)]
    if cut == 'long': o += [box([-.25 + .125 * i, -.42 - .04 * (i % 2), -.02], [-.13 + .125 * i, .44, .02], [0, 0, .262], [4, 0, 0], a if i % 2 else b) for i in range(4)] + [box([-.268, .0, -.02], [-.250, .44, .262], [0, 0, 0], [0, 0, 0], b), box([.250, .0, -.02], [.268, .44, .262], [0, 0, 0], [0, 0, 0], b)]
    return o
band = lambda c, y=.30, tail=True: [box([-.268, y, -.268], [.268, y + .07, .268], [0, 0, 0], [0, 0, 0], c)] + ([box([-.03, -.26, -.01], [.03, 0, .01], [s * .04, y + .05, .275], [10, 0, s * 12], c) for s in (-1, 1)] if tail else [])
collar3 = lambda c: [box([-.17, .33, -.165], [.17, .43, -.135], [0, 0, 0], [0, 0, 0], c), box([-.17, .33, .135], [.17, .43, .165], [0, 0, 0], [0, 0, 0], c), box([-.18, .33, -.16], [-.15, .43, .16], [0, 0, 0], [0, 0, 0], c), box([.15, .33, -.16], [.18, .43, .16], [0, 0, 0], [0, 0, 0], c)]
tails = lambda c, t, l=.30: [box([-.13, -l, -.012], [.13, .02, .012], [s * .14, .02, .165], [7, 0, s * 4], c) for s in (-1, 1)] + [box([-.13, -l - .03, -.014], [.13, -l + .015, .014], [s * .14, .02, .165], [7, 0, s * 4], t) for s in (-1, 1)]
gear = lambda c: [box([-.288, .03, -.162], [.288, .115, .162], [0, 0, 0], [0, 0, 0], hx(BELT)), box([.10, -.10, -.21], [.23, .05, -.155], [0, 0, 0], [0, 0, 0], c), box([.10, .0, -.215], [.23, .05, -.21], [0, 0, 0], [0, 0, 0], hx((90, 66, 44)))]
def put(name, k, cut, hair, coat, trim, extra=(), skirt=True, head=()):
    k.save(name)
    out(name, [J('Head', hair3(cut, hair), list(head)), J('Chest', collar3(hx(UNI2)), *[e for j, e in extra if j == 'Chest']), J('Torso', gear(hx(dk(coat, .8))), tails(hx(coat), hx(trim)) if skirt else [], *[e for j, e in extra if j == 'Torso']),
               *[J('Leg_' + s, box([-.138, .22, -.138], [.138, .27, .138], [0, 0, 0], [0, 0, 0], hx(dk(coat, .9)))) for s in 'RL'], *[J('Hand_' + s, *[e for j, e in extra if j == 'Hand']) for s in 'RL']])
TAN, FAIR, DEEP, WARM = (224, 178, 142), (240, 204, 176), (150, 104, 76), (206, 156, 118)
# water: a ferryman's daughter and a boy with a mended coat
wave = lambda f, x, y: (122, 172, 214) if (y + int(1.5 * math.sin(x * 1.6 + (len(f) % 3)))) % 5 == 0 else None
put('corps_water', slayer(TAN, (38, 34, 42), (52, 98, 152), 'tail', (48, 88, 142), (222, 232, 240), wave), 'tail', (38, 34, 42), (48, 88, 142), (222, 232, 240), head=band('#dfe8f0'))
put('corps_water_2', slayer(FAIR, (96, 58, 40), (70, 122, 160), 'bob', (92, 138, 176), (38, 58, 92), lambda f, x, y: (48, 80, 122) if y > 8 else None, woman=True), 'bob', (96, 58, 40), (92, 138, 176), (38, 58, 92), extra=[('Chest', [box([-.10, -.05, -.03], [.10, .07, .02], [0, .28, -.165], [0, 0, 0], '#e8eef4'), box([-.03, -.18, -.02], [.03, 0, .01], [.03, .26, -.17], [0, 0, -8], '#e8eef4')])])
# mist: quiet ones
fog = lambda f, x, y: mix((164, 186, 190), (232, 240, 240), max(0, min(1, (y - 3) / 8 + .12 * math.sin(x * 1.3))))
put('corps_mist', slayer(FAIR, (196, 200, 206), (110, 150, 152), 'long', (150, 174, 180), (92, 112, 120), fog, hem=11), 'long', (196, 200, 206), (206, 220, 222), (120, 142, 150))
put('corps_mist_2', slayer(DEEP, (28, 28, 34), (150, 186, 184), 'short', (92, 112, 122), (206, 222, 222), lambda f, x, y: (112, 134, 142) if (x + 2 * y) % 7 == 0 else None), 'short', (28, 28, 34), (92, 112, 122), (206, 222, 222), head=[box([-.272, -.02, -.275], [.272, .15, .02], [0, 0, 0], [0, 0, 0], '#5c707a'), box([-.10, -.30, -.012], [.10, 0, .012], [.10, .04, .275], [8, 0, 10], '#5c707a'), box([-.272, -.02, .0], [.272, .12, .275], [0, 0, 0], [0, 0, 0], '#526670')])
# flame: loud ones
ember = lambda f, x, y: (232, 128, 48) if y > 8 - (x * 5 + len(f)) % 3 and (x + y) % 2 == 0 else (196, 72, 34) if y > 7 else None
put('corps_flame', slayer(WARM, (142, 52, 34), (196, 92, 30), 'wild', (118, 34, 34), (238, 170, 78), ember, scar=[(6, 5), (6, 6)]), 'wild', (142, 52, 34), (118, 34, 34), (238, 170, 78))
put('corps_flame_2', slayer(DEEP, (30, 22, 24), (214, 130, 44), 'bun', (176, 78, 40), (70, 26, 26), lambda f, x, y: (206, 110, 52) if y % 4 == 1 else None, hem=9, sleeve=5, woman=True), 'bun', (30, 22, 24), (176, 78, 40), (70, 26, 26), skirt=False, extra=[('Hand', [box([-.135, -.10, -.135], [.135, .03, .135], [0, 0, 0], [0, 0, 0], '#4a2a22'), box([-.139, -.05, -.139], [.139, -.02, .139], [0, 0, 0], [0, 0, 0], '#c88a4a')])])
# thunder: never standing where you left them
bolt = lambda f, x, y: (250, 226, 130) if (x + (y // 2) * (1 if (y // 4) % 2 else -1)) % 8 == 1 else None
put('corps_thunder', slayer(FAIR, (60, 48, 40), (190, 140, 40), 'short', (62, 58, 72), (228, 182, 62), bolt, hem=10), 'short', (60, 48, 40), (62, 58, 72), (228, 182, 62), head=band('#e2ae3a', .28))
put('corps_thunder_2', slayer(TAN, (30, 28, 36), (206, 160, 60), 'tail', (206, 164, 70), (58, 48, 56), lambda f, x, y: (228, 194, 112) if (x * 3 + y * 2) % 9 < 2 else None, hem=9, woman=True, sleeve=4), 'tail', (30, 28, 36), (206, 164, 70), (58, 48, 56), skirt=False)
# insect: patient ones
dots = lambda f, x, y: (206, 176, 230) if (x % 3 == 1 and y % 3 == (x // 3) % 3) else None
put('corps_insect', slayer(FAIR, (52, 40, 62), (134, 96, 186), 'bun', (104, 74, 142), (214, 226, 200), dots, woman=True), 'bun', (52, 40, 62), (104, 74, 142), (214, 226, 200), extra=[('Torso', [box([-.035, -.05, -.03], [.035, .07, .03], [-.25 + .09 * i, .0, -.19], [0, 0, 0], c, glow=.12) for i, c in enumerate(('#8a5fc8', '#5aa89c', '#c9b8e8'))])])
put('corps_insect_2', slayer(WARM, (74, 66, 58), (96, 140, 100), 'short', (62, 84, 74), (190, 164, 220), lambda f, x, y: (82, 110, 96) if (x + y) % 5 == 0 else None), 'short', (74, 66, 58), (62, 84, 74), (190, 164, 220), head=[box([-.055, -.05, -.01], [.055, .05, .01], [s * .095, .165, -.272], [0, 0, 0], '#3c3a40') for s in (-1, 1)] + [box([-.042, -.037, -.014], [.042, .037, .012], [s * .095, .165, -.272], [0, 0, 0], '#cfe4dc', glow=.1) for s in (-1, 1)])
# serpent: they look at you sideways
cord = lambda f, x, y: (198, 178, 122) if y in (4, 5) and (x + y) % 2 == 0 else (150, 128, 82) if y in (4, 5) else None
put('corps_serpent', slayer(DEEP, (44, 36, 32), (128, 160, 72), 'long', (74, 96, 72), (176, 156, 104), cord), 'long', (44, 36, 32), (74, 96, 72), (176, 156, 104), extra=[('Torso', [box([-.292, .035, -.166], [.292, .070, .166], [0, 0, 0], [0, 0, 0], '#b49a62'), box([-.03, -.26, -.015], [.03, .04, .012], [-.12, .04, -.175], [0, 0, 6], '#b49a62')])])
put('corps_serpent_2', slayer(TAN, (112, 96, 72), (104, 132, 84), 'wild', (52, 66, 62), (150, 178, 126), lambda f, x, y: (74, 94, 82) if (abs(x % 4 - 1.5) + abs(y % 4 - 1.5)) < 1.2 else None, scar=[(1, 5), (2, 5), (2, 6)]), 'wild', (112, 96, 72), (52, 66, 62), (150, 178, 126))

# ============================================================ worn over a player's own skin: painted on both layers of it, so neither hair nor hood hides it
class Paint(Skin):
    TWIN = dict(head='hat', body='jacket', arm_r='sleeve_r', arm_l='sleeve_l', leg_r='pant_r', leg_l='pant_l')
    def on(s, p, f, x, y, c, a=255, g=None):
        for q in (p, s.TWIN[p]):
            s.dot(q, f, x, y, c, a); fx, fy, w, h = face(q, f)
            if g and 0 <= x < w and 0 <= y < h: s.gp[fx + x, fy + y] = tuple(int(v) for v in g) + (255,)
def out2(k, n): k.save(n)
# ---- the marks. From the brow over the left eye down the cheek and neck, across the heart, and all the way down the sword arm. Each breathing draws its own
def mark(name, ink, light, brow, body, arm):
    k = Paint()
    def d(p, f, pts, mir=False):
        for q in pts:
            x, y = q[0], q[1]; hot = len(q) > 2
            k.on(p, f, x, y, mix(ink, light, .55 if hot else 0), 235, mix(ink, light, 1 if hot else .55))
    for f, pts in brow.items(): d('head', f, pts)
    for f, pts in body.items(): d('body', f, pts)
    # over the shoulder and down the whole back: this is the side the wearer sees most
    fr = body['front']
    d('body', 'back', [(7 - q[0],) + q[1:] for q in fr] + [(q[0], q[1] + 5) + q[2:] for q in fr if q[1] + 5 < 12])
    for f, pts in arm.items(): d('arm_r', f, pts)
    out2(k, 'mark_' + name)
ring_ = lambda y, *skip: [(x, y) for x in range(4) if x not in skip]
def arms(fn): return {f: [q for x in range(4) for y in range(12) for q in [fn(i * 4 + x, y)] if q] for i, f in enumerate(SIDES)}
# water: three swells running round the arm, a breaker over the eye
def w_(u, y): v = (y + round(1.4 * math.sin(u * math.pi / 4))) % 4; return ((u % 4, y, 1) if v == 1 else (u % 4, y)) if v < 2 else None
mark('water', (18, 70, 168), (130, 220, 255), {'front': [(5, 0), (6, 0), (7, 1), (4, 1, 1), (5, 1, 1), (6, 2), (7, 2, 1), (7, 4), (6, 5), (7, 5, 1), (5, 6), (6, 6, 1), (7, 7), (6, 7)], 'left': [(0, 1, 1), (1, 1), (0, 4), (1, 5, 1), (2, 5), (0, 6), (1, 7), (2, 3), (1, 3)], 'top': [(5, 7), (6, 7), (6, 6, 1), (7, 5)]},
     {'front': [(5, 0), (6, 0), (4, 1), (5, 1, 1), (3, 2), (4, 2, 1), (2, 3), (3, 3, 1), (1, 3), (0, 3), (5, 3), (6, 3, 1), (7, 3), (4, 4), (2, 5), (3, 5), (1, 4, 1), (0, 5)], 'right': [(3, 3), (2, 2, 1), (1, 3), (0, 2)]}, arms(w_))
# mist: broken clouds, never a closed line
def m_(u, y): v = math.sin(u * .9 + y * .5) + math.sin(y * 1.1 - u * .35); return None if v < .55 else (u % 4, y, 1) if v > 1.3 else (u % 4, y)
mark('mist', (112, 160, 172), (236, 255, 255), {'front': [(4, 0), (5, 0, 1), (6, 0), (6, 1, 1), (7, 1), (7, 3), (6, 4), (7, 4, 1), (5, 5), (6, 5, 1), (7, 6), (0, 6), (1, 6, 1), (0, 5), (5, 7)], 'left': [(0, 3, 1), (1, 4), (2, 4, 1), (0, 6), (1, 6), (3, 5), (0, 1)], 'right': [(7, 5), (6, 6, 1), (5, 6)], 'top': [(4, 7), (5, 7, 1), (5, 6)]},
     {'front': [(0, 2), (1, 2, 1), (2, 2), (3, 1), (5, 2), (6, 2, 1), (6, 3), (7, 3), (2, 4), (3, 4, 1), (4, 4), (1, 5), (5, 6), (6, 6)], 'back': [(1, 2), (2, 2, 1), (3, 2), (5, 3), (6, 3)]}, arms(m_))
# flame: tongues climbing from the hand to the shoulder, one of them over the eye
def f_(u, y): h = [2, 5, 1, 4, 7, 3, 0, 5, 3, 6, 1, 4, 2, 6, 3, 5][u % 16]; return None if y < h else (u % 4, y, 1) if y < h + 3 and u % 2 else (u % 4, y) if (y - h) % 5 < 4 else None
mark('flame', (176, 28, 14), (255, 206, 96), {'front': [(6, 7), (7, 7), (5, 6), (6, 6, 1), (7, 6), (6, 5, 1), (7, 5), (7, 4, 1), (6, 3), (6, 2, 1), (7, 2), (5, 1), (6, 1, 1), (5, 0, 1), (4, 0), (7, 0)], 'left': [(0, 7), (1, 7), (2, 7), (0, 6, 1), (1, 6), (0, 4), (1, 5, 1), (2, 4), (0, 2), (1, 3, 1), (3, 6)], 'top': [(4, 7, 1), (5, 7), (4, 6), (3, 5, 1)]},
     {'front': [(0, 7), (1, 6), (0, 6, 1), (1, 5, 1), (2, 5), (0, 4), (2, 4, 1), (3, 3), (1, 3), (3, 2, 1), (4, 1), (4, 2), (5, 0, 1), (5, 1), (6, 0), (0, 2, 1), (1, 1)], 'right': [(3, 6), (2, 5, 1), (3, 4), (1, 4), (2, 3), (0, 6)]}, arms(f_))
# thunder: one bolt, forking
B0 = {0: 5, 1: 5, 2: 6, 3: 7, 4: 6, 5: 5, 6: 4, 7: 5, 8: 6, 9: 7, 10: 6, 11: 5}
def t_(u, y): c = B0[y]; q = (c - y * 1 + 8) % 16; return (u % 4, y, 1) if u == c else (u % 4, y) if u in (c + 1, q) or (y % 4 == 3 and u in (c + 2, c + 3, q - 1)) else None
mark('thunder', (206, 132, 10), (255, 250, 180), {'front': [(4, 0, 1), (5, 1, 1), (4, 1), (6, 1), (6, 2, 1), (5, 2), (7, 2), (7, 3), (6, 4, 1), (7, 4), (5, 5, 1), (6, 5), (6, 6, 1), (7, 6), (7, 7, 1), (4, 5)], 'left': [(0, 3, 1), (1, 3), (2, 4, 1), (1, 6), (0, 7), (2, 5), (3, 5)], 'top': [(4, 7, 1), (3, 6), (4, 6), (3, 5, 1)]},
     {'front': [(6, 0, 1), (5, 1, 1), (6, 1), (4, 2, 1), (5, 2), (3, 2), (4, 3, 1), (3, 4, 1), (2, 4), (2, 5, 1), (1, 5), (1, 6, 1), (0, 6), (0, 3, 1), (1, 3), (2, 3), (6, 4), (5, 4)], 'right': [(3, 3, 1), (2, 4), (1, 4, 1), (0, 5)]}, arms(t_))
# insect: an open wing over the cheek, cells and all
def i_(u, y): a, b = (u + (y // 3) * 2) % 4, y % 3; return (u % 4, y, 1) if a == 0 and b == 0 else (u % 4, y) if a == 0 or b == 0 else None
mark('insect', (106, 48, 176), (232, 176, 255), {'front': [(5, 0), (6, 0, 1), (7, 0), (4, 1), (7, 1), (5, 2), (6, 2, 1), (7, 2), (7, 4, 1), (6, 5), (7, 5), (5, 6), (6, 6, 1), (6, 7), (7, 7), (7, 6)], 'left': [(0, 0), (1, 1, 1), (0, 2), (2, 2), (1, 3), (0, 5, 1), (1, 5), (2, 4), (1, 7), (0, 7), (3, 1)], 'top': [(5, 7), (6, 7, 1), (6, 5), (4, 6)]},
     {'front': [(0, 1), (1, 1, 1), (2, 1), (2, 2), (3, 2, 1), (0, 3), (1, 3), (2, 3, 1), (3, 4), (1, 4), (0, 5, 1), (1, 6), (2, 5), (4, 3), (5, 3, 1), (6, 2), (5, 1), (6, 1)], 'right': [(3, 2, 1), (2, 3), (1, 2), (1, 4), (0, 3, 1)]}, arms(i_))
# serpent: it is wound twice round the arm, and the head lies along the jaw
def s_(u, y): v = (y * 16 / 5.2 - u) % 16; return (u % 4, y, 1) if v < 1.6 else (u % 4, y) if v < 5 and not (3 < v < 4 and u % 3 == 0) else None
mark('serpent', (28, 104, 62), (206, 255, 150), {'front': [(4, 7), (5, 7, 1), (6, 7), (6, 6), (7, 6, 1), (7, 7), (7, 5), (3, 7, 1), (4, 6), (6, 0), (7, 0), (6, 1, 1), (7, 1), (7, 2, 1), (6, 3)], 'left': [(0, 5, 1), (1, 5), (1, 4), (2, 4, 1), (2, 3), (1, 2), (0, 2, 1), (1, 3), (3, 6), (0, 6)], 'top': [(6, 7), (7, 6), (6, 6, 1)]},
     {'front': [(6, 0), (5, 0, 1), (5, 1), (4, 1), (3, 1, 1), (3, 2), (2, 2), (1, 2, 1), (1, 3), (0, 3), (0, 4, 1), (1, 5), (2, 5), (3, 5, 1), (4, 5), (4, 6), (5, 6, 1), (2, 6)], 'right': [(3, 4, 1), (2, 4), (2, 5), (1, 5), (0, 5, 1), (0, 6)]}, arms(s_))
# ---- the king's blood. Skin gone the color of paper, veins that stand up black, cat's eyes; the arms go dark to the elbow
def turned(name, vein_, eye, white, nail):
    k = Paint(); pale = (206, 198, 212)
    for p in ('head', 'body', 'arm_r', 'arm_l', 'leg_r', 'leg_l'):
        for f in SIDES + ('top', 'bottom'):
            if p == 'head' and f in ('top', 'back'): continue
            _, _, w, h = face(p, f)
            for x in range(w):
                for y in range(h):
                    if p == 'head' and (f == 'front' and y < 2 or f == 'right' and x < 5 or f == 'left' and x > 2): continue
                    k.dot(p, f, x, y, pale, 112 if p == 'head' else 40)
    def v(p, f, pts, c=vein_, a=230):
        for x, y in pts: k.on(p, f, x, y, c, a)
    for x in (1, 2, 5, 6): k.on('head', 'front', x, 3, (24, 6, 16)); 
    for x in (0, 7): k.on('head', 'front', x, 4, (40, 10, 24), 200)
    for x in (1, 6): k.on('head', 'front', x, 4, white, 255, white)
    for x in (2, 5): k.on('head', 'front', x, 4, eye, 255, eye)
    v('head', 'front', [(1, 5), (1, 6), (0, 6), (6, 5), (6, 6), (7, 6), (2, 1), (2, 2), (5, 1), (5, 2), (1, 1), (6, 0), (0, 7)])
    v('head', 'right', [(7, 5), (6, 4), (6, 3), (5, 5), (7, 2)]); v('head', 'left', [(0, 5), (1, 4), (1, 3), (2, 5), (0, 2)])
    v('body', 'front', [(2, 0), (2, 1), (3, 2), (3, 3), (2, 4), (5, 0), (5, 1), (4, 2), (4, 3), (5, 4), (1, 2), (0, 1), (6, 2), (7, 1), (2, 6), (5, 7)], a=200)
    for p in ('arm_r', 'arm_l'):
        for f in SIDES:
            for x in range(4):
                for y in range(5 + (x * 7 + len(f)) % 3, 12): k.on(p, f, x, y, mix((44, 20, 36), nail, max(0, (y - 9) / 2.5)), 236)
            v(p, f, [((len(f) + y // 2) % 4, y) for y in range(0, 7)])
        for x in range(4):
            for y in range(4): k.on(p, 'bottom', x, y, nail)
    out2(k, name)
    c = hx(nail)
    horn = lambda s: [box([-.045 + .008 * i, 0, -.045 + .008 * i], [.045 - .008 * i, .085, .045 - .008 * i], [s * (.15 + .022 * i * i * .8), .47 + .072 * i, -.17 - .012 * i], [-10 - 6 * i, 0, -s * (14 + 9 * i)], '#2a1420' if i < 2 else hx(mix((42, 20, 32), vein_, .5)) if i == 2 else hx(eye), **({'glow': .3} if i == 3 else {})) for i in range(4)]
    out(name, [J('Head', horn(1), horn(-1), [box([-.02, -.05, -.02], [.02, .06, .16], [s * .262, .20, .0], [30, s * 22, 0], '#cdbfca') for s in (-1, 1)]), *[J('Hand_' + s, [box([-.017, 0, -.020], [.017, .12, .020], [x, .30, z], [rx, 0, x * 50], c) for x, z, rx in ((-.085, .05, 8), (-.03, .08, 12), (.03, .08, 12), (.085, .05, 8))]) for s in 'RL']])
turned('turned_dark', (92, 10, 30), (240, 36, 52), (255, 214, 206), (30, 8, 18))
turned('turned_thorn', (120, 12, 36), (255, 60, 110), (255, 222, 224), (96, 14, 34))
turned('turned_shadow', (46, 26, 84), (176, 120, 255), (222, 210, 255), (22, 14, 40))

# ============================================================ the vial
im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); p = im.load()
G = ['................', '......kkkk......', '......kwyk......', '......kyyk......', '.....gkkkkg.....', '......gLLg......', '.....gRrrLg.....', '....gRRrrrLg....', '...gRRhRrrrLg...', '...gRhHRRrrrg...', '...gRRhRRRrrg...', '...gDRRRRRRrg...', '...gDDRRRRRDg...', '....gDDDRDDg....', '.....gggggg.....', '................']
C = dict(k=(40, 26, 30), w=(238, 206, 130), y=(196, 146, 66), g=(74, 66, 84), L=(196, 204, 226), R=(176, 14, 36), r=(120, 6, 28), D=(74, 2, 22), h=(238, 60, 74), H=(255, 190, 170))
for y, row in enumerate(G):
    for x, c in enumerate(row):
        if c != '.': p[x, y] = C[c] + (255,)
im.save(os.path.join(A, 'textures/item/kings_blood.png'))
# ---- icons of the two arts, 24 x 24 like the forms'
def icon(name, dark, mid, light, draw):
    im = Image.new('RGBA', (24, 24), tuple(dark) + (255,)); q = im.load()
    for y in range(24):
        for x in range(24):
            r = math.hypot(x - 11.5, y - 11.5) / 16; q[x, y] = tuple(int(v) for v in mix(mix(dark, mid, .5), dark, min(1, r))) + (255,)
    def dot(x, y, c, w=1):
        for i in range(w):
            for j in range(w):
                if 0 <= x + i < 24 and 0 <= y + j < 24: q[int(x + i), int(y + j)] = tuple(int(v) for v in c) + (255,)
    draw(dot, mid, light, dark); im.save(os.path.join(A, 'textures/gui/%s.png' % name))
def vine(dot, m, l, pts, n=40, w=2, th=True):
    for i in range(n):
        t = i / (n - 1) * (len(pts) - 1); k = min(len(pts) - 2, int(t)); u = t - k; x = pts[k][0] * (1 - u) + pts[k + 1][0] * u; y = pts[k][1] * (1 - u) + pts[k + 1][1] * u
        dot(int(x), int(y), m, w)
        if th and i % 6 == 3: dot(int(x) + (2 if i % 12 == 3 else -1), int(y) - 1, l); dot(int(x) + (3 if i % 12 == 3 else -2), int(y) - 2, l)
R1, R2, R3 = (30, 6, 16), (150, 20, 48), (255, 150, 160); S1, S2, S3 = (12, 10, 26), (70, 48, 122), (206, 184, 255)
icon('thorn_1', R1, R2, R3, lambda d, m, l, k: [vine(d, m, l, q) for q in (((2, 20), (9, 14), (21, 2)), ((2, 21), (12, 17), (22, 11)), ((3, 22), (14, 21), (22, 20)))])
icon('thorn_2', R1, R2, R3, lambda d, m, l, k: [vine(d, l if j else m, l, ((3 + i * 5 + (1 if j else 0), 21), (4 + i * 5, 14 - (i % 2) * 4), (5 + i * 5, 6 - (i % 2) * 3)), 14, 1 if j else 3, False) for i in range(4) for j in (0, 1)] + [d(x, 21, m, 2) for x in range(1, 22)])
def rose(d, m, l, k):
    for i in range(90):
        a = i * .32; r = 1 + i * .095; d(int(12 + math.cos(a) * r), int(11 + math.sin(a) * r), l if i % 9 < 3 else m, 2 if r > 5 else 1)
    vine(d, dk(m, .7), l, ((12, 19), (11, 23)), 6, 2, False)
icon('thorn_3', R1, R2, R3, rose)
icon('thorn_4', R1, R2, R3, lambda d, m, l, k: [vine(d, m, l, [(12 + math.cos(a / 8 * 6.29) * 8, 13 + math.sin(a / 8 * 6.29) * 6) for a in range(9)], 60, 2)] + [vine(d, l, l, ((12 + math.cos(a) * 8, 13 + math.sin(a) * 6), (12 + math.cos(a) * 11, 10 + math.sin(a) * 9)), 6, 1, False) for a in (0, .9, 1.8, 2.7, 3.6, 4.5, 5.4)])
def hand(d, m, l, x, y, s=1.0):
    vine(d, m, l, ((x, y + 9 * s), (x, y + 3 * s)), 12, int(4 * s) or 1, False)
    for i in range(4): vine(d, m, l, ((x - 1 + i * 1.8 * s, y + 3 * s), (x - 3 * s + i * 2.8 * s, y - 4 * s - (1.5 if i in (1, 2) else 0))), 9, max(1, int(1.6 * s)), False); d(int(x - 3 * s + i * 2.8 * s), int(y - 5 * s - (1.5 if i in (1, 2) else 0)), l)
    vine(d, m, l, ((x + 3 * s, y + 5 * s), (x + 7 * s, y + 1 * s)), 7, max(1, int(1.6 * s)), False)
icon('shadow_1', S1, S2, S3, lambda d, m, l, k: hand(d, m, l, 10, 11, 1.25))
def under(d, m, l, k):
    for y in range(24):
        for x in range(24):
            r = ((x - 12) / 10) ** 2 + ((y - 18) / 4) ** 2
            if r < 1: d(x, y, (4, 2, 10) if r < .7 else l)
    vine(d, m, l, ((12, 17), (12, 6)), 12, 4, False); d(11, 2, m, 5); d(12, 4, l); d(14, 4, l)
icon('shadow_2', S1, S2, S3, under)
icon('shadow_3', S1, S2, S3, lambda d, m, l, k: [hand(d, m if i % 2 else dk(m, 1.4), l, x, y, .62) for i, (x, y) in enumerate(((3, 5), (11, 3), (18, 6), (6, 14), (15, 14)))])
def night(d, m, l, k):
    for y in range(24):
        for x in range(24):
            r = math.hypot(x - 12, y - 13)
            if r < 10: d(x, y, (3, 2, 9) if r < 8.6 else m)
    for x, y in ((8, 10), (15, 10)): d(x, y, l, 2)
    for i, (x, y) in enumerate(((2, 3), (20, 4), (5, 20), (21, 19))): d(x, y, l)
    hand(d, m, l, 11, 15, .5)
icon('shadow_4', S1, S2, S3, night)
