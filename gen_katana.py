"""
3D katana for Slayer Craft, built from Minecraft model cuboids (so it renders natively in game).
Outputs: textures, item model JSONs, a data file for the viewer, and KatanaAnims.java (shared keyframes).
Model space: 1 unit = 1/16 block, blade along +Y, grip axis at x=8, z=8.
"""
import base64, io, json, math, os, random, sys
import numpy as np
from PIL import Image

ROOT = sys.argv[1]            # src/main/resources
JAVA_OUT = sys.argv[2]        # path of KatanaAnims.java
VIEWER_OUT = sys.argv[3]      # katana_viewer.json
A = f"{ROOT}/assets/slayercraft"
TEXDIR = f"{A}/textures/item/katana"
os.makedirs(TEXDIR, exist_ok=True)
os.makedirs(f"{A}/models/item", exist_ok=True)
random.seed(7)

# ============================================================== textures
def save(name, im):
    im.save(f"{TEXDIR}/{name}.png")

def noise_tex(w, h, base, var, alpha=255, fn=None):
    im = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            v = base + random.randint(-var, var)
            if fn:
                v = fn(x, y, v)
            v = max(0, min(255, int(v)))
            im.putpixel((x, y), (v, v, v, alpha))
    return im

# blade steel: light grey with folded-steel grain (hada), tinted by the style color
def black(w, h, base, var, tint=(0, 0, 4), fn=None):
    im = noise_tex(w, h, base, var, fn=fn)
    px = im.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            px[x, y] = (min(255, r + tint[0]), min(255, g + tint[1]), min(255, b + tint[2]), a)
    return im

# Nichirin steel is always black: folded-steel grain in near-black with a cool sheen
save("steel", black(16, 16, 30, 4, fn=lambda x, y, v: v + 6 * math.sin((x * 0.9 + y * 0.35))))
# shinogi ridge: a little darker so the bevel reads
save("ridge", black(16, 16, 52, 4, tint=(0, 2, 8)))
# hamon band: very light, tinted -> pale version of the style color
save("hamon", black(16, 16, 70, 5, tint=(0, 3, 10), fn=lambda x, y, v: v + 8 * math.sin(y * 1.3)))
# cutting edge: bright polished steel, never tinted
edge = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        v = 150 + int(14 * math.sin(y * 0.8)) + random.randint(-4, 4)
        edge.putpixel((x, y), (v, v + 4, v + 12, 255))
save("edge", edge)
# tsuba / fittings metal (tinted by guard color)
save("metal", noise_tex(16, 16, 200, 10, fn=lambda x, y, v: v + (30 if x in (0, 15) or y in (0, 15) else 0)))
# gold: habaki, menuki, seppa
gold = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        t = (x + y) / 30
        r, g, b = 236 - 50 * t, 190 - 50 * t, 70 - 30 * t
        k = random.randint(-8, 8)
        gold.putpixel((x, y), (int(r + k), int(g + k), int(max(0, b + k)), 255))
save("gold", gold)
# dark iron: kashira, fuchi
save("dark", noise_tex(16, 16, 54, 6, fn=lambda x, y, v: v + (16 if y == 0 else 0)))
# samegawa (ray skin) under the wrap
same = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        v = 238 + random.randint(-6, 6)
        if random.random() < 0.18:
            v -= 22
        same.putpixel((x, y), (v, v, v - 6, 255))
save("same", same)
# ito wrap: 32x64, seven diamond windows, tinted by the wrap color
W, H, N = 32, 64, 7
wrap = Image.new("RGBA", (W, H), (0, 0, 0, 0))
cell = H / N
for y in range(H):
    for x in range(W):
        cy = (y % cell) / cell - 0.5          # -0.5..0.5 inside a cell
        cx = x / (W - 1) - 0.5
        inside = abs(cx) / 0.33 + abs(cy) / 0.36 < 1      # diamond window
        if inside:
            continue
        # crossing bands: shade by which diagonal band the pixel belongs to
        band = ((x / W) + (y / cell)) % 1.0
        v = 205 + int(30 * math.cos(band * math.pi * 2)) + random.randint(-5, 5)
        if abs(abs(cx) / 0.33 + abs(cy) / 0.36 - 1) < 0.18:
            v -= 55                                # edge of the window, gives depth
        wrap.putpixel((x, y), (v, v, v, 255))
