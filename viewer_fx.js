// ---------------------------------------------------------------- Breathing FX: glowing 3D blade trails + Minecraft cube particles
// Mirrors client/FxClient.java: the server sends arc / ring / line / cross / impact / slam primitives and every style
// dresses them its own way. Trails are swept ribbons that draw on over a few ticks and fade; particles are tumbling cubes.
const FX_STYLE = {
  WATER: {c: 0x2F7BFF, k: 0xBFE6FF}, FLAME: {c: 0xFF5A1F, k: 0xFFD36A}, THUNDER: {c: 0xFFD21F, k: 0xFFFFFF},
  WIND: {c: 0x6FE3A0, k: 0xEAFFF2}, STONE: {c: 0x9C8E7E, k: 0xD8CFC2}, MIST: {c: 0xD8E6EE, k: 0xFFFFFF},
  SERPENT: {c: 0x9B5DE5, k: 0xE3C8FF}, FLOWER: {c: 0xFF8FC7, k: 0xFFFFFF}, INSECT: {c: 0xC77DFF, k: 0xF3D9FF},
  LOVE: {c: 0xFF5FA2, k: 0xFFC4DC}, SOUND: {c: 0xE8C547, k: 0xFF9A3A}, BEAST: {c: 0x8D99AE, k: 0xDFE4EA},
  SUN: {c: 0xFF7A00, k: 0xFFE08A}, MOON: {c: 0x8E44FF, k: 0xF3CF6A}};

