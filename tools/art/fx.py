#!/usr/bin/env python3
"""Effect, block, item and HUD pixel art."""
import math, os, random, json
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, '../../src/main/resources/assets/slayercraft')
for d in ('fx', 'item', 'block', 'gui'): os.makedirs(os.path.join(A, 'textures', d), exist_ok=True)
random.seed(21)
def save(im, p): im.save(os.path.join(A, 'textures', p + '.png'))
def lerp(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))
def clamp(c): return tuple(max(0, min(255, int(round(v)))) for v in c)
r = lambda k: random.randint(-k, k)

# ---- water body, 64x32, tiles along u. v: 0 = inner edge (thin, clear), bottom = the crest (white foam curls)
DEEP, NAVY, MID, SKY, PALE, FOAM = (18, 52, 128), (12, 34, 92), (30, 104, 206), (92, 178, 240), (178, 224, 250), (246, 252, 255)
w = Image.new('RGBA', (64, 32)); p = w.load()
for x in range(64):
    a = 2 * math.pi * x / 64
    flow = lambda y, k, ph: 1.7 * math.sin(a * k + y * .32 + ph)
    crest = 25.0 + 2.6 * math.sin(a * 4) + 1.2 * math.sin(a * 8 + 1.1)
    for y in range(32):
        yy = y + flow(y, 2, 0) + flow(y, 3, 2) * .5; t = y / 31
        c = lerp(MID, DEEP, max(0, 1 - abs(t - .42) * 2.6)); al = 90 + 165 * min(1, t * 2.4)
        band = yy % 7.0
        if band < 1.2: c = SKY
        elif band < 2.0: c = lerp(MID, SKY, .45)
        elif 4.6 < band < 5.4: c = NAVY
        if y > crest - 5: c = lerp(c, SKY, .55)
        if y > crest - 1.6: c = PALE
        if y > crest: c = FOAM; al = 255
        if y > crest + 3.4 + 1.5 * math.sin(a * 8): al = 0
        if t < .10: al = 0 if (x * 5 + y * 3) % 7 < 3 else 70
        p[x, y] = clamp(c) + (int(al),)
# scooped curls under the crest, the way woodblock waves break
for k in range(8):
    cx, cy = int(64 * (k + .5) / 8), 24
    for dx, dy, c in ((0, -2, FOAM), (1, -3, FOAM), (2, -3, FOAM), (3, -2, FOAM), (3, -1, PALE), (2, 0, NAVY), (1, -1, NAVY), (1, 0, DEEP)): p[(cx + dx) % 64, cy + dy] = c + (255,)
save(w, 'fx/water')
g = Image.new('RGBA', (16, 16)); [g.putpixel((x, y), (v, v, v, 255)) for x in range(16) for y in range(16) for v in [random.choice((255, 246, 236, 228, 250))]]; save(g, 'fx/grain')

# ---- scarlet iron: ore, raw, ingot
def stone(base, k): return [[clamp(tuple(v + r(k) + (8 if (x * 7 + y * 3) % 11 == 0 else 0) - (12 if (x * 5 + y * 9) % 13 == 0 else 0) for v in base)) for x in range(16)] for y in range(16)]
ORE = ['................', '..RRo......oRo..', '.RHRRo....oRHRo.', '.oRRRd.....RRRd.', '..odd.......dd..', '......oRRo......', '.....oRHHRo.....', '.....RHRRRd.....',
       '.....oRRRdd.....', '..o....ddd...o..', '.RRo........RRo.', 'oRHRo......RHRRo', 'oRRRd......oRRRd', '.odd........odd.', '......oRo.......', '.......dd.......']
OC = {'R': (196, 44, 48), 'H': (255, 150, 122), 'o': (134, 28, 40), 'd': (84, 20, 32)}
for name, base, k in (('scarlet_ore', (126, 126, 128), 7), ('deepslate_scarlet_ore', (78, 78, 86), 6)):
    im = Image.new('RGBA', (16, 16)); st = stone(base, k)
    for y in range(16):
        for x in range(16): im.putpixel((x, y), (OC[ORE[y][x]] if ORE[y][x] != '.' else st[y][x]) + (255,))
    save(im, 'block/' + name)
