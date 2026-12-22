// Slayer Craft model viewer core: poses the skeleton from the same clip files the game loads.
// DATA (inlined): bones, clips, parts, textures, katana, saya, meta.
const S3 = THREE, V = (x, y, z) => new S3.Vector3(x, y, z);
const tex = u => { const t = new S3.TextureLoader().load(u); t.magFilter = t.minFilter = S3.NearestFilter; t.colorSpace = S3.SRGBColorSpace; t.generateMipmaps = false; return t; };
const T = {}; for (const k in DATA.textures) T[k] = tex(DATA.textures[k]);

function boxGeo(lo, hi, uv, split) { // uv: [u,v,w,h,d] of the whole box in a 64 px skin, split: [from,to] rows used of h
  const g = new S3.BoxGeometry(hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]);
  g.translate((hi[0] + lo[0]) / 2, (hi[1] + lo[1]) / 2, (hi[2] + lo[2]) / 2);
  if (!uv) return g;
  const [u, v, w, h, d] = uv, [a, b] = split || [0, h], at = g.attributes.uv;
  // three's face order: +x -x +y -y +z -z ; the character faces -z, its right hand is +x
  const F = [[u, v + d + a, d, b - a], [u + d + w, v + d + a, d, b - a], [u + d, v, w, d], [u + d + w, v, w, d], [u + 2 * d + w, v + d + a, w, b - a], [u + d, v + d + a, w, b - a]];
  F.forEach((r, f) => { const e = .02; const x0 = (r[0] + e) / 64, x1 = (r[0] + r[2] - e) / 64, y0 = 1 - (r[1] + e) / 64, y1 = 1 - (r[1] + r[3] - e) / 64;
    [[x0, y0], [x1, y0], [x0, y1], [x1, y1]].forEach((p, i) => at.setXY(f * 4 + i, p[0], p[1])); });
  return g;
}
// limbs hang along +y of their joints and face the other way round, so their skin rows run downward along +y
const LIMB = [['Arm_R', -.10, .30, 'arm_r', 0, 6], ['Hand_R', -.02, .345, 'arm_r', 6, 12], ['Arm_L', -.10, .30, 'arm_l', 0, 6], ['Hand_L', -.02, .345, 'arm_l', 6, 12],
  ['Thigh_R', 0, .375, 'leg_r', 0, 6], ['Leg_R', 0, .388, 'leg_r', 6, 12], ['Thigh_L', 0, .375, 'leg_l', 0, 6], ['Leg_L', 0, .388, 'leg_l', 6, 12]];
const UV = { head: [0, 0, 8, 8, 8], hat: [32, 0, 8, 8, 8], body: [16, 16, 8, 12, 4], jacket: [16, 32, 8, 12, 4], arm_r: [40, 16, 4, 12, 4], sleeve_r: [40, 32, 4, 12, 4], arm_l: [32, 48, 4, 12, 4], sleeve_l: [48, 48, 4, 12, 4], leg_r: [0, 16, 4, 12, 4], pant_r: [0, 32, 4, 12, 4], leg_l: [16, 48, 4, 12, 4], pant_l: [0, 48, 4, 12, 4] };
const OUT = { arm_r: 'sleeve_r', arm_l: 'sleeve_l', leg_r: 'pant_r', leg_l: 'pant_l', body: 'jacket' };

function objGeo(o) { const g = new S3.BufferGeometry(); g.setAttribute('position', new S3.Float32BufferAttribute(o.p, 3)); g.setAttribute('normal', new S3.Float32BufferAttribute(o.n, 3)); g.setAttribute('uv', new S3.Float32BufferAttribute(o.t, 2)); return g; }
function swordItem(name, tint) { const g = new S3.Group(); for (const m in DATA[name]) g.add(new S3.Mesh(objGeo(DATA[name][m]), new S3.MeshLambertMaterial({ map: m === 'wrap' ? T.wrap : T.katana, color: m === 'wrap' ? tint : 0xffffff, alphaTest: .4, side: S3.DoubleSide }))); return g; }

