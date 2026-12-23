package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.entity.Arts;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The two arts a player can have. Thorn: briar as thick as an arm, grown in a blink, red to the tip. Shadow: hands, a hole to step through, and a night with nothing in it. */
final class BloodFx {
    private static final int[] SAP = {0xE8304E, 0xA81434, 0x5E0A20, 0xFF9AA8}, DUSK = {0x0C0818, 0x2A1C50, 0x6A50B0, 0xC4B0F0};
    private static final int BARK = 0x4A0C1E, RIND = 0x7A1630, THORN = 0xE8B0A8, PETAL = 0xD81E3C, HEART = 0xFF7A84;

    static void tick(MoonFx.Live l, double t, boolean now, boolean near) {
        Net.Art m = l.m;
        int age = (int) t - m.delay();
        switch (m.look()) {
            case Arts.BRIAR -> {
                if (age >= 0 && age < 5) for (int i = 0; i < 2; i++) { Vec3 p = l.at(Math.min(1, age / 3.0), WaterFx.g(.3), .8 + Math.random() * .5); WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.05), .03, WaterFx.g(.05), .05f, 1, .012f, 14, WaterFx.pick(SAP), true); }
                if (age == 3 && near) ClientState.shake(.14f);
            }
            case Arts.FURROW -> {
                double k = age * .9 / l.len;
                if (age >= 0 && k <= 1) {
                    Vec3 p = l.at(k, 0, .1);
                    WaterFx.burst(p, 9, .15, new int[]{0x5B5148, 0x3E3832, 0xA81434}, .09f, .026f, 18, false);
                    if (age % 3 == 0) WaterFx.ring(p.x, p.y, p.z, .2f, 1.9f, .14f, 9, 0xA81434, false);
                    if (near) ClientState.shake(.13f);
                }
            }
            case Arts.ROSE -> {
                if (age < 0 && t > 5) for (int i = 0; i < 4; i++) {                              // it breathes in
                    double a = Math.random() * 6.28, r = 2 + Math.random() * 4.4;
                    WaterFx.cube(m.a().x + Math.cos(a) * r, m.a().y + .15 + Math.random() * .8, m.a().z + Math.sin(a) * r, -Math.cos(a) * r * .07, .012, -Math.sin(a) * r * .07, .045f, 1, -.0004f, 14, WaterFx.pick(SAP), true);
                }
                if (now) {
                    WaterFx.burst(m.a().add(0, .7, 0), 60, .30, SAP, .09f, .014f, 30, true);
                    WaterFx.ring(m.a().x, m.a().y, m.a().z, .5f, m.size() * 1.25f, .4f, 14, 0xE8304E, false);
                    WaterFx.ring(m.a().x, m.a().y, m.a().z, .2f, m.size() * .7f, .18f, 10, 0xFFC2C8, false);
                    if (near) ClientState.shake(.7f);
                }
            }
            case Arts.CROWN -> {
                if (now) {
                    WaterFx.ring(m.a().x, m.a().y, m.a().z, .6f, m.size(), .5f, 18, 0xA81434, false);
                    if (near) ClientState.shake(.8f);
                }
                if (age > 0 && age < m.life() - 14) for (int i = 0; i < 3; i++) {                   // petals, and what the roots have drunk
                    double a = Math.random() * 6.28, r = Math.sqrt(Math.random()) * m.size();
                    if (i < 2) WaterFx.cube(m.a().x + Math.cos(a) * r, m.a().y + 2.4 + Math.random() * 2, m.a().z + Math.sin(a) * r, WaterFx.g(.02), -.035, WaterFx.g(.02), .055f, .35f, .0004f, 46, WaterFx.pick(SAP), true);
                    else WaterFx.cube(m.a().x + Math.cos(a) * r, m.a().y + .1, m.a().z + Math.sin(a) * r, -Math.cos(a) * .10, .02, -Math.sin(a) * .10, .04f, 1, -.0006f, 26, 0xFF7A84, true);
                }
            }
            case Arts.POOL -> {
                if (t < m.life() - 6) for (int i = 0; i < 3; i++) { double a = Math.random() * 6.28, r = m.size() * (.5 + Math.random() * .6); WaterFx.cube(m.a().x + Math.cos(a) * r, m.a().y + .05, m.a().z + Math.sin(a) * r, 0, .03 + Math.random() * .06, 0, .05f, 1.6f, -.0004f, 14, WaterFx.pick(DUSK), false); }
            }
            case Arts.BARRAGE -> {
                if (age >= 0 && age < 26 && age % 2 == 0) {
                    Vec3 p = l.at(.75 + Math.random() * .25, WaterFx.g(m.size() * .4), .6 + Math.random() * 1.5);
                    WaterFx.burst(p, 5, .12, DUSK, .06f, .012f, 11, true);
                    if (near) ClientState.shake(.10f);
                }
                if (age == 28) { Vec3 p = l.at(.95, 0, 1); WaterFx.burst(p, 34, .26, DUSK, .09f, .014f, 20, true); WaterFx.ring(p.x, l.on(.95), p.z, .4f, 3.6f, .3f, 11, 0x6A50B0, false); if (near) ClientState.shake(.6f); }
            }
            case Arts.NIGHT -> {
                if (now) { WaterFx.ring(m.a().x, m.a().y, m.a().z, .4f, m.size(), .6f, 16, 0x2A1C50, false); if (near) ClientState.shake(.5f); }
                if (age > 0 && age < m.life() - 12) for (int i = 0; i < 5; i++) {
                    double a = Math.random() * 6.28, r = m.size() * (.82 + Math.random() * .2);
                    WaterFx.cube(m.a().x + Math.cos(a) * r, m.a().y + Math.random() * 1.2, m.a().z + Math.sin(a) * r, -Math.sin(a) * .05, .05 + Math.random() * .05, Math.cos(a) * .05, .10f, 1.5f, -.0006f, 24, WaterFx.pick(DUSK), i == 0);
                }
            }
            default -> { }
        }
    }

    static void render(VertexConsumer vc, MoonFx.Live l, Vec3 cam, float t, float after, float bright) {
        Net.Art m = l.m;
        switch (m.look()) {
            case Arts.BRIAR -> {
                if (after < 0) return;
                float out = Mth.clamp(after / 3f, 0, 1), back = Mth.clamp((after - 9) / 7f, 0, 1);
                int n = 18;
                Vec3 was = null;
                float wr = 0;
                for (int i = 0; i <= n; i++) {
                    float k = i / (float) n * out, w = Mth.sin(k * 9 - after * .9f + l.seed) * (.10f + .55f * k) * (1 - .6f * out), h = 1.05f + Mth.sin(k * Mth.PI) * .55f - k * .25f - back * back * 1.8f * k;
                    Vec3 p = l.at(k, w, h).subtract(cam);
                    float r = (.165f - .105f * i / n) * (1 - back * .7f);
                    if (was != null) {
                        tube(vc, was, p, wr, r, i % 2 == 0 ? BARK : RIND, bright, see(p));
                        Vec3 d = p.subtract(was).normalize(), s = d.cross(new Vec3(0, 1, 0)).normalize().scale(i % 2 == 0 ? 1 : -1).add(0, i % 3 == 0 ? .8 : -.4, 0).add(d.scale(-.5)).normalize();
                        spike(vc, p, s, r * 3.4f, r * .8f, THORN, bright, see(p));
                    }
                    was = p;
                    wr = r;
                }
                if (out < 1 || back < .3f) spike(vc, was, l.dir, .5f, .09f, HEART, 1, see(was));
            }
            case Arts.FURROW -> {
                if (after < 0) return;
                int n = Math.max(4, (int) (l.len * 1.15));
                for (int i = 0; i < n; i++) {
                    float k = (i + .5f) / n, up = grow(after - k * (float) l.len / .9f * 1.0f, 3, m.life() - 9 - k * 4, 7);
                    if (up <= 0) continue;
                    for (int j = 0; j < 3; j++) {
                        int q = l.seed + i * 7 + j * 3;
                        double off = (j - 1) * m.size() * .42 + hash(q) * .4;
                        Vec3 b = l.at(k + hash(q + 1) * .02, off, -.15).subtract(cam), lean = l.side.scale((j - 1) * .45 + hash(q + 2) * .3).add(l.dir.scale(.25 + hash(q + 3) * .3)).add(0, 1, 0).normalize();
                        float len = (j == 1 ? 2.1f : 1.45f) * (1 + hash(q + 4) * .35f) * up;
                        horn(vc, b, lean, l.dir.scale(j == 1 ? -.35 : .2).add(l.side.scale((1 - j) * .4)), len, .17f, bright, see(b));
                    }
                }
            }
            case Arts.ROSE -> {
                float d = m.delay();
                if (t < 5) {                                                                                     // the seed, in the air
                    Vec3 p = m.b().lerp(m.a(), t / 5).add(0, Mth.sin(t / 5 * Mth.PI) * 1.1, 0).subtract(cam);
                    WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, .13f, .13f, 1, .25f, .34f, 1);
                    return;
                }
                float bud = Mth.clamp((t - 5) / 9f, 0, 1), open = after < 0 ? .10f + .10f * Mth.sin(t * .7f) * bud : Mth.clamp(after / 4f, 0, 1), gone = Mth.clamp((after - 8) / 8f, 0, 1), al = 1 - gone * gone;
                Vec3 c = m.a().subtract(cam);
                float sight = see(c) * al, size = m.size() * (.30f + .70f * (after < 0 ? 0 : open)) * bud;
                // roots, out over the ground to everyone it is pulling at
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9 + l.seed;
                    Vec3 was = c.add(0, .08, 0);
                    for (int k = 1; k <= 7; k++) {
                        double r = k / 7.0 * 5.4 * bud, b = a + Math.sin(k * .9 + i) * .22;
                        Vec3 p = c.add(Math.cos(b) * r, l.y[Math.floorMod((int) Math.round(b / Math.PI * 8), 16)] - m.a().y + .07, Math.sin(b) * r);
                        tube(vc, was, p, .10f * (1.1f - k / 7f), .10f * (1 - k / 7f) + .01f, k % 2 == 0 ? BARK : RIND, bright, sight);
                        if (k % 2 == 0) spike(vc, p, new Vec3(Math.sin(b) * .4, 1, -Math.cos(b) * .4).normalize(), .26f, .04f, THORN, bright, sight);
                        was = p;
                    }
                }
                // the flower: four rings of petals round a core that glows
                for (int ring = 0; ring < 4; ring++) {
                    int n = 5 + ring * 2;
                    float lean = Mth.lerp(open, .10f + ring * .06f, .35f + ring * .36f), len = size * (.34f + ring * .20f);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + ring * .5 + t * .012;
                        Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-out.z, 0, out.x).scale(len * .36);
                        Vec3 foot = c.add(out.scale(.10 * size * ring * .4)).add(0, .30 * bud, 0), mid = foot.add(out.scale(Math.sin(lean) * len * .62)).add(0, Math.cos(lean) * len * .62, 0), tip = foot.add(out.scale(Math.sin(lean + .55) * len)).add(0, Math.cos(lean + .55) * len * .95, 0);
                        int rgb = ring % 2 == 0 ? PETAL : 0xB01430;
                        quad(vc, foot.subtract(side.scale(.3)), foot.add(side.scale(.3)), mid.add(side), mid.subtract(side), rgb, .70f, sight);
                        quad(vc, mid.subtract(side), mid.add(side), tip.add(side.scale(.35)), tip.subtract(side.scale(.35)), ring % 2 == 0 ? 0xEE4058 : PETAL, 1, sight);
                    }
                }
                WaterFx.box(vc, (float) c.x, (float) c.y + .30f * bud + size * .18f, (float) c.z, size * .09f, size * .12f, 1, .72f, .62f, sight);
                if (after > 0) for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI * 2 / 16 + l.seed;
                    Vec3 dir = new Vec3(Math.cos(a), .35 + .5 * (i % 3) * .5, Math.sin(a)).normalize();
                    spike(vc, c.add(dir.scale(size * .25)).add(0, .3, 0), dir, size * (.75f + .3f * (i % 2)) * open * (1 - gone), .11f, i % 2 == 0 ? RIND : THORN, bright, sight);
                }
            }
            case Arts.CROWN -> {
                if (after < 0) return;
                Vec3 c = m.a();
                float fall = m.life() - 14;
                for (int i = 0; i < 46; i++) {                                                                      // thorns everywhere but where he stands
                    double a = i * 2.39996 + l.seed, r = (.26 + .74 * Math.sqrt((i + .5) / 46)) * m.size();
                    float up = grow(after - (float) r * .55f, 4, fall - i % 5, 9);
                    if (up <= 0) continue;
                    Vec3 b = new Vec3(c.x + Math.cos(a) * r, floor(l, a, r / m.size()) - .15, c.z + Math.sin(a) * r).subtract(cam), lean = new Vec3(Math.cos(a) * .3 + hash(i) * .4, 1, Math.sin(a) * .3 + hash(i + 9) * .4).normalize();
                    horn(vc, b, lean, new Vec3(-Math.cos(a), 0, -Math.sin(a)).scale(.4), (1.0f + .9f * Math.abs(hash(i + 3))) * up, .13f, bright, see(b));
                }
                int n = 11;
                for (int i = 0; i < n; i++) {                                                                       // and hoops of briar over each other round the rim
                    float up = grow(after - 5 - i * .4f, 7, fall, 10);
                    if (up <= 0) continue;
                    double a0 = i * Math.PI * 2 / n + l.seed, a1 = a0 + Math.PI * 2 / n * 1.7;
                    Vec3 was = null;
                    float high = 2.3f + .7f * Math.abs(hash(i + 20));
                    int parts = 13;
                    for (int k = 0; k <= parts * up; k++) {
                        double q = k / (double) parts, a = Mth.lerp(q, a0, a1), r = m.size() * (.97 + .06 * Math.sin(k * 1.7 + i));
                        Vec3 p = new Vec3(c.x + Math.cos(a) * r, floor(l, a, 1) + Math.sin(q * Math.PI) * high * (after > fall ? up : 1) - .1, c.z + Math.sin(a) * r).subtract(cam);
                        if (was != null) {
                            tube(vc, was, p, .15f, .15f, k % 2 == 0 ? BARK : RIND, bright, see(p));
                            spike(vc, p, new Vec3(Math.cos(a) * (k % 2 == 0 ? 1 : -1), .8, Math.sin(a) * (k % 2 == 0 ? 1 : -1)).normalize(), .42f, .06f, THORN, bright, see(p));
                            if (k == 6) bloom(vc, p, .34f, t + i, see(p));
                        }
                        was = p;
                    }
                }
            }
            case Arts.POOL -> {
                float in = Mth.clamp(t / 4f, 0, 1), end = Mth.clamp((m.life() - t) / 6f, 0, 1), r = m.size() * in * end;
                Vec3 c = m.a().subtract(cam);
                for (int i = 0; i < 18; i++) {
                    double a = i * Math.PI / 9, b = a + Math.PI / 9;
                    float q = r * (1 + .10f * Mth.sin(i * 2.1f + t * .4f)), w = r * (1 + .10f * Mth.sin((i + 1) % 18 * 2.1f + t * .4f));
                    Vec3 p = c.add(Math.cos(a) * q, .03, Math.sin(a) * q), s = c.add(Math.cos(b) * w, .03, Math.sin(b) * w);
                    quad(vc, c.add(0, .03, 0), p, s, c.add(0, .03, 0), 0x05030C, 1, .94f);
                    quad(vc, p, s, c.add(Math.cos(b) * w * 1.12, .035, Math.sin(b) * w * 1.12), c.add(Math.cos(a) * q * 1.12, .035, Math.sin(a) * q * 1.12), 0x8468D8, 1, .85f);
                }
            }
            case Arts.BARRAGE -> {
                if (after < 0) return;
                LivingEntity e = MoonFx.body(m.entity());
                boolean mine = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                for (int i = 0; i < 30; i++) {
                    float a = after - i * .92f;
                    boolean last = i >= 26;
                    if (last) a = after - 25;
                    if (a < 0 || a > (last ? 7 : 5.5f)) continue;
                    float go = a < 2 ? 1 - (1 - a / 2) * (1 - a / 2) : 1 - Mth.clamp((a - 2.6f) / (last ? 4.4f : 2.9f), 0, 1);
                    int q = l.seed + i * 5;
                    double side = hash(q) * 2.3, high = .7 + Math.abs(hash(q + 1)) * 2.1, to = hash(q + 2) * m.size() * .42;
                    Vec3 from = m.a().add(l.dir.scale(mine ? .9 : -.7)).add(l.side.scale(side + (mine ? Math.signum(side) * .8 : 0))).add(0, high, 0).subtract(cam), end = m.a().add(l.dir.scale(l.len * (last ? 1 : .72 + .26 * Math.abs(hash(q + 3))))).add(l.side.scale(to)).add(0, .7 + Math.abs(hash(q + 4)) * 1.2, 0).subtract(cam);
                    Vec3 tip = from.lerp(end, go), mid = from.lerp(tip, .55).add(l.side.scale(side * .35 * go)).add(0, .25 * go, 0);
                    float fat = last ? .26f : .13f, al = see(tip) * (mine ? .85f : 1);
                    tube(vc, from, mid, fat * .75f, fat, 0x2A1C54, 1, al);
                    tube(vc, mid, tip, fat, fat * .85f, 0x3E2C7C, 1, al);
                    fist(vc, tip, l.dir, l.side, fat * 1.75f, al);
                    hole(vc, from.subtract(l.dir.scale(.03)), l.side, fat * 2.6f * Math.min(1, a), l.seed + i, see(from));
                }
            }
            case Arts.NIGHT -> {
                float in = Mth.clamp((t - 4) / 7f, 0, 1), end = Mth.clamp((m.delay() + m.life() - t) / 12f, 0, 1), k = in * in * (3 - 2 * in) * end, r = m.size() * k;
                if (k <= 0) return;
                Vec3 c = m.a();
                int n = 32;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
                    float ya = floor(l, a, 1) + .05f, yb = floor(l, b, 1) + .05f;
                    Vec3 o = new Vec3(c.x, floor(l, 0, 0) + .05, c.z).subtract(cam), p = new Vec3(c.x + Math.cos(a) * r, ya, c.z + Math.sin(a) * r).subtract(cam), s = new Vec3(c.x + Math.cos(b) * r, yb, c.z + Math.sin(b) * r).subtract(cam);
                    if (Math.abs(ya - yb) < 1.2f) quad(vc, o, p, s, o, 0x04030A, 1, .80f * end);
                    // the rim stands up like smoke and thins out above head height, so nobody inside is walled in
                    float lift = 3.4f * k * (1 + .22f * Mth.sin(i * 1.9f + t * .11f)), lift2 = 3.4f * k * (1 + .22f * Mth.sin((i + 1) % n * 1.9f + t * .11f));
                    fade(vc, p, s, s.add(0, lift2, 0), p.add(0, lift, 0), 0x0A0716, .90f * end);
                    MoonFx.beam(vc, p.add(0, .02, 0), s.add(0, .02, 0), .05f, 0x8468D8, .9f * end);
                }
                for (int i = 0; i < 40; i++) {                                                                      // what is left of the stars
                    double a = i * 2.39996, q = Math.sqrt((i + .5) / 40) * r;
                    Vec3 p = new Vec3(c.x + Math.cos(a) * q, floor(l, a, q / m.size()) + 2.8 + Math.abs(hash(i + l.seed)) * 3.4 + Math.sin(t * .04 + i) * .2, c.z + Math.sin(a) * q).subtract(cam);
                    float s = .022f + .018f * Mth.sin(t * .2f + i * 2);
                    if (p.lengthSqr() > 2) WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, s, s, .77f, .69f, .98f, end);
                }
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- shapes
    /** 0 before its time, up in `rise` ticks with a little too much, and down again from `until`. */
    private static float grow(float t, float rise, float until, float fall) {
        if (t <= 0) return 0;
        float up = t < rise ? 1.12f * (1 - (1 - t / rise) * (1 - t / rise)) : 1 + .12f * Math.max(0, 1 - (t - rise) / 3);
        return up * Mth.clamp((until + fall - t) / fall, 0, 1);
    }

    private static float hash(int n) { return Mth.sin(n * 12.9898f) * 43758.547f % 1f; }

    /** The ground under a place in a circle: known at the middle and round the rim. */
    private static float floor(MoonFx.Live l, double a, double k) { double i = Mth.positiveModulo(a / Math.PI * 8, 16); int j = (int) i; return Mth.lerp((float) Math.min(1, k), l.y[16], Mth.lerp((float) (i - j), l.y[j % 16], l.y[(j + 1) % 16])); }

    private static float see(Vec3 p) { return WaterFx.clear((float) p.x, (float) p.y, (float) p.z); }

    private static void quad(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float m, float al) {
        if (al > .01f) WaterFx.quad(vc, (float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z, (float) d.x, (float) d.y, (float) d.z, (rgb >> 16 & 255) / 255f * m, (rgb >> 8 & 255) / 255f * m, (rgb & 255) / 255f * m, al);
    }

    /** Solid along a and b, nothing along c and d. */
    private static void fade(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float al) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, e = (rgb & 255) / 255f;
        WaterFx.vertex(vc, (float) a.x, (float) a.y, (float) a.z, r, g, e, al * see(a), 0, 0);
        WaterFx.vertex(vc, (float) b.x, (float) b.y, (float) b.z, r, g, e, al * see(b), 1, 0);
        WaterFx.vertex(vc, (float) c.x, (float) c.y, (float) c.z, r, g, e, 0, 1, 1);
        WaterFx.vertex(vc, (float) d.x, (float) d.y, (float) d.z, r, g, e, 0, 0, 1);
    }

    /** A square stem from a to b. */
    private static void tube(VertexConsumer vc, Vec3 a, Vec3 b, float ra, float rb, int rgb, float bright, float al) {
        Vec3 d = b.subtract(a);
        if (al < .01f || d.lengthSqr() < 1e-6) return;
        Vec3 s = Math.abs(d.y) > d.horizontalDistance() * 6 ? new Vec3(1, 0, 0) : d.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(d).normalize();
        for (int i = 0; i < 4; i++) {
            double p = i * Math.PI / 2 + Math.PI / 4, q = p + Math.PI / 2;
            Vec3 v = s.scale(Math.cos(p)).add(u.scale(Math.sin(p))), w = s.scale(Math.cos(q)).add(u.scale(Math.sin(q)));
            quad(vc, a.add(v.scale(ra)), a.add(w.scale(ra)), b.add(w.scale(rb)), b.add(v.scale(rb)), rgb, bright * (i == 0 ? 1.15f : i == 2 ? .6f : .85f), al);
        }
    }

    /** Four faces to a point. */
    private static void spike(VertexConsumer vc, Vec3 at, Vec3 dir, float len, float w, int rgb, float bright, float al) {
        if (al < .01f || len < .01f) return;
        Vec3 s = Math.abs(dir.y) > .97 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(dir), tip = at.add(dir.scale(len));
        for (int i = 0; i < 4; i++) {
            double p = i * Math.PI / 2, q = p + Math.PI / 2;
            quad(vc, at.add(s.scale(Math.cos(p) * w)).add(u.scale(Math.sin(p) * w)), at.add(s.scale(Math.cos(q) * w)).add(u.scale(Math.sin(q) * w)), tip, tip, rgb, bright * (i % 2 == 0 ? 1 : .74f), al);
        }
    }

    /** A thorn as tall as a man, bent on the way up, with small ones on its back. */
    private static void horn(VertexConsumer vc, Vec3 foot, Vec3 dir, Vec3 bend, float len, float w, float bright, float al) {
        Vec3 was = foot;
        for (int i = 1; i <= 4; i++) {
            float k = i / 4f;
            Vec3 p = foot.add(dir.scale(len * k)).add(bend.scale(len * k * k * .55));
            if (i < 4) tube(vc, was, p, w * (1.12f - k + .25f), w * (1.12f - k), i % 2 == 0 ? RIND : BARK, bright, al);
            else spike(vc, was, p.subtract(was).normalize(), (float) p.distanceTo(was), w * .42f, THORN, bright, al);
            if (i < 4) spike(vc, p, bend.scale(-1).add(0, .3, 0).normalize(), w * 1.9f, w * .3f, THORN, bright, al);
            was = p;
        }
    }

    private static void bloom(VertexConsumer vc, Vec3 c, float r, float turn, float al) {
        for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + ring * .5 + turn * .01;
            Vec3 o = new Vec3(Math.cos(a), .35 + ring * .5, Math.sin(a)).normalize().scale(r * (1 - ring * .3)), s = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(r * .42);
            quad(vc, c, c.add(o.scale(.6)).add(s), c.add(o), c.add(o.scale(.6)).subtract(s), ring == 0 ? PETAL : HEART, 1, al);
        }
    }

    /** A tear in the air that a hand comes out of: black, thin as paper, violet at the rim. */
    private static void hole(VertexConsumer vc, Vec3 c, Vec3 s, float r, int seed, float al) {
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9, b = (i + 1) * Math.PI * 2 / 9;
            float q = r * (1 + .28f * hash(seed + i)), w = r * (1 + .28f * hash(seed + (i + 1) % 9));
            Vec3 p = s.scale(Math.cos(a) * .72).add(0, Math.sin(a), 0), o = s.scale(Math.cos(b) * .72).add(0, Math.sin(b), 0);
            quad(vc, c, c.add(p.scale(q)), c.add(o.scale(w)), c, 0x05030C, 1, al * .92f);
            quad(vc, c.add(p.scale(q)), c.add(o.scale(w)), c.add(o.scale(w * 1.22)), c.add(p.scale(q * 1.22)), 0x8468D8, 1, al * .85f);
        }
    }

    private static void fist(VertexConsumer vc, Vec3 at, Vec3 f, Vec3 s, float r, float al) {
        if (al < .01f) return;
        Vec3 u = new Vec3(0, 1, 0);
        block(vc, at, f, s, u, r * .55f, r * .5f, r * .42f, 0x4A3890, al);
        // the back of the hand: bones under the skin, and a cuff where it leaves the arm
        for (int i = 0; i < 4; i++) block(vc, at.add(s.scale((i - 1.5) * r * .27)).add(0, r * .40, 0), f, s, u, r * .46f, r * .05f, r * .06f, 0x7A64CC, al);
        block(vc, at.subtract(f.scale(r * .60)), f, s, u, r * .09f, r * .40f, r * .34f, 0x9C86E8, al);
        for (int i = 0; i < 4; i++) block(vc, at.add(f.scale(r * .62)).add(s.scale((i - 1.5) * r * .27)), f, s, u, r * .20f, r * .11f, r * .36f, i % 2 == 0 ? 0x5C48AC : 0x4C3A96, al);
        for (int i = 0; i < 4; i++) block(vc, at.add(f.scale(r * .84)).add(s.scale((i - 1.5) * r * .27)).add(0, r * .18, 0), f, s, u, r * .05f, r * .09f, r * .09f, 0xC8B4FF, al);
    }

    private static void block(VertexConsumer vc, Vec3 c, Vec3 f, Vec3 s, Vec3 u, float lf, float ls, float lu, int rgb, float al) {
        Vec3 x = f.scale(lf), y = s.scale(ls), z = u.scale(lu);
        for (int k = -1; k <= 1; k += 2) {
            quad(vc, c.add(x.scale(k)).add(y).add(z), c.add(x.scale(k)).subtract(y).add(z), c.add(x.scale(k)).subtract(y).subtract(z), c.add(x.scale(k)).add(y).subtract(z), rgb, 1, al);
            quad(vc, c.add(y.scale(k)).add(x).add(z), c.add(y.scale(k)).subtract(x).add(z), c.add(y.scale(k)).subtract(x).subtract(z), c.add(y.scale(k)).add(x).subtract(z), rgb, .8f, al);
            quad(vc, c.add(z.scale(k)).add(x).add(y), c.add(z.scale(k)).subtract(x).add(y), c.add(z.scale(k)).subtract(x).subtract(y), c.add(z.scale(k)).add(x).subtract(y), rgb, k > 0 ? 1.25f : .55f, al);
        }
    }

    private BloodFx() {}
}