RAW = ['................', '................', '.....kkkk.......', '....kHRRRkk.....', '...kHRRRRRRk....', '..kHRRoRRRRRk...', '..kRRRRRHRRok...', '.kRRHRRRRRRodk..', '.kRHHRRoRRRodk..', '.kRRRRRRRRoodk..', '..kRoRRRRoodk...', '..kdoRRooodkk...', '...kkddddkk.....', '.....kkkk.......', '................', '................']
ING = ['................', '................', '................', '.......kkkkkk...', '.....kkHHHHHRk..', '...kkHHHHHRRRdk.', '.kkHHHHHRRRRRdk.', 'kHHHHHRRRRRRdok.', 'kRRRRRRRRRRdook.', 'kRooooooooodook.', 'kRooooooooodok..', 'kdooooooooodk...', '.kkkkkkkkkkk....', '................', '................', '................']
IC = {'k': (58, 12, 24), 'H': (255, 138, 116), 'R': (214, 62, 60), 'o': (158, 32, 44), 'd': (106, 22, 36)}
for name, art in (('raw_scarlet_iron', RAW), ('scarlet_ingot', ING)):
    if name == 'scarlet_ingot': IC = {'k': (30, 22, 32), 'H': (226, 214, 222), 'R': (164, 142, 158), 'o': (112, 88, 106), 'd': (196, 48, 48)}
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch != '.': im.putpixel((x, y), IC[ch] + (255,))
    save(im, 'item/' + name)