save("wrap", wrap)
# saya: black lacquer with a soft highlight line
saya = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        v = 26 + random.randint(-3, 3) + (22 if x in (5, 6) else 0)
        saya.putpixel((x, y), (v, v - 2, v + 4, 255))
save("saya", saya)
# horn / koiguchi
save("horn", noise_tex(16, 16, 228, 6))
# white-hot steel for the forge and the bare tang
hot = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        t = y / 15
        hot.putpixel((x, y), (255, int(150 + 80 * (1 - t)) + random.randint(-10, 10), int(40 + 90 * (1 - t)) + random.randint(-10, 10), 255))
save("hot", hot)
save("nakago", noise_tex(16, 16, 70, 8))

TEXTURES = {k: f"slayercraft:item/katana/{k}" for k in
            ["steel", "ridge", "hamon", "edge", "metal", "gold", "dark", "same", "wrap", "saya", "horn", "hot", "nakago"]}

# ============================================================== geometry
DIRS = ["north", "south", "east", "west", "up", "down"]

def face_uv(d, f, t, big=False):
    """UV for one face, in 0..16, from the element's own dimensions (wrapped so long faces stay in range)."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    if big:
        return [0, 0, 16, 16]
    if d in ("north", "south"):
        u0, v0, w, h = x0, 16 - y1, x1 - x0, y1 - y0
    elif d in ("east", "west"):
        u0, v0, w, h = z0, 16 - y1, z1 - z0, y1 - y0
    else:
        u0, v0, w, h = x0, z0, x1 - x0, z1 - z0
    u0 %= 16
    v0 %= 16
    w, h = min(w, 16), min(h, 16)
    u0 = min(u0, 16 - w)
    v0 = min(v0, 16 - h)
    r = lambda a: round(a, 3)
    return [r(u0), r(v0), r(u0 + w), r(v0 + h)]

def box(f, t, tex, tint=None, rot=None, faces=DIRS, big=False, name=None):
    f = [round(v, 3) for v in f]
    t = [round(v, 3) for v in t]
    e = {"from": f, "to": t, "faces": {}}
    if name:
        e["name"] = name
    for d in faces:
        fd = {"uv": face_uv(d, f, t, big), "texture": "#" + tex}
        if tint is not None:
            fd["tintindex"] = tint
        e["faces"][d] = fd
    if rot:
        e["rotation"] = rot
    return e

CX, CZ = 8.0, 8.0
Y_KASHIRA0, Y_TSUKA0, Y_TSUKA1 = -6.0, -5.0, 5.2
Y_FUCHI1, Y_TSUBA0, Y_TSUBA1 = 5.8, 5.8, 6.5
Y_HABAKI1, Y_BLADE1 = 7.9, 31.8
SORI = 1.35                  # curvature at the tip, toward the spine (+x)
GRIP = (8.0, 2.5, 8.0)       # where the leading hand sits

def curve(y):
    t = max(0.0, (y - Y_HABAKI1) / (Y_BLADE1 - Y_HABAKI1))
    return SORI * t * t

def blade_elements(hot=False):
    """Curved blade: segments stepped along the sori, each with body, ridge, hamon and edge strips, then the kissaki."""
    els = []
    tex_body = "hot" if hot else "steel"
    tex_ridge = "hot" if hot else "ridge"
    tex_hamon = "hot" if hot else "hamon"
    tex_edge = "hot" if hot else "edge"
    tint = None
    y_kissaki = 29.0
    n = 12
    seg = (y_kissaki - Y_HABAKI1) / n
    for i in range(n):
        y0 = Y_HABAKI1 + i * seg
        y1 = y0 + seg + 0.02
        c = CX + curve((y0 + y1) / 2)
        w = 1.75 - 0.35 * i / (n - 1)                     # motohaba -> sakihaba
        spine = c + w / 2
        edge = c - w / 2
        wave = 0.12 * math.sin(i * 1.9)                   # hamon undulation
        hb = edge + 0.42 + wave                           # hamon boundary
        # body (shinogi-ji) from hamon boundary to spine
        els.append(box([hb, y0, CZ - 0.27], [spine, y1, CZ + 0.27], tex_body, tint))
        # shinogi ridge: slightly thicker strip toward the spine
        els.append(box([spine - 0.62, y0, CZ - 0.32], [spine - 0.22, y1, CZ + 0.32], tex_ridge, tint, faces=["north", "south", "up", "down"]))
        # hamon band
        els.append(box([edge + 0.16, y0, CZ - 0.2], [hb, y1, CZ + 0.2], tex_hamon, tint))
        # cutting edge
        els.append(box([edge, y0, CZ - 0.09], [edge + 0.16, y1, CZ + 0.09], tex_edge))
    # kissaki: the spine runs straight on while the edge sweeps up to meet it
    c = CX + curve(30.5)
    spine = c + 1.4 / 2
    steps = [(29.0, 30.0, 1.36), (30.0, 30.8, 1.12), (30.8, 31.35, 0.82), (31.35, 31.65, 0.5), (31.65, Y_BLADE1, 0.22)]
    for y0, y1, w in steps:
        e0 = spine - w
        body_w = max(0.1, w - 0.3)
        els.append(box([spine - body_w, y0, CZ - 0.24], [spine, y1 + 0.01, CZ + 0.24], tex_body, tint))
        els.append(box([e0 + 0.12, y0, CZ - 0.17], [spine - body_w + 0.01, y1 + 0.01, CZ + 0.17], tex_hamon, tint))
        els.append(box([e0, y0, CZ - 0.08], [e0 + 0.13, y1 + 0.01, CZ + 0.08], tex_edge))
    # yokote: the line where the tip begins
    els.append(box([CX + curve(29) - 0.75, 28.95, CZ - 0.3], [CX + curve(29) + 0.75, 29.05, CZ + 0.3], tex_edge, faces=["north", "south"]))
    return els

def tsuba(kind):
    y0, y1 = Y_TSUBA0, Y_TSUBA1
    els = []
    if kind == 0:   # round: two squares, one turned 45 degrees -> octagon disc
        els.append(box([5.7, y0, 5.7], [10.3, y1, 10.3], "metal", 2))
        els.append(box([5.7, y0, 5.7], [10.3, y1, 10.3], "metal", 2, rot={"angle": 45, "axis": "y", "origin": [8, 6, 8]}))
    elif kind == 1:  # square with a raised rim
        els.append(box([5.5, y0, 5.9], [10.5, y1, 10.1], "metal", 2))
        els.append(box([5.3, y0 + 0.15, 5.7], [10.7, y1 - 0.15, 10.3], "dark"))
    elif kind == 2:  # flame: octagon core with eight flame tongues
        els.append(box([6.1, y0, 6.1], [9.9, y1, 9.9], "metal", 2))
        els.append(box([6.1, y0, 6.1], [9.9, y1, 9.9], "metal", 2, rot={"angle": 45, "axis": "y", "origin": [8, 6, 8]}))
        for ang in (22.5, -22.5):
            els.append(box([5.0, y0 + 0.1, 7.45], [11.0, y1 - 0.1, 8.55], "metal", 2, rot={"angle": ang, "axis": "y", "origin": [8, 6, 8]}))
            els.append(box([7.45, y0 + 0.1, 5.0], [8.55, y1 - 0.1, 11.0], "metal", 2, rot={"angle": ang, "axis": "y", "origin": [8, 6, 8]}))
    else:            # flower: four petals around a center
        els.append(box([6.6, y0, 6.6], [9.4, y1, 9.4], "metal", 2))
        for dx, dz in ((1.7, 0), (-1.7, 0), (0, 1.7), (0, -1.7)):
            els.append(box([8 + dx - 1.25, y0, 8 + dz - 1.25], [8 + dx + 1.25, y1, 8 + dz + 1.25], "metal", 2,
                           rot={"angle": 45, "axis": "y", "origin": [8 + dx, 6, 8 + dz]}))
    # seppa washers on both faces
    els.append(box([6.95, y0 - 0.12, 7.2], [9.05, y0, 8.8], "gold"))
    els.append(box([6.95, y1, 7.2], [9.05, y1 + 0.12, 8.8], "gold"))
    return els

def hilt_elements():
    els = []
    # kashira (pommel cap)
    els.append(box([6.95, Y_KASHIRA0, 7.15], [9.05, Y_TSUKA0, 8.85], "dark"))
    els.append(box([7.25, Y_KASHIRA0 - 0.25, 7.45], [8.75, Y_KASHIRA0, 8.55], "dark"))
    # samegawa core + ito wrap (tinted)
    els.append(box([7.08, Y_TSUKA0, 7.32], [8.92, Y_TSUKA1, 8.68], "same", faces=["north", "south", "east", "west"]))
    els.append(box([7.0, Y_TSUKA0, 7.24], [9.0, Y_TSUKA1, 8.76], "wrap", 0, faces=["north", "south", "east", "west"], big=True))
    # menuki ornaments under the wrap
    els.append(box([6.95, 0.2, 7.6], [7.05, 1.8, 8.4], "gold", faces=["west"]))
    els.append(box([8.95, -1.6, 7.6], [9.05, 0.0, 8.4], "gold", faces=["east"]))
    # fuchi collar
    els.append(box([6.92, Y_TSUKA1, 7.17], [9.08, Y_FUCHI1, 8.83], "dark"))
    # habaki
    els.append(box([7.02, Y_TSUBA1 + 0.12, 7.38], [9.0, Y_HABAKI1, 8.62], "gold"))
    return els

def tang_elements():
    # bare nakago for the forge: the blade before it gets a handle
    return [box([7.35, Y_TSUKA0 + 0.5, 7.82], [8.75, Y_HABAKI1, 8.18], "nakago")]

def saya_elements():
    els = []
    y = Y_TSUBA1 + 0.15
    els.append(box([6.85, y, 7.3], [9.15 + curve(y + 0.8), y + 0.9, 8.7], "horn"))             # koiguchi
    y += 0.9
    n = 12
    seg = (31.2 - y) / n
    for i in range(n):
        y0 = y + i * seg
        y1 = y0 + seg + 0.02
        c = CX + curve((y0 + y1) / 2)
        w = 1.75 - 0.35 * i / (n - 1) + 0.6
        els.append(box([c - w / 2, y0, 7.38], [c + w / 2, y1, 8.62], "saya"))
    c = CX + curve(31.6)
    els.append(box([c - 0.8, 31.2, 7.36], [c + 0.95, 32.0, 8.64], "dark"))                       # kojiri
    # kurikata knob + sageo cord (wrap color)
    yk = y + 2.0
    c = CX + curve(yk)
    els.append(box([c + 1.1, yk, 7.7], [c + 1.5, yk + 0.7, 8.3], "horn"))
    els.append(box([c + 1.15, yk - 3.2, 7.85], [c + 1.45, yk + 0.1, 8.15], "wrap", 0, big=True))
    return els

# ============================================================== display transforms
def rot_xyz(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rx @ Ry @ Rz

V_TP = dict(rot=(0, -90, 55), tr=(0, 4.0, 0.5), s=0.85)
V_FP = dict(rot=(0, -90, 25), tr=(1.13, 3.2, 1.13), s=0.68)
V_GRIP = np.array([4.0, 4.5, 8.0])
G = np.array(GRIP)

def match(v, my_rot, my_scale):
    """Translation that puts our grip where the vanilla sword's grip lands, with our blade along the vanilla blade line."""
    Rv = rot_xyz(*v["rot"])
    Rm = rot_xyz(*my_rot)
    p = np.array(v["tr"]) + Rv @ (v["s"] * (V_GRIP - 8))
    t = p - Rm @ (my_scale * (G - 8))
    return [round(float(x), 3) for x in t]

