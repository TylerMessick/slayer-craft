#!/usr/bin/env python3
"""All sounds, synthesized from scratch (numpy + scipy) and encoded to mono OGG Vorbis."""
import json, os, subprocess, tempfile, wave
import numpy as np
from scipy.signal import butter, sosfilt
SR = 44100; A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/slayercraft'); rng = np.random.default_rng(7)
n_ = lambda s: int(SR * s); tt = lambda s: np.arange(n_(s)) / SR; noise = lambda s: rng.standard_normal(n_(s))
def flt(x, kind, f, o=2): return sosfilt(butter(o, np.array(f) / (SR / 2), kind, output='sos'), x)
bp = lambda x, a, b: flt(x, 'band', [a, b]); lp = lambda x, f: flt(x, 'low', f); hp = lambda x, f: flt(x, 'high', f)
def env(s, a, d, k=1.0): t = tt(s); return np.minimum(1, t / a) * np.exp(-np.maximum(0, t - a) / d) ** k
def bell(s, c, w): return np.exp(-((tt(s) - c) / w) ** 2)
def sweep(f0, f1, s, k=1.0): f = f0 * (f1 / f0) ** ((tt(s) / s) ** k); return np.sin(2 * np.pi * np.cumsum(f) / SR)
def moving(x, f0, f1, q=.5, blocks=48):                 # band that glides from f0 to f1
    out = np.zeros_like(x); L = len(x) // blocks + 1; w = np.hanning(2 * L)
    for i in range(-1, blocks + 1):
        a = i * L; f = f0 * (f1 / f0) ** np.clip((i + 1) / blocks, 0, 1); lo, hi = max(0, a), min(len(x), a + 2 * L)
        if hi > lo: pre = max(0, lo - 1500); out[lo:hi] += bp(x[pre:hi], f * (1 - q), min(20000, f * (1 + q)))[lo - pre:] * w[lo - a:hi - a]
    return out
def bubbles(s, rate, lo=300, hi=1500):
    y = np.zeros(n_(s))
    for _ in range(int(rate * s)):
        L = .02 + rng.random() * .07; f = lo * (hi / lo) ** rng.random(); b = sweep(f, f * (1.5 + rng.random()), L) * env(L, .003, L / 4); i = int(rng.random() * max(1, len(y) - len(b))); y[i:i + len(b)] += b * (.2 + rng.random() * .8)
    return y
def add(*xs): L = max(map(len, xs)); return sum(np.pad(x, (0, L - len(x))) for x in xs)
def delay(x, s): return np.concatenate([np.zeros(n_(s)), x])
def room(x, s=.35, g=.25): t = noise(s) * np.exp(-tt(s) * 14); y = np.convolve(x, lp(t, 5000))[:len(x) + n_(s)]; y = y / (abs(y).max() + 1e-9) * abs(x).max() * g; return add(x, y)
def steel(s, f, bright=1.0, seed=0):
    r = np.random.default_rng(seed); y = np.zeros(n_(s)); t = tt(s)
    for k, m in enumerate((1, 1.51, 2.32, 2.76, 3.93, 5.19, 6.71, 8.4, 10.1)): y += np.sin(2 * np.pi * f * m * (1 + r.normal() * .004) * t + r.random() * 6) * np.exp(-t * (5 + k * 3.2)) * bright ** k / (1 + k * .35)
    return y
S = {}
def bellnote_(f, s): return sum(np.sin(2 * np.pi * f * m * tt(s)) * np.exp(-tt(s) * k) * g for m, k, g in ((1, 2.2, 1), (2.01, 3.5, .4), (3.02, 6, .18)))
def rush(s, f0, f1, c, w, wet=1.0): return moving(noise(s), f0, f1) * bell(s, c, w) + lp(noise(s), 420) * bell(s, c + .05, w * 1.3) * .8 * wet + bubbles(s, 60, 400, 2200) * bell(s, c + .14, w * 1.8) * .35 * wet
for i in range(3): S['water_slash%d' % (i + 1)] = room(add(rush(.75, 500 + i * 60, 3400 - i * 300, .13, .07), hp(noise(.75), 5000) * bell(.75, .15, .04) * .35))
S['water_wheel'] = room(add(rush(1.2, 280, 1900, .33, .17), delay(rush(.8, 1900, 500, .15, .12), .35)))
S['water_flow1'] = room(add(*[delay(rush(.7, 420 + 60 * k, 2300, .13, .08) * .8, .34 * k) for k in range(5)], bubbles(2.0, 40) * .25))
S['water_tide1'] = room(rush(.9, 200, 1700, .16, .09)); S['water_tide2'] = room(add(rush(1.5, 120, 1300, .20, .13), sweep(95, 34, 1.5) * env(1.5, .01, .3) * 1.5, delay(hp(noise(1.1), 2600) * env(1.1, .02, .3) * .3, .18)), .6, .4)
S['water_rain'] = room(add(moving(noise(1.3), 700, 2600, .35) * bell(1.3, .5, .2) * .5, *[delay(bubbles(.12, 40, 900, 3200) * .4, .5 + rng.random() * 1.6) for _ in range(26)], hp(noise(2.6), 3800) * bell(2.6, 1.3, .6) * .10), .8, .5)
# mist: air instead of water. No splash and no bubbles; the edge is felt rather than heard
def hush(s, f0, f1, c, w, q=.4): return moving(noise(s), f0, f1, q) * bell(s, c, w) + bp(noise(s), 180, 520) * bell(s, c + .04, w * 1.6) * .35
for i in range(3): S['mist_cut%d' % (i + 1)] = room(add(hush(.55, 900 + 160 * i, 4800 - 500 * i, .10, .045), hp(noise(.55), 6500) * bell(.55, .11, .025) * .35, delay(hush(.7, 1600, 500, .16, .12) * .35, .08)), .7, .45)
S['mist_thrust'] = room(add(hush(.9, 500, 5600, .15, .05), delay(steel(.7, 2600, .8, 41) * .16, .13), delay(hush(.9, 2400, 380, .22, .17) * .5, .12)), .9, .5)
S['mist_swirl'] = room(add(*[delay(hush(.7, 420 + 160 * k, 2600 + 500 * k, .15, .10) * (.7 + .15 * k), .20 * k) for k in range(3)], delay(hush(1.2, 2400, 300, .35, .25) * .5, .5)), .9, .5)
S['mist_shift'] = room(add(hush(.8, 260, 1500, .10, .06) * .7, delay(hush(.6, 1200, 6200, .10, .04), .12), delay(hush(1.1, 1800, 260, .30, .24) * .5, .2)), .9, .55)
S['mist_sea'] = room(add(bp(noise(2.4), 160, 700) * bell(2.4, 1.1, .7) * .9, *[delay(hush(.6, 600, 3000, .13, .07) * .55, .16 + .21 * k) for k in range(6)], delay(hush(1.0, 300, 4200, .2, .09), 1.3)), 1.1, .5)
S['mist_lunar'] = room(add(hush(1.0, 300, 2600, .25, .14) * .7, *[delay(hush(.35, 1800 + 300 * k, 5200, .07, .03) * .5, .30 + .10 * k) for k in range(5)], *[delay(bellnote_(f, 1.4) * .10, .25 + .12 * k) for k, f in enumerate((880, 1174.7, 1318.5))], delay(hush(.9, 1500, 220, .14, .10), .92)), 1.1, .5)
S['mist_veil'] = room(add(bp(noise(3.0), 220, 900) * bell(3.0, .9, .55), moving(noise(3.0), 3000, 900, .3) * bell(3.0, 1.0, .5) * .35, bellnote_(196, 2.8) * .22, delay(bellnote_(293.66, 2.4) * .14, .3)), 1.2, .6)
# flame: a breath of air catching, a body under it, and wood that spits
def roar(s, c, w, f0=90, f1=420): return lp(noise(s), 260) * bell(s, c, w * 1.5) * 1.6 + moving(noise(s), f0 * 3, f1 * 4, .6) * bell(s, c, w)
def spit(s, rate, c, w):
    y = np.zeros(n_(s))
    for _ in range(int(rate * s)): L = .004 + rng.random() * .012; k = noise(L) * env(L, .0005, L / 4); i = int(rng.random() * (len(y) - len(k))); y[i:i + len(k)] += k * (.2 + rng.random()) * np.exp(-((i / SR - c) / w) ** 2)
    return hp(y, 1400)
