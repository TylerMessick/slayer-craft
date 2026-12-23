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
def icon(n, draw, pal=(NAVY, DEEP, MID, SKY, PALE, FOAM)):
    S = 4; im = Image.new('RGBA', (24 * S, 24 * S), (0, 0, 0, 0)); d = ImageDraw.Draw(im); draw(d, S); im = im.resize((24, 24), Image.BOX)
    q = im.load()
    for y in range(24):
        for x in range(24):
            c = q[x, y]; q[x, y] = (0, 0, 0, 0) if c[3] < 110 else min(pal, key=lambda k: sum((k[i] - c[i]) ** 2 for i in range(3))) + (255,)
    save(im, 'gui/' + n)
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
for n, f in enumerate((i1, i2, i3, i4, i5), 1): icon('water_%d' % n, f)
lock = Image.new('RGBA', (24, 24), (0, 0, 0, 0)); d = ImageDraw.Draw(lock); d.rectangle([7, 11, 16, 18], fill=(92, 98, 116, 255)); d.arc([8, 5, 15, 15], 180, 360, fill=(92, 98, 116, 255), width=2); d.rectangle([11, 13, 12, 16], fill=(30, 34, 46, 255)); save(lock, 'gui/form_locked')

# ==================================================================== mist
SLATE, STEEL, HAZE, CLOUD, MILK = (58, 78, 88), (96, 124, 132), (150, 180, 184), (204, 224, 224), (244, 251, 250)
# ---- the veil a Mist cut leaves: same layout as the water body, but it frays instead of breaking. Tiles along u.
m = Image.new('RGBA', (64, 32)); p = m.load()
for x in range(64):
    a = 2 * math.pi * x / 64
    crest = 26.5 + 1.9 * math.sin(a * 3 + .6) + 1.2 * math.sin(a * 7)
    for y in range(32):
        t = y / 31; yy = y + 2.2 * math.sin(a * 2 + y * .22) + 1.1 * math.sin(a * 5 + y * .4 + 1)
        band = yy % 9.0
        c = lerp(HAZE, STEEL, max(0, 1 - abs(t - .36) * 2.8)); al = 40 + 175 * min(1, t * 1.7)
        if band < 1.6: c = CLOUD
        elif band < 2.6: c = lerp(HAZE, CLOUD, .5)
        elif 5.6 < band < 6.6: c = lerp(STEEL, SLATE, .55); al *= .82
        if y > crest - 5: c = lerp(c, CLOUD, .6)
        if y > crest - 1.8: c = MILK; al = 235
        if y > crest + 1.2: al = 150 if (x + y * 2) % 5 < 2 else 0
        if y > crest + 3.0: al = 0
        if t < .22 and (x * 5 + y * 3) % 7 < 7 * (1 - t / .22): al = 0
        p[x, y] = clamp(c) + (int(al),)
save(m, 'fx/mist')
# ---- four pixel clouds, 32x32 each: round lobes, flat undersides, a few stepped shades and a ragged rim
puffs = Image.new('RGBA', (128, 32), (0, 0, 0, 0)); p = puffs.load(); rs = random.Random(9)
for n in range(4):
    lobes = [(16 + rs.uniform(-8, 8), 17 + rs.uniform(-4, 3), rs.uniform(5.5, 8.5)) for _ in range(6)] + [(16, 16, 9.5)]
    for y in range(32):
        for x in range(32):
            d = max(1 - math.hypot(x + .5 - cx, (y + .5 - cy) * 1.15) / rad for cx, cy, rad in lobes)
            if y > 24: d -= (y - 24) * .10
            d += rs.uniform(-.035, .035)
            if d <= .02: continue
            step = min(4, int(d * 7)); light = max(0, min(1, (20 - y) / 14))
            p[n * 32 + x, y] = clamp(lerp(lerp(STEEL, HAZE, .55), MILK, .30 + .16 * step * .6 + light * .42)) + ((60, 118, 172, 214, 236)[step],)
save(puffs, 'fx/mist_puff')
# ---- a body made of mist (laid over the player mesh): soft bands, no features
b = Image.new('RGBA', (64, 64)); p = b.load()
for y in range(64):
    for x in range(64):
        k = .5 + .5 * math.sin(y * .55 + 1.6 * math.sin(x * .35)); p[x, y] = clamp(lerp(HAZE, MILK, round(k * 4) / 4)) + (int(150 + 70 * round(k * 3) / 3),)
save(b, 'fx/mist_body')
# ---- demon energy: four climbing wisps (16x32 each) and one tall soft glow, white so the game can tint it. 128x32
u = Image.new('RGBA', (128, 32), (0, 0, 0, 0)); p = u.load()
for n in range(4):
    for y in range(32):
        t = 1 - y / 31; mid = 7.5 + 2.6 * math.sin(t * 5.2 + n * 1.7) * t; half = (4.6 if n % 2 else 3.6) * (1 - t) ** .75 * min(1, .35 + (1 - abs(t - .12)) * .8)
        for x in range(16):
            d = 1 - abs(x - mid) / max(.4, half)
            if d <= 0 or half < .45: continue
            step = min(3, int(d * 4)); fork = (x * 3 + y * 5 + n) % 11 == 0 and t > .4
            if fork: continue
            p[n * 16 + x, y] = ((214, 226, 240, 255)[step],) * 3 + (int((70, 130, 200, 245)[step] * (1 - t * .45)),)
for y in range(32):
    for x in range(64):
        dx = (x - 31.5) / 32; dy = (y - 16.5) / 16; d = 1 - math.sqrt(dx * dx * 1.05 + dy * dy)
        if d > 0: p[64 + x, y] = (255, 255, 255, int(round(min(1, d * 1.5) * 6) / 6 * 200))