TP_ROT, TP_S = (20, -95, 45), 0.45
# third person: grip exactly on the ItemInHandLayer hold point (solved for the two-handed arm pose)
tp_tr = [round(float(x), 3) for x in -(rot_xyz(*TP_ROT) @ (TP_S * (G - 8)))]
FP_ROT, FP_S = (0, 0, 0), 0.7
# first person: no display rotation; the grip sits on the hand origin and the keyframe quaternion aims the blade
fp_tr = [round(float(x), 3) for x in -(FP_S * (G - 8))]

center = (Y_KASHIRA0 + Y_BLADE1) / 2
Rg = rot_xyz(0, 0, -45)
gui_s = 0.4
gui_tr = [round(float(x), 3) for x in -(Rg @ (gui_s * np.array([0, center - 8, 0])))]
fixed_tr = [round(float(x), 3) for x in -(Rg @ (0.5 * np.array([0, center - 8, 0])))]

DISPLAY = {
    "thirdperson_righthand": {"rotation": list(TP_ROT), "translation": tp_tr, "scale": [TP_S] * 3},
    "firstperson_righthand": {"rotation": list(FP_ROT), "translation": fp_tr, "scale": [FP_S] * 3},
    "gui": {"rotation": [0, 0, -45], "translation": gui_tr, "scale": [gui_s] * 3},
    "fixed": {"rotation": [0, 0, -45], "translation": fixed_tr, "scale": [0.5] * 3},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 1, 0], "scale": [0.3] * 3},
    "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5] * 3},
}

