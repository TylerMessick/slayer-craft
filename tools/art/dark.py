"""The dark twin of every breathing's effect picture: brightness onto the palette in client/fx/Dusk.java. Run after the plain ones change."""
import os, re
from PIL import Image
R = os.path.join(os.path.dirname(__file__), '../../src/main/resources/assets/slayercraft/textures/fx/')
J = open(os.path.join(os.path.dirname(__file__), '../../src/main/java/com/messickmedia/slayercraft/client/fx/Dusk.java')).read()
STOPS = [[int(x, 16) for x in re.findall(r'0x([0-9A-F]{6})', l)] for l in re.findall(r'^ +\{(0x.*?)\}', J, re.M)]
AT = [0, .3, .55, .8, 1]
WHO = dict(water=0, mist=1, mist_puff=1, mist_body=1, flame=2, flame_puff=2, tiger=2, scorch=2, thunder=3, thunder_body=3, insect=4, wings=4, serpent=5, snake=5)
os.makedirs(R + 'dark', exist_ok=True)
for name, w in WHO.items():
    im = Image.open(R + name + '.png').convert('RGBA'); px = im.load()
    ls = sorted((.30 * p[0] + .59 * p[1] + .11 * p[2]) / 255 for p in im.getdata() if p[3] > 20)
    lo, hi = ls[len(ls) // 50], ls[-len(ls) // 50 - 1]
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a: continue
            l = max(0, min(1, ((.30 * r + .59 * g + .11 * b) / 255 - lo) / max(.05, hi - lo)))
            i = min(3, max(k for k in range(5) if AT[k] <= l)); k = (l - AT[i]) / (AT[i + 1] - AT[i]); c, d = STOPS[w][i], STOPS[w][i + 1]
            px[x, y] = tuple(round((c >> s & 255) * (1 - k) + (d >> s & 255) * k) for s in (16, 8, 0)) + (min(255, int(a * 1.15)),)
    im.save(R + 'dark/' + name + '.png')