save(u, 'fx/aura')
# ---- icons
MP = (SLATE, STEEL, HAZE, CLOUD, MILK, (34, 48, 58))
def cloud(d, S, cx, cy, k, col):
    for ox, oy, rad in ((-3.4, .6, 2.6), (0, -1, 3.6), (3.6, .5, 2.8)): d.ellipse([(cx + (ox - rad) * k) * S, (cy + (oy - rad) * k) * S, (cx + (ox + rad) * k) * S, (cy + (oy + rad) * k) * S], fill=col)
    d.rectangle([(cx - 5.4 * k) * S, (cy + .6 * k) * S, (cx + 5.6 * k) * S, (cy + 3.2 * k) * S], fill=col)
def m1(d, S):
    cloud(d, S, 8, 17, 1.0, STEEL); cloud(d, S, 14, 19, .8, HAZE); d.polygon([(2 * S, 14.4 * S), (22.4 * S, 6 * S), (4 * S, 17 * S)], fill=MILK); d.line([(5 * S, 9 * S), (16 * S, 4.6 * S)], fill=HAZE, width=int(1.2 * S))
def m2(d, S):
    for k in range(8): y = 3 + k * 2.4; o = (k % 2) * 3; d.line([((2 + o) * S, (y + 1.6) * S), ((19 + o) * S, (y - 1) * S)], fill=(SLATE, STEEL, HAZE, CLOUD, MILK)[min(4, k // 2 + (k % 2))], width=int(1.7 * S))
def m3(d, S):
    for rad, a, c, w_ in ((10.4, 0, STEEL, 2.6), (7.6, 70, HAZE, 2.4), (4.6, 150, CLOUD, 2)): arc(d, S, 12, 12, rad, a, a + 250, w_, c)
    for a in (20, 110, 200, 290): x, y = 12 + 9.6 * math.cos(math.radians(a)), 12 + 9.6 * math.sin(math.radians(a)); d.ellipse([(x - 1.8) * S, (y - 1.8) * S, (x + 1.8) * S, (y + 1.8) * S], fill=MILK)
def m4(d, S):
    for k, c in ((0, STEEL), (3.4, HAZE), (6.8, CLOUD)): d.line([((1 + k * .5) * S, (18 - k) * S), ((13 + k) * S, (17 - k) * S)], fill=c, width=int(1.6 * S))
    arc(d, S, 10, 14, 11, 300, 60, 2.6, MILK); arc(d, S, 8.4, 14, 11, 310, 50, 1.4, HAZE)
def m5(d, S): cloud(d, S, 6, 9, .9, STEEL); cloud(d, S, 17, 10, .95, STEEL); cloud(d, S, 11, 14, 1.2, HAZE); cloud(d, S, 5, 19, 1.0, CLOUD); cloud(d, S, 17, 19.4, 1.15, MILK)
def m6(d, S):
    d.ellipse([5 * S, 2 * S, 19 * S, 16 * S], fill=CLOUD); d.ellipse([9.5 * S, .4 * S, 21 * S, 12.6 * S], fill=(0, 0, 0, 0))
    for x, y in ((5, 15), (10, 17.4), (15, 15.4), (20, 16.6)): d.line([(x * S, y * S), ((x - 2.4) * S, (y + 6) * S)], fill=(HAZE, MILK)[int(x) % 2], width=int(1.6 * S))
def m7(d, S):
    for x, c in ((5, SLATE), (19, SLATE), (12, STEEL)): d.ellipse([(x - 2) * S, 4.4 * S, (x + 2) * S, 8.6 * S], fill=c); d.polygon([((x - 3.2) * S, 20 * S), ((x - 1.8) * S, 8.6 * S), ((x + 1.8) * S, 8.6 * S), ((x + 3.2) * S, 20 * S)], fill=c)
    cloud(d, S, 6, 19, .9, HAZE); cloud(d, S, 17.5, 19.4, .95, CLOUD); d.line([(2 * S, 15.4 * S), (22 * S, 7 * S)], fill=MILK, width=int(1.7 * S))
for n, f in enumerate((m1, m2, m3, m4, m5, m6, m7), 1): icon('mist_%d' % n, f, MP)
# ==================================================================== flame
SOOT, WINE, BLOOD, BLAZE, AMBER, GOLD, HEART = (44, 14, 16), (104, 16, 20), (176, 30, 22), (228, 76, 22), (250, 142, 34), (255, 202, 84), (255, 240, 184)
fr_ = random.Random(33)
def lick(u, k, sharp):
    """0..1: one leaning tongue per unit of u*k, steep on the leading side."""
    f = (u * k) % 1.0; return (f / sharp if f < sharp else (1 - f) / (1 - sharp))
# ---- the fire a cut leaves: same layout as the water body. Hottest a little behind the edge, torn into tongues outside. Tiles along u.
m = Image.new('RGBA', (64, 32)); p = m.load()
for x in range(64):
    u = x / 64; tall = .55 * lick(u, 4, .72) + .30 * lick(u + .13, 7, .66) + .15 * lick(u + .4, 13, .6)
    crest = 17.5 + 13.5 * tall ** 1.25; a = 2 * math.pi * u
    for y in range(32):
        t = y / max(1, crest); wob = .05 * math.sin(a * 3 + y * .5) + .03 * math.sin(a * 7 - y * .9)
        if y > crest: p[x, y] = (0, 0, 0, 0); continue
        q = t + wob; heat = 1 - abs(q - .52) / .52                      # 1 at the core line
        streak = ((y * 1.0 + 3.2 * math.sin(a * 2 + y * .18)) % 6.0)
        if streak < 1.0: heat += .14
        elif 3.2 < streak < 4.2: heat -= .15
        c = HEART if heat > .90 else GOLD if heat > .72 else AMBER if heat > .52 else BLAZE if heat > .32 else BLOOD if heat > .14 else WINE
        al = 255 if t > .30 else 255 * (t / .30) ** 1.1
        if t < .22 and (x * 5 + y * 3) % 7 < 3: al *= .3
        p[x, y] = c + (int(al),)
save(m, 'fx/flame')
# ---- loose fire: four ages across (full tongue, forked, breaking up, last scraps), two shapes down. 32x32 each
f_ = Image.new('RGBA', (128, 64), (0, 0, 0, 0)); p = f_.load()
for v in range(2):
    for n in range(4):
        tips = [((16, 2), 9.5, 0), ((9, 9), 5.5, 1.2), ((23, 11), 5.0, 2.1)] if v == 0 else [((13, 4), 9.0, .6), ((22, 7), 6.0, 1.9), ((7, 14), 4.5, 2.6)]
        cut = (0, .08, .26, .46)[n]
        for y in range(32):
            for x in range(32):
                best = 0
                for (tx, ty), wide_, ph in tips:
                    ty2 = ty + n * 2.5; h = (31 - y) / max(1, 31 - ty2)                                # 0 at the foot, 1 at the tip
                    if h > 1: continue
                    cx_ = 16 + (tx - 16) * h ** .8 + 1.7 * math.sin(h * 5 + ph) * h; half = wide_ * (1 - h) ** .62 * min(1, .34 + (h / .17) ** .6 * .66) * (1 - .12 * n)
                    if half > .5: best = max(best, (1 - abs(x + .5 - cx_) / half) * (1.05 - h * .55) * min(1, .42 + h * 3.2))
                hole = .5 + .5 * math.sin(x * .9 + n * 2 + v) * math.sin(y * .7 + n * 1.3)
                best -= cut * hole * 1.5
                if best <= .03: continue
                best *= (1, .92, .74, .52)[n]
                c = HEART if best > .74 else GOLD if best > .56 else AMBER if best > .38 else BLAZE if best > .20 else BLOOD if best > .09 else WINE
                p[n * 32 + x, v * 32 + y] = c + (255 if best > .09 else 200,)
save(f_, 'fx/flame_puff')
# ---- burnt ground: soot with cracks that still glow (left half) and soot alone (right half). 64x32
g_ = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); p = g_.load(); cr = [[0] * 32 for _ in range(32)]
for k in range(9):
    a = k * .7 + fr_.random() * .5; x, y = 16.0, 16.0
    for _ in range(fr_.randint(9, 14)):
        a += fr_.uniform(-.55, .55); x += math.cos(a); y += math.sin(a)
        if 0 <= int(x) < 32 and 0 <= int(y) < 32: cr[int(y)][int(x)] = 1
for y in range(32):
    for x in range(32):
        d = math.hypot(x - 15.5, y - 15.5) / 16 + fr_.uniform(-.07, .07)
        if d > 1: continue
        al = min(1, (1 - d) * 2.2); v = fr_.randint(-5, 5); base = clamp((26 + v, 19 + v, 20 + v))
        p[32 + x, y] = base + (int(205 * al),)
        near_ = any(cr[yy][xx] for yy in range(max(0, y - 1), min(32, y + 2)) for xx in range(max(0, x - 1), min(32, x + 2)))
        p[x, y] = ((GOLD if d < .35 else AMBER if d < .6 else BLAZE) + (255,)) if cr[y][x] else ((WINE + (int(190 * al),)) if near_ else (0, 0, 0, 0))
save(g_, 'fx/scorch')
# ---- the tiger's hide: fire that lies like fur. 128x32: flank, belly, stripe, plain white for eyes and teeth
t_ = Image.new('RGBA', (128, 32)); p = t_.load()
for y in range(32):
    for x in range(32):
        w_ = math.sin(y * .55 + 1.8 * math.sin(x * .39)) + .7 * math.sin(x * .95 - y * .33) + .5 * math.sin(x * 2.1 + y * 1.3) + fr_.uniform(-.35, .35) + (6 - y) * .05
        p[x, y] = (GOLD if w_ > 1.35 else AMBER if w_ > .55 else (240, 104, 26) if w_ > -.35 else BLAZE if w_ > -1.1 else BLOOD) + (255,)
        w2 = math.sin(y * .7 + 1.2 * math.sin(x * .5)) + .6 * math.sin(x * 1.3 + y * .4) + fr_.uniform(-.3, .3)
        p[32 + x, y] = (HEART if w2 > .3 else GOLD if w2 > -.8 else AMBER) + (255,)
        w3 = math.sin(y * .8 + x * .3) + fr_.uniform(-.4, .4); p[64 + x, y] = (SOOT if w3 > -.6 else (70, 18, 16) if w3 > -1.05 else WINE) + (255,)
        p[96 + x, y] = (255, 255, 255, 255)
save(t_, 'fx/tiger')
# ---- icons
FP = (SOOT, WINE, BLOOD, BLAZE, AMBER, GOLD, HEART)
def tongue(d, S, x, y, w_, h, lean, cols):
    for k, c in enumerate(cols):
        q = 1 - k * .27; d.polygon([((x - w_ * q) * S, y * S), ((x - w_ * q * .75) * S, (y - h * q * .45) * S), ((x + lean * q) * S, (y - h * q) * S), ((x + w_ * q * .7) * S, (y - h * q * .4) * S), ((x + w_ * q) * S, y * S)], fill=c)
def f1(d, S):
    for x, h in ((5, 7), (10, 10), (15, 8), (19.5, 6)): tongue(d, S, x, 15, 3.4, h, 2.2, (BLOOD, BLAZE, AMBER))
    d.polygon([(1 * S, 17.6 * S), (23 * S, 12.6 * S), (23 * S, 14.4 * S), (2 * S, 20 * S)], fill=HEART); d.line([(3 * S, 21.4 * S), (18 * S, 18.6 * S)], fill=BLAZE, width=int(1.3 * S))
def f2(d, S):
    for k, (w_, c) in enumerate(((7, WINE), (5.2, BLAZE), (3, AMBER), (1.4, HEART))): arc(d, S, 3.5, 11.5, 12.5 - k * .5, 285, 75, w_, c)
    for a in (300, 335, 10, 45): x, y = 3.5 + 13.4 * math.cos(math.radians(a)), 11.5 + 13.4 * math.sin(math.radians(a)); tongue(d, S, x + 2, y + 1.5, 2.2, 6, 1.6, (BLOOD, AMBER))
def f3(d, S):
    d.polygon([(9.5 * S, 1 * S), (14.5 * S, 1 * S), (13 * S, 19 * S), (11 * S, 19 * S)], fill=AMBER); d.polygon([(11.2 * S, 1 * S), (12.8 * S, 1 * S), (12.2 * S, 20 * S), (11.8 * S, 20 * S)], fill=HEART)
    for x, h, l in ((4, 9, -2), (8, 7, -1), (16, 7, 1), (20, 9, 2)): tongue(d, S, x, 22, 3, h, l, (WINE, BLAZE, GOLD))
    d.line([(1 * S, 22 * S), (23 * S, 22 * S)], fill=SOOT, width=int(1.6 * S))
def f4(d, S):
    for k in range(3):                                                  # three curls chasing each other round the blade
        a0 = k * 120 + 20
        for w_, c, dr in ((4.6, BLOOD, 0), (3.0, BLAZE, -.3), (1.6, GOLD, -.7)):
            for j in range(20): a, rad = math.radians(a0 + j * 6), 5.2 + j * .26 + dr; x, y, q = 12 + rad * math.cos(a), 12 + rad * math.sin(a), w_ * (1 - j / 20) ** .7 / 2 + .25; d.ellipse([(x - q) * S, (y - q) * S, (x + q) * S, (y + q) * S], fill=c)
    d.line([(7.4 * S, 15.4 * S), (16.6 * S, 8.6 * S)], fill=HEART, width=int(1.7 * S))
def f5(d, S):
    d.polygon([(3 * S, 9 * S), (4 * S, 2.4 * S), (9 * S, 5 * S), (15 * S, 5 * S), (20 * S, 2.4 * S), (21 * S, 9 * S), (20 * S, 16 * S), (15 * S, 21.6 * S), (9 * S, 21.6 * S), (4 * S, 16 * S)], fill=BLAZE)
    d.polygon([(8 * S, 13.4 * S), (16 * S, 13.4 * S), (15 * S, 20.6 * S), (9 * S, 20.6 * S)], fill=GOLD); d.rectangle([9.6 * S, 16.6 * S, 14.4 * S, 19.4 * S], fill=WINE)
    for x in (9.6, 13.2): d.polygon([(x * S, 16.4 * S), ((x + 1.2) * S, 16.4 * S), ((x + .6) * S, 19 * S)], fill=HEART)
    for x, k in ((6.4, 1), (17.6, -1)): d.polygon([((x - 1.8) * S, (10 - k * .7) * S), ((x + 1.8) * S, (10 + k * .7) * S), (x * S, 12.4 * S)], fill=HEART)
    for a, b in (((12, 5), (12, 9)), ((9.4, 5.4), (10, 8.4)), ((14.6, 5.4), (14, 8.4)), ((3.6, 12), (6.4, 13.4)), ((20.4, 12), (17.6, 13.4)), ((4.6, 16), (7, 16.2)), ((19.4, 16), (17, 16.2))): d.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=SOOT, width=int(1.2 * S))
def f6(d, S):
    for k in range(5): arc(d, S, 4 + k * 4.2, 15 - k * 1.5, 3.4 + k * .75, 0, 360, 1.5, (WINE, BLOOD, BLAZE, AMBER, GOLD)[k])
    d.polygon([(1 * S, 17 * S), (23 * S, 6.4 * S), (23 * S, 9.4 * S), (2 * S, 19 * S)], fill=HEART); d.line([(1 * S, 22 * S), (22 * S, 19 * S)], fill=SOOT, width=int(2 * S)); d.line([(3 * S, 21.4 * S), (18 * S, 19.4 * S)], fill=AMBER, width=int(.9 * S))
for n, f in enumerate((f1, f2, f3, f4, f5, f6), 1): icon('flame_%d' % n, f, FP)
# ==================================================================== thunder
NIGHT, UMBER, OCHRE, YOLK, LEMON, CREAM, WHITE_ = (38, 30, 58), (110, 66, 20), (186, 124, 24), (240, 186, 40), (255, 226, 106), (255, 246, 196), (255, 255, 250)
tr_ = random.Random(71)
# ---- what the blade leaves: thin sheets of light with white forks running through them. Same layout as the water body, tiles along u
t2 = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); p = t2.load()
def saw(x, k, ph): v = (x * k / 64 + ph) % 1; return abs(v * 2 - 1)
for x in range(64):
    edge = 25 + 4.2 * saw(x, 5, .1) + 2.6 * saw(x, 11, .4) - 1.5
    core = 19 + 5.0 * saw(x, 4, .3) - 2.5 * saw(x, 8, .1)
    for y in range(32):
        if y > edge: continue
        q = y / edge; al = 0 if q < .10 else min(1, (q - .10) * 1.5)
        gap = saw(x + y * 1.7, 9, .2)
        c = OCHRE if q < .34 else YOLK if q < .62 else LEMON
        if gap < .20 and q < .8: al *= .35
        if abs(y - core) < 1.0 or abs(y - (core - 8 + 3 * saw(x, 6, .7))) < .55: c, al = WHITE_, 1
        elif abs(y - core) < 2.2: c, al = CREAM, max(al, .9)
        elif edge - y < 1.4: c, al = CREAM, 1
        p[x, y] = c + (int(255 * al),)