const FX = (() => {
  const rgb = h => [((h >> 16) & 255) / 255, ((h >> 8) & 255) / 255, (h & 255) / 255];
  const mix = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
  const rnd = (a, b) => a + Math.random() * (b - a);
  const V = (x, y, z) => new THREE.Vector3(x, y, z);
  const group = new THREE.Group();
  let attached = false;

  // ---- ribbons (additive, per-vertex alpha)
  const ribbonMat = new THREE.ShaderMaterial({
    vertexShader: "attribute vec4 rgba; varying vec4 vC; void main(){ vC = rgba; gl_Position = projectionMatrix * modelViewMatrix * vec4(position,1.0); }",
    fragmentShader: "varying vec4 vC; void main(){ gl_FragColor = vec4(vC.rgb * vC.a, vC.a); }",
    transparent: true, depthWrite: false, side: THREE.DoubleSide,
    blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor});
  const ribbons = [];

  /** pairs: [[inner, outer], ...] along the trail. Draws on over `reveal` ticks, holds, fades by `life`. */
  function ribbon(pairs, color, o = {}) {
    const n = pairs.length;
    const pos = new Float32Array(n * 2 * 3), col = new Float32Array(n * 2 * 4), idx = [];
    pairs.forEach(([a, b], i) => { pos.set([a.x, a.y, a.z], i * 6); pos.set([b.x, b.y, b.z], i * 6 + 3); });
    for (let i = 0; i < n - 1; i++) { const a = i * 2; idx.push(a, a + 1, a + 2, a + 1, a + 3, a + 2); }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute("position", new THREE.BufferAttribute(pos, 3));
    geo.setAttribute("rgba", new THREE.BufferAttribute(col, 4));
    geo.setIndex(idx);
    const mesh = new THREE.Mesh(geo, ribbonMat);
    mesh.frustumCulled = false;
    group.add(mesh);
    const r = {mesh, n, inner: rgb(o.inner ?? color), outer: rgb(color), age: 0, life: o.life ?? 14, reveal: o.reveal ?? 3,
      tail: o.tail ?? 1.4, alpha: o.alpha ?? 1, flicker: o.flicker || false, delay: o.delay || 0};
    ribbons.push(r);
    paintRibbon(r);
    return r;
  }
  function paintRibbon(r, alpha = 0) {
    const col = r.mesh.geometry.attributes.rgba.array;
    const a0 = Math.max(0, r.age + alpha - r.delay);
    const head = Math.min(1, a0 / Math.max(0.01, r.reveal)) * (1 + 0.15);
    const fade = a0 < r.reveal ? 1 : Math.max(0, 1 - (a0 - r.reveal) / Math.max(1, r.life - r.reveal));
    const flick = r.flicker ? (Math.random() < 0.3 ? 0.25 : 1) : 1;
    for (let i = 0; i < r.n; i++) {
      const u = i / (r.n - 1);
      let a = 0;
      if (r.age >= r.delay && u <= head) a = Math.max(0, 1 - (head - u) / r.tail);
      a *= fade * r.alpha * flick;
      const s = 0.6 + 0.4 * Math.sin(Math.PI * u);
      col.set([...r.inner, a * s], i * 8);
      col.set([...r.outer, a * 0.55 * s], i * 8 + 4);
    }
    r.mesh.geometry.attributes.rgba.needsUpdate = true;
  }

  // ---- cubes (instanced). glow = additive light; solid = lit block; cloud = translucent lit block with its own fade.
  // Solid and cloud cubes use a small shader: simple sun/sky lighting plus a darker rim on every face, like a block.
  const MAX = 3000;
  const BLOCK_VS = `
    attribute float instanceAlpha;
    varying vec3 vCol; varying float vA; varying float vL; varying vec2 vUv;
    void main() {
      vec3 n = normalize(mat3(modelMatrix * instanceMatrix) * normal);
      vL = 0.5 + 0.38 * max(dot(n, normalize(vec3(0.35, 1.0, 0.25))), 0.0) + 0.12 * max(n.y, 0.0);
      vCol = instanceColor; vA = instanceAlpha; vUv = uv;
      gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(position, 1.0);
    }`;
  const BLOCK_FS = `
    varying vec3 vCol; varying float vA; varying float vL; varying vec2 vUv;
    void main() {
      float e = max(abs(vUv.x - 0.5), abs(vUv.y - 0.5));
      float rim = e > 0.40 ? 0.78 : 1.0;
      gl_FragColor = vec4(vCol * vL * rim, vA);
    }`;
  const blockGeo = () => {
    const g = new THREE.BoxGeometry(1, 1, 1);
    g.setAttribute("instanceAlpha", new THREE.InstancedBufferAttribute(new Float32Array(MAX).fill(1), 1));
    return g;
  };
  const glowMesh = new THREE.InstancedMesh(new THREE.BoxGeometry(1, 1, 1), new THREE.MeshBasicMaterial({transparent: true, blending: THREE.AdditiveBlending, depthWrite: false}), MAX);
  const solidMesh = new THREE.InstancedMesh(blockGeo(), new THREE.ShaderMaterial({vertexShader: BLOCK_VS, fragmentShader: BLOCK_FS}), MAX);
  const cloudMesh = new THREE.InstancedMesh(blockGeo(), new THREE.ShaderMaterial({vertexShader: BLOCK_VS, fragmentShader: BLOCK_FS, transparent: true, depthWrite: false}), MAX);
  for (const m of [glowMesh, solidMesh, cloudMesh]) {
    m.instanceColor = new THREE.InstancedBufferAttribute(new Float32Array(MAX * 3), 3);
    m.frustumCulled = false; m.count = 0; group.add(m);
  }
  cloudMesh.renderOrder = 2;
  const cubes = [];
  /** One cube particle. o: {vel, size, life, gravity, drag, glow, cloud, alpha, fadeAt, flat, spin, grow, floor} */
  function cube(p, color, o = {}) {
    if (cubes.length > MAX * 2.4) return;
    const c = rgb(color), j = o.cloud ? rnd(0.92, 1.06) : 1;
    cubes.push({p: p.clone(), v: o.vel ? o.vel.clone() : V(0, 0, 0), size: o.size ?? 0.08, life: o.life ?? 20, age: 0,
      prev: p.clone(), g: o.gravity ?? 0.02, drag: o.drag ?? 0.92, glow: o.cloud ? false : (o.glow ?? true), cloud: o.cloud || false,
      alpha: o.alpha ?? 1, fadeAt: o.fadeAt ?? 0.6, c: c.map(v => Math.min(1, v * j)), flat: o.flat || 0,
      rot: o.cloud ? new THREE.Euler(0, rnd(0, 6), 0) : new THREE.Euler(rnd(0, 6), rnd(0, 6), rnd(0, 6)),
      spin: o.spin ?? 0.25, grow: o.grow || 0, floor: o.floor ?? 0});
  }
  /** A voxel cloud: a cluster of overlapping translucent blocks that drift, slow down, swell and fade together. */
  function puff(p, color, o = {}) {
    const n = o.n ?? (3 + Math.floor(Math.random() * 4)), s = o.size ?? 0.3, vel = o.vel || V(0, 0, 0);
    for (let i = 0; i < n; i++) {
      const off = V(rnd(-0.5, 0.5) * s, rnd(-0.2, 0.35) * s, rnd(-0.5, 0.5) * s);
      cube(p.clone().add(off), color, {vel: vel.clone().add(V(rnd(-0.004, 0.004), rnd(-0.002, 0.004), rnd(-0.004, 0.004))),
        size: s * rnd(0.55, 1.0), life: (o.life ?? 60) * rnd(0.85, 1.15), gravity: o.gravity ?? -0.0006, drag: o.drag ?? 0.9,
        cloud: true, alpha: o.alpha ?? 0.6, fadeAt: o.fadeAt ?? 0.65, spin: o.spin ?? 0.004, grow: o.grow ?? 0.5});
    }
  }
  const tmpM = new THREE.Matrix4(), tmpQ = new THREE.Quaternion(), tmpS = new THREE.Vector3(), tmpC = new THREE.Color();
  const tmpP = new THREE.Vector3();
  function paintCubes(alpha = 1) {
    let g = 0, s = 0, c = 0;
    const sa = solidMesh.geometry.attributes.instanceAlpha.array, ca = cloudMesh.geometry.attributes.instanceAlpha.array;
    for (const k of cubes) {
      const t = Math.min(1, (k.age + alpha) / k.life);
      let sz, a = 1;
      if (k.cloud) {
        sz = k.size * (1 + k.grow * t);
        a = k.alpha * Math.min(1, t / 0.04) * (t > k.fadeAt ? 1 - (t - k.fadeAt) / (1 - k.fadeAt) : 1);
      } else {
        sz = k.size * (1 + k.grow * t) * (t > 0.6 ? 1 - (t - 0.6) / 0.4 : 1);
      }
      tmpQ.setFromEuler(k.rot);
      tmpS.set(sz, k.flat ? sz * 0.25 : (k.cloud ? sz * 0.72 : sz), sz);
      tmpM.compose(tmpP.copy(k.prev).lerp(k.p, alpha), tmpQ, tmpS);
      tmpC.setRGB(...k.c);
      if (k.cloud) { if (c < MAX) { cloudMesh.setMatrixAt(c, tmpM); cloudMesh.setColorAt(c, tmpC); ca[c] = a; c++; } }
      else if (k.glow) { if (g < MAX) { glowMesh.setMatrixAt(g, tmpM); glowMesh.setColorAt(g, tmpC); g++; } }
      else if (s < MAX) { solidMesh.setMatrixAt(s, tmpM); solidMesh.setColorAt(s, tmpC); sa[s] = 1; s++; }
    }
    glowMesh.count = g; solidMesh.count = s; cloudMesh.count = c;
    for (const m of [glowMesh, solidMesh, cloudMesh]) {
      m.instanceMatrix.needsUpdate = true;
      if (m.instanceColor) m.instanceColor.needsUpdate = true;
    }
    solidMesh.geometry.attributes.instanceAlpha.needsUpdate = cloudMesh.geometry.attributes.instanceAlpha.needsUpdate = true;
  }

  function tick() {
    for (let i = ribbons.length - 1; i >= 0; i--) {
      const r = ribbons[i]; r.age++;
      if (r.age > r.life + r.delay) { group.remove(r.mesh); r.mesh.geometry.dispose(); ribbons.splice(i, 1); }
    }
    for (let i = cubes.length - 1; i >= 0; i--) {
      const k = cubes[i]; k.age++;
      k.prev.copy(k.p);
      k.v.y -= k.g; k.v.multiplyScalar(k.drag); k.p.add(k.v);
      if (k.p.y < k.floor + k.size / 2 && k.g > 0) { k.p.y = k.floor + k.size / 2; k.v.y *= -0.35; k.v.x *= 0.6; k.v.z *= 0.6; }
      k.rot.x += k.spin * 0.6; k.rot.y += k.spin;
      if (k.age >= k.life) cubes.splice(i, 1);
    }
  }
  function frame(alpha = 0) {
    for (const r of ribbons) paintRibbon(r, alpha);
    paintCubes(alpha);
  }

  // ---- geometry helpers
  /** Points of an arc: yaw/width in radians, same convention as the viewer demo (dir = sin, cos). */
  function arcPoints(c, r, yaw, width, tilt, n) {
    const out = [];
    for (let i = 0; i <= n; i++) {
      const t = i / n, a = yaw - width / 2 + width * t;
      out.push({t, a, p: V(c.x + Math.sin(a) * r, c.y + tilt * (t - 0.5) * 2, c.z + Math.cos(a) * r), d: V(Math.sin(a), 0, Math.cos(a))});
    }
    return out;
  }
  /** A crescent sheet: thick in the middle, sharp at both ends, lying in the plane of the cut. */
  function crescent(pts, thick, color, o) {
    return ribbon(pts.map(q => {
      const w = thick * Math.pow(Math.sin(Math.PI * q.t), 0.7);
      return [q.p.clone().addScaledVector(q.d, -w), q.p.clone().addScaledVector(q.d, w * 0.25)];
    }), color, o);
  }
  /** Two crossed thin ribbons along a polyline so it reads as a 3D streak from any angle. */
  function streak(points, width, color, o = {}) {
    const dirAt = i => points[Math.min(points.length - 1, i + 1)].clone().sub(points[Math.max(0, i - 1)]).normalize();
    const up = V(0, 1, 0);
    const mk = (side) => ribbon(points.map((p, i) => {
      const d = dirAt(i);
      let s = side === 0 ? new THREE.Vector3().crossVectors(d, up) : up.clone();
      if (s.lengthSq() < 1e-4) s = V(1, 0, 0);
      s.normalize();
      if (side === 1) s.sub(d.clone().multiplyScalar(s.dot(d))).normalize();
      const t = i / (points.length - 1), w = width * (o.taper === false ? 1 : 0.35 + 0.65 * Math.sin(Math.PI * t));
      return [p.clone().addScaledVector(s, -w), p.clone().addScaledVector(s, w)];
    }), color, o);
    mk(0); mk(1);
  }
  function jagged(a, b, segs, amp) {
    const pts = [a.clone()];
    const d = b.clone().sub(a);
    for (let i = 1; i < segs; i++) {
      const p = a.clone().addScaledVector(d, i / segs);
      p.add(V(rnd(-amp, amp), rnd(-amp, amp), rnd(-amp, amp)));
      pts.push(p);
    }
    pts.push(b.clone());
    return pts;
  }
  function bolt(a, b, o = {}) {
    const len = a.distanceTo(b);
    streak(jagged(a, b, Math.max(4, Math.round(len * 5)), 0.18 + len * 0.03), 0.05, 0xFFF2A0, {inner: 0xFFFFFF, life: o.life ?? 7, reveal: 1, tail: 9, flicker: true, taper: false, delay: o.delay});
  }

  // ---- style dressing for particles along a path
  function dress(key, pts, intensity = 1) {
    volume(key, pts, intensity);
    const st = FX_STYLE[key];
    const n = Math.round(pts.length * 1.0 * intensity);
    for (let i = 0; i < n; i++) {
      const q = pts[Math.floor(Math.random() * pts.length)];
      const p = q.p ? q.p : q;
      const out = q.d ? q.d.clone().multiplyScalar(rnd(0.01, 0.05)) : V(rnd(-0.03, 0.03), 0, rnd(-0.03, 0.03));
      switch (key) {
        case "WATER": cube(p, Math.random() < 0.5 ? 0x5AA0FF : 0xCFEAFF, {vel: out.add(V(0, rnd(0.04, 0.1), 0)), size: rnd(0.05, 0.1), life: 26, gravity: 0.012, glow: Math.random() < 0.4}); break;
        case "FLAME": case "SUN":
          cube(p, Math.random() < 0.5 ? 0xFFB020 : 0xFF5A1F, {vel: out.add(V(0, rnd(0.02, 0.06), 0)), size: rnd(0.07, 0.14), life: rnd(14, 24), gravity: -0.003, grow: -0.4});
          if (Math.random() < 0.3) cube(p, 0x3A3A3A, {vel: V(0, 0.03, 0), size: 0.12, life: 30, gravity: -0.002, glow: false, grow: 0.8}); break;
        case "THUNDER": cube(p, Math.random() < 0.5 ? 0xFFFFFF : 0xFFE24A, {vel: V(rnd(-0.12, 0.12), rnd(-0.05, 0.12), rnd(-0.12, 0.12)), size: rnd(0.03, 0.06), life: 9, gravity: 0.01, drag: 0.85}); break;
        case "WIND": cube(p, Math.random() < 0.6 ? 0xEAFFF2 : 0x8FE8B6, {vel: out.add(V(0, rnd(0, 0.03), 0)).multiplyScalar(2), size: rnd(0.04, 0.08), life: 22, gravity: -0.001, glow: Math.random() < 0.5, spin: 0.5}); break;
        case "STONE": cube(p, [0x7F7F7F, 0x6A6A6A, 0x8D8579, 0x5C5C5C][Math.floor(Math.random() * 4)], {vel: out.add(V(0, rnd(0.05, 0.14), 0)), size: rnd(0.08, 0.18), life: 40, gravity: 0.018, glow: false}); break;
        case "MIST": cube(p, 0xFFFFFF, {vel: out.multiplyScalar(0.8).add(V(0, rnd(0, 0.01), 0)), size: rnd(0.04, 0.07), life: 30, gravity: -0.0005, drag: 0.94, spin: 0.1}); break;
        case "SERPENT": cube(p, Math.random() < 0.5 ? 0xB47CFF : 0x6B3FA8, {vel: out, size: rnd(0.04, 0.08), life: 20, gravity: 0}); break;
        case "FLOWER": cube(p, [0xFF8FC7, 0xFFC1DF, 0xFFFFFF][Math.floor(Math.random() * 3)], {vel: out.add(V(0, rnd(0.01, 0.04), 0)), size: rnd(0.07, 0.11), life: 45, gravity: 0.002, drag: 0.96, flat: 1, glow: false, spin: 0.12}); break;
        case "INSECT": cube(p, Math.random() < 0.5 ? 0xD8A8FF : 0xFFFFFF, {vel: out.add(V(0, rnd(0, 0.03), 0)), size: rnd(0.05, 0.08), life: 30, gravity: 0, flat: 1, spin: 0.4}); break;
        case "LOVE": cube(p, Math.random() < 0.5 ? 0xFF5FA2 : 0xFFC4DC, {vel: out.add(V(0, rnd(0.01, 0.05), 0)), size: rnd(0.06, 0.1), life: 28, gravity: -0.001}); break;
        case "SOUND": cube(p, Math.random() < 0.5 ? 0xFFB040 : 0xE8C547, {vel: out.multiplyScalar(2.5), size: rnd(0.05, 0.09), life: 16, gravity: 0.006}); break;
        case "BEAST": cube(p, Math.random() < 0.5 ? 0xC9CED6 : 0x5E6470, {vel: out.add(V(0, rnd(0.02, 0.08), 0)), size: rnd(0.05, 0.1), life: 22, gravity: 0.012, glow: false}); break;
        case "MOON": cube(p, Math.random() < 0.6 ? 0xB98AFF : 0xF3CF6A, {vel: out, size: rnd(0.04, 0.08), life: 26, gravity: 0, spin: 0.35}); break;
      }
    }
  }
  /** The volumetric layer: voxel clouds (smoke, dust, foam, blossoms, void) that give each style body. */
  function volume(key, pts, intensity = 1) {
    if (key === "MIST") { mistBank(pts, intensity); return; }
    const m = Math.max(1, Math.round(pts.length * 0.2 * intensity));
    for (let i = 0; i < m; i++) {
      const q = pts[Math.floor(Math.random() * pts.length)];
      const p = q.p ? q.p.clone() : q.clone();
      const d = q.d ? q.d.clone() : V(rnd(-1, 1), 0, rnd(-1, 1)).normalize();
      switch (key) {
        case "WATER": puff(p, Math.random() < 0.5 ? 0xA9D4FF : 0xE6F4FF, {vel: d.multiplyScalar(0.05).add(V(0, 0.025, 0)), size: rnd(0.16, 0.26), life: 28, alpha: 0.55, gravity: 0.003, drag: 0.92, grow: 0.3, n: 4}); break;
        case "FLAME": case "SUN":
          for (let k = 0; k < 3; k++) cube(p.clone().add(V(rnd(-0.1, 0.1), k * 0.12, rnd(-0.1, 0.1))), [0xFFE08A, 0xFF9A1F, 0xFF4A10][k], {vel: V(0, rnd(0.02, 0.04), 0), size: 0.16 - k * 0.03, life: rnd(12, 20), gravity: -0.002, spin: 0.05});
          puff(p.clone().add(V(0, 0.3, 0)), key === "SUN" ? 0x4A3A2A : 0x2E2A2A, {vel: V(0, 0.025, 0), size: rnd(0.24, 0.34), life: 55, alpha: 0.5, gravity: -0.0012, grow: 0.9}); break;
        case "THUNDER": for (let k = 0; k < 4; k++) cube(p.clone().add(V(rnd(-0.2, 0.2), rnd(-0.2, 0.2), rnd(-0.2, 0.2))), 0xFFF3A0, {size: rnd(0.06, 0.12), life: 4, gravity: 0, spin: 0.6, grow: 1}); break;
        case "WIND": puff(p, 0xD6E8DC, {vel: d.multiplyScalar(0.12).add(V(0, 0.01, 0)), size: rnd(0.16, 0.24), life: 32, alpha: 0.4, drag: 0.9, grow: 0.6, n: 3}); break;
        case "STONE": puff(p.clone().add(V(0, -0.3, 0)), 0xA89F8E, {vel: d.multiplyScalar(0.04).add(V(0, 0.02, 0)), size: rnd(0.3, 0.45), life: 70, alpha: 0.55, gravity: -0.0004, grow: 0.8}); break;
        case "SERPENT": puff(p, 0x6B4A8A, {vel: d.multiplyScalar(0.03), size: rnd(0.2, 0.3), life: 40, alpha: 0.45, n: 4}); break;
        case "FLOWER": puff(p, Math.random() < 0.5 ? 0xFFB7D9 : 0xFFE3F0, {vel: d.multiplyScalar(0.03).add(V(0, 0.01, 0)), size: rnd(0.14, 0.2), life: 36, alpha: 0.75, gravity: 0.001, grow: 0.2, n: 5}); break;
        case "INSECT": for (let k = 0; k < 3; k++) cube(p.clone().add(V(rnd(-0.3, 0.3), rnd(-0.2, 0.3), rnd(-0.3, 0.3))), k ? 0xE6C8FF : 0x9B6BFF, {vel: V(rnd(-0.02, 0.02), rnd(0.01, 0.03), rnd(-0.02, 0.02)), size: 0.09, life: 40, gravity: 0, flat: 1, spin: 0.5}); break;
        case "LOVE": puff(p, Math.random() < 0.5 ? 0xFF9CC4 : 0xFFD1E3, {vel: d.multiplyScalar(0.03).add(V(0, 0.015, 0)), size: rnd(0.16, 0.24), life: 34, alpha: 0.6, n: 4}); break;
        case "SOUND": puff(p, 0x5A5040, {vel: d.multiplyScalar(0.08).add(V(0, 0.02, 0)), size: rnd(0.25, 0.35), life: 40, alpha: 0.5, grow: 1}); break;
        case "BEAST": puff(p.clone().add(V(0, -0.4, 0)), 0x8A8070, {vel: d.multiplyScalar(0.06).add(V(0, 0.015, 0)), size: rnd(0.22, 0.32), life: 40, alpha: 0.45, grow: 0.7}); break;
        case "MOON": puff(p, Math.random() < 0.7 ? 0x3A1E5E : 0x5E3A8E, {vel: d.multiplyScalar(0.04), size: rnd(0.25, 0.4), life: 75, alpha: 0.45, gravity: 0, grow: 0.6}); break;
      }
    }
  }

  /** Mist: dense banks of voxel cloud that burst outward from the cut, slow to a hover, swell, and linger for seconds. */
  function mistBank(pts, intensity = 1) {
    const m = Math.max(2, Math.round(pts.length * 0.75 * intensity));
    for (let i = 0; i < m; i++) {
      const q = pts[Math.floor(Math.random() * pts.length)];
      const p = (q.p ? q.p : q).clone().add(V(rnd(-0.2, 0.2), rnd(-0.25, 0.25), rnd(-0.2, 0.2)));
      const d = q.d ? q.d.clone() : V(rnd(-1, 1), 0, rnd(-1, 1)).normalize();
      const out = d.multiplyScalar(rnd(0.05, 0.13)).add(V(rnd(-0.03, 0.03), rnd(-0.005, 0.02), rnd(-0.03, 0.03)));
      puff(p, Math.random() < 0.75 ? 0xEEF3F6 : 0xC9D6DE, {vel: out, size: rnd(0.32, 0.58), life: rnd(95, 140), alpha: rnd(0.28, 0.42), gravity: -0.0003, drag: 0.89, grow: 0.8, fadeAt: 0.62, n: 4 + Math.floor(Math.random() * 3)});
    }
    // a low layer of ground fog that rolls out under the cut
    const y = (pts[0].p ? pts[0].p : pts[0]).y - 1.0;
    for (let i = 0; i < Math.round(m / 3); i++) {
      const q = pts[Math.floor(Math.random() * pts.length)];
      const p = (q.p ? q.p : q).clone(); p.y = Math.max(0.15, y + 0.15);
      const d = q.d ? q.d.clone() : V(rnd(-1, 1), 0, rnd(-1, 1)).normalize();
      puff(p, 0xDDE6EC, {vel: d.multiplyScalar(rnd(0.06, 0.1)), size: rnd(0.4, 0.6), life: rnd(110, 150), alpha: 0.28, gravity: 0, drag: 0.9, grow: 1.0, fadeAt: 0.6, n: 5});
    }
  }

  // ---- public primitives
  function arc(key, c, r, yaw, width, tilt, o = {}) {
    const st = FX_STYLE[key];
    const n = Math.max(24, Math.round(width * r * 10));
    const pts = arcPoints(c, r, yaw, width, tilt, n);
    const thick = 0.3 + r * 0.07;
    const inner = mix(rgb(st.k), [1, 1, 1], 0.4);
    crescent(pts, thick, st.c, {inner: (inner[0] * 255 << 16) | (inner[1] * 255 << 8) | (inner[2] * 255), life: o.life ?? 14, reveal: o.light ? 1 : 3});
    if (o.light) { dress(key, pts, 0.25); return; }
    // two faint sheets above and below give the trail real thickness
    for (const dy of [-0.07, 0.07]) crescent(pts.map(q => ({t: q.t, d: q.d, p: q.p.clone().add(V(0, dy, 0))})), thick * 0.85, st.c, {life: 12, reveal: 3, alpha: 0.4});
    // a thin bright edge line along the blade's path
    streak(pts.map(q => q.p), 0.025, st.k, {inner: 0xFFFFFF, life: 10, reveal: 3, tail: 1.2});
    switch (key) {
      case "WATER":   // a second flowing band that rolls over the first like a wave
        crescent(arcPoints(c.clone().add(V(0, 0.18, 0)), r * 0.92, yaw + 0.08, width * 0.95, -tilt + 0.25, n), thick * 0.7, 0x7FC4FF, {inner: 0xEAF6FF, life: 16, reveal: 4, delay: 1, alpha: 0.8});
        break;
      case "FLAME": case "SUN":
        crescent(arcPoints(c.clone().add(V(0, 0.12, 0)), r * 1.05, yaw, width, tilt, n), thick * 1.25, key === "SUN" ? 0xFF4A00 : 0xC81E00, {inner: 0xFFB020, life: 12, reveal: 3, delay: 1, alpha: 0.7});
        break;
      case "THUNDER":
        for (let i = 0; i < 3; i++) {
          const a = pts[Math.floor(Math.random() * pts.length / 2)].p, b = pts[Math.floor(pts.length / 2 + Math.random() * pts.length / 2)].p;
          bolt(a.clone().add(V(0, rnd(-0.3, 0.3), 0)), b.clone().add(V(0, rnd(-0.3, 0.3), 0)), {delay: i});
        }
        break;
      case "WIND":
        for (let k = 0; k < 3; k++) {
          const hel = pts.map(q => q.p.clone().add(V(0, Math.sin(q.t * Math.PI * 4 + k * 2.1) * 0.35, 0)).addScaledVector(q.d, Math.cos(q.t * Math.PI * 4 + k * 2.1) * 0.35));
          streak(hel, 0.03, 0xDFFFEF, {inner: 0xFFFFFF, life: 14, reveal: 4, delay: k, alpha: 0.7});
        }
        break;
      case "SERPENT": {
        const wv = pts.map(q => q.p.clone().add(V(0, Math.sin(q.t * Math.PI * 6) * 0.25, 0)));
        streak(wv, 0.08, 0x9B5DE5, {inner: 0xE3C8FF, life: 16, reveal: 5});
        break; }
      case "MIST":
        crescent(arcPoints(c, r * 1.1, yaw, width * 1.1, tilt, n), thick * 2.2, 0xBFCFD8, {inner: 0xFFFFFF, life: 24, reveal: 4, alpha: 0.35});
        break;
      case "SOUND":
        ring(key, pts[Math.floor(pts.length / 2)].p, 0.9, {vertical: true});
        break;
      case "BEAST":
        crescent(arcPoints(c.clone().add(V(0, 0.25, 0)), r * 0.95, yaw, width, tilt, n).map(q => { q.p.addScaledVector(q.d, (Math.floor(q.t * 14) % 2) * 0.1); return q; }), thick * 0.6, 0xC9CED6, {life: 12, reveal: 3, delay: 1});
        break;
      case "MOON":
        for (let i = 0; i < 4; i++) {
          const cc = c.clone().add(V(rnd(-r, r) * 0.8, rnd(-0.4, 0.6), rnd(-r, r) * 0.8));
          crescent(arcPoints(cc, rnd(0.3, 0.7), rnd(0, 6.28), rnd(1.6, 2.6), rnd(-0.3, 0.3), 18), 0.14, 0x8E44FF, {inner: 0xF3CF6A, life: 16, reveal: 2, delay: 2 + i * 2});
        }
        break;
    }
    dress(key, pts);
  }

  /** Ground shockwave: an expanding flat ring. o.vertical stands it up (sound blasts). */
  function ring(key, c, r, o = {}) {
    const st = FX_STYLE[key];
    const steps = o.light ? 1 : 3;
    for (let s = 0; s < steps; s++) {
      const rr = r * (0.45 + 0.55 * (s + 1) / steps), n = Math.round(30 + rr * 14);
      const pairs = [];
      for (let i = 0; i <= n; i++) {
        const a = i / n * Math.PI * 2;
        const d = o.vertical ? V(Math.cos(a), Math.sin(a), 0) : V(Math.cos(a), 0, Math.sin(a));
        pairs.push([c.clone().addScaledVector(d, rr - 0.12 - rr * 0.08), c.clone().addScaledVector(d, rr)]);
      }
      ribbon(pairs, s === steps - 1 ? st.c : st.k, {inner: st.k, life: 12 + s * 2, reveal: 1, tail: 3, delay: s * 2, alpha: 0.9});
    }
    if (o.light) return;
    const pts = [];
    for (let i = 0; i < 24; i++) { const a = i / 24 * Math.PI * 2; pts.push({p: c.clone().add(V(Math.cos(a) * r, 0.05, Math.sin(a) * r)), d: V(Math.cos(a), 0.3, Math.sin(a))}); }
    dress(key, pts, 0.8);
  }

  function line(key, a, b) {
    const st = FX_STYLE[key];
    const n = Math.max(10, Math.round(a.distanceTo(b) * 6));
    const pts = []; for (let i = 0; i <= n; i++) pts.push(a.clone().lerp(b, i / n));
    streak(pts, 0.16, st.c, {inner: st.k, life: 14, reveal: 2});
    streak(pts, 0.03, 0xFFFFFF, {life: 9, reveal: 2});
    if (key === "THUNDER") { bolt(a, b); bolt(a.clone().add(V(0, 0.2, 0)), b.clone().add(V(0, -0.1, 0)), {delay: 1}); }
    if (key === "WATER") streak(pts.map((p, i) => p.clone().add(V(0, Math.sin(i / n * Math.PI * 5) * 0.2, Math.cos(i / n * Math.PI * 5) * 0.2))), 0.06, 0x7FC4FF, {inner: 0xEAF6FF, life: 16, reveal: 3});
    if (key === "FLAME" || key === "SUN") streak(pts, 0.32, 0xC81E00, {inner: 0xFFB020, life: 12, reveal: 2, alpha: 0.6});
    dress(key, pts.map(p => ({p, d: V(rnd(-1, 1), 0.3, rnd(-1, 1)).normalize()})));
  }

  function cross(key, p, s, yaw) {
    const side = V(Math.cos(yaw), 0, -Math.sin(yaw));
    line(key, p.clone().addScaledVector(side, s).add(V(0, s, 0)), p.clone().addScaledVector(side, -s).add(V(0, -s, 0)));
    line(key, p.clone().addScaledVector(side, -s).add(V(0, s, 0)), p.clone().addScaledVector(side, s).add(V(0, -s, 0)));
  }

  /** Hit spark: a quick star of glowing cubes plus the style's own debris. */
  function impact(key, p) {
    const st = FX_STYLE[key];
    for (let i = 0; i < 10; i++) {
      const d = V(rnd(-1, 1), rnd(-0.3, 1), rnd(-1, 1)).normalize();
      cube(p, i % 2 ? 0xFFFFFF : st.k, {vel: d.multiplyScalar(rnd(0.08, 0.16)), size: rnd(0.04, 0.07), life: 8, gravity: 0.01, drag: 0.8});
    }
    cube(p, st.c, {size: 0.35, life: 5, gravity: 0, grow: 1.5, spin: 0.6});
    if (key === "FLAME" || key === "SUN") for (let i = 0; i < 8; i++) cube(p.clone().add(V(rnd(-0.3, 0.3), rnd(-0.6, 0.3), rnd(-0.3, 0.3))), 0xFF8A20, {vel: V(0, rnd(0.02, 0.05), 0), size: 0.1, life: 22, gravity: -0.002, grow: -0.5});
    if (key === "SOUND") ring(key, p, 0.7, {vertical: true});
    dress(key, [{p, d: V(0, 1, 0)}, {p, d: V(1, 0, 0)}, {p, d: V(-1, 0, 0)}, {p, d: V(0, 0, 1)}], 4);
  }

  /** Ground slam: shockwave rings and a spray of block debris from the floor. */
  function slam(key, c, r) {
    ring(key, c.clone().setY(c.y + 0.05), r);
    const ground = [0x5D8C2E, 0x79553A, 0x6A6A6A, 0x8A5E3C];
    for (let i = 0; i < 40; i++) {
      const a = rnd(0, 6.28), d = rnd(0.2, r);
      cube(c.clone().add(V(Math.cos(a) * d, 0.1, Math.sin(a) * d)), ground[i % 4], {vel: V(Math.cos(a) * 0.04, rnd(0.1, 0.22), Math.sin(a) * 0.04), size: rnd(0.1, 0.2), life: 40, gravity: 0.02, glow: false, floor: c.y});
    }
    for (let i = 0; i < 22; i++) {
      const a = rnd(0, 6.28), d = rnd(0.3, r);
      puff(c.clone().add(V(Math.cos(a) * d, 0.25, Math.sin(a) * d)), Math.random() < 0.5 ? 0xB0A898 : 0x8E8577, {vel: V(Math.cos(a) * 0.07, 0.015, Math.sin(a) * 0.07), size: rnd(0.35, 0.5), life: rnd(60, 90), alpha: 0.5, drag: 0.9, grow: 0.9});
    }
  }

  return {
    attach(scene) { if (!attached) { scene.add(group); attached = true; } },
    clear() { for (const r of ribbons) { group.remove(r.mesh); r.mesh.geometry.dispose(); } ribbons.length = 0; cubes.length = 0; paintCubes(); },
    tick, frame, arc, ring, line, cross, impact, slam, cube, puff, bolt, streak, crescent, arcPoints, dress, mistBank, V, rnd,
  };
})();
