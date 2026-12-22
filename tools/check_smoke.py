#!/usr/bin/env python3
"""CI gate: the scene must finish with no failed check, no crash and no error from this mod's own code."""
import os, re, sys
run = sys.argv[1]; bad = []
def read(p): p = os.path.join(run, p); return open(p, errors='replace').read() if os.path.exists(p) else ''
smoke, log = read('smoke.log'), read('logs/latest.log')
if 'SMOKE OK' not in smoke: bad.append('scene did not finish')
bad += [l for l in smoke.splitlines() if 'SMOKE FAIL' in l]
for l in log.splitlines():
    if '/ERROR]' in l and 'slayercraft' in l.lower(): bad.append(l[:300])
    elif re.search(r'(Missing textures? in model|Unable to (load|resolve)|Couldn.t (load|parse)|Failed to (load|parse)).*slayercraft', l): bad.append(l[:300])
    elif l.lstrip().startswith('at com.messickmedia.'): bad.append('exception through mod code: ' + l.strip()[:200])
if os.path.isdir(os.path.join(run, 'crash-reports')): bad.append('crash report written')
out = '\n'.join(dict.fromkeys(bad)) or 'all checks passed'
open(os.path.join(run, 'smoke-check.txt'), 'w').write(out + '\n'); print(out); sys.exit(bool(bad))