save(t2, 'fx/thunder')
# ---- a figure of light, for the place he was standing in: horizontal scan of the body, brighter at the edges of each strip
b2 = Image.new('RGBA', (64, 64)); p = b2.load()
for y in range(64):
    for x in range(64):
        v = .55 + .45 * saw(x * 2 + y * 3, 7, .3) - (.25 if (y * 5 + x) % 11 < 2 else 0)
        p[x, y] = clamp(lerp(OCHRE, CREAM, max(0, v))) + (int(150 + 90 * max(0, v)),)
save(b2, 'fx/thunder_body')
# ---- icons
TP = (NIGHT, UMBER, OCHRE, YOLK, LEMON, CREAM, WHITE_)
def zig(d, S, pts, w_, cols=(OCHRE, YOLK, WHITE_)):
    for k, c in enumerate(cols): d.line([(x * S, y * S) for x, y in pts], fill=c, width=max(1, int(w_ * (1 - k * .34) * S)), joint='curve')
def t1(d, S):
    for y, x, w_ in ((6, 9, 1.2), (10, 5, 1.4), (18, 7, 1.2)): d.line([(1 * S, y * S), (x * S, y * S)], fill=OCHRE, width=int(w_ * S))
    zig(d, S, [(2, 15.5), (8, 12.5), (9.5, 15), (15, 10.6), (16.2, 13.2), (22.6, 8.4)], 4.6); d.polygon([(22.8 * S, 8 * S), (17.4 * S, 8.2 * S), (20.4 * S, 12.4 * S)], fill=WHITE_)