def model(elements, textures):
    return {"credit": "Slayer Craft katana", "render_type": "minecraft:cutout", "gui_light": "front",
            "textures": {**{k: TEXTURES[k] for k in textures}, "particle": TEXTURES[textures[0]]},
            "display": DISPLAY, "elements": elements}

MODELS = {}
ALL = ["steel", "ridge", "hamon", "edge", "metal", "gold", "dark", "same", "wrap"]
for g in range(4):
    MODELS["nichirin_blade" if g == 0 else f"nichirin_blade_guard{g}"] = model(hilt_elements() + tsuba(g) + blade_elements(), ALL)
MODELS["nichirin_blade"]["overrides"] = [
    {"predicate": {"slayercraft:guard": t}, "model": f"slayercraft:item/nichirin_blade_guard{i}"} for i, t in ((1, 0.3), (2, 0.6), (3, 0.9))]
MODELS["hot_blade"] = model(tang_elements() + blade_elements(hot=True), ["hot", "nakago"])
MODELS["nichirin_saya"] = model(saya_elements(), ["saya", "horn", "dark", "wrap"])

for name, m in MODELS.items():
    with open(f"{A}/models/item/{name}.json", "w") as f:
        json.dump(m, f, indent=1)

# ============================================================== animations (shared by Java and the viewer)
# First-person keyframes are authored by intent: where the grip is (camera space: +x right, +y up, +z toward you,
# camera looking down -z), where the tip points, and which way the edge faces. Each becomes [t, x, y, z, qx, qy, qz, qw].
def nrm(v):
    v = np.array(v, dtype=float)
    return v / np.linalg.norm(v)