for i in range(3): S['flame_cut%d' % (i + 1)] = room(add(roar(.7, .12, .07, 110 + 20 * i, 620 - 60 * i), hp(noise(.7), 4200) * bell(.7, .11, .03) * .35, spit(.7, 60, .3, .2) * .5), .5, .35)
S['flame_dash'] = room(add(roar(1.1, .20, .07, 70, 800), sweep(160, 48, .6) * env(.6, .01, .14) * 1.1, delay(roar(.9, .15, .16, 220, 90) * .6, .2), delay(hp(noise(.5), 4600) * bell(.5, .08, .02) * .5, .10), spit(1.1, 70, .5, .3) * .5), .7, .4)
S['flame_rise'] = room(add(moving(noise(1.2), 160, 2400, .6) * bell(1.2, .30, .15) * 1.2, lp(noise(1.2), 240) * bell(1.2, .25, .2) * 1.3, sweep(60, 190, .6) * env(.6, .15, .12) * .7, spit(1.2, 80, .6, .35) * .5), .8, .4)
S['flame_crash'] = room(add(sweep(140, 30, 1.3) * env(1.3, .004, .28) * 1.8, bp(noise(.6), 120, 900) * env(.6, .002, .10) * 1.6, delay(roar(1.4, .22, .28, 200, 80), .04), spit(1.6, 110, .5, .5) * .7), 1.0, .45)
S['flame_bloom'] = room(add(*[delay(roar(.8, .16, .10, 90 + 18 * k, 520) * .7, .24 * k) for k in range(5)], lp(noise(1.7), 300) * bell(1.7, .8, .5) * .8, spit(1.7, 70, .8, .6) * .5), .8, .4)
def beast(s, f0, bend): f = f0 * np.interp(tt(s) / s, np.linspace(0, 1, len(bend)), bend) * (1 + .05 * np.interp(tt(s), np.arange(0, s + .015, .015), rng.standard_normal(len(np.arange(0, s + .015, .015))))); ph = np.cumsum(f) / SR; src = (2 * (ph % 1) - 1) * (1 + .8 * np.sign(np.sin(np.pi * ph))) + noise(s) * .9; return np.tanh(sum(bp(src, a, b) * g for a, b, g in ((90, 300, 1.4), (420, 900, 1.0), (1200, 2100, .45))) * 1.5)
S['flame_tiger'] = room(add(delay(beast(1.5, 58, [.8, 1.5, 1.7, 1.2, .7]) * bell(1.5, .6, .34) * .9, .55), roar(2.0, 1.0, .5, 80, 400) * .8, *[delay(roar(.5, .10, .06, 130, 600) * .5, .12 + .12 * k) for k in range(5)], spit(2.0, 90, 1.0, .6) * .5), 1.0, .45)
S['flame_gather'] = add(moving(noise(1.3), 90, 900, .7) * bell(1.3, 1.05, .45) * 1.2, lp(noise(1.3), 200) * bell(1.3, 1.1, .5) * 1.5, sweep(38, 86, 1.3) * bell(1.3, 1.1, .4) * .8, spit(1.3, 60, 1.0, .5) * .5)
S['flame_ninth'] = room(add(roar(2.4, .30, .16, 60, 700) * 1.2, sweep(120, 34, 1.0) * env(1.0, .01, .3) * 1.4, delay(beast(1.3, 44, [1.0, 1.4, 1.1, .7]) * bell(1.3, .4, .28) * .5, .1), delay(roar(1.8, .4, .5, 160, 60) * .8, .5), spit(2.4, 120, .9, .8) * .6), 1.4, .5)
S['breath'] = add(moving(noise(.95), 900, 2500, .30) * bell(.95, .45, .22), bp(noise(.95), 300, 700) * bell(.95, .5, .2) * .25)
for i in range(3): S['clash%d' % (i + 1)] = room(add(steel(.9, 1180 + 170 * i, .92, i) * .9, hp(noise(.12), 3000) * env(.12, .001, .015) * 1.6, sweep(300, 90, .15) * env(.15, .001, .04)), .5, .3)
S['parry'] = room(add(steel(1.3, 1720, .95, 9), steel(1.3, 2580, .9, 10) * .5, hp(noise(.1), 4500) * env(.1, .001, .012) * 1.4), .6, .35)
S['stance_break'] = room(add(sweep(150, 38, .9) * env(.9, .002, .2) * 1.6, bp(noise(.5), 250, 1500) * env(.5, .001, .06) * 1.3, *[delay(steel(.4, 700 + 300 * k, .7, k) * .3, .02 * k) for k in range(4)]), .6, .4)
S['neck_cut'] = room(add(hp(noise(.35), 3500) * bell(.35, .05, .018) * 1.3, steel(1.6, 2100, .9, 4) * .5, delay(sweep(120, 40, .8) * env(.8, .01, .25), .07)), .9, .5)
def throat(s, f0, f1, rough, forms): 
    f = np.interp(tt(s) / s, np.linspace(0, 1, len(f1)), f1) * f0 * (1 + .03 * np.interp(tt(s), np.arange(0, s + .02, .02), rng.standard_normal(len(np.arange(0, s + .02, .02)))))
    ph = np.cumsum(f) / SR; src = (2 * (ph % 1) - 1) * (1 + rough * np.sign(np.sin(2 * np.pi * ph / 2))) + noise(s) * .35; return np.tanh(sum(bp(src, a, b) * g for a, b, g in forms) * 1.7)