def t2_(d, S):
    for k in range(5):
        a = math.radians(-90 + k * 72); b = a + .42; zig(d, S, [(12 + 3 * math.cos(a), 12 + 3 * math.sin(a)), (12 + 7 * math.cos(b), 12 + 7 * math.sin(b)), (12 + 11 * math.cos(a), 12 + 11 * math.sin(a))], 3.0)
    d.ellipse([(9.8 * S), (9.8 * S), (14.2 * S), (14.2 * S)], fill=WHITE_)
def t3(d, S):
    pts = []
    for k in range(17): a = math.radians(k * 24 - 60); q = 10.4 if k % 2 else 7.6; pts.append((12 + q * math.cos(a), 12 + q * math.sin(a)))
    zig(d, S, pts, 3.0); d.ellipse([10 * S, 10 * S, 14 * S, 14 * S], fill=UMBER); d.ellipse([11 * S, 11 * S, 13 * S, 13 * S], fill=LEMON)
def t4(d, S):
    d.line([(1 * S, 21.4 * S), (23 * S, 21.4 * S)], fill=UMBER, width=int(1.6 * S))
    for x, h, w_ in ((5, 9, 2.0), (12, 4, 2.6), (19, 1, 3.4)): zig(d, S, [(x + 1.5, h), (x - 1, h + (20 - h) * .42), (x + 1.4, h + (20 - h) * .5), (x - .6, 20.6)], w_); d.ellipse([(x - 2.4) * S, 19.6 * S, (x + 2) * S, 22 * S], fill=LEMON)
