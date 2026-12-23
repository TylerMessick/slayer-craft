#!/usr/bin/env python3
"""Builds preview.html: the models, clips and water effect of this version in one self-contained page."""
import base64, json, os, sys, glob
HERE = os.path.dirname(os.path.abspath(__file__)); R = os.path.join(HERE, '../..'); A = os.path.join(R, 'src/main/resources/assets/slayercraft')
sys.path.insert(0, os.path.join(R, 'tools/anim'))
from efmath import BIPED
def png(p): return 'data:image/png;base64,' + base64.b64encode(open(os.path.join(A, 'textures', p), 'rb').read()).decode()
def obj(name):
    v, vt, vn, out, cur = [], [], [], {}, None
    for l in open(os.path.join(A, 'models/item', name + '.obj')):
        s = l.split()
        if not s: continue
        if s[0] == 'v': v.append([float(x) - .5 for x in s[1:4]])
        elif s[0] == 'vt': vt.append([float(x) for x in s[1:3]])
        elif s[0] == 'vn': vn.append([float(x) for x in s[1:4]])
        elif s[0] == 'usemtl': cur = out.setdefault(s[1], {'p': [], 'n': [], 't': []})
        elif s[0] == 'f':
            q = [[int(i) - 1 for i in c.split('/')] for c in s[1:]]
            for tri in ((0, 1, 2), (0, 2, 3)):
                for k in tri: cur['p'] += [round(x, 4) for x in v[q[k][0]]]; cur['t'] += [round(x, 4) for x in vt[q[k][1]]]; cur['n'] += [round(x, 3) for x in vn[q[k][2]]]
    return out
CORPS = [a + '_' + b + c for a in ('corps',) for b in ('water', 'mist', 'flame', 'thunder', 'insect', 'serpent') for c in ('', '_2')]
man = json.load(open(os.path.join(R, 'tools/anim/manifest.json')))
def clip(f):
    d = json.load(open(f))
    for a in d['animation']:
        a['time'] = [round(t, 3) for t in a['time']]
        for t in a['transform']: t['loc'] = [round(x, 4) for x in t['loc']]; t['rot'] = [round(x, 4) for x in t['rot']]; t['sca'] = [round(x, 3) for x in t['sca']]
    return d
data = {'bones': BIPED, 'clips': {os.path.basename(f)[:-5]: clip(f) for f in sorted(glob.glob(A + '/animmodels/animations/biped/*.json'))}, 'manifest': man,
        'parts': {k: json.load(open(A + '/parts/%s.json' % k))['parts'] for k in ('demon', 'demon_brute', 'demon_stalker', 'demon_howler', 'demon_lasher', 'demon_sinker', 'demon_spitter', 'demon_gnawer', 'demon_bloater', 'demon_biter', 'lower_six', 'upper_six', 'upper_five', 'upper_four', 'upper_three', 'upper_two', 'upper_one', 'lower_five', 'lower_four', 'lower_three', 'lower_two', 'lower_one', 'crow', 'blood_hand', 'teacher', 'teacher_mist', 'teacher_flame', 'teacher_thunder', 'teacher_insect', 'teacher_serpent', 'boulder', 'gourd', 'turned_dark', 'turned_thorn', 'turned_shadow', *CORPS)},
        'arms': json.load(open(A + '/parts/six_arms.json')),
        'textures': {**{k: png('entity/%s.png' % k) for k in CORPS}, **{k + g: png('entity/%s%s.png' % (k, g)) for k in ('turned_dark', 'turned_thorn', 'turned_shadow', 'mark_water', 'mark_mist', 'mark_flame', 'mark_thunder', 'mark_insect', 'mark_serpent') for g in ('', '_glow')}, **{k + g: png('entity/%s%s.png' % (k, g)) for k in ('upper_six', 'upper_five', 'upper_four', 'upper_three', 'upper_two', 'upper_one', 'lower_five', 'lower_four', 'lower_three', 'lower_two', 'lower_one') for g in ('', '_glow')}, 'lower_six': png('entity/lower_six.png'), 'lower_six_glow': png('entity/lower_six_glow.png'), **{k: png('entity/%s.png' % k) for v in ('brute', 'stalker', 'howler', 'lasher', 'sinker', 'spitter', 'gnawer', 'bloater', 'biter') for k in ('demon_' + v, 'demon_%s_glow' % v)}, 'demon': png('entity/demon.png'), 'demon_glow': png('entity/demon_glow.png'), 'teacher': png('entity/teacher.png'), 'katana': png('item/katana.png'), 'wrap': png('item/katana_wrap.png'),
                     'teacher_mist': png('entity/teacher_mist.png'), 'teacher_flame': png('entity/teacher_flame.png'), 'flame': png('fx/flame.png'), 'thunder': png('fx/thunder.png'), 'insect': png('fx/insect.png'), 'serpent': png('fx/serpent.png'), 'teacher_serpent': png('entity/teacher_serpent.png'), 'teacher_insect': png('entity/teacher_insect.png'), 'teacher_thunder': png('entity/teacher_thunder.png'), 'flamepuff': png('fx/flame_puff.png'), 'mist': png('fx/mist.png'), 'puff': png('fx/mist_puff.png'), 'water': png('fx/water.png'), 'grain': png('fx/grain.png')},
        'katana': obj('nichirin_katana'), 'saya': obj('nichirin_saya'), 'meta': json.load(open(A + '/parts/carry.json')) | {'tint': '#2f6fd0'}}
three = open(os.environ.get('THREE', '/tmp/dec/node_modules/three/build/three.min.js')).read()
page = open(os.path.join(HERE, 'page.html')).read()
out = page.replace('/*THREE*/', three).replace('/*DATA*/', 'const DATA=' + json.dumps(data, separators=(',', ':')) + ';').replace('/*VIEWER*/', open(os.path.join(HERE, 'viewer.js')).read())
dst = sys.argv[1] if len(sys.argv) > 1 else '/tmp/preview.html'
open(dst, 'w').write(out); print(dst, len(out) // 1024, 'KB')