F1 = [(220, 520, 1.1), (700, 1150, .8), (2100, 2900, .35)]
S['demon_idle1'] = throat(1.3, 62, [1, 1.25, .9, .7], .6, F1) * bell(1.3, .55, .33); S['demon_idle2'] = throat(1.0, 54, [1.2, .9, 1.1, .8], .8, F1) * bell(1.0, .45, .24)
S['demon_attack1'] = throat(.6, 95, [.8, 1.5, 1.0], .7, [(350, 800, 1), (1100, 1800, .9), (2600, 3600, .5)]) * env(.6, .03, .2); S['demon_attack2'] = throat(.55, 112, [1, 1.4, .8], .5, [(400, 900, 1), (1300, 2000, .9), (2800, 3800, .5)]) * env(.55, .02, .17)
S['demon_hurt1'] = throat(.4, 130, [1.5, 1.0, .7], .5, [(500, 1000, 1), (1500, 2300, .8)]) * env(.4, .008, .12); S['demon_hurt2'] = throat(.38, 118, [1.3, 1.1, .6], .7, [(450, 900, 1), (1400, 2200, .8)]) * env(.38, .008, .11)
S['demon_warn'] = room(add(throat(.8, 48, [1, 1.1, 1.9], .9, F1) * bell(.8, .5, .22), steel(.8, 3100, .7, 6) * bell(.8, .12, .06) * .5), .4, .3)
S['demon_death'] = room(add(throat(1.6, 84, [1.4, 1.1, .7, .4], .8, F1) * env(1.6, .02, .5), delay(hp(noise(1.6), 1800) * bell(1.6, .7, .35) * .25, .4)), .8, .4)
S['katana_draw'] = room(add(moving(noise(.45), 2500, 7000, .25) * bell(.45, .17, .07) * .8, delay(steel(1.0, 2350, .85, 3) * .4, .19)), .4, .25); S['katana_sheathe'] = add(moving(noise(.4), 5200, 1800, .3) * bell(.4, .15, .07) * .6, delay(bp(noise(.09), 700, 2600) * env(.09, .001, .012) * 1.8, .27))
for i in range(2): S['forge_strike%d' % (i + 1)] = room(add(steel(1.1, 860 + 90 * i, .88, 20 + i), sweep(210, 70, .16) * env(.16, .001, .04) * 1.3, hp(noise(.07), 3500) * env(.07, .001, .01)), .5, .3)
S['forge_perfect'] = room(add(steel(1.6, 1290, .95, 31), steel(1.6, 1935, .95, 32) * .7, sweep(210, 70, .16) * env(.16, .001, .04)), .7, .4); S['forge_quench'] = add(hp(noise(1.9), 2200) * env(1.9, .02, .5), bubbles(1.9, 70, 180, 900) * env(1.9, .05, .6) * .7)
def bellnote(f, s): return sum(np.sin(2 * np.pi * f * m * tt(s)) * np.exp(-tt(s) * k) * g for m, k, g in ((1, 2.2, 1), (2.01, 3.5, .4), (3.02, 6, .18)))
S['learn'] = room(add(*[delay(bellnote(f, 2.4) * .5, d) for f, d in ((293.66, 0), (440, .16), (587.33, .32), (698.46, .5))], rush(1.6, 300, 1800, .5, .25) * .3), 1.0, .5)
# the crow: a rough throat, pushed hard at the start and falling off; wings that beat air
def caw(f, s, hard): return np.tanh((throat(s, f, [.86, 1.16, 1.06, .88, .70], 1.0, [(900, 1700, 1), (1900, 2900, .9), (3300, 4800, .45)]) + bp(noise(s), 1100, 3200) * .5 * hard) * 1.3) * np.minimum(1, tt(s) / .012) * np.exp(-np.maximum(0, tt(s) - s * .52) / .055)
for i in range(3): S['crow_caw%d' % (i + 1)] = room(add(caw(410 - 22 * i, .30, 1), delay(caw(388 - 22 * i, .36, .8) * .85, .40), *([delay(caw(372, .30, .7) * .7, .84)] if i == 1 else [])), .7, .22)
for i in range(2): S['crow_wings%d' % (i + 1)] = add(*[delay(add(bp(noise(.16), 240, 1500) * bell(.16, .045, .022), hp(noise(.16), 2800) * bell(.16, .05, .016) * .22) * (1 - .18 * k), .125 * k) for k in range(2 + i)])
# Lower Six: a clap that the ground hears, wet things hardening, a prayer gone wrong
S['blood_art'] = room(add(sweep(120, 36, 1.1) * env(1.1, .003, .24) * 1.6, bp(noise(.2), 900, 3800) * env(.2, .001, .02) * 1.2, delay(throat(1.0, 41, [.9, 1.0, 1.3, 1.1], .7, F1) * bell(1.0, .4, .24) * .8, .08), delay(bubbles(1.0, 60, 90, 420) * bell(1.0, .4, .25) * .8, .15)), .9, .4)
for i in range(3): S['blood_hand%d' % (i + 1)] = room(add(sweep(170 - 14 * i, 48, .4) * env(.4, .002, .08) * 1.5, lp(noise(.5), 700) * bell(.5, .06, .035) * 1.3, bubbles(.5, 90, 140, 700) * bell(.5, .1, .08) * .7, *[delay(steel(.25, 520 + 130 * k + 40 * i, .55, 60 + k + i) * .35, .09 + .028 * k) for k in range(5)]), .5, .3)
S['six_wail'] = room(add(*[throat(2.0, f, [.8, 1.0, 1.35, 1.2, .8], .5, [(300, 700, 1), (900, 1500, .8), (2200, 3200, .4)]) * bell(2.0, .85, .5) * g for f, g in ((58, 1), (87, .7), (116.5, .5))], *[bellnote_(f, 2.0) * bell(2.0, .9, .6) * .12 for f in (174.6, 185)]), 1.2, .5)
# thunder: air torn open. The crack comes first and is dry; the roll under it comes late and from everywhere
def crack(s, d=.010, seed=0):
    g = np.random.default_rng(900 + seed); y = np.zeros(n_(s))
    for k in range(9): i = int((k ** 1.4) * .0065 * SR + g.random() * 90); L = n_(.02 + .012 * k); z = g.standard_normal(L) * np.exp(-np.arange(L) / SR / (d * (1 + k * .35))); z *= .95 ** (k * 2) * (.6 + .6 * g.random()); y[i:i + L] += z[:max(0, len(y) - i)]
    return hp(y, 700) + lp(y, 900) * .9