def t5(d, S):
    zig(d, S, [(6, 22), (10.6, 15.6), (8.6, 13.4), (14.6, 8.2), (12.2, 6.4), (18.4, 1)], 5.0); arc(d, S, 9, 14, 9.4, 40, 118, 1.6, OCHRE)
    for a, b in (((15, 9), (20, 11)), ((9.4, 13.6), (4, 11))): d.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=LEMON, width=int(1.2 * S))
def t6(d, S):
    for k, (x, y, w_, c) in enumerate(((5, 5, 9, NIGHT), (12, 3.6, 11, (62, 52, 88)), (17, 5.4, 9, NIGHT))): d.ellipse([(x - w_ / 2) * S, (y - 3) * S, (x + w_ / 2) * S, (y + 3) * S], fill=NIGHT)
    for x, e in ((4, 2), (9, 8), (15, 15.6), (20, 22)): zig(d, S, [(x, 6), (x - 1 + (e - x) * .3, 12), (x + 1.2 + (e - x) * .5, 13), (e, 21.6)], 2.6)
    d.line([(1 * S, 22.4 * S), (23 * S, 22.4 * S)], fill=LEMON, width=int(1.4 * S))
for n, f in enumerate((t1, t2_, t3, t4, t5, t6), 1): icon('thunder_%d' % n, f, TP)
# ==================================================================== insect
INK_, PLUM, VIO, LILAC, ROSE, MILKY, TEAL = (30, 20, 46), (74, 42, 112), (132, 84, 188), (190, 146, 232), (236, 196, 246), (252, 244, 255), (86, 190, 190)
# ---- what the point leaves: gauze, thin and nearly not there, with veins like a wing
gz = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); p = gz.load()
for x in range(64):
    e_ = 24 + 3 * math.sin(x * math.pi / 16) + 1.5 * math.sin(x * math.pi / 8 + 1)
    for y in range(32):
        if y > e_: continue
        q = y / e_; al = max(0, q - .18) * .75; c = PLUM if q < .4 else VIO if q < .7 else LILAC
        if (x + int(q * 9)) % 16 == 0 or (x - int(q * 13)) % 21 == 0: c, al = ROSE, al + .35
        if e_ - y < 1.3: c, al = MILKY, 1
        elif e_ - y < 3 : c, al = ROSE, .85
        p[x, y] = c + (int(255 * min(1, al)),)