class Figure {
  constructor(kind) {
    this.kind = kind; this.root = new S3.Group(); this.space = new S3.Group(); this.space.rotation.x = -Math.PI / 2; this.space.scale.setScalar(.9375); this.root.add(this.space);
    this.j = {}; this.bind = {};
    for (const [n, p, m] of DATA.bones) { const o = new S3.Group(); o.matrixAutoUpdate = false; this.bind[n] = new S3.Matrix4().set(...m); o.matrix.copy(this.bind[n]); (p ? this.j[p] : this.space).add(o); this.j[n] = o; }
    const mat = new S3.MeshLambertMaterial({ map: T[kind], alphaTest: .4, side: S3.DoubleSide }), add = (n, g) => this.j[n].add(new S3.Mesh(g, mat));
    const glow = T[kind + '_glow'] && new S3.MeshBasicMaterial({ map: T[kind + '_glow'], alphaTest: .4 });
    add('Head', boxGeo([-.25, 0, -.25], [.25, .5, .25], UV.head)); if (glow) this.j.Head.add(new S3.Mesh(boxGeo([-.252, 0, -.253], [.252, .5, .25], UV.head), glow));
    for (const [e, k] of [[0, 'body'], [.017, 'jacket']]) { add('Chest', boxGeo([-.25 - e, -.02, -.125 - e], [.25 + e, .386 + e, .125 + e], UV[k], [0, 6.5])); add('Torso', boxGeo([-.25 - e, -.065, -.125 - e], [.25 + e, .30, .125 + e], UV[k], [6.5, 12])); }
    for (const [n, y0, y1, k, a, b] of LIMB) for (const [e, kk] of [[0, k], [.016, OUT[k]]]) { const g = boxGeo([-.125 - e, -y1, -.125 - e], [.125 + e, -y0, .125 + e], UV[kk], [a, b]); g.rotateX(Math.PI); add(n, g); }
    for (const part of (DATA.parts[kind] || [])) for (const b of part.boxes) { const c = new S3.Color(b.c), m = new S3.Mesh(boxGeo(b.f, b.t), new S3.MeshLambertMaterial({ color: c, map: T.grain, emissive: c, emissiveIntensity: b.glow || 0 })); m.position.set(...b.at); m.rotation.set(...b.rot.map(x => x * Math.PI / 180), 'ZYX'); this.j[part.joint].add(m); }
    if (!kind.startsWith('demon')) { const tint = kind === 'teacher_mist' ? '#9cc4c4' : kind === 'teacher_flame' ? '#d8481e' : DATA.meta.tint; this.sword = swordItem('katana', tint); this.sword.position.set(0, 0, -.13); this.sword.rotation.x = -Math.PI / 2; this.j.Tool_R.add(this.sword);
      this.saya = swordItem('saya', tint); this.saya.matrixAutoUpdate = false; this.j.Torso.add(this.saya); this.carry('hip'); }
  }
  carry(where) { const c = DATA.meta.carry[where], o = new S3.Object3D(); o.position.set(...c.at); o.rotation.set(...c.rot.map(x => x * Math.PI / 180), 'ZYX'); o.updateMatrix(); this.saya.matrix.copy(o.matrix); this.j[c.joint].add(this.saya); }
  shape() { const k = this.kind, m = (n, x, y, z) => this.j[n].matrix.scale(V(x, y, z)); if (k === 'demon_brute') { m('Chest', 1.22, 1.06, 1.3); m('Head', .82, .94, .77); } if (k === 'demon_stalker') { m('Chest', .86, 1.08, .84); m('Head', 1.06, .87, 1.08); for (const n of ['Arm_R', 'Arm_L']) m(n, .88, 1.22, .88); for (const n of ['Thigh_R', 'Thigh_L']) m(n, .84, 1, .84); } }
  pose(clip, sec) {
    const c = DATA.clips[clip]; if (!c) return; const q = new S3.Quaternion(), q2 = new S3.Quaternion(), m = new S3.Matrix4();
    for (const a of c.animation) { const t = a.time; let i = 0; while (i < t.length - 2 && t[i + 1] < sec) i++; const k = Math.min(i + 1, t.length - 1), f = k === i ? 0 : Math.max(0, Math.min(1, (sec - t[i]) / (t[k] - t[i]))), A = a.transform[i], B = a.transform[k];
      q.set(A.rot[1], A.rot[2], A.rot[3], A.rot[0]); q2.set(B.rot[1], B.rot[2], B.rot[3], B.rot[0]); q.slerp(q2, f);
      m.compose(V(...A.loc).lerp(V(...B.loc), f), q, V(...A.sca).lerp(V(...B.sca), f)); this.j[a.name].matrix.multiplyMatrices(this.bind[a.name], m); } this.shape();
  }
  blade() { this.root.updateMatrixWorld(true); const M = this.j.Tool_R.matrixWorld; return [V(0, 0, -.28).applyMatrix4(M), V(0, .10, -1.30).applyMatrix4(M)]; }
}

// ------------------------------------------------------------ water: a lens-shaped body swept along the real blade path
const WATER = { deep: [.07, .20, .52], mid: [.13, .42, .82], light: [.42, .76, .96], foam: [.94, .98, 1] };
function ribbon(samples, now, life, o = {}) { // samples: {a,b,t}; a = near the guard, b = tip
  const P = [], U = [], C = [], N = samples.length; if (N < 2) return null; const wide = o.wide || 1.35, thick = o.thick || .10;
  const sec = (s, i) => { const age = Math.min(1, Math.max(0, (now - s.t) / life)), grow = 1 + age * .35, w = s.b.clone().sub(s.a), len = w.length(); w.normalize();
    const nx = samples[Math.min(N - 1, i + 1)], pv = samples[Math.max(0, i - 1)], dir = nx.b.clone().sub(pv.b).normalize(), n = w.clone().cross(dir).normalize();
    const fade = 1 - age * age, inr = s.a.clone().addScaledVector(w, len * (.30 + age * .35)), out = s.a.clone().addScaledVector(w, len * wide * grow - age * .1), mid = inr.clone().lerp(out, .62), h = thick * Math.sin(Math.PI * Math.min(1, age * 1.6 + .12)) * fade; out.y -= age * age * .25; mid.y -= age * age * .15;
    return { ring: [inr, mid.clone().addScaledVector(n, h), out, mid.clone().addScaledVector(n, -h)], u: s.t * 1.7, a: fade }; };
  const R = samples.map(sec), vv = [0, .62, 1, .62];
  for (let i = 0; i < N - 1; i++) for (let k = 0; k < 4; k++) { const A = R[i], B = R[i + 1], l = (k + 1) % 4; for (const [r, q] of [[A, k], [B, k], [B, l], [A, k], [B, l], [A, l]]) { const p = r.ring[q]; P.push(p.x, p.y, p.z); U.push(r.u, 1 - vv[q]); C.push(1, 1, 1, r.a); } }
  const g = new S3.BufferGeometry(); g.setAttribute('position', new S3.Float32BufferAttribute(P, 3)); g.setAttribute('uv', new S3.Float32BufferAttribute(U, 2)); g.setAttribute('color', new S3.Float32BufferAttribute(C, 4)); return g;
}
const waterMat = (k = 'water') => { T[k].wrapS = S3.RepeatWrapping; return new S3.MeshBasicMaterial({ map: T[k], vertexColors: true, transparent: true, side: S3.DoubleSide, depthWrite: false, alphaTest: .05 }); };
