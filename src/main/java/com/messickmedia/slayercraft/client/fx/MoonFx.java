package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.entity.Arts;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** The Blood Demon Arts of the Lower Moons. The ground says where first, in red that brightens; then the thing itself, quick and gone. */
public final class MoonFx {
    private static final int[] SILK = {0xFFF2F4, 0xF6B8C4, 0xE8465C, 0xB01E36}, GOLD = {0xFFF0C0, 0xF2B848, 0xD07A24, 0x7E2820}, FLESH = {0xC45A74, 0x96344E, 0xE88CA0, 0x5E1C34}, SHAFT = {0xE6E2D2, 0xD8322E, 0x8E1C1C, 0xF0B0A0}, ICY = {0xF2FBFF, 0xA4DCF8, 0x6CB8E8, 0xFFFFFF}, SEA = {0xD6F4FF, 0x58B8CC, 0x2A7E98, 0x9CE0E4}, MOONLIT = {0xFFFBE0, 0xFFE08A, 0xC8D4F0, 0x8C7AC8}, BARK = {0x5C4430, 0x4A3626, 0x7A6040, 0x88A24A}, NIGHT = {0xE4D8FF, 0xA88CFF, 0x6A54C8, 0x3C3080};
    private static final int[][] BALLS = {{0xC43A28, 0xE8E0C8, 0xE0A030}, {0x22889A, 0xF4E8CC, 0xC43A28}, {0xE0A030, 0x22889A, 0xF4E8CC}};

    static final class Live {
        final Net.Art m;
        final double born = WaterFx.time;
        final Vec3 dir, side;
        final double len;
        final float[] y;                                   // the ground under a strip, or round a circle
        final int seed = (int) (Math.random() * 1000);

        Live(Net.Art m) {
            this.m = m;
            Vec3 v = m.b().subtract(m.a());
            len = v.length();
            dir = len < .01 ? new Vec3(1, 0, 0) : v.scale(1 / len);
            side = new Vec3(-dir.z, 0, dir.x);
            boolean strip = strip(m.look());
            y = new float[strip ? Math.max(3, (int) len + 2) : 17];
            double h = m.a().y;
            for (int i = 0; i < y.length; i++) {
                if (strip) {
                    Vec3 p = m.a().add(dir.scale(len * i / (y.length - 1)));
                    y[i] = WaterFx.ground(p.x, h, p.z);
                    h = y[i];
                } else {
                    double a = i * Math.PI / 8, r = i == 16 ? 0 : m.size();
                    y[i] = loose(m.look()) ? 0 : WaterFx.ground(m.a().x + Math.cos(a) * r, m.a().y, m.a().z + Math.sin(a) * r);
                }
            }
        }

        float t(float pt) { return (float) (WaterFx.time - born - 1 + pt); }
        float on(double k) { float f = (float) Mth.clamp(k, 0, 1) * (y.length - 1); int i = Math.min(y.length - 2, (int) f); return Mth.lerp(f - i, y[i], y[i + 1]); }
        Vec3 at(double k, double off, double up) { return new Vec3(m.a().x + dir.x * len * k + side.x * off, on(k) + up, m.a().z + dir.z * len * k + side.z * off); }
    }

    private static boolean strip(int look) { return look == Arts.THREADS || look == Arts.CLAWS || look == Arts.ARROW || look == Arts.HUSH || look == Arts.SASH || look == Arts.WOOD || look == Arts.FIST || look == Arts.BRIAR || look == Arts.FURROW || look == Arts.BARRAGE || look == Arts.CRESCENT || look == Arts.PETAL || look == Arts.GALE; }
    /** Nothing on the ground to look up. */
    private static boolean loose(int look) { return look == Arts.BALL || look >= Arts.REEL && look <= Arts.TURN || look >= Arts.SICKLE && look <= Arts.PRISON || look == Arts.SHADE; }

    private static final ArrayList<Live> LIVE = new ArrayList<>();
    private static float turning;

    static boolean any() { return !LIVE.isEmpty(); }

    static void clear() {
        LIVE.clear();
        turning = 0;
    }

    public static void hear(Net.Art m) {
        if (Minecraft.getInstance().level == null || LIVE.size() > 140) return;
        if (m.look() == Arts.TURN) {
            LivingEntity me = Minecraft.getInstance().player;
            if (me.position().distanceTo(m.a()) < m.size()) {
                turning = (float) m.b().x;
                ClientState.shake(.5f);
            }
            WaterFx.ring(m.a().x, m.a().y, m.a().z, .4f, 7f, .22f, 12, 0xF2B848, false);
            WaterFx.ring(m.a().x, m.a().y, m.a().z, .2f, 4f, .12f, 9, 0xFFF0C0, false);
        }
        if (m.look() == Arts.SHADE) {
            Hands.rise(m.a(), m.delay(), m.size(), true);
            return;
        }
        LIVE.add(new Live(m));
    }

    static LivingEntity body(int id) { return Minecraft.getInstance().level.getEntity(id) instanceof LivingEntity e ? e : null; }