save(gz, 'fx/insect')
# ---- wings, 32 x 32 a side. Left half: butterfly (upper and lower wing in one); right half: dragonfly, long and clear. The body is at x = 0
wg = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); p = wg.load()
for x in range(32):
    for y in range(32):
        up = ((x - 15) / 15.5) ** 2 + ((y - 10 + x * .10) / (9.5 - (0 if x > 9 else (9 - x) * .75))) ** 2; lo = ((x - 9) / 10.5) ** 2 + ((y - 22 - x * .12) / (7.5 - (0 if x > 5 else (5 - x) * .9))) ** 2
        k = min(up, lo)
        if k > 1: continue
        a_ = math.atan2(y - 15, x + 1); vein = abs(((a_ * 5.2) % 1) - .5) > .42
        c = INK_ if k > .80 else PLUM if vein else lerp(LILAC, VIO, min(1, k * 1.2)) if up <= lo else lerp(TEAL, VIO, min(1, k * 1.1))
        if .80 < k < .93 and (x * 3 + y * 5) % 7 == 0: c = MILKY
        p[x, y] = clamp(c) + (245 if k > .8 else 225,)
for x in range(32):
    for y in range(32):
        k = min(((x - 16) / 16) ** 2 + ((y - 9 + x * .16) / (4.6 - max(0, 6 - x) * .55)) ** 2, ((x - 14) / 14.5) ** 2 + ((y - 21 - x * .16) / (5.0 - max(0, 5 - x) * .6)) ** 2)
        if k > 1: continue
        net = (x + y) % 5 == 0 or (x - y) % 7 == 0; tip = x > 25 and k > .5
        p[32 + x, y] = clamp(PLUM if tip else ROSE if k > .78 else LILAC if net else (206, 226, 240)) + (235 if k > .78 or tip else 170 if net else 88,)
save(wg, 'fx/wings')
IP = (INK_, PLUM, VIO, LILAC, ROSE, MILKY, TEAL)
def thorn(d, S, a, b, w_, c=LILAC, core=MILKY):
    dx, dy = b[0] - a[0], b[1] - a[1]; l = math.hypot(dx, dy); nx, ny = -dy / l * w_, dx / l * w_; m = (a[0] + dx * .3, a[1] + dy * .3)
    d.polygon([(a[0] * S, a[1] * S), ((m[0] + nx) * S, (m[1] + ny) * S), (b[0] * S, b[1] * S), ((m[0] - nx) * S, (m[1] - ny) * S)], fill=c); d.line([(m[0] * S, m[1] * S), (b[0] * S, b[1] * S)], fill=core, width=int(.9 * S))
def n1(d, S):
    for s_ in (-1, 1):
        d.polygon([((12 + s_ * x) * S, y * S) for x, y in ((.8, 11), (4, 3.4), (9.6, 2.2), (10.6, 6.4), (7.6, 11.4), (1, 12.4))], fill=INK_); d.polygon([((12 + s_ * x) * S, y * S) for x, y in ((1.6, 10.6), (4.6, 4.8), (8.8, 3.6), (9.2, 6.4), (6.8, 10.2), (1.6, 11.4))], fill=VIO)
        d.polygon([((12 + s_ * x) * S, y * S) for x, y in ((.8, 13), (6.6, 12.8), (8.2, 16.8), (5, 21.4), (2, 17))], fill=INK_); d.polygon([((12 + s_ * x) * S, y * S) for x, y in ((1.6, 13.8), (6, 14), (7, 16.8), (4.8, 19.8), (2.6, 16.4))], fill=TEAL)
        d.ellipse([(12 + s_ * 7 - 1) * S, 5 * S, (12 + s_ * 7 + 1) * S, 7 * S], fill=MILKY)
    thorn(d, S, (12, 5), (12, 22.4), 1.2, ROSE)
def n2(d, S):
    for k, a_ in enumerate((-.42, .42)): d.ellipse([(5.4 - 4) * S, (6.5 + (k * 9) - 1.6) * S, (5.4 + 5.5) * S, (6.5 + k * 9 + 3.2) * S], fill=PLUM)
    thorn(d, S, (1.4, 12.2), (23, 12.2), 3.2, VIO); thorn(d, S, (5, 12.2), (23, 12.2), 1.6, ROSE)
def n3(d, S):
    pts = [(12 + 9.4 * math.sin(math.radians(a_)), 12 - 9.4 * math.cos(math.radians(a_))) for a_ in range(0, 360, 60)]
    d.polygon([(x * S, y * S) for x, y in pts], outline=VIO, width=int(1.7 * S))
    for x, y in pts: d.line([(12 * S, 12 * S), (x * S, y * S)], fill=PLUM, width=int(1.2 * S))
    for x, y in pts: d.ellipse([(x - 2.2) * S, (y - 2.2) * S, (x + 2.2) * S, (y + 2.2) * S], fill=ROSE); d.ellipse([(x - 1) * S, (y - 1) * S, (x + 1) * S, (y + 1) * S], fill=MILKY)
    d.ellipse([10 * S, 10 * S, 14 * S, 14 * S], fill=TEAL)