def quat_from_basis(d, e_hint):
    d = nrm(d)
    e = nrm(np.array(e_hint, dtype=float) - np.dot(e_hint, d) * d)   # edge, perpendicular to the blade
    X = -e                                                            # model +x is the spine side
    Y = d
    Z = np.cross(X, Y)
    R = np.column_stack([X, Y, Z])
    tr = R[0, 0] + R[1, 1] + R[2, 2]
    if tr > 0:
        S = math.sqrt(tr + 1.0) * 2
        w, x, y, z = 0.25 * S, (R[2, 1] - R[1, 2]) / S, (R[0, 2] - R[2, 0]) / S, (R[1, 0] - R[0, 1]) / S
    elif R[0, 0] > R[1, 1] and R[0, 0] > R[2, 2]:
        S = math.sqrt(1.0 + R[0, 0] - R[1, 1] - R[2, 2]) * 2
        w, x, y, z = (R[2, 1] - R[1, 2]) / S, 0.25 * S, (R[0, 1] + R[1, 0]) / S, (R[0, 2] + R[2, 0]) / S
    elif R[1, 1] > R[2, 2]:
        S = math.sqrt(1.0 + R[1, 1] - R[0, 0] - R[2, 2]) * 2
        w, x, y, z = (R[0, 2] - R[2, 0]) / S, (R[0, 1] + R[1, 0]) / S, 0.25 * S, (R[1, 2] + R[2, 1]) / S
    else:
        S = math.sqrt(1.0 + R[2, 2] - R[0, 0] - R[1, 1]) * 2
        w, x, y, z = (R[1, 0] - R[0, 1]) / S, (R[0, 2] + R[2, 0]) / S, (R[1, 2] + R[2, 1]) / S, 0.25 * S
    return [x, y, z, w]