    static void tick() {
        var me = Minecraft.getInstance().player;
        if (me != null && Math.abs(turning) > .5f) {                    // the world goes round, not all at once
            float by = Mth.clamp(turning * .34f, -34, 34);
            me.setYRot(me.getYRot() + by);
            me.yRotO += 0;
            turning -= by;
        }
        for (int i = LIVE.size() - 1; i >= 0; i--) {
            Live l = LIVE.get(i);
            Net.Art m = l.m;
            double t = WaterFx.time - l.born;
            if (t > m.delay() + m.life()) {
                LIVE.remove(i);
                continue;
            }
            boolean now = (int) t == m.delay();
            boolean near = me != null && me.position().distanceToSqr(m.a()) < 260;
            switch (m.look()) {
                case Arts.THREADS -> {
                    if (now) {
                        for (int k = 0; k < 9; k++) { Vec3 p = l.at(Math.random(), WaterFx.g(m.size() * .5), .2 + Math.random() * 1.4); WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.06), .05 + Math.random() * .08, WaterFx.g(.06), .035f, 1, .012f, 14, WaterFx.pick(SILK), true); }
                        if (near) ClientState.shake(.10f);
                    }
                }
                case Arts.CLAWS -> {
                    double k = (t - m.delay()) / 4;
                    if (k >= 0 && k <= 1.01) for (int c = -2; c <= 2; c++) for (int j = 0; j < 3; j++) {
                        Vec3 p = l.at(k - Math.random() * .2, c * m.size() * .42, .1);
                        WaterFx.cube(p.x, p.y, p.z, l.side.x * c * .02 + WaterFx.g(.03), .10 + Math.random() * .16, l.side.z * c * .02 + WaterFx.g(.03), .07f, 1, .022f, 16, j == 0 ? WaterFx.pick(GOLD) : 0x5B5148, j == 0);
                    }
                    if (now && near) ClientState.shake(.42f);
                }
                case Arts.BALL -> {
                    Vec3 p = m.a().lerp(m.b(), Math.min(1, t / Math.max(1, m.life())));
                    WaterFx.cube(p.x + WaterFx.g(.1), p.y + WaterFx.g(.1), p.z + WaterFx.g(.1), 0, 0, 0, m.size() * .22f, 1, 0, 9, BALLS[l.seed % 3][(int) (Math.random() * 3)], true);
                    if (t >= m.life()) WaterFx.burst(m.b(), 12, .13, BALLS[l.seed % 3], m.size() * .2f, .018f, 12, true);
                }
                case Arts.SHAFT -> {
                    if (now) {
                        WaterFx.burst(m.a().add(0, .1, 0), 16, .16, SHAFT, .05f, .022f, 15, true);
                        WaterFx.ring(m.a().x, m.a().y, m.a().z, .2f, m.size() * 1.5f, .14f, 9, 0xD8322E, false);
                        if (near) ClientState.shake(.16f);
                    }
                }
                case Arts.FLESH -> {
                    if (now) {
                        WaterFx.burst(m.a().add(0, .2, 0), 20, .17, FLESH, .10f, .024f, 18, false);
                        if (near) ClientState.shake(.22f);
                    } else if (t < m.delay() && (int) t % 3 == 0) WaterFx.cube(m.a().x + WaterFx.g(m.size() * .4), m.a().y + .06, m.a().z + WaterFx.g(m.size() * .4), 0, .03, 0, .06f, 1, .002f, 12, WaterFx.pick(FLESH), false);
                }
                case Arts.HUSH -> {
                    double k = (t - m.delay()) / 20;
                    if (k > 0 && k < 1) for (int j = 0; j < 5; j++) {
                        Vec3 p = l.at(k, WaterFx.g(m.size() * (.2 + .3 * k)), .5 + Math.random() * 1.9);
                        WaterFx.cube(p.x, p.y, p.z, l.dir.x * .10 + WaterFx.g(.02), .01 + WaterFx.g(.015), l.dir.z * .10 + WaterFx.g(.02), .05f, 1, -.0008f, 26, WaterFx.pick(NIGHT), true);
                    }
                }
                case Arts.CAGE -> {
                    if (now) {
                        WaterFx.burst(m.a().add(0, .9, 0), 40, .24, SILK, .05f, .014f, 18, true);
                        WaterFx.ring(m.a().x, m.a().y, m.a().z, .3f, m.size() * .6f, .2f, 10, 0xE8465C, false);
                        if (near) ClientState.shake(.5f);
                    }
                }
                case Arts.WAVE -> {
                    if (now && m.size() > 2) {
                        WaterFx.ring(m.a().x, m.a().y, m.a().z, .4f, m.size() * 1.15f, .5f, 13, 0xD07A24, false);
                        WaterFx.ring(m.a().x, m.a().y, m.a().z, .2f, m.size() * .7f, .24f, 9, 0xFFF0C0, false);
                        WaterFx.burst(m.a().add(0, .1, 0), 30, .2, new int[]{0x5B5148, 0x9A8A76, 0xD07A24}, .10f, .028f, 18, false);
                        if (near) ClientState.shake(.6f);
                    }
                }
                case Arts.SASH -> { if (now) shreds(l, 7, new int[]{0xF0789E, 0xC83C72, 0xFFD2E0}, .05f); }
                case Arts.FIST -> {
                    double k = (t - m.delay()) / 3;
                    if (k >= 0 && k <= 1.01) for (int j = 0; j < 3; j++) { Vec3 p = l.at(k, WaterFx.g(m.size() * .4), .2); WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.05), .06 + Math.random() * .1, WaterFx.g(.05), .06f, 1, .018f, 11, j == 0 ? 0xD4F0FF : 0x7D7062, j == 0); }
                    if (now && near) ClientState.shake(.16f);
                }
                case Arts.CRESCENT -> { if (now) { shreds(l, 8, MOONLIT, .045f); if (near) ClientState.shake(.14f); } }
                case Arts.PETAL -> { if (now) shreds(l, 8, ICY, .05f); }
                case Arts.WOOD -> {
                    double k = (t - m.delay()) / 7;
                    if (k >= 0 && k <= 1.01) for (int j = 0; j < 6; j++) { Vec3 p = l.at(k, WaterFx.g(m.size() * .6), .1); WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.08), .12 + Math.random() * .2, WaterFx.g(.08), .10f, 1, .022f, 20, WaterFx.pick(BARK), false); }
                    if (now && near) ClientState.shake(.5f);
                }
                case Arts.GALE -> {
                    double k = (t - m.delay()) / 9;
                    if (k > 0 && k < 1) for (int j = 0; j < 4; j++) { Vec3 p = l.at(k, WaterFx.g(m.size() * (.2 + .4 * k)), .2 + Math.random() * 2); WaterFx.cube(p.x, p.y, p.z, l.dir.x * .4, .05, l.dir.z * .4, .05f, 1, .004f, 16, j == 0 ? 0x88A24A : 0xDDEEDD, false); }
                    if (now && near) ClientState.shake(.4f);
                }
                case Arts.SICKLE, Arts.FISH -> {
                    Vec3 p = m.a().lerp(m.b(), Math.min(1, t / Math.max(1, m.life())));
                    if (m.look() == Arts.SICKLE || (int) t % 2 == 0) WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.02), 0, WaterFx.g(.02), .05f, 1, .006f, 10, m.look() == Arts.SICKLE ? 0xB01C30 : WaterFx.pick(SEA), true);
                }
                case Arts.PRISON -> {
                    LivingEntity e = body(m.entity());
                    if (e != null) for (int j = 0; j < 2; j++) WaterFx.cube(e.getX() + WaterFx.g(.6), e.getY() + .4 + Math.random() * 1.2, e.getZ() + WaterFx.g(.6), 0, .04, 0, .035f, 1, -.001f, 12, WaterFx.pick(SEA), true);
                }
                case Arts.BOLT -> { if (now) { WaterFx.burst(m.a().add(0, .1, 0), 14, .2, new int[]{0xFFF6C4, 0xFFE26A, 0x9CC8FF}, .045f, .018f, 12, true); WaterFx.ring(m.a().x, m.a().y, m.a().z, .2f, m.size() * 1.3f, .1f, 8, 0xFFE26A, false); if (near) ClientState.shake(.28f); } }
                case Arts.LOTUS -> { if (now) { WaterFx.burst(m.a().add(0, .2, 0), (int) (12 + m.size() * 6), .15, ICY, .06f, .012f, 22, true); if (near) ClientState.shake(m.size() > 4 ? .9f : .2f); } }
                case Arts.FROST -> { if (t > 10) for (int j = 0; j < 3; j++) { double a = Math.random() * 6.28, q = Math.sqrt(Math.random()) * m.size(); MistFx.puff(m.a().x + Math.cos(a) * q, m.a().y + .3 + Math.random() * .7, m.a().z + Math.sin(a) * q, WaterFx.g(.01), .004, WaterFx.g(.01), .55f, 26); WaterFx.cube(m.a().x + Math.cos(a) * q, m.a().y + 1 + Math.random(), m.a().z + Math.sin(a) * q, 0, -.012, 0, .025f, 1, 0, 26, WaterFx.pick(ICY), true); } }
                case Arts.ICE -> { if (now) WaterFx.burst(m.a().add(0, .1, 0), 10, .14, ICY, .05f, .02f, 14, true); }
                case Arts.MOONS -> { if (now) { WaterFx.burst(m.a().add(0, .5, 0), (int) (14 + m.size() * 4), .2, MOONLIT, .045f, .010f, 16, true); if (near) ClientState.shake(m.size() > 5 ? .9f : .26f); } }
                case Arts.TIDE -> { if (now) { WaterFx.burst(m.a().add(0, .2, 0), 26, .2, SEA, .08f, .022f, 18, false); WaterFx.ring(m.a().x, m.a().y, m.a().z, .3f, m.size() * 1.4f, .3f, 12, 0x58B8CC, true); if (near) ClientState.shake(.25f); } }
                default -> BloodFx.tick(l, t, now, near);
            }
        }
    }

    private static void shreds(Live l, int n, int[] c, float s) { for (int k = 0; k < n; k++) { Vec3 p = l.at(Math.random(), WaterFx.g(l.m.size() * .5), .2 + Math.random() * 1.5); WaterFx.cube(p.x, p.y, p.z, l.dir.x * .06 + WaterFx.g(.05), .04 + Math.random() * .06, l.dir.z * .06 + WaterFx.g(.05), s, 1, .008f, 16, WaterFx.pick(c), true); } }

    // ---------------------------------------------------------------- drawing
    static void render(VertexConsumer vc, Vec3 cam, float pt, float bright) {
        for (Live l : LIVE) {
            Net.Art m = l.m;
            float t = l.t(pt), d = m.delay(), after = t - d;
            if (t < 0) continue;
            if (!loose(m.look()) && !WaterFx.seen((m.a().x + m.b().x) / 2, m.a().y, (m.a().z + m.b().z) / 2, l.len / 2 + m.size(), 6)) continue;
            if (m.look() >= Arts.BRIAR) {
                BloodFx.render(vc, l, cam, t, after, bright);
                continue;
            }
            switch (m.look()) {
                case Arts.THREADS -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    float out = Mth.clamp(1 - after / m.life(), 0, 1), run = Mth.clamp(after / 1.6f, 0, 1);
                    for (int i = 0; i < 9; i++) {
                        float k = i / 8f * 2 - 1, up = .18f + ((i * 5 + l.seed) % 9) * .21f, wide = k * m.size();
                        Vec3 a = l.at(0, wide * .25, up * .7 + .3), b = l.at(run, wide, up);
                        beam(vc, a.subtract(cam), b.subtract(cam), (.022f + .05f * out * out) * (i % 3 == 0 ? 1.5f : 1), i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xFFC2CC : 0xF04A62, out);
                    }
                    // the cut it leaves in the ground
                    for (int i = -1; i <= 1; i++) groove(vc, l, cam, i * m.size() * .6, .05f, run, 0xE8465C, out * .8f);
                }
                case Arts.CLAWS -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    float run = Mth.clamp(after / 4f, 0, 1), out = Mth.clamp(1 - (after - 3) / (m.life() - 3f), 0, 1);
                    for (int c = -2; c <= 2; c++) {
                        double off = c * m.size() * .42;
                        groove(vc, l, cam, off, .11f, run, c % 2 == 0 ? 0x2A1210 : 0x3A1A14, out);
                        groove(vc, l, cam, off, .045f, run, 0xFFB03C, out);
                        // five blades of air standing in the grooves, tallest at the front
                        for (int s = 0; s < 14; s++) {
                            float k0 = run - s * .034f, k1 = k0 - .034f;
                            if (k1 < 0) break;
                            float tall = (2.2f - Math.abs(c) * .3f) * Math.min(1, out * 1.6f), h0 = tall * bow(s / 14f), h1 = tall * bow((s + 1) / 14f);
                            Vec3 a = l.at(k0, off, 0).subtract(cam), b = l.at(k1, off, 0).subtract(cam);
                            double lean = c * .10;
                            float g = 1 - s * .035f, red = 1 - s / 14f;
                            WaterFx.quad(vc, (float) a.x, (float) a.y, (float) a.z, (float) (a.x + l.side.x * lean * h0 - l.dir.x * h0 * .8), (float) a.y + h0, (float) (a.z + l.side.z * lean * h0 - l.dir.z * h0 * .8),
                                    (float) (b.x + l.side.x * lean * h1 - l.dir.x * h1 * .8), (float) b.y + h1, (float) (b.z + l.side.z * lean * h1 - l.dir.z * h1 * .8), (float) b.x, (float) b.y, (float) b.z, g, g * (.30f + .62f * red), g * (.12f + .60f * red * red), .72f * (1 - s / 15f));
                        }
                    }
                }
                case Arts.ARROW -> {
                    mark(vc, l, cam, Math.min(1, t / d));
                    float go = after < 0 ? (t * .05f) % 1 : 1, out = after < 0 ? .4f + .6f * t / d : Mth.clamp(1 - after / m.life(), 0, 1);
                    for (int i = 0; i < 6; i++) chevron(vc, l, cam, (i / 6f + go / 6f) % 1, m.size() * .8f, after < 0 ? .07f : .16f, after < 0 ? .06f : 1.2f * out, out);
                }
                case Arts.HUSH -> {
                    if (after < 0) mark(vc, l, cam, t / d);
                    for (int i = 0; i < 5; i++) {
                        float k = (after - i * 2.2f) / 20f;
                        if (k <= 0 || k >= 1) continue;
                        Vec3 c = l.at(k, 0, 1.25).subtract(cam);
                        float r = m.size() * (.18f + .62f * k), a = .75f * (1 - k) * (1 - i * .12f);
                        circle(vc, c, l.side, new Vec3(0, 1, 0), r, .055f, i % 2 == 0 ? 0xE4D8FF : 0x8E78EC, a, 26, after * .05f + i);
                    }
                }
                case Arts.BALL -> {
                    Vec3 p = m.a().lerp(m.b(), Mth.clamp(t / Math.max(1, m.life()), 0, 1)).subtract(cam);
                    if (p.length() < m.size() + .55) continue;                  // never the whole picture
                    ball(vc, p, m.size(), t * 1.3f + l.seed, BALLS[l.seed % 3], bright);
                    Vec3 tail = p.subtract(l.dir.scale(Math.min(l.len, t * 1.0)).scale(.55));
                    beam(vc, tail, p, m.size() * .5f, BALLS[l.seed % 3][0], .35f);
                    beam(vc, tail, p, m.size() * .16f, 0xFFF6DC, .75f);
                }
                case Arts.SHAFT -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / 6f, 0, 1));
                    float fall = Mth.clamp((t - d + 5) / 5f, 0, 1);
                    if (fall <= 0) continue;
                    double h = (1 - fall) * 13;
                    float out = Mth.clamp(1 - (after - 8) / 8f, 0, 1);
                    Vec3 foot = m.a().subtract(cam).add((1 - fall) * 3, h - .25, (1 - fall) * 1.2), top = foot.add(.42, 1.9, .16);
                    shaft(vc, foot, top, out);
                    if (after < 0) beam(vc, foot, foot.add(.9, 4.2, .36), .06f, 0xFF6A58, .6f);
                }
                case Arts.FLESH -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / m.life(), 0, 1));
                    if (after < 0) continue;
                    float up = after < 3 ? 1 - (1 - after / 3) * (1 - after / 3) : after < 9 ? 1 : Mth.clamp(1 - (after - 9) / 7f, 0, 1);
                    Vec3 b = m.a().subtract(cam);
                    for (int s = 0; s < 3; s++) {
                        double a = l.seed + s * 2.1;
                        float h = (2.3f - s * .5f) * up * m.size() / 1.4f, lean = .10f + s * .09f;
                        for (int i = 0; i < 9; i++) {
                            float k = i / 8f, w = m.size() * (.30f - .20f * k) * (1 + .10f * Mth.sin(after * .9f - i * .9f)), sway = lean * k * k * 1.6f, c = i % 3 == 0 ? 1.12f : i % 3 == 1 ? .9f : 1;
                            float x = (float) (b.x + Math.cos(a) * (m.size() * .28 + sway) + Mth.sin(after * .5f + i * .6f + s) * .07f * k), z = (float) (b.z + Math.sin(a) * (m.size() * .28 + sway) + Mth.cos(after * .45f + i * .6f) * .07f * k);
                            WaterFx.box(vc, x, (float) b.y + h * k, z, w, h / 13 + .04f, .70f * c * bright, .27f * c * bright, .38f * c * bright, 1);
                        }
                        // an eye near the top of each: that is the worst part
                        Vec3 e = new Vec3(b.x + Math.cos(a) * (m.size() * .28 + lean * .9), b.y + h * .72, b.z + Math.sin(a) * (m.size() * .28 + lean * .9)), to = e.scale(-1).normalize().scale(m.size() * .17);
                        WaterFx.box(vc, (float) (e.x + to.x), (float) e.y, (float) (e.z + to.z), .10f * up, .075f * up, .98f, .94f, .80f, 1);
                        WaterFx.box(vc, (float) (e.x + to.x * 1.5), (float) e.y, (float) (e.z + to.z * 1.5), .045f * up, .045f * up, .42f, .20f, .74f, 1);
                    }
                }
                case Arts.CAGE -> {
                    float k = Math.min(1, t / d), r = (float) (m.size() * (1 - .72 * k)), out = after < 0 ? Math.min(1, t / 6) : Mth.clamp(1 - after / 8f, 0, 1);
                    if (after >= 0) r *= Mth.clamp(1 - after / 3f, .04f, 1);
                    Vec3 c = m.a().subtract(cam);
                    int n = 26;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + t * .02, a2 = a + (i % 2 == 0 ? .5 : -.5);
                        beam(vc, new Vec3(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r), new Vec3(c.x + Math.cos(a2) * r * .86, c.y + 3.7, c.z + Math.sin(a2) * r * .86), i % 3 == 0 ? .032f : .020f, i % 3 == 0 ? 0xFFFFFF : 0xF04A62, out * .95f);
                    }
                    for (int i = 0; i < 5; i++) circle(vc, c.add(0, .12 + i * .8 + .1 * Mth.sin(t * .2f + i), 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r * (1 - i * .03f), .022f + (i == 0 ? .03f : 0), i % 2 == 0 ? 0xFFC2CC : 0xF04A62, out, 30, t * (i % 2 == 0 ? .03f : -.03f));
                    // where it will end
                    circle(vc, c.add(0, .05, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), m.size() * .34f, .05f, 0xFF3A4A, .35f + .6f * k * out, 28, 0);
                }
                case Arts.REEL -> {
                    LivingEntity e = body(m.entity());
                    if (e == null) continue;
                    Vec3 a = m.a().add(0, 1.6, 0).subtract(cam), b = e.getPosition(pt).add(0, e.getBbHeight() * .55, 0).subtract(cam), go = a.lerp(b, Mth.clamp(t / 3f, 0, 1));
                    for (int i = 0; i < 4; i++) beam(vc, a.add(0, i * .06 - .1, 0), go.add(0, (i - 1.5) * .18, 0), .026f, i % 2 == 0 ? 0xFFFFFF : 0xF04A62, 1);
                    if (t > 3) for (int i = 0; i < 3; i++) circle(vc, b.add(0, (i - 1) * .3, 0), new Vec3(1, 0, 0), new Vec3(0, .15, 1), .42f, .024f, i % 2 == 0 ? 0xFFFFFF : 0xF04A62, 1, 14, t * .2f);
                }
                case Arts.SHOVE -> {
                    LivingEntity e = body(m.entity());
                    if (e == null) continue;
                    Vec3 v = m.b().normalize(), c = e.getPosition(pt).add(0, e.getBbHeight() * .5, 0).subtract(cam), w = Math.abs(v.y) > .8 ? new Vec3(1, 0, 0) : new Vec3(-v.z, 0, v.x).normalize();
                    var mc = Minecraft.getInstance();
                    if (e == mc.player && mc.options.getCameraType().isFirstPerson()) c = Vec3.directionFromRotation(0, e.getViewYRot(pt)).scale(2.9).subtract(0, .55, 0);      // where he can see it
                    float in = Mth.clamp(t / 5f, 0, 1), out = Mth.clamp((d + m.life() - t) / 4f, 0, 1), push = Mth.sin(t * .8f) * .12f + (after > 0 ? .3f : 0);
                    arrow(vc, c.add(v.scale(-1.3 + push)), c.add(v.scale(-1.3 + push + 2.9 * in)), w, .20f, out);
                    for (int i = 1; i <= 2; i++) arrow(vc, c.add(v.scale(-1.9 - i * .5 + push)).add(w.scale(i == 1 ? .75 : -.75)), c.add(v.scale(-1.9 - i * .5 + push + 1.6 * in)).add(w.scale(i == 1 ? .75 : -.75)), w, .10f, out * .7f);
                }
                case Arts.TURN -> {
                    // a drum skin the size of the field, struck once
                    Vec3 c = m.a().subtract(cam);
                    float k = t / Math.max(1, m.life()), a = 1 - k;
                    for (int i = 0; i < 3; i++) circle(vc, c.add(0, .08, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), m.size() * (.15f + .55f * k) * (1 - i * .22f), .14f, i == 1 ? 0xFFF0C0 : 0xF2A83C, a, 40, (float) m.b().x * .01f * k);
                }
                case Arts.WAVE -> { if (after < 0) disc(vc, l, cam, t / d, 1); }
                case Arts.SASH -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    float run = Mth.clamp(after / 2.5f, 0, 1), back = after > 5 ? Mth.clamp((after - 5) / 6f, 0, 1) : 0, out = 1 - back * .6f;
                    int n = 22;
                    for (int i = 0; i < n; i++) {
                        float k0 = back + (run - back) * i / n, k1 = back + (run - back) * (i + 1) / n;
                        if (k1 <= k0) break;
                        double o0 = Mth.sin(k0 * 7 - after * .8f + l.seed) * m.size() * .55, o1 = Mth.sin(k1 * 7 - after * .8f + l.seed) * m.size() * .55, h0 = .9 + Mth.sin(k0 * 5 - after * .6f) * .4, h1 = .9 + Mth.sin(k1 * 5 - after * .6f) * .4, tw0 = k0 * 6 - after * .5 + l.seed, tw1 = k1 * 6 - after * .5 + l.seed;
                        Vec3 a = l.at(k0, o0, h0).subtract(cam), b = l.at(k1, o1, h1).subtract(cam);
                        for (int e = 0; e < 2; e++) {
                            double w = e == 0 ? .26 : .07;
                            Vec3 s0 = l.side.scale(Math.cos(tw0) * w).add(0, Math.sin(tw0) * w, 0), s1 = l.side.scale(Math.cos(tw1) * w).add(0, Math.sin(tw1) * w, 0);
                            float sh = .78f + .22f * (float) Math.abs(Math.sin(tw0));
                            flat(vc, a, b, s0, s1, e == 0 ? .90f * sh : 1, e == 0 ? .30f * sh : .84f, e == 0 ? .52f * sh : .90f, out);
                        }
                    }
                    groove(vc, l, cam, 0, .06f, run, 0xF0789E, out * .7f);
                }
                case Arts.FIST -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    float out = Mth.clamp(1 - after / 8f, 0, 1);
                    for (int i = 0; i < 4; i++) {
                        float k = Mth.clamp(after / 3f - i * .16f, 0, 1);
                        if (k <= 0) continue;
                        Vec3 c = l.at(k, 0, 1.15).subtract(cam);
                        circle(vc, c, l.side, new Vec3(0, 1, 0), m.size() * (.95f - i * .16f), .07f - i * .012f, i == 0 ? 0xFFFFFF : 0x7CD0FF, out * (1 - i * .18f), 18, after * .1f);
                    }
                    Vec3 tip = l.at(Mth.clamp(after / 3f, 0, 1), 0, 1.15).subtract(cam), tail = l.at(Mth.clamp(after / 3f - .5f, 0, 1), 0, 1.15).subtract(cam);
                    beam(vc, tail, tip, m.size() * .34f, 0x4AA8F0, out * .5f);
                    beam(vc, tail, tip, m.size() * .13f, 0xF0FBFF, out * .9f);
                    groove(vc, l, cam, 0, .09f, Mth.clamp(after / 3f, 0, 1), 0x8EDCFF, out * .7f);
                }
                case Arts.CRESCENT, Arts.PETAL -> {
                    boolean ice = m.look() == Arts.PETAL;
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    float run = Mth.clamp(after / 3f, 0, 1), out = Mth.clamp(1 - (after - 2) / 8f, 0, 1);
                    int c0 = ice ? 0xF4FCFF : 0xFFFBE4, c1 = ice ? 0x8CD0F4 : 0xFFD66E, c2 = ice ? 0x3E88C8 : 0x6C58B8;
                    // the great one goes ahead
                    crescent(vc, l.at(run, 0, 1.05).subtract(cam), l.side, l.dir, m.size() * 1.5f, .55f, (l.seed % 5 - 2) * .22f, c0, c1, c2, out);
                    // and leaves the small ones hanging where it has been
                    for (int i = 0; i < 9; i++) {
                        float k = (i + .6f) / 9f;
                        if (k > run) break;
                        float a0 = (l.seed * 7 + i * 137) % 360 * Mth.DEG_TO_RAD, live = Mth.clamp(out * 1.5f - i * .03f, 0, 1);
                        Vec3 at = l.at(k, Mth.sin(a0) * m.size() * .8, .5 + ((l.seed + i * 5) % 7) * .24).subtract(cam);
                        crescent(vc, at, l.side, l.dir, .40f + (i * 3 + l.seed) % 4 * .11f, .24f, a0 + after * .10f, c0, c1, c2, live);
                    }
                    groove(vc, l, cam, 0, .07f, run, c1, out * .8f);
                }
                case Arts.WOOD -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    // the body comes up out of the ground behind the head, and goes in again
                    float head = Mth.clamp(after / 7f, 0, 1), sink = Mth.clamp((after - 7) / 5f, 0, 1);
                    int n = 26;
                    for (int i = 0; i < n; i++) {
                        float k = head - i * .030f;
                        if (k < 0) break;
                        double h = 1.15 + Mth.sin(k * 9 + l.seed) * .75 - sink * 2.6, o = Mth.sin(k * 6 + l.seed * 2) * m.size() * .35;
                        Vec3 p = l.at(k, o, h).subtract(cam);
                        float w = m.size() * (.40f - i * .008f), c = i % 2 == 0 ? 1 : .8f;
                        WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, w, w * .9f, .42f * c * bright, .30f * c * bright, .20f * c * bright, 1);
                        if (i % 3 == 0) WaterFx.box(vc, (float) p.x, (float) p.y + w, (float) p.z, w * .3f, w * .5f, .50f * bright, .62f * bright, .26f * bright, 1);
                    }
                    Vec3 p = l.at(head, Mth.sin(head * 6 + l.seed * 2) * m.size() * .35, 1.15 + Mth.sin(head * 9 + l.seed) * .75 - sink * 2.6).subtract(cam);
                    float w = m.size() * .52f;
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 jaw = p.add(l.dir.scale(w * .9)).add(0, s * w * (.35 + .25 * Mth.sin(after)), 0);                 // jaws, teeth, horns, eyes
                        WaterFx.box(vc, (float) jaw.x, (float) jaw.y, (float) jaw.z, w * .72f, w * .26f, .46f * bright, .33f * bright, .21f * bright, 1);
                        for (int q = -1; q <= 1; q++) { Vec3 f = jaw.add(l.dir.scale(w * .6)).add(l.side.scale(q * w * .45)).add(0, -s * w * .32, 0); WaterFx.box(vc, (float) f.x, (float) f.y, (float) f.z, w * .09f, w * .16f, .94f, .90f, .74f, 1); }
                        Vec3 eye = p.add(l.side.scale(s * w * .74)).add(l.dir.scale(w * .55)).add(0, w * .5, 0), horn = p.add(l.side.scale(s * w * .6)).add(0, w * .7, 0);
                        WaterFx.box(vc, (float) eye.x, (float) eye.y, (float) eye.z, w * .17f, w * .13f, 1, .78f, .22f, 1);
                        beam(vc, horn, horn.subtract(l.dir.scale(w * 1.7)).add(l.side.scale(s * w * .5)).add(0, w * 1.0, 0), w * .13f, 0x6A5038, 1);
                    }
                    WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, w * .85f, w * .75f, .40f * bright, .29f * bright, .19f * bright, 1);
                }
                case Arts.GALE -> {
                    if (after < 0) { mark(vc, l, cam, t / d); continue; }
                    for (int i = 0; i < 7; i++) {
                        float k = (after - i * .7f) / 9f;
                        if (k <= 0 || k >= 1) continue;
                        crescent(vc, l.at(k, (i % 3 - 1) * m.size() * .4 * k, .6 + i % 4 * .5).subtract(cam), l.side, l.dir, m.size() * (.35f + .5f * k), .30f, (i % 2 == 0 ? .12f : -.12f), 0xF4FFF4, 0xB8E0C4, 0x6CA888, (1 - k) * .8f);
                    }
                }
                case Arts.SICKLE -> {
                    Vec3 p = m.a().lerp(m.b(), Mth.clamp(t / Math.max(1, m.life()), 0, 1)).subtract(cam);
                    if (p.length() < m.size() + .5) continue;
                    for (int i = 0; i < 3; i++) crescent(vc, p, new Vec3(Math.cos(t * 1.1 + i * 2.09), .18, Math.sin(t * 1.1 + i * 2.09)), new Vec3(-Math.sin(t * 1.1 + i * 2.09), 0, Math.cos(t * 1.1 + i * 2.09)), m.size() * .95f, .22f, 0, 0xFFC0C0, 0xD8283C, 0x5A0C1A, 1);
                }
                case Arts.FISH -> {
                    float k = Mth.clamp(t / Math.max(1, m.life()), 0, 1);
                    Vec3 p = m.a().lerp(m.b(), k).add(0, Mth.sin(t * .8f + l.seed) * .10, 0).subtract(cam);
                    if (p.length() < 1.3) continue;
                    float w = m.size(), wag = Mth.sin(t * 2.2f + l.seed) * .4f;
                    boolean gold = l.seed % 3 == 0;
                    float cr = gold ? .92f : .40f, cg = gold ? .50f : .74f, cb = gold ? .34f : .78f;
                    for (int i = 0; i < 4; i++) { Vec3 q = p.subtract(l.dir.scale(i * w * .75)).add(l.side.scale(wag * i * .05)); float s = w * (i == 0 ? .55f : i == 1 ? .72f : i == 2 ? .48f : .22f); WaterFx.box(vc, (float) q.x, (float) q.y, (float) q.z, s * .7f, s, cr * (1 - i * .08f), cg * (1 - i * .08f), cb, 1); }
                    Vec3 tail = p.subtract(l.dir.scale(w * 2.7)).add(l.side.scale(wag * .25));
                    flat(vc, p.subtract(l.dir.scale(w * 2.2)), tail, Vec3.ZERO, new Vec3(0, w * .9, 0), cr, cg * .8f, cb * .8f, .95f);
                    Vec3 nose = p.add(l.dir.scale(w * .6));                        // and a needle, which is the point of it
                    beam(vc, nose, nose.add(l.dir.scale(w * 2.2)), .014f, 0xFFFFFF, 1);
                }
                case Arts.PRISON -> {
                    LivingEntity e = body(m.entity());
                    if (e == null) continue;
                    boolean mine = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                    if (e == Minecraft.getInstance().player && after > 0 && ClientState.asleep <= ClientState.tick) continue;     // broken
                    Vec3 c = (after < 0 ? m.a() : e.getPosition(pt)).add(0, .95, 0).subtract(cam);
                    float rad = 1.45f * (after < 0 ? t / d : Mth.clamp((m.life() - after) / 4f, 0, 1)) * (1 + .03f * Mth.sin(t * .5f));
                    for (int i = 0; i < 10; i++) for (int j = 0; j < 14; j++) {
                        double p0 = Math.PI * i / 10, p1 = Math.PI * (i + 1) / 10, q0 = Math.PI * 2 * j / 14, q1 = Math.PI * 2 * (j + 1) / 14;
                        Vec3 A = ball(c, rad, p0, q0), B = ball(c, rad, p0, q1), C = ball(c, rad, p1, q1), D = ball(c, rad, p1, q0);
                        float s = .75f + .25f * Mth.sin((float) (i * 1.3 + j * .9 + t * .35)), al = mine ? .10f : .34f;
                        WaterFx.quad(vc, (float) A.x, (float) A.y, (float) A.z, (float) B.x, (float) B.y, (float) B.z, (float) C.x, (float) C.y, (float) C.z, (float) D.x, (float) D.y, (float) D.z, .36f * s, .80f * s, .90f * s, al);
                    }
                    circle(vc, c.add(0, .3 * rad, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), rad * .95f, .03f, 0xE4FAFF, .8f, 24, t * .05f);
                }
                case Arts.BOLT -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / 5f, 0, 1));
                    if (after < 0 || after > 7) continue;
                    float out = (1 - after / 7f) * (inside(l, cam) < 1 ? .4f : 1);
                    java.util.Random z = new java.util.Random(l.seed * 31L + (int) (after / 2));
                    for (int b = 0; b < 2; b++) {
                        Vec3 p = m.a().subtract(cam);
                        for (int i = 0; i < 9; i++) { Vec3 q = m.a().subtract(cam).add((z.nextDouble() - .5) * 1.5, (i + 1) * 1.7, (z.nextDouble() - .5) * 1.5); beam(vc, p, q, (b == 0 ? .16f : .06f) * out, 0xFFC83C, out * .7f); beam(vc, p, q, (b == 0 ? .06f : .025f) * out, 0xFFFFF0, out); p = q; }
                    }
                }
                case Arts.LOTUS -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / m.life(), 0, 1));
                    if (after < 0) continue;
                    float open = after < 4 ? after / 4f : 1, out = Mth.clamp((m.life() - after) / 5f, 0, 1) * inside(l, cam), s = m.size();
                    Vec3 c = m.a().subtract(cam);
                    for (int ring = 0; ring < 3; ring++) {
                        int n = 6 + ring * 3;
                        for (int i = 0; i < n; i++) {
                            double a = i * Math.PI * 2 / n + ring * .4 + l.seed;
                            Vec3 v = new Vec3(Math.cos(a), 0, Math.sin(a)), w = new Vec3(-v.z, 0, v.x);
                            double lean = (.25 + ring * .32) * open, len = s * (.95 - ring * .12) * open;
                            Vec3 foot = c.add(v.scale(s * .08)), mid = foot.add(v.scale(len * lean * .8)).add(0, len * .62, 0), tip = foot.add(v.scale(len * (lean * 1.35))).add(0, len * (1.05 - ring * .24), 0);
                            float g = .82f + .18f * (i % 2);
                            flat(vc, foot, mid, w.scale(s * .06), w.scale(s * .20), .48f * g, .78f * g, .97f * g, .85f * out);
                            flat(vc, mid, tip, w.scale(s * .20), Vec3.ZERO, .82f * g, .95f * g, 1, .92f * out);
                        }
                    }
                }
                case Arts.FROST -> {
                    float in = Mth.clamp(t / d, 0, 1), out = Mth.clamp((d + m.life() - t) / 20f, 0, 1);
                    circle(vc, m.a().add(0, .07, 0).subtract(cam), new Vec3(1, 0, 0), new Vec3(0, 0, 1), m.size() * in, .07f, 0xC8F0FF, .8f * out, 36, 0);
                    for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3 + l.seed; Vec3 c = m.a().add(0, .06, 0).subtract(cam); beam(vc, c, c.add(Math.cos(a) * m.size() * in, 0, Math.sin(a) * m.size() * in), .04f, 0x8CD0F4, .5f * out); }
                }
                case Arts.ICE -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / 5f, 0, 1));
                    float fall = Mth.clamp((t - d + 5) / 5f, 0, 1), out = Mth.clamp(1 - (after - 7) / 6f, 0, 1);
                    if (fall <= 0 || out <= 0) continue;
                    Vec3 foot = m.a().subtract(cam).add(0, (1 - fall) * 14 - .3, 0), top = foot.add(.2, 2.1, .1), mid = foot.lerp(top, .55);
                    for (Vec3 s : new Vec3[]{new Vec3(.19, 0, 0), new Vec3(0, 0, .19)}) { flat(vc, foot, mid, Vec3.ZERO, s, .86f, .97f, 1, .95f * out); flat(vc, mid, top, s, s.scale(.5), .55f, .82f, .98f, .85f * out); }
                }
                case Arts.MOONS -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / 6f, 0, 1));
                    if (after < 0) continue;
                    float out = Mth.clamp(1 - after / 11f, 0, 1), grow = Mth.clamp(after / 3f, 0, 1);
                    int n = 5 + (int) (m.size() * 1.6f);
                    Vec3 c = m.a().subtract(cam);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + after * .16 + l.seed;
                        Vec3 u = new Vec3(Math.cos(a), .25 + .3 * (i % 2), Math.sin(a)), v = new Vec3(-Math.sin(a), 0, Math.cos(a));
                        crescent(vc, c.add(u.x * m.size() * .62 * grow, .5 + (i * 3 + l.seed) % 5 * .36, u.z * m.size() * .62 * grow), v, u, m.size() * (.34f + .08f * (i % 3)), .30f, (i % 3 - 1) * .5f, 0xFFFBE4, 0xFFD66E, 0x6C58B8, out);
                    }
                }
                case Arts.TIDE -> {
                    disc(vc, l, cam, Math.min(1, t / d), after < 0 ? 1 : Mth.clamp(1 - after / m.life(), 0, 1));
                    if (after < 0) continue;
                    float up = after < 3 ? after / 3f : Mth.clamp(1 - (after - 3) / 9f, 0, 1);
                    Vec3 c = m.a().subtract(cam);
                    for (int i = 0; i < 14; i++) for (int h = 0; h < 4; h++) {
                        double a = i * Math.PI / 7 + h * .3 + after * .12, a2 = a + Math.PI / 7, q0 = m.size() * (.45 + h * .14), q1 = m.size() * (.45 + (h + 1) * .14), y0 = up * h * .62, y1 = up * (h + 1) * .62;
                        float s = .80f + .06f * h;
                        WaterFx.quad(vc, (float) (c.x + Math.cos(a) * q0), (float) (c.y + y0), (float) (c.z + Math.sin(a) * q0), (float) (c.x + Math.cos(a2) * q0), (float) (c.y + y0), (float) (c.z + Math.sin(a2) * q0), (float) (c.x + Math.cos(a2 + .1) * q1), (float) (c.y + y1), (float) (c.z + Math.sin(a2 + .1) * q1), (float) (c.x + Math.cos(a + .1) * q1), (float) (c.y + y1), (float) (c.z + Math.sin(a + .1) * q1),
                                h == 3 ? .92f : .24f * s, h == 3 ? .98f : .62f * s, h == 3 ? 1 : .74f * s, .78f * Math.min(1, up * 2) * inside(l, cam));
                    }
                }
                default -> { }
            }
        }
    }

    /** A claw from the side: steep in front, drawn out behind. */
    private static float bow(float k) { return k < .12f ? .55f + k * 3.75f : (1 - k) * (1 - k) * 1.29f; }

    // ---- telegraphs
    /** A strip of ground that is about to be a bad place. */
    private static void mark(VertexConsumer vc, Live l, Vec3 cam, float k) {
        int n = l.y.length - 1;
        float half = l.m.size(), a = .16f + .34f * k * k;
        for (int i = 0; i < n; i++) {
            Vec3 p = l.at(i / (double) n, -half, .035).subtract(cam), q = l.at(i / (double) n, half, .035).subtract(cam), s = l.at((i + 1) / (double) n, half, .035).subtract(cam), u = l.at((i + 1) / (double) n, -half, .035).subtract(cam);
            WaterFx.quad(vc, (float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, (float) s.x, (float) s.y, (float) s.z, (float) u.x, (float) u.y, (float) u.z, .62f, .05f, .10f, a);
        }
        float hot = .45f + .55f * k;
        for (int e = -1; e <= 1; e += 2) groove(vc, l, cam, e * half, .035f, 1, hot > .9f ? 0xFF8A78 : 0xE03040, hot);
        groove(vc, l, cam, 0, .03f + .05f * k, k, 0xFF5A50, hot);
    }

    private static void groove(VertexConsumer vc, Live l, Vec3 cam, double off, float w, float run, int rgb, float a) {
        int n = l.y.length - 1;
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        for (int i = 0; i < n; i++) {
            double k0 = i / (double) n, k1 = Math.min(run, (i + 1) / (double) n);
            if (k0 >= run) return;
            Vec3 p = l.at(k0, off - w, .05).subtract(cam), q = l.at(k0, off + w, .05).subtract(cam), s = l.at(k1, off + w, .05).subtract(cam), u = l.at(k1, off - w, .05).subtract(cam);
            WaterFx.quad(vc, (float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, (float) s.x, (float) s.y, (float) s.z, (float) u.x, (float) u.y, (float) u.z, r, g, b, a);
        }
    }

    /** A round patch: fills from the middle, and is due when it is full. */
    private static void disc(VertexConsumer vc, Live l, Vec3 cam, float k, float a) {
        if (a <= 0) return;
        float r = l.m.size(), x = (float) (l.m.a().x - cam.x), z = (float) (l.m.a().z - cam.z), y0 = (float) (l.y[16] - cam.y) + .035f;
        for (int i = 0; i < 16; i++) {
            double p = i * Math.PI / 8, q = (i + 1) * Math.PI / 8;
            float cx = (float) Math.cos(p), sx = (float) Math.sin(p), cy = (float) Math.cos(q), sy = (float) Math.sin(q), ya = (float) (l.y[i] - cam.y) + .04f, yb = (float) (l.y[(i + 1) % 16] - cam.y) + .04f;
            if (Math.abs(ya - y0) > 1.2f || Math.abs(yb - y0) > 1.2f) continue;
            float f = r * k, w = .07f;
            WaterFx.quad(vc, x, y0, z, x + cx * f, Mth.lerp(k, y0, ya), z + sx * f, x + cy * f, Mth.lerp(k, y0, yb), z + sy * f, x, y0, z, .70f, .06f, .12f, (.22f + .34f * k) * a);
            WaterFx.quad(vc, x + cx * (r - w), ya, z + sx * (r - w), x + cx * r, ya, z + sx * r, x + cy * r, yb, z + sy * r, x + cy * (r - w), yb, z + sy * (r - w), 1, .22f + .3f * k, .24f, (.5f + .5f * k) * a);
        }
    }

    // ---- shapes
    /** Whoever stands in the middle of it must still see out. */
    static float inside(Live l, Vec3 cam) { return l.m.a().subtract(cam).horizontalDistance() < l.m.size() * 1.1 + .6 ? .26f : 1; }

    private static Vec3 ball(Vec3 c, double r, double p, double q) { return c.add(Math.sin(p) * Math.cos(q) * r, Math.cos(p) * r, Math.sin(p) * Math.sin(q) * r); }

    /** A blade of moonlight: thick in the middle, nothing at the horns; pale inside, dark at the back. ahead: the way it bulges. */
    private static void crescent(VertexConsumer vc, Vec3 c, Vec3 side, Vec3 ahead, float r, float thick, float roll, int inner, int body, int back, float al) {
        if (al <= 0) return;
        Vec3 u = side.normalize(), f = ahead.normalize(), up = f.cross(u).normalize();
        u = u.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
        int n = 12;
        for (int i = 0; i < n; i++) {
            double a0 = (i / (double) n - .5) * 2.5, a1 = ((i + 1) / (double) n - .5) * 2.5;
            for (int k = 0; k < 3; k++) {
                double w0 = thick * Math.cos(a0 / 2.5 * Math.PI) * (r > 1 ? 1.4 : 1), w1 = thick * Math.cos(a1 / 2.5 * Math.PI) * (r > 1 ? 1.4 : 1), lo = k == 0 ? -.2 : k == 1 ? .25 : .72, hi = k == 0 ? .25 : k == 1 ? .72 : 1.0;
                Vec3 p = at(c, u, f, r + w0 * lo, a0), q = at(c, u, f, r + w1 * lo, a1), s = at(c, u, f, r + w1 * hi, a1), v = at(c, u, f, r + w0 * hi, a0);
                int rgb = k == 0 ? back : k == 1 ? body : inner;
                WaterFx.quad(vc, (float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, (float) s.x, (float) s.y, (float) s.z, (float) v.x, (float) v.y, (float) v.z, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, al * (k == 0 ? .55f : .95f));
            }
        }
    }

    private static Vec3 at(Vec3 c, Vec3 u, Vec3 f, double r, double a) { return c.add(u.scale(Math.sin(a) * r)).add(f.scale((Math.cos(a) - .72) * r)); }

    /** A line of light with its flat side to the eye. */
    static void beam(VertexConsumer vc, Vec3 a, Vec3 b, float w, int rgb, float al) {
        Vec3 s = b.subtract(a).cross(a.add(b)).normalize().scale(w);
        WaterFx.quad(vc, (float) (a.x - s.x), (float) (a.y - s.y), (float) (a.z - s.z), (float) (a.x + s.x), (float) (a.y + s.y), (float) (a.z + s.z), (float) (b.x + s.x), (float) (b.y + s.y), (float) (b.z + s.z), (float) (b.x - s.x), (float) (b.y - s.y), (float) (b.z - s.z),
                (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, al);
    }

    private static void circle(VertexConsumer vc, Vec3 c, Vec3 u, Vec3 v, float r, float w, int rgb, float a, int n, float spin) {
        Vec3 was = null;
        for (int i = 0; i <= n; i++) {
            double p = i * Math.PI * 2 / n + spin;
            Vec3 at = c.add(u.scale(Math.cos(p) * r)).add(v.scale(Math.sin(p) * r));
            if (was != null) beam(vc, was, at, w, rgb, a);
            was = at;
        }
    }

    private static void ball(VertexConsumer vc, Vec3 p, float r, float spin, int[] c, float bright) {
        float w = r * (.98f + .04f * Mth.sin(spin));
        int k = (int) spin % 3;
        band(vc, p, w, r * .62f, r * .62f, c[k], bright);
        band(vc, p, r * .62f, w, r * .62f, c[(k + 1) % 3], bright);
        band(vc, p, r * .62f, r * .62f, w, c[(k + 2) % 3], bright);
        band(vc, p, r * .82f, r * .82f, r * .82f, 0xD8A63A, bright);
    }

    private static void band(VertexConsumer vc, Vec3 p, float x, float y, float z, int rgb, float m) {
        float r = (rgb >> 16 & 255) / 255f * m, g = (rgb >> 8 & 255) / 255f * m, b = (rgb & 255) / 255f * m, x0 = (float) p.x - x, x1 = (float) p.x + x, y0 = (float) p.y - y, y1 = (float) p.y + y, z0 = (float) p.z - z, z1 = (float) p.z + z;
        WaterFx.quad(vc, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, 1);
        WaterFx.quad(vc, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r * .55f, g * .55f, b * .6f, 1);
        WaterFx.quad(vc, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r * .82f, g * .82f, b * .84f, 1);
        WaterFx.quad(vc, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, r * .82f, g * .82f, b * .84f, 1);
        WaterFx.quad(vc, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, r * .7f, g * .7f, b * .74f, 1);
        WaterFx.quad(vc, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r * .7f, g * .7f, b * .74f, 1);
    }

    /** A painted arrow, thick enough to be a thing. */
    private static void arrow(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 side, float w, float al) {
        Vec3 v = b.subtract(a);
        if (v.length() < .3) return;
        Vec3 f = v.normalize(), neck = b.subtract(f.scale(w * 3.2)), up = f.cross(side).normalize();
        for (int s = 0; s < 2; s++) {
            Vec3 o = s == 0 ? side : up;
            for (int e = 0; e < 2; e++) {                               // a pale edge under, red over
                float k = e == 0 ? 1.35f : 1;
                float r = e == 0 ? 1f : .86f, g = e == 0 ? .84f : .13f, c = e == 0 ? .74f : .12f, alpha = al * (e == 0 ? .55f : .95f);
                flat(vc, a, neck, o.scale(w * k * .5), o.scale(w * k * .8), r, g, c, alpha);
                flat(vc, neck, b.add(f.scale(e == 0 ? .08 : 0)), o.scale(w * k * 2.2), Vec3.ZERO, r, g, c, alpha);
            }
        }
    }

    private static void flat(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 sa, Vec3 sb, float r, float g, float c, float al) {
        WaterFx.quad(vc, (float) (a.x - sa.x), (float) (a.y - sa.y), (float) (a.z - sa.z), (float) (a.x + sa.x), (float) (a.y + sa.y), (float) (a.z + sa.z), (float) (b.x + sb.x), (float) (b.y + sb.y), (float) (b.z + sb.z), (float) (b.x - sb.x), (float) (b.y - sb.y), (float) (b.z - sb.z), r, g, c, al);
    }

    private static void chevron(VertexConsumer vc, Live l, Vec3 cam, float k, float half, float w, float up, float a) {
        double back = half / l.len;
        Vec3 tip = l.at(Math.min(1, k + back), 0, .07 + up * .5).subtract(cam);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 e = l.at(k, s * half, .07).subtract(cam);
            beam(vc, e, tip, w, 0xE8322E, a);
            beam(vc, e.add(0, .01, 0), tip.add(0, .01, 0), w * .35f, 0xFFD0C0, a);
        }
    }

    private static void shaft(VertexConsumer vc, Vec3 foot, Vec3 top, float a) {
        if (a <= 0) return;
        beam(vc, foot, top, .045f, 0x4C3C34, a);
        Vec3 v = top.subtract(foot).normalize(), n = top.subtract(v.scale(.62));
        for (Vec3 s : new Vec3[]{new Vec3(.15, 0, 0), new Vec3(0, 0, .15)}) flat(vc, n, top, s, s.scale(.7), .84f, .20f, .18f, a);
        flat(vc, foot, foot.add(v.scale(.34)), Vec3.ZERO, new Vec3(.11, 0, 0), .9f, .88f, .80f, a);
        flat(vc, foot, foot.add(v.scale(.34)), Vec3.ZERO, new Vec3(0, 0, .11), .9f, .88f, .80f, a);
    }

    private MoonFx() {}
}