def n4(d, S):
    pts = [(2, 21), (8.5, 17.4), (4.6, 13), (13, 11), (10, 6.6), (18, 3)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        for k in range(1, 4): t_ = k / 4; x, y = x0 + (x1 - x0) * t_, y0 + (y1 - y0) * t_; dx, dy = x1 - x0, y1 - y0; l = math.hypot(dx, dy); d.line([((x + dy / l * 2.8) * S, (y - dx / l * 2.8) * S), ((x - dy / l * 2.8) * S, (y + dx / l * 2.8) * S)], fill=LILAC, width=int(.8 * S))
    d.line([(x * S, y * S) for x, y in pts], fill=PLUM, width=int(3 * S), joint='curve'); d.line([(x * S, y * S) for x, y in pts], fill=VIO, width=int(1.4 * S), joint='curve'); thorn(d, S, (15.6, 5.6), (22.6, .8), 1.8, ROSE)
for n, f in enumerate((n1, n2, n3, n4), 1): icon('insect_%d' % n, f, IP)
# ==================================================================== serpent
BOG, MOSS, JADE, SAGE, IVORY, BONE, AMBER = (16, 30, 26), (36, 70, 52), (74, 128, 88), (142, 190, 134), (220, 232, 196), (250, 252, 234), (236, 176, 52)
# ---- what the blade leaves: a strip of scales, pale along the edge
sc = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); p = sc.load()
for x in range(64):
    e_ = 26 + 2.2 * math.sin(x * math.pi / 16)
    for y in range(32):
        if y > e_: continue
        q = y / e_; al = max(0, min(1, (q - .12) * 1.5)); row = y // 4; u = (x + (row % 2) * 4) % 8; v = y % 4
        rim = v == 3 and 1 < u < 6 or v == 2 and u in (1, 6) or v < 2 and u in (0, 7)
        c = lerp(MOSS, JADE, min(1, q * 1.4)) if not rim else lerp(BOG, MOSS, q)
        if not rim and v == 1 and u in (3, 4): c = SAGE
        if q > .72: c = lerp(c, IVORY, (q - .72) * 2.6)
        if e_ - y < 1.4: c = BONE
        p[x, y] = clamp(c) + (int(255 * al),)
save(sc, 'fx/serpent')
# ---- a snake's hide, 64 long, 32 round: pale belly at both ends of v, dark back in the middle with a row of diamonds
hd = Image.new('RGBA', (64, 32)); p = hd.load()
for x in range(64):
    for y in range(32):
        b_ = abs(y - 15.5) / 15.5; row = y // 2; u = (x + (row % 2) * 2) % 4
        c = lerp(JADE, MOSS, max(0, 1 - b_ * 2.2)); dm = abs((x % 16) - 7.5) / 7.5 + abs(y - 15.5) / 9
        if dm < 1: c = BOG if dm > .74 else lerp(SAGE, JADE, dm)
        if b_ > .66: c = lerp(IVORY, SAGE, (1 - b_) * 1.6) if x % 4 else SAGE
        if u == 0 and b_ < .66: c = tuple(v * .80 for v in c)
        p[x, y] = clamp(tuple(v + r(5) for v in c)) + (255,)
save(hd, 'fx/snake')
SP = (BOG, MOSS, JADE, SAGE, IVORY, BONE, AMBER)
def snake(d, S, pts, w_, head=None, tail=.35):
    n = len(pts)
    for col, k in ((BOG, 1.0), (JADE, .74), (SAGE, .30)):
        for i in range(n - 1): t_ = i / (n - 1); ww = w_ * (tail + (1 - tail) * min(1, t_ * 1.7)) * k; d.line([(pts[i][0] * S, pts[i][1] * S), (pts[i + 1][0] * S, pts[i + 1][1] * S)], fill=col, width=max(1, int(ww * S))); d.ellipse([(pts[i + 1][0] - ww / 2) * S, (pts[i + 1][1] - ww / 2) * S, (pts[i + 1][0] + ww / 2) * S, (pts[i + 1][1] + ww / 2) * S], fill=col)
    x, y = pts[-1]; px, py = pts[-4 if n > 4 else 0]; l = math.hypot(x - px, y - py); dx, dy = (x - px) / l, (y - py) / l; w2 = w_ * .82
    P = lambda a, b: ((x + dx * a - dy * b) * S, (y + dy * a + dx * b) * S)
    d.polygon([P(-w2 * .5, -w2 * .55), P(w2 * .3, -w2 * .75), P(w2 * 1.35, -w2 * .22), P(w2 * 1.35, w2 * .22), P(w2 * .3, w2 * .75), P(-w2 * .5, w2 * .55)], fill=BOG); d.polygon([P(-w2 * .3, -w2 * .32), P(w2 * .3, -w2 * .48), P(w2 * 1.1, -w2 * .08), P(w2 * 1.1, w2 * .08), P(w2 * .3, w2 * .48), P(-w2 * .3, w2 * .32)], fill=SAGE)
    for s_ in (-1, 1): e_ = P(w2 * .42, s_ * w2 * .36); d.ellipse([e_[0] - .7 * S, e_[1] - .7 * S, e_[0] + .7 * S, e_[1] + .7 * S], fill=AMBER)
def r1(d, S): d.line([(2 * S, 19.6 * S), (22.4 * S, 15 * S)], fill=IVORY, width=int(1.6 * S)); snake(d, S, [(2 + i * .85, 9.6 + 4.6 * math.sin(i * .62)) for i in range(21)], 4.0)
def r2(d, S):
    snake(d, S, [(13 - 9.0 * math.cos(a_ * .1) , 13 - 8.6 * math.sin(a_ * .1)) for a_ in range(-14, 26)], 3.8)
    for x in (15.2, 20.4): d.polygon([((x - 1.5) * S, 12.4 * S), ((x + 1.5) * S, 12.4 * S), ((x + .5) * S, 22.4 * S)], fill=BONE)
def r3(d, S):
    d.rectangle([9.6 * S, 2 * S, 14.4 * S, 22 * S], fill=MOSS)
    for k in range(4): d.arc([(3 + k * .4) * S, (2.4 + k * 4.4) * S, (21 - k * .4) * S, (8.6 + k * 4.4) * S], -14, 194, fill=BOG, width=int(3.6 * S)); d.arc([(3.5 + k * .4) * S, (2.8 + k * 4.4) * S, (20.5 - k * .4) * S, (8.2 + k * 4.4) * S], -8, 188, fill=SAGE if k % 2 else JADE, width=int(2.0 * S))
    snake(d, S, [(18.6, 4.8), (17.6, 3.4), (15.4, 2.8), (13.4, 3.2), (11.6, 4.2)], 3.4, tail=.9)