def K(t, g, d, e):
    return [t, *g, *quat_from_basis(d, e)]

DOWN = (0, -1, 0)
IDLE_G, IDLE_D, IDLE_E = (0.42, -0.62, -0.78), (-0.35, 0.78, -0.62), (0.1, -1, -0.2)
IDLE_K = lambda t: K(t, IDLE_G, IDLE_D, IDLE_E)

def rot_z(v, deg):
    a = math.radians(deg)
    return (v[0] * math.cos(a) - v[1] * math.sin(a), v[0] * math.sin(a) + v[1] * math.cos(a), v[2])

def fix_signs(keys):
    """Keep consecutive quaternions in the same hemisphere so slerp takes the short way."""
    for i in range(1, len(keys)):
        a, b = keys[i - 1][4:8], keys[i][4:8]
        if sum(x * y for x, y in zip(a, b)) < 0:
            keys[i][4:8] = [-x for x in b]
    return keys

ANIMS = {
    # drawn from the scabbard on the left hip, edge up, swept up into the ready stance
    "draw": {"ticks": 10, "keys": [
        K(0.0, (-0.38, -1.0, -0.5), (-0.25, 0.1, 0.96), (0, 1, 0)),
        K(0.35, (-0.18, -0.8, -0.72), (-0.95, 0.15, -0.25), (0, 1, 0)),
        K(0.65, (0.32, -0.55, -0.82), (0.55, 0.6, -0.6), (0.3, -0.2, -0.9)),
        IDLE_K(1.0)]},
    # kesa-giri: from over the right shoulder down through to the left hip
    "cut_a": {"ticks": 6, "keys": [
        IDLE_K(0.0),
        K(0.25, (0.5, -0.3, -0.6), (0.3, 0.8, 0.5), (-0.6, -0.2, -0.8)),
        K(0.55, (-0.15, -0.5, -0.9), (-0.8, -0.45, -0.4), (-0.7, -0.7, 0)),
        K(0.78, (-0.22, -0.55, -0.88), (-0.85, -0.5, -0.15), (-0.7, -0.7, 0)),
        IDLE_K(1.0)]},
    # gyaku-kesa: rising diagonal from the lower left up to the right
    "cut_b": {"ticks": 6, "keys": [
        IDLE_K(0.0),
        K(0.2, (-0.15, -0.8, -0.72), (-0.8, -0.5, -0.3), (0.7, 0.7, 0)),
        K(0.55, (0.55, -0.28, -0.78), (0.55, 0.7, -0.45), (0.7, 0.7, 0)),
        K(0.8, (0.6, -0.22, -0.76), (0.6, 0.75, -0.25), (0.7, 0.7, 0)),
        IDLE_K(1.0)]},
    # horizontal cut from right to left (SWEEP, MULTI, STORM)
    "sweep": {"ticks": 10, "keys": [
        IDLE_K(0.0),
        K(0.25, (0.6, -0.32, -0.7), (0.9, 0.12, -0.45), (0, 0, -1)),
        K(0.5, (0.05, -0.34, -0.9), (0, 0.1, -1), (-1, 0, 0)),
        K(0.72, (-0.45, -0.34, -0.78), (-0.9, 0.1, -0.4), (-0.3, 0, 0.95)),
        IDLE_K(1.0)]},
    # iai: crouched at the hip, then one fast cut left to right (DASH, CHAIN)
    "iai": {"ticks": 10, "keys": [
        IDLE_K(0.0),
        K(0.15, (-0.35, -0.88, -0.6), (-0.9, 0.15, 0.3), (0, 1, 0)),
        K(0.3, (-0.35, -0.88, -0.6), (-0.9, 0.15, 0.3), (0, 1, 0)),
        K(0.45, (0.05, -0.6, -0.9), (0.0, 0.15, -1), (1, 0, 0)),
        K(0.6, (0.55, -0.42, -0.75), (0.9, 0.15, -0.35), (0.2, 0.2, 0.95)),
        K(0.78, (0.58, -0.42, -0.72), (0.92, 0.15, -0.3), (0.2, 0.2, 0.95)),
        IDLE_K(1.0)]},
    # thrust straight ahead
    "thrust": {"ticks": 8, "keys": [
        IDLE_K(0.0),
        K(0.25, (0.35, -0.55, -0.4), (-0.15, 0.15, -1), DOWN),
        K(0.5, (0.12, -0.45, -1.3), (-0.08, 0.1, -1), DOWN),
        K(0.7, (0.12, -0.45, -1.3), (-0.08, 0.1, -1), DOWN),
        IDLE_K(1.0)]},
    # rising cut from the ground to the sky
    "rising": {"ticks": 9, "keys": [
        IDLE_K(0.0),
        K(0.22, (0.15, -0.88, -0.62), (-0.2, -0.6, -0.75), (0, 0.4, -0.9)),
        K(0.42, (0.18, -0.55, -0.85), (-0.1, 0.2, -1), (0, 1, 0)),
        K(0.6, (0.2, -0.25, -0.72), (-0.1, 0.95, 0.3), (0, 0.3, 0.95)),
        K(0.78, (0.2, -0.25, -0.72), (-0.1, 0.95, 0.3), (0, 0.3, 0.95)),
        IDLE_K(1.0)]},
    # overhead chop (SLAM)
    "chop": {"ticks": 12, "keys": [
        IDLE_K(0.0),
        K(0.3, (0.25, 0.0, -0.75), (0, 0.6, 0.8), (0, 0.8, -0.6)),
        K(0.5, (0.25, 0.02, -0.75), (0, 0.6, 0.8), (0, 0.8, -0.6)),
        K(0.6, (0.22, -0.3, -0.75), (-0.05, 0.6, -0.8), (0, -0.2, -1)),
        K(0.7, (0.2, -0.55, -0.9), (-0.1, -0.5, -0.85), (0, -0.6, 0.8)),
        K(0.85, (0.2, -0.57, -0.9), (-0.1, -0.5, -0.85), (0, -0.6, 0.8)),
        IDLE_K(1.0)]},
    # the blade wheels a full turn around the grip (SPIN)
    "spin": {"ticks": 12, "keys": [IDLE_K(0.0)] + [
        K(0.1 + 0.8 * i / 6, (0.3, -0.5, -0.85), rot_z(IDLE_D, 60 * i), rot_z(IDLE_E, 60 * i)) for i in range(1, 7)] + [IDLE_K(1.0)]},
    # wide diagonal throw that launches crescents (WAVE)
    "wave": {"ticks": 10, "keys": [
        IDLE_K(0.0),
        K(0.25, (0.6, -0.15, -0.5), (0.5, 0.75, 0.4), (-0.5, -0.3, -0.8)),
        K(0.55, (-0.25, -0.52, -0.9), (-0.9, -0.35, -0.25), (-0.7, -0.7, 0)),
        K(0.75, (-0.27, -0.55, -0.88), (-0.92, -0.33, -0.2), (-0.7, -0.7, 0)),
        IDLE_K(1.0)]},
    # guard held across the body (COUNTER)
    "guard": {"ticks": 16, "keys": [
        IDLE_K(0.0),
        K(0.25, (0.35, -0.34, -0.8), (-1, 0.12, -0.1), (0, 0, -1)),
        K(0.85, (0.35, -0.34, -0.8), (-1, 0.12, -0.1), (0, 0, -1)),
        IDLE_K(1.0)]},
    # blade raised straight up (techniques without a cut)
    "raise": {"ticks": 16, "keys": [
        IDLE_K(0.0),
        K(0.3, (0.22, -0.55, -0.72), (-0.05, 1, 0.05), (0, 0, -1)),
        K(0.8, (0.22, -0.55, -0.72), (-0.05, 1, 0.05), (0, 0, -1)),
        IDLE_K(1.0)]},
}
for a_ in ANIMS.values():
    a_["keys"] = fix_signs([[round(float(v), 5) for v in k] for k in a_["keys"]])