def rumble(s, c, w, f=95, seed=0): g = np.random.default_rng(950 + seed); return lp(g.standard_normal(n_(s)), f) * bell(s, c, w) * 6 * (1 + .5 * np.interp(tt(s), np.arange(0, s + .05, .05), g.standard_normal(len(np.arange(0, s + .05, .05)))))
def buzz(s, rate, lo=1800, hi=7000, seed=0):
    g = np.random.default_rng(980 + seed); y = np.zeros(n_(s))
    for _ in range(int(rate * s)): L = n_(.002 + g.random() * .006); i = int(g.random() * (len(y) - L)); y[i:i + L] += g.standard_normal(L) * (.3 + g.random())
    return bp(y, lo, hi)
S['thunder_charge'] = add(buzz(.6, 120, seed=1) * np.linspace(.15, 1, n_(.6)) ** 1.6 * .8, sweep(70, 210, .6) * np.linspace(0, 1, n_(.6)) ** 2 * .35, moving(noise(.6), 500, 4200, .3) * np.linspace(0, 1, n_(.6)) ** 2 * .35)
for i in range(2): S['thunder_clap%d' % (i + 1)] = room(add(crack(.6, .013, i) * 1.5, sweep(210 - 20 * i, 42, .5) * env(.5, .001, .09) * 1.7, delay(rumble(1.3, .28, .24, 110, i), .06), delay(steel(.8, 2500 + 200 * i, .85, 71 + i) * .22, .02)), 1.0, .4)
for i in range(3): S['thunder_cut%d' % (i + 1)] = room(add(crack(.35, .008, 5 + i), hp(noise(.35), 4200) * bell(.35, .05, .018) * .5, buzz(.35, 160, seed=4 + i) * env(.35, .004, .09) * .6), .45, .3)
S['thunder_jump'] = add(buzz(.28, 320, 2200, 9000, 9) * env(.28, .002, .07), crack(.28, .005, 12) * .5)
S['thunder_far'] = room(add(crack(.9, .016, 14) * 1.2, delay(rumble(2.2, .5, .42, 85, 5) * 1.1, .05), sweep(150, 34, .9) * env(.9, .002, .2) * 1.3), 1.3, .5)
S['thunder_rise'] = room(add(moving(noise(.8), 300, 5200, .5) * bell(.8, .15, .06), crack(.8, .013, 17) * 1.1, sweep(70, 260, .3) * env(.3, .05, .08), delay(rumble(1.4, .3, .25, 120, 6), .08)), 1.0, .4)
S['thunder_sky'] = room(add(*[delay(crack(.8, .015, 20 + k) * (1.2 - .12 * k), .20 * k + .02 * (k % 2)) for k in range(4)], rumble(3.4, .8, .75, 80, 8) * 1.3, sweep(130, 28, 1.4) * env(1.4, .002, .34) * 1.6), 1.6, .55)
S['rank_up'] = room(add(*[delay(bellnote(f, 2.6) * g, d) for f, d, g in ((146.83, 0, .7), (293.66, .02, .5), (440, .22, .45), (587.33, .42, .5), (880, .44, .22))], sweep(110, 46, .7) * env(.7, .003, .16) * .9), 1.1, .5)
# insects: wings first, always; the sting itself is almost nothing, a wet tick and a thin ring of steel
def wings(s, f0, f1, c, w, seed=0):
    f = f0 * (f1 / f0) ** (tt(s) / s) * (1 + .03 * np.sin(2 * np.pi * 23 * tt(s) + seed)); ph = np.cumsum(f) / SR; y = 2 * (ph % 1) - 1
    return (bp(y, 300, 2600) * .8 + bp(noise(s), 1800, 5200) * .3 * (.5 + .5 * np.sin(2 * np.pi * ph))) * bell(s, c, w)