# ---- the forge: brick hearth, coals, oak stump, black iron anvil
def tile(fn): im = Image.new('RGBA', (16, 16)); [im.putpixel((x, y), clamp(fn(x, y)) + (255,)) for x in range(16) for y in range(16)]; return im
def brick(x, y):
    row = y // 4; xx = (x + (4 if row % 2 else 0)) % 8
    if y % 4 == 3 or xx == 7: return tuple(v + r(3) for v in (44, 40, 44))
    k = ((x + (4 if row % 2 else 0)) // 8 * 13 + row * 7) % 5; return tuple(v + k * 5 + r(4) + (9 if y % 4 == 0 else 0) for v in (86, 74, 74))
save(tile(brick), 'block/forge_brick')
save(tile(lambda x, y: tuple(v + r(6) + (22 if y == 0 or x == 0 else -16 if y == 15 or x == 15 else 0) for v in (58, 60, 70))), 'block/forge_iron')
save(tile(lambda x, y: tuple(v + r(5) - (26 if int(math.hypot(x - 7.5, y - 7.5) * 1.1) % 3 == 0 else 0) for v in (156, 116, 70))), 'block/forge_stump_top')
save(tile(lambda x, y: tuple(v + r(6) - (24 if (x + (y // 6)) % 4 == 0 else 0) for v in (94, 68, 42))), 'block/forge_stump')
frames = 8; em = Image.new('RGBA', (16, 16 * frames)); seeds = [[random.random() * 6.28 for _ in range(16)] for _ in range(16)]
for f in range(frames):
    for y in range(16):
        for x in range(16):
            h = .5 + .5 * math.sin(seeds[y][x] + f * 2 * math.pi / frames); lump = ((x * 3 + y * 5) % 7 < 3)
            c = lerp((60, 14, 10), (255, 120, 24), h ** 1.6) if not lump else lerp((26, 20, 22), (120, 30, 14), h)
            if h > .92 and not lump: c = (255, 214, 110)
            em.putpixel((x, y + 16 * f), clamp(c) + (255,))
save(em, 'block/forge_coals'); json.dump({'animation': {'frametime': 4, 'interpolate': True}}, open(os.path.join(A, 'textures/block/forge_coals.png.mcmeta'), 'w'))
save(tile(lambda x, y: (30 + 6 * math.sin(y * .8 + x * .2) + r(2), 74 + 14 * math.sin(y * .8 + x * .3), 130 + 22 * math.sin(y * .8 + x * .3))), 'block/forge_water')

# ---- form icons, 24x24, one brush idea each
def icon(n, draw):
    S = 4; im = Image.new('RGBA', (24 * S, 24 * S), (0, 0, 0, 0)); d = ImageDraw.Draw(im); draw(d, S); im = im.resize((24, 24), Image.BOX)
    q = im.load()
    for y in range(24):
        for x in range(24):
            c = q[x, y]; q[x, y] = (0, 0, 0, 0) if c[3] < 110 else min((NAVY, DEEP, MID, SKY, PALE, FOAM), key=lambda k: sum((k[i] - c[i]) ** 2 for i in range(3))) + (255,)
    save(im, 'gui/form_%d' % n)
def arc(d, S, cx, cy, rad, a0, a1, wd, col): d.arc([(cx - rad) * S, (cy - rad) * S, (cx + rad) * S, (cy + rad) * S], a0, a1, fill=col, width=int(wd * S))
def i1(d, S): [arc(d, S, 12, 3 + k, 15 - k * .4, 20, 160, w_, c) for k, w_, c in ((0, 6, DEEP), (-1, 4, MID), (-1.4, 1.6, FOAM))]; d.line([(2 * S, 20.6 * S), (22 * S, 20.6 * S)], fill=SKY, width=S)
def i2(d, S):
    arc(d, S, 12, 12, 10.5, 0, 360, 5, DEEP); arc(d, S, 12, 12, 9.4, 0, 360, 2.6, MID)
    for k in range(6): arc(d, S, 12, 12, 11, k * 60, k * 60 + 34, 1.8, FOAM)
def i3(d, S):
    pts = [(2 + t * .5, 12 + 7.5 * math.sin(t * .30) * (1 - t * .006)) for t in range(41)]
    for w_, c, o in ((6, DEEP, 0), (3.6, MID, -.3), (1.4, FOAM, -2)): d.line([(x * S, (y + o) * S) for x, y in pts], fill=c, width=int(w_ * S), joint='curve')
def i4(d, S):
    for k in range(3): x = 1 + k * 6.6; d.polygon([(x * S, 22 * S), ((x + 1) * S, (9 - k * 2) * S), ((x + 7) * S, (4 - k) * S + 4 * S), ((x + 5) * S, 11 * S), ((x + 8) * S, 22 * S)], fill=(DEEP, MID, SKY)[k]); arc(d, S, x + 4.4, 9.5 - k * 1.6, 3.6, 170, 350, 1.6, FOAM)
def i5(d, S):
    for x, y in ((4, 2), (9, 5), (14, 1), (19, 4), (6, 9), (17, 9)): d.line([(x * S, y * S), ((x - 1) * S, (y + 5) * S)], fill=SKY, width=int(1.3 * S))
    for rad, c in ((9, MID), (5.4, PALE)): d.ellipse([(12 - rad) * S, (19 - rad * .34) * S, (12 + rad) * S, (19 + rad * .34) * S], outline=c, width=int(1.4 * S))
    d.line([(3 * S, 16 * S), (21 * S, 13 * S)], fill=FOAM, width=int(1.6 * S))
for n, f in enumerate((i1, i2, i3, i4, i5), 1): icon(n, f)
lock = Image.new('RGBA', (24, 24), (0, 0, 0, 0)); d = ImageDraw.Draw(lock); d.rectangle([7, 11, 16, 18], fill=(92, 98, 116, 255)); d.arc([8, 5, 15, 15], 180, 360, fill=(92, 98, 116, 255), width=2); d.rectangle([11, 13, 12, 16], fill=(30, 34, 46, 255)); save(lock, 'gui/form_locked')
print('fx ok')

# ---- paper screen: warm paper behind a dark lattice, repeats in both directions
def shoji(x, y):
    if x in (0, 15) or y in (0, 15): return tuple(v + r(4) for v in (74, 52, 36))
    if x == 5 or x == 10 or y == 5 or y == 10: return tuple(v + r(4) for v in (104, 76, 52))
    return tuple(v + r(3) for v in (240, 229, 200))
save(tile(shoji), 'block/shoji'); save(tile(lambda x, y: tuple(v + r(5) for v in (84, 60, 42))), 'block/shoji_edge')

# ---- thatch: weathered straw, laid downwards, with a dark lower edge so the courses read
straw = [[r(16) + (14 if random.random() > .72 else 0) - (20 if random.random() > .86 else 0) for _ in range(16)] for _ in range(4)]
def thatch(x, y):
    k = straw[(y // 5) % 4][x] + r(5) + (18 if y < 2 else 0) - (34 if y > 13 else 14 if y > 11 else 0)
    return tuple(v + k for v in (142, 118, 78))
def top(x, y): k = straw[1][x] + r(6); return tuple(v + k for v in (150, 126, 84))
def end(x, y): k = r(16) - (22 if (x * 5 + y * 3) % 7 < 2 else 0); return tuple(v + k for v in (112, 90, 58))
save(tile(thatch), 'block/thatch'); save(tile(top), 'block/thatch_top'); save(tile(end), 'block/thatch_end')