IDLE = [round(float(v), 5) for v in IDLE_K(0.0)[1:]]
ARCH_ANIM = {"SWEEP": "sweep", "MULTI": "sweep", "STORM": "sweep", "DASH": "iai", "CHAIN": "iai", "THRUST": "thrust",
             "RISING": "rising", "SLAM": "chop", "SPIN": "spin", "WAVE": "wave", "COUNTER": "guard", "AURA": "raise"}

# ---- Java
def jarr(keys):
    return "{" + ", ".join("{" + ", ".join(f"{v}f" for v in k) + "}" for k in keys) + "}"

java = [
    "package com.messickmedia.slayercraft.client;",
    "",
    "import java.util.Map;",
    "",
    "/** Generated by gen_katana.py. Keyframes are shared with the 3D viewer, so both play the same motion. */",
    "public final class KatanaAnims {",
    "    /** Ready stance in first person: grip position (camera space) and blade orientation quaternion. [x, y, z, qx, qy, qz, qw] */",
    "    public static final float[] IDLE = {" + ", ".join(f"{v}f" for v in IDLE) + "};",
    "",
    "    public record Anim(int ticks, float[][] keys) {}",
    "",
    "    public static final Map<String, Anim> ANIMS = Map.ofEntries(",
]
items = list(ANIMS.items())
for i, (k, a) in enumerate(items):
    java.append(f'            Map.entry("{k}", new Anim({a["ticks"]}, new float[][]{jarr(a["keys"])})){"," if i < len(items) - 1 else ""}')