def r4(d, S):
    snake(d, S, [(12, 22), (11.6, 18), (9.4, 14.6), (6.4, 12), (5, 8.6), (6.6, 5)], 3.8, tail=.9); snake(d, S, [(12, 22), (12.4, 18), (14.6, 14.6), (17.6, 12), (19, 8.6), (17.4, 5)], 3.8, tail=.9)
def r5(d, S):
    for x, y in ((6, 6.4), (17.4, 9.6), (6.6, 17)): d.rectangle([(x - 1.5) * S, (y - 2.6) * S, (x + 1.5) * S, (y + 2.6) * S], fill=MOSS); d.rectangle([(x - .7) * S, (y - 1.6) * S, (x + .7) * S, (y + 1) * S], fill=BOG)
    snake(d, S, [(12 + 9.6 * math.cos(t_ * .235), 2 + t_ * .74) for t_ in range(28)], 3.4)
for n, f in enumerate((r1, r2, r3, r4, r5), 1): icon('serpent_%d' % n, f, SP)
# ==================================================================== dojo compasses: one dial for each breathing, thirty-two needles for all of them
DI = os.path.join(A, 'textures/item/dojo'); os.makedirs(DI, exist_ok=True)
def hexc(h): return (h >> 16 & 255, h >> 8 & 255, h & 255)
SIGN = {   # six by six, burnt into the lid: a drop, a cloud, a flame, a bolt, a butterfly, a coil
    'water': ('..11..', '..11..', '.1111.', '111111', '111111', '.1111.'), 'mist': ('..11..', '.1111.', '111111', '......', '.11111', '1111..'), 'flame': ('..1...', '..11..', '.1111.', '11.111', '11..11', '.1111.'),
    'thunder': ('...11.', '..11..', '.1111.', '...11.', '..11..', '.11...'), 'insect': ('11..11', '111111', '.1111.', '..11..', '.1111.', '11..11'), 'serpent': ('.1111.', '11..11', '.111..', '...11.', '11..11', '.1111.')}
HUE = {'water': (0x2F6FD0, 0x8CC8F5), 'mist': (0x9CC4C4, 0xE4F4F4), 'flame': (0xD8481E, 0xFFB866), 'thunder': (0xE2AE22, 0xFFE88A), 'insect': (0x8A5FC8, 0xDDBEFA), 'serpent': (0x4E8A5C, 0xC6E4A8)}
for nm, sg in SIGN.items():
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); p = im.load(); wrap, light = map(hexc, HUE[nm])
    for x in range(32):
        for y in range(32):
            q = math.hypot(x - 15.5, y - 16.5)
            if q > 14.6: continue
            if q > 13.4: c = (34, 26, 24)
            elif q > 11.2: c = lerp((196, 154, 84), (122, 86, 42), max(0, min(1, (x + y - 18) / 28))); c = (244, 214, 140) if q > 12.6 and x + y < 26 else c
            elif q > 10.2: c = (58, 42, 30)
            else: c = lerp((240, 232, 212), (214, 200, 172), min(1, (x + y) / 52)); c = tuple(v - 8 * ((x * 5 + y * 3) % 7 == 0) for v in c)
            p[x, y] = clamp(c) + (255,)
    for a_ in range(0, 360, 45): x, y = int(round(15.5 + 8.6 * math.cos(math.radians(a_)))), int(round(16.5 + 8.6 * math.sin(math.radians(a_)))); p[x, y] = (96, 74, 56, 255)
    # the sign, large and in the color of the breathing, with a cord of the same color through the ring
    for yy, row in enumerate(sg):
        for xx, ch in enumerate(row):
            if ch == '1':
                for a_ in (0, 1):
                    for b_ in (0, 1): p[10 + xx * 2 + a_, 11 + yy * 2 + b_] = clamp(lerp(light, wrap, .35 + .65 * yy / 5)) + (255,)
    for x, y in ((14, 1), (15, 0), (16, 0), (17, 1), (14, 2), (17, 2), (13, 3), (18, 3)): p[x, y] = wrap + (255,)
    for x, y in ((18, 1), (19, 2), (20, 3), (20, 4), (21, 5), (21, 6)): p[x, y] = clamp(lerp(wrap, light, .4)) + (255,)
    im.save(os.path.join(DI, nm + '.png'))
for k in range(32):
    S_ = 8; im = Image.new('RGBA', (32 * S_, 32 * S_), (0, 0, 0, 0)); d = ImageDraw.Draw(im); a_ = math.radians(k * 11.25 + 90); dx, dy = math.cos(a_), math.sin(a_); c_ = (16 * S_, 17 * S_)      # frame 0 points down, like the compass everyone knows
    P = lambda f_, s_: (c_[0] + (dx * f_ - dy * s_) * S_, c_[1] + (dy * f_ + dx * s_) * S_)
    d.polygon([P(9.6, 0), P(1, 2.0), P(-6.6, 0), P(1, -2.0)], fill=(28, 20, 24, 255)); d.polygon([P(8.6, 0), P(1, 1.1), P(0, 0), P(1, -1.1)], fill=(214, 44, 36, 255)); d.polygon([P(-5.6, 0), P(0, .9), P(0, -.9)], fill=(236, 232, 224, 255)); d.ellipse([c_[0] - 1.2 * S_, c_[1] - 1.2 * S_, c_[0] + 1.2 * S_, c_[1] + 1.2 * S_], fill=(246, 214, 130, 255))
    im = im.resize((32, 32), Image.LANCZOS); q = im.load()
    for x in range(32):
        for y in range(32): v = q[x, y]; q[x, y] = v[:3] + (255,) if v[3] > 110 else (0, 0, 0, 0)
    im.save(os.path.join(DI, 'needle_%02d.png' % k))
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