def prick(s, f, seed=0): return add(steel(s, f, .9, 80 + seed) * .45, hp(noise(s), 5200) * bell(s, .028, .009) * .9, sweep(1500, 420, .06) * env(.06, .001, .014) * .5, delay(bubbles(.12, 120, 500, 1800) * env(.12, .002, .03) * .5, .03))
S['insect_wings'] = room(add(wings(1.0, 150, 215, .40, .24, 1), wings(1.0, 226, 300, .48, .22, 2) * .55), .7, .3)
for i in range(3): S['insect_sting%d' % (i + 1)] = room(add(prick(.5, 3300 + 260 * i, i), hush(.5, 1800, 6400, .035, .018) * .6), .45, .3)
S['insect_lunge'] = room(add(wings(.8, 190, 420, .16, .07, 3) * .9, delay(add(prick(.6, 3000, 5) * 1.2, hush(.6, 700, 6800, .05, .03)), .12)), .7, .35)
S['insect_swarm'] = room(add(*[delay(wings(.5, 260 + 40 * k, 380 + 40 * k, .12, .07, k) * .5, .08 * k) for k in range(6)], *[delay(prick(.3, 3100 + 190 * k, 7 + k) * .6, .10 + .08 * k) for k in range(6)]), .8, .35)
S['insect_legs'] = room(add(*[delay(bp(noise(.05), 900 + 90 * (k % 5), 3800) * env(.05, .001, .009) * (.5 + .5 * (k % 3 == 0)), .027 * k) for k in range(40)], lp(noise(1.2), 240) * bell(1.2, .6, .4) * 1.1), .6, .25)
S['insect_wilt'] = room(add(*[delay(bellnote(f, 2.0) * g, d) for f, d, g in ((523.25, 0, .4), (622.25, .16, .34), (783.99, .34, .3), (466.16, .60, .3))], hush(1.6, 2600, 700, .5, .35) * .4, wings(1.6, 200, 120, .7, .4, 9) * .22), 1.2, .5)
# snakes: breath over teeth, and rope drawn tight
def hiss(s, c, w, f=5200, q=.35, seed=0): return (hp(noise(s), 2600) * .5 + bp(noise(s), f * .7, min(f * 1.4, 10500))) * bell(s, c, w) * (1 + q * np.sin(2 * np.pi * (34 + 5 * seed) * tt(s)))
def rope(s, n, seed=0): g = np.random.default_rng(700 + seed); return add(*[delay(bp(noise(.05), 260 + 40 * g.random(), 1500) * env(.05, .002, .012) * (.5 + .7 * g.random()), k * s / n + .01 * g.random()) for k in range(n)])
for i in range(3): S['serpent_cut%d' % (i + 1)] = room(add(hiss(.55, .12, .06, 5000 + 500 * i, .5, i) * .9, hush(.55, 700 + 90 * i, 3900 - 300 * i, .11, .045) * .9, delay(steel(.4, 2300 + 210 * i, .8, 90 + i) * .12, .1)), .55, .3)
S['serpent_hiss'] = room(add(hiss(1.1, .42, .24, 5600, .6, 1), rope(.7, 16, 1) * .35), .7, .3)
S['serpent_dart'] = room(add(hiss(.7, .10, .05, 6200, .2, 2) * 1.1, hush(.7, 500, 6400, .16, .05), delay(steel(.6, 2700, .85, 94) * .3, .2), delay(sweep(260, 80, .18) * env(.18, .002, .04), .19)), .6, .35)
S['serpent_coil'] = room(add(rope(1.7, 46, 2) * 1.1, hiss(1.7, .8, .5, 4700, .7, 3) * .5, *[delay(hush(.4, 500, 2400, .1, .05) * .5, .2 * k) for k in range(7)]), .8, .3)
S['serpent_pull'] = room(add(rope(.5, 26, 3) * 1.4, delay(sweep(210, 58, .3) * env(.3, .002, .06) * 1.5, .05), hiss(.7, .12, .08, 5200, .4, 4) * .7), .7, .3)
S['serpent_twin'] = room(add(hiss(.9, .12, .06, 5200, .5, 5), delay(hiss(.8, .12, .06, 6400, .5, 6), .2), hush(.9, 420, 4200, .14, .06), delay(hush(.8, 600, 5200, .14, .06), .21), delay(sweep(180, 60, .25) * env(.25, .002, .06), .24)), .8, .35)
# squads and duels
S['squad_join'] = room(add(*[delay(bellnote(f, 1.4) * g, d) for f, d, g in ((392, 0, .45), (587.33, .12, .45))]), .6, .35)
S['duel_drum'] = room(add(sweep(150, 52, .6) * env(.6, .002, .13) * 1.8, lp(noise(.3), 900) * env(.3, .001, .03), sweep(300, 120, .1) * env(.1, .001, .02) * .5), 1.0, .4)
S['duel_end'] = room(add(*[delay(add(sweep(150, 52, .6) * env(.6, .002, .13), lp(noise(.3), 900) * env(.3, .001, .03) * .6), d) for d in (0, .17)], *[delay(bellnote(f, 2.2) * g, d) for f, d, g in ((293.66, .34, .5), (440, .36, .36), (587.33, .52, .3))]), 1.1, .45)
# training: one long breath, a bell under water, air in a hollow thing, and stone
S['train_in'] = add(moving(noise(3.0), 420, 1500, .5) * bell(3.0, 1.6, .95) * .9, moving(noise(3.0), 1800, 4200, .4) * bell(3.0, 1.7, .8) * .16)
S['train_out'] = add(moving(noise(3.2), 1300, 340, .5) * bell(3.2, 1.0, .85) * .9, moving(noise(3.2), 3600, 1500, .4) * bell(3.2, .9, .7) * .14)
S['train_calm'] = room(add(bellnote(523.25, 2.6) * .4, delay(bellnote(783.99, 2.2) * .22, .10), bubbles(.5, 9, 500, 1400) * .5), 1.4, .5)
S['gourd_blow'] = room(add(bp(noise(1.1), 180, 520) * bell(1.1, .5, .32) * 1.3, sweep(118, 150, 1.1) * bell(1.1, .55, .3) * .5, hp(noise(1.1), 3000) * bell(1.1, .4, .25) * .10), .4, .3)
S['gourd_burst'] = room(add(hush(.4, 900, 3800, .01, .03) * 1.6, sweep(340, 90, .22) * env(.22, .001, .04) * 1.5, *[delay(bp(noise(.09), 500 + 160 * k, 2400) * env(.09, .001, .016) * (.9 - .08 * k), .04 + .045 * k) for k in range(7)]), .5, .35)
def stone(s, f, seed): g = np.random.default_rng(800 + seed); return add(bp(noise(s), f * .5, f * 3) * env(s, .001, .05), *[delay(bp(noise(.06), 700 + 900 * g.random(), 4200) * env(.06, .001, .010) * .5, .03 + .16 * g.random()) for _ in range(8)])
for i in range(2): S['boulder_cut%d' % (i + 1)] = room(add(stone(.6, 420 + 70 * i, i), delay(steel(.7, 1750 + 260 * i, .8, 60 + i) * .5, .004), sweep(130, 60, .2) * env(.2, .001, .05)), .6, .35)
S['boulder_clang'] = room(add(steel(1.1, 2350, .95, 63) * .9, stone(.3, 700, 5) * .4), .6, .3)
S['boulder_split'] = room(add(steel(1.2, 1500, .85, 64) * .35, stone(.9, 260, 7) * 1.5, delay(sweep(95, 34, 1.0) * env(1.0, .004, .28) * 2.0, .10), *[delay(stone(.4, 200 + 60 * k, 9 + k) * .6, .28 + .17 * k) for k in range(5)], delay(lp(noise(1.2), 240) * env(1.2, .05, .35) * 1.6, .35)), 1.1, .4)
# four small demons
S['demon_lash'] = room(add(moving(noise(.5), 700, 3600, .6) * env(.5, .01, .09), bubbles(.4, 40, 260, 900) * .8, delay(bp(noise(.08), 900, 3000) * env(.08, .001, .014) * 1.2, .16)), .5, .25)
S['demon_dig'] = room(add(bubbles(1.1, 26, 90, 420) * 1.2, moving(noise(1.1), 420, 110, .5) * bell(1.1, .35, .28), sweep(110, 46, .9) * env(.9, .05, .25) * .9), .8, .35)
S['demon_erupt'] = room(add(sweep(140, 44, .5) * env(.5, .002, .12) * 1.6, moving(noise(.8), 260, 1500, .5) * env(.8, .004, .13) * 1.2, bubbles(.8, 60, 200, 1100) * .9), .7, .35)
S['demon_spit'] = room(add(bubbles(.55, 60, 180, 700) * 1.1, moving(noise(.5), 500, 1700, .5) * env(.5, .05, .08), sweep(210, 120, .3) * env(.3, .01, .07) * .5), .4, .25)
S['demon_splat'] = room(add(lp(noise(.4), 900) * env(.4, .001, .05) * 1.4, bubbles(.7, 44, 240, 1100) * .9, hush(.7, 2600, 5200, .25, .2) * .3), .5, .3)
# the Lower Moons
S['thread'] = room(add(*[delay(bellnote_(f, .9) * .16 * env(.9, .002, .16), .035 * k) for k, f in enumerate((1480, 1661, 1865, 2217, 2489, 2960))], moving(noise(.8), 2400, 7800, .3) * bell(.8, .22, .10) * .5, delay(steel(.7, 3300, .6, 71) * .18, .12)), .8, .45)
S['thread_cut'] = room(add(hp(noise(.3), 4200) * env(.3, .001, .022) * 1.3, *[delay(moving(noise(.3), 6200 - 700 * k, 1800, .3) * env(.3, .002, .035) * .7, .025 * k) for k in range(4)], *[delay(steel(.8, 2700 + 420 * k, .8, 73 + k) * .22, .02 * k) for k in range(3)]), .7, .4)
S['temari'] = room(add(sweep(330, 120, .22) * env(.22, .001, .05) * 1.4, bp(noise(.1), 500, 2400) * env(.1, .001, .014) * 1.0, delay(bellnote_(2093, .7) * .16, .01), delay(bellnote_(2637, .6) * .10, .03)), .4, .25)
S['arrow'] = room(add(moving(noise(.6), 900, 6400, .35) * bell(.6, .10, .05) * 1.1, delay(moving(noise(.6), 5200, 700, .35) * bell(.6, .12, .08) * .9, .10), delay(sweep(190, 70, .3) * env(.3, .001, .06) * 1.1, .16), delay(bp(noise(.12), 700, 2600) * env(.12, .001, .016), .16)), .6, .3)
S['drum'] = room(add(sweep(148, 62, 1.1) * env(1.1, .001, .24) * 2.0, sweep(296, 118, .4) * env(.4, .001, .07) * .7, bp(noise(.12), 300, 1900) * env(.12, .001, .014) * 1.1, delay(lp(noise(.7), 140) * env(.7, .01, .22) * 1.4, .01)), 1.0, .45)
S['claw_rip'] = room(add(*[delay(moving(noise(.45), 5200 - 500 * k, 900, .35) * env(.45, .002, .055) * .8, .018 * k) for k in range(5)], bp(noise(.6), 160, 800) * env(.6, .004, .13) * 1.3, sweep(120, 44, .6) * env(.6, .002, .13) * 1.2), .8, .35)
S['lullaby'] = room(add(*[delay(bellnote_(f, 1.9) * .34, .34 * k) for k, f in enumerate((587.33, 659.25, 493.88, 440, 493.88))], throat(2.6, 210, [1, 1.12, .84, .75, .84], .05, [(500, 900, 1), (1000, 1500, .5)]) * bell(2.6, 1.1, .8) * .30, bp(noise(3.0), 1800, 4200) * bell(3.0, 1.2, .8) * .05), 1.4, .6)
S['sash'] = room(add(moving(noise(.8), 300, 3400, .5) * bell(.8, .18, .09) * 1.1, delay(moving(noise(.6), 2600, 500, .5) * bell(.6, .15, .10) * .9, .16), delay(hp(noise(.2), 3600) * env(.2, .001, .018) * .9, .24)), .7, .35)
S['fist'] = room(add(sweep(170, 40, .7) * env(.7, .001, .13) * 2.0, bp(noise(.3), 200, 1700) * env(.3, .001, .035) * 1.5, delay(moving(noise(.6), 3000, 300, .5) * env(.6, .01, .11) * .9, .02), lp(noise(.6), 180) * env(.6, .004, .16) * 1.3), .8, .4)
S['ice'] = room(add(*[delay(steel(.9, 2100 + 380 * k, .7, 90 + k) * .20, .04 * k) for k in range(6)], *[delay(hp(noise(.12), 3000) * env(.12, .001, .012) * .8, .03 + .045 * k) for k in range(6)], moving(noise(1.0), 5200, 1600, .3) * bell(1.0, .25, .15) * .4), 1.1, .5)
S['moon_cut'] = room(add(moving(noise(.7), 700, 7400, .3) * bell(.7, .09, .035) * 1.3, delay(steel(1.4, 1650, .95, 97) * .5, .05), delay(steel(1.4, 2470, .9, 98) * .3, .07), sweep(220, 60, .5) * env(.5, .001, .09) * 1.1, *[delay(hp(noise(.2), 4200) * env(.2, .001, .02) * .5, .12 + .05 * k) for k in range(5)]), 1.1, .5)
S['gale'] = room(add(moving(noise(1.8), 180, 1500, .6) * bell(1.8, .45, .28) * 1.5, moving(noise(1.8), 900, 3800, .4) * bell(1.8, .5, .22) * .6, lp(noise(1.8), 160) * bell(1.8, .5, .35) * 1.6), .9, .35)
S['wood'] = room(add(*[delay(bp(noise(.16), 240 + 70 * k, 1500) * env(.16, .001, .022) * 1.2, .05 + .07 * k + .02 * (k % 3)) for k in range(9)], beast(1.5, 48, [.8, 1.3, 1.1, .7]) * bell(1.5, .7, .4) * .7, lp(noise(1.4), 220) * bell(1.4, .5, .35) * 1.5), 1.0, .4)
S['bubble'] = room(add(bubbles(1.1, 70, 160, 900) * bell(1.1, .4, .28) * 1.4, moving(noise(1.0), 240, 900, .5) * bell(1.0, .3, .18) * .9), .8, .4)
S['roll'] = room(add(moving(noise(.6), 260, 1900, .5) * bell(.6, .14, .08) * 1.2, delay(lp(noise(.3), 420) * env(.3, .004, .06) * 1.4, .13), delay(moving(noise(.5), 1500, 400, .5) * bell(.5, .12, .08) * .6, .22)), .3, .2)
# ---- the king's blood, the two arts, the mark, and the corps
def heart(s, at, k=1.0): return add(*[delay(sweep(92, 38, .34) * env(.34, .004, .07) * g * k, a + o) for a in at for o, g in ((0, 2.0), (.17, 1.3))])
S['blood_turn'] = room(add(heart(3.6, (0, .85, 1.6, 2.2)), moving(noise(3.6), 90, 420, .5) * bell(3.6, 1.7, .75) * 1.3, throat(1.6, 88, [1, 1.1, .92, .7], .4, [(420, 700, 1), (900, 1500, .6)]) * bell(1.6, .7, .4) * .7, delay(add(sweep(160, 34, 1.1) * env(1.1, .002, .26) * 2.4, moving(noise(1.2), 260, 2600, .5) * env(1.2, .004, .22) * 1.2, bubbles(1.0, 60, 160, 900) * .8), 2.12), delay(bellnote_(146.8, 1.6) * .25, 2.2)), 1.1, .4)
S['briar'] = room(add(moving(noise(.6), 700, 3800, .45) * env(.6, .012, .07) * 1.1, rope(.45, 22, 11) * 1.1, *[delay(bp(noise(.05), 900 + 300 * k, 4200) * env(.05, .001, .009) * .9, .08 + .035 * k) for k in range(6)], delay(sweep(210, 80, .2) * env(.2, .001, .05) * .9, .10)), .6, .3)
S['rose'] = room(add(rope(1.4, 50, 12) * .9, moving(noise(1.0), 220, 1500, .5) * bell(1.0, .75, .25) * .8, delay(add(sweep(190, 42, .8) * env(.8, .002, .18) * 2.0, moving(noise(.8), 4200, 500, .4) * env(.8, .002, .13) * 1.3, *[delay(bp(noise(.06), 1200 + 420 * k, 6200) * env(.06, .001, .01) * .8, .02 * k) for k in range(9)]), .70)), 1.0, .4)
S['shade'] = room(add(moving(noise(.8), 1500, 160, .5) * bell(.8, .16, .10) * 1.4, moving(noise(.8), 200, 700, .5) * bell(.8, .40, .16) * .7, sweep(130, 48, .5) * env(.5, .01, .13) * 1.3, throat(.6, 150, [1, .8, .6], .5, [(700, 1200, .5)]) * bell(.6, .2, .12) * .25), .9, .45)
S['night'] = room(add(sweep(120, 26, 2.2) * env(2.2, .01, .6) * 2.0, moving(noise(2.6), 5200, 120, .5) * bell(2.6, .5, .42) * 1.0, *[delay(bellnote_(f, 2.0) * .10, .3 + .22 * k) for k, f in enumerate((1318.5, 1108.7, 880, 659.3))], lp(noise(2.6), 130) * bell(2.6, 1.3, .7) * 1.2), 1.4, .55)
S['mark_wakes'] = room(add(heart(1.6, (0, .55), .9), *[delay(bellnote_(f, 1.8) * g, d) for f, g, d in ((293.66, .30, .02), (440, .22, .08), (587.33, .20, .14))], moving(noise(1.2), 500, 5200, .4) * bell(1.2, .45, .22) * .45, delay(steel(1.2, 2093, .8, 120) * .25, .12)), 1.1, .45)
for i in range(3): S['sword_cut%d' % (i + 1)] = room(add(hush(.45, 900 + 140 * i, 5200 - 500 * i, .10, .04) * 1.2, delay(steel(.5, 2500 + 260 * i, .8, 130 + i) * .16, .09)), .45, .28)
SUB = {'boulder_cut': 2, 'serpent_cut': 3, 'insect_sting': 3, 'thunder_clap': 2, 'thunder_cut': 3, 'crow_caw': 3, 'crow_wings': 2, 'sword_cut': 3, 'blood_hand': 3, 'water_slash': 3, 'mist_cut': 3, 'flame_cut': 3, 'water_flow': 1, 'water_tide': 2, 'clash': 3, 'demon_idle': 2, 'demon_attack': 2, 'demon_hurt': 2, 'forge_strike': 2}
LINES = {'blood_turn': 'Blood takes hold', 'briar': 'Briars lash out', 'rose': 'A flower of thorns opens', 'shade': 'Shadows reach', 'night': 'The light goes out', 'mark_wakes': 'A mark wakes', 'sword_cut': 'A sword cuts', 'roll': 'Someone rolls', 'sash': 'Cloth cracks like a whip', 'fist': 'A fist breaks the air', 'ice': 'Ice grows', 'moon_cut': 'A blade sings', 'gale': 'A gale', 'wood': 'Roots tear the ground', 'bubble': 'Water moves', 'thread': 'Threads sing', 'thread_cut': 'Threads cut the air', 'temari': 'A ball strikes', 'arrow': 'An arrow flies', 'drum': 'A great drum', 'claw_rip': 'The ground is torn', 'lullaby': 'Somebody hums', 'demon_lash': 'A tongue lashes out', 'demon_dig': 'Something sinks', 'demon_erupt': 'Something bursts out of the ground', 'demon_spit': 'A demon spits', 'demon_splat': 'Something splashes', 'train_in': 'A long breath in', 'train_out': 'A long breath out', 'train_calm': 'Everything goes quiet', 'gourd_blow': 'Someone blows into a gourd', 'gourd_burst': 'A gourd bursts', 'boulder_cut': 'A blade bites stone', 'boulder_clang': 'A blade glances off stone', 'boulder_split': 'A boulder splits in two', 'serpent_cut': 'A cut hisses past', 'serpent_hiss': 'A long hiss', 'serpent_dart': 'Something strikes from behind', 'serpent_coil': 'Coils tighten', 'serpent_pull': 'Coils snap shut', 'serpent_twin': 'Two heads strike', 'squad_join': 'A squad gathers', 'duel_drum': 'A drum', 'duel_end': 'The duel is over', 'insect_wings': 'Wings hum', 'insect_sting': 'A stab', 'insect_lunge': 'A stinger strikes', 'insect_swarm': 'Six stabs in one breath', 'insect_legs': 'A hundred legs', 'insect_wilt': 'A demon wilts', 'thunder_charge': 'The air tightens', 'thunder_clap': 'Thunder claps', 'thunder_cut': 'Lightning cuts', 'thunder_jump': 'Lightning jumps', 'thunder_far': 'Thunder strikes far off', 'thunder_rise': 'Lightning climbs', 'thunder_sky': 'The sky comes down', 'rank_up': 'A new rank', 'crow_caw': 'Crow caws', 'crow_wings': 'Wings beat', 'blood_art': 'Blood Demon Art', 'blood_hand': 'A hand breaks the ground', 'six_wail': 'Lower Six wails', 'water_slash': 'Water breaks', 'water_wheel': 'Water wheels', 'water_flow': 'Water flows', 'water_tide': 'A tide strikes', 'water_rain': 'Rain falls', 'mist_cut': 'Mist parts', 'mist_thrust': 'Something passes in the mist', 'mist_swirl': 'Mist whirls', 'mist_shift': 'Mist rushes by', 'mist_sea': 'Mist rolls in', 'mist_lunar': 'Mist scatters', 'mist_veil': 'Mist closes in', 'flame_cut': 'Flames flare', 'flame_dash': 'Fire bursts forward', 'flame_rise': 'Fire climbs', 'flame_crash': 'Fire crashes down', 'flame_bloom': 'Fire whirls', 'flame_tiger': 'A tiger roars', 'flame_gather': 'Fire gathers', 'flame_ninth': 'Everything burns', 'breath': 'Someone breathes deep', 'clash': 'Blades clash', 'parry': 'Blow deflected', 'stance_break': 'Stance breaks', 'neck_cut': 'A neck is cut', 'demon_idle': 'Demon growls', 'demon_attack': 'Demon strikes', 'demon_hurt': 'Demon recoils', 'demon_warn': 'Demon crouches', 'demon_death': 'Demon crumbles', 'katana_draw': 'Katana drawn', 'katana_sheathe': 'Katana sheathed', 'forge_strike': 'Hammer rings', 'forge_perfect': 'Hammer rings true', 'forge_quench': 'Steel hisses', 'learn': 'A form is learned'}
os.makedirs(A + '/sounds', exist_ok=True)
for f in os.listdir(A + '/sounds'): os.remove(A + '/sounds/' + f)
for k, x in S.items():
    x = x / (abs(x).max() + 1e-9) * .89; f = n_(.012); x[-f:] *= np.linspace(1, 0, f)
    with tempfile.NamedTemporaryFile(suffix='.wav') as t:
        with wave.open(t.name, 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t.name, '-c:a', 'libvorbis', '-q:a', '4', A + '/sounds/%s.ogg' % k], check=True)
js = {k: {'subtitle': 'subtitles.slayercraft.' + k, 'sounds': ['slayercraft:' + k + str(i + 1) for i in range(SUB[k])] if k in SUB else ['slayercraft:' + k]} for k in LINES}
json.dump(js, open(A + '/sounds.json', 'w'), indent=1); json.dump(LINES, open(os.path.dirname(os.path.abspath(__file__)) + '/subtitles.json', 'w'), indent=1); print(len(S), 'sounds')