java += ["    );", "",
         "    public static final Map<String, String> ARCH_ANIM = Map.ofEntries(",
         ",\n".join(f'            Map.entry("{k}", "{v}")' for k, v in ARCH_ANIM.items()),
         "    );", "",
         "    /** Pose at time t (0..1): position lerp and quaternion slerp, smoothstep between keyframes. */",
         "    public static float[] sample(Anim a, float t) {",
         "        float[][] k = a.keys();",
         "        if (t <= k[0][0]) return slice(k[0]);",
         "        for (int i = 0; i < k.length - 1; i++) {",
         "            if (t <= k[i + 1][0]) {",
         "                float f = (t - k[i][0]) / Math.max(1.0E-4f, k[i + 1][0] - k[i][0]);",
         "                f = f * f * (3 - 2 * f);",
         "                return blend(slice(k[i]), slice(k[i + 1]), f);",
         "            }",
         "        }",
         "        return slice(k[k.length - 1]);",
         "    }",
         "",
         "    /** Blends two poses: lerp the grip position, slerp the orientation. */",
         "    public static float[] blend(float[] a, float[] b, float f) {",
         "        org.joml.Quaternionf qa = new org.joml.Quaternionf(a[3], a[4], a[5], a[6]);",
         "        org.joml.Quaternionf qb = new org.joml.Quaternionf(b[3], b[4], b[5], b[6]);",
         "        qa.slerp(qb, f);",
         "        return new float[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, qa.x, qa.y, qa.z, qa.w};",
         "    }",
         "",
         "    private static float[] slice(float[] key) {",
         "        float[] out = new float[7];",
         "        System.arraycopy(key, 1, out, 0, 7);",
         "        return out;",
         "    }",
         "",
         "    private KatanaAnims() {}",
         "}", ""]
os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
with open(JAVA_OUT, "w") as f:
    f.write("\n".join(java))

# ---- viewer data
def data_uri(path):
    return "data:image/png;base64," + base64.b64encode(open(path, "rb").read()).decode()

viewer = {
    "textures": {k: data_uri(f"{TEXDIR}/{k}.png") for k in TEXTURES},
    "models": {k: {"elements": m["elements"], "display": m["display"]} for k, m in MODELS.items()},
    "anims": ANIMS, "archAnim": ARCH_ANIM, "idle": IDLE, "grip": GRIP,
}
with open(VIEWER_OUT, "w") as f:
    json.dump(viewer, f)

print("elements:", {k: len(m["elements"]) for k, m in MODELS.items()})
print("display:", json.dumps(DISPLAY))
print("IDLE", IDLE)
