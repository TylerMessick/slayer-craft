package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.net.Fx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Breathing-form effects, drawn in 3D: swept blade trails that draw on and fade (additive glow ribbons),
 * expanding shockwave rings, lightning bolts, and tumbling Minecraft-style cube particles that bounce on blocks.
 * Every style dresses the same primitives its own way (water bands, flames and smoke, lightning, wind helixes,
 * stone debris, mist, petals, crescents...). The 3D viewer's fx.js is a line-for-line mirror of this class.
 */
public final class FxClient {
    private static final ResourceLocation CUBE_TEX = SlayerCraft.id("textures/fx/cube.png");
    private static final Random R = new Random();
    private static final int MAX_CUBES = 5000;

    /** Primary and secondary (core) color of each style. */
    static final int[][] COLORS = {
            {0x2F7BFF, 0xBFE6FF}, {0xFF5A1F, 0xFFD36A}, {0xFFD21F, 0xFFFFFF}, {0x6FE3A0, 0xEAFFF2}, {0x9C8E7E, 0xD8CFC2},
            {0xD8E6EE, 0xFFFFFF}, {0x9B5DE5, 0xE3C8FF}, {0xFF8FC7, 0xFFFFFF}, {0xC77DFF, 0xF3D9FF}, {0xFF5FA2, 0xFFC4DC},
            {0xE8C547, 0xFF9A3A}, {0x8D99AE, 0xDFE4EA}, {0xFF7A00, 0xFFE08A}, {0x8E44FF, 0xF3CF6A}};

    // ------------------------------------------------------------------ state

    static final class Ribbon {
        final double[] in, out;      // xyz triples
        final int n;
        final float[] cIn, cOut;
        final float life, reveal, tail, alpha, delay;
        final boolean flicker;
        float age;

        Ribbon(List<Vec3[]> pairs, int outer, int inner, float life, float reveal, float tail, float alpha, float delay, boolean flicker) {
            n = pairs.size();
            in = new double[n * 3];
            out = new double[n * 3];
            for (int i = 0; i < n; i++) {
                Vec3 a = pairs.get(i)[0], b = pairs.get(i)[1];
                in[i * 3] = a.x; in[i * 3 + 1] = a.y; in[i * 3 + 2] = a.z;
                out[i * 3] = b.x; out[i * 3 + 1] = b.y; out[i * 3 + 2] = b.z;
            }
            cIn = rgb(inner);
            cOut = rgb(outer);
            this.life = life; this.reveal = reveal; this.tail = tail; this.alpha = alpha; this.delay = delay; this.flicker = flicker;
        }
    }

    static final class Cube {
        double x, y, z, px, py, pz, vx, vy, vz;
        float size, life, age, gravity, drag, grow, spin, rx, ry;
        float[] c;
        boolean glow, flat, cloud;
        float alpha = 1, fadeAt = 0.6f;
    }

    private static final List<Ribbon> RIBBONS = new ArrayList<>();
    private static final List<Cube> CUBES = new ArrayList<>();

    static float[] rgb(int c) {
        return new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
    }

    static double rnd(double a, double b) {
        return a + R.nextDouble() * (b - a);
    }

    static Vec3 dir(double yawRad) {
        return new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
    }

    // ------------------------------------------------------------------ building blocks

    static Ribbon ribbon(List<Vec3[]> pairs, int outer, int inner, float life, float reveal, float tail, float alpha, float delay, boolean flicker) {
        Ribbon r = new Ribbon(pairs, outer, inner, life, reveal, tail, alpha, delay, flicker);
        if (r.n >= 2) RIBBONS.add(r);
        return r;
    }

    record ArcPt(double t, Vec3 p, Vec3 d) {}

    static List<ArcPt> arcPoints(Vec3 c, double r, double yawRad, double widthRad, double tilt, int n) {
        List<ArcPt> out = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n, a = yawRad - widthRad / 2 + widthRad * t;
            Vec3 d = dir(a);
            out.add(new ArcPt(t, c.add(d.scale(r)).add(0, tilt * (t - 0.5) * 2, 0), d));
        }
        return out;
    }

    /** Crescent sheet: thick in the middle, sharp at both ends, in the plane of the cut. */
    static void crescent(List<ArcPt> pts, double thick, int outer, int inner, float life, float reveal, float alpha, float delay) {
        List<Vec3[]> pairs = new ArrayList<>();
        for (ArcPt q : pts) {
            double w = thick * Math.pow(Math.sin(Math.PI * q.t), 0.7);
            pairs.add(new Vec3[]{q.p.add(q.d.scale(-w)), q.p.add(q.d.scale(w * 0.25))});
        }
        ribbon(pairs, outer, inner, life, reveal, 1.4f, alpha, delay, false);
    }

    /** Two crossed thin ribbons along a polyline, so it reads as a 3D streak from any angle. */
    static void streak(List<Vec3> pts, double width, int outer, int inner, float life, float reveal, float tail, float alpha, float delay,
                       boolean flicker, boolean taper) {
        Vec3 up = new Vec3(0, 1, 0);
        for (int side = 0; side < 2; side++) {
            List<Vec3[]> pairs = new ArrayList<>();
            for (int i = 0; i < pts.size(); i++) {
                Vec3 d = pts.get(Math.min(pts.size() - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
                d = d.lengthSqr() < 1.0E-8 ? new Vec3(1, 0, 0) : d.normalize();
                Vec3 s = side == 0 ? d.cross(up) : up.subtract(d.scale(up.dot(d)));
                if (s.lengthSqr() < 1.0E-6) s = new Vec3(1, 0, 0);
                s = s.normalize();
                double t = (double) i / (pts.size() - 1);
                double w = width * (taper ? 0.35 + 0.65 * Math.sin(Math.PI * t) : 1);
                Vec3 p = pts.get(i);
                pairs.add(new Vec3[]{p.add(s.scale(-w)), p.add(s.scale(w))});
            }
            ribbon(pairs, outer, inner, life, reveal, tail, alpha, delay, flicker);
        }
    }

    static List<Vec3> jagged(Vec3 a, Vec3 b, int segs, double amp) {
        List<Vec3> pts = new ArrayList<>();
        pts.add(a);
        for (int i = 1; i < segs; i++) {
            pts.add(a.lerp(b, (double) i / segs).add(rnd(-amp, amp), rnd(-amp, amp), rnd(-amp, amp)));
        }
        pts.add(b);
        return pts;
    }

    static void bolt(Vec3 a, Vec3 b, float delay) {
        double len = a.distanceTo(b);
        streak(jagged(a, b, Math.max(4, (int) Math.round(len * 5)), 0.18 + len * 0.03), 0.05, 0xFFF2A0, 0xFFFFFF, 7, 1, 9, 1, delay, true, false);
    }

    public static void cube(Vec3 p, int color, Vec3 vel, double size, float life, float gravity, float drag, boolean glow,
                            boolean flat, float spin, float grow) {
        if (CUBES.size() >= MAX_CUBES) return;
        Cube k = new Cube();
        k.x = k.px = p.x; k.y = k.py = p.y; k.z = k.pz = p.z;
        k.vx = vel.x; k.vy = vel.y; k.vz = vel.z;
        k.size = (float) size; k.life = life; k.gravity = gravity; k.drag = drag; k.glow = glow; k.flat = flat;
        k.spin = spin; k.grow = grow; k.c = rgb(color);
        k.rx = (float) rnd(0, 6.28); k.ry = (float) rnd(0, 6.28);
        CUBES.add(k);
    }

    static void cube(Vec3 p, int color, Vec3 vel, double size, float life, float gravity) {
        cube(p, color, vel, size, life, gravity, 0.92f, true, false, 0.25f, 0);
    }

    /** A voxel cloud: overlapping translucent blocks that drift, slow down, swell and fade together. */
    static void puff(Vec3 p, int color, Vec3 vel, double size, float life, float alpha, float gravity, float drag, float grow, float fadeAt, int n) {
        if (n <= 0) n = 3 + R.nextInt(4);
        for (int i = 0; i < n && CUBES.size() < MAX_CUBES; i++) {
            Cube k = new Cube();
            Vec3 at = p.add(rnd(-0.5, 0.5) * size, rnd(-0.2, 0.35) * size, rnd(-0.5, 0.5) * size);
            k.x = k.px = at.x; k.y = k.py = at.y; k.z = k.pz = at.z;
            k.vx = vel.x + rnd(-0.004, 0.004); k.vy = vel.y + rnd(-0.002, 0.004); k.vz = vel.z + rnd(-0.004, 0.004);
            k.size = (float) (size * rnd(0.55, 1.0));
            k.life = (float) (life * rnd(0.85, 1.15));
            k.gravity = gravity; k.drag = drag; k.grow = grow; k.spin = 0.004f;
            k.cloud = true; k.alpha = alpha; k.fadeAt = fadeAt;
            float j = (float) rnd(0.92, 1.06);
            float[] c = rgb(color);
            k.c = new float[]{Math.min(1, c[0] * j), Math.min(1, c[1] * j), Math.min(1, c[2] * j)};
            k.ry = (float) rnd(0, 6.28);
            CUBES.add(k);
        }
    }

    static void puff(Vec3 p, int color, Vec3 vel, double size, float life, float alpha) {
        puff(p, color, vel, size, life, alpha, -0.0006f, 0.9f, 0.5f, 0.65f, 0);
    }

    // ------------------------------------------------------------------ style dressing

    /** Style particles scattered along a path. Each point carries an outward direction. */
    static void dress(Style s, List<ArcPt> pts, double intensity) {
        volume(s, pts, intensity);
        int n = (int) Math.round(pts.size() * 1.0 * intensity);
        for (int i = 0; i < n; i++) {
            ArcPt q = pts.get(R.nextInt(pts.size()));
            Vec3 p = q.p;
            Vec3 out = q.d.scale(rnd(0.01, 0.05));
            switch (s) {
                case WATER -> cube(p, R.nextBoolean() ? 0x5AA0FF : 0xCFEAFF, out.add(0, rnd(0.04, 0.1), 0), rnd(0.05, 0.1), 26, 0.012f, 0.92f, R.nextFloat() < 0.4f, false, 0.25f, 0);
                case FLAME, SUN -> {
                    cube(p, R.nextBoolean() ? 0xFFB020 : 0xFF5A1F, out.add(0, rnd(0.02, 0.06), 0), rnd(0.07, 0.14), (float) rnd(14, 24), -0.003f, 0.92f, true, false, 0.25f, -0.4f);
                    if (R.nextFloat() < 0.3f) cube(p, 0x3A3A3A, new Vec3(0, 0.03, 0), 0.12, 30, -0.002f, 0.92f, false, false, 0.2f, 0.8f);
                }
                case THUNDER -> cube(p, R.nextBoolean() ? 0xFFFFFF : 0xFFE24A, new Vec3(rnd(-0.12, 0.12), rnd(-0.05, 0.12), rnd(-0.12, 0.12)), rnd(0.03, 0.06), 9, 0.01f, 0.85f, true, false, 0.25f, 0);
                case WIND -> cube(p, R.nextFloat() < 0.6f ? 0xEAFFF2 : 0x8FE8B6, out.add(0, rnd(0, 0.03), 0).scale(2), rnd(0.04, 0.08), 22, -0.001f, 0.92f, R.nextBoolean(), false, 0.5f, 0);
                case STONE -> cube(p, new int[]{0x7F7F7F, 0x6A6A6A, 0x8D8579, 0x5C5C5C}[R.nextInt(4)], out.add(0, rnd(0.05, 0.14), 0), rnd(0.08, 0.18), 40, 0.018f, 0.92f, false, false, 0.25f, 0);
                case MIST -> cube(p, 0xFFFFFF, out.scale(0.8).add(0, rnd(0, 0.01), 0), rnd(0.04, 0.07), 30, -0.0005f, 0.94f, true, false, 0.1f, 0);
                case SERPENT -> cube(p, R.nextBoolean() ? 0xB47CFF : 0x6B3FA8, out, rnd(0.04, 0.08), 20, 0);
                case FLOWER -> cube(p, new int[]{0xFF8FC7, 0xFFC1DF, 0xFFFFFF}[R.nextInt(3)], out.add(0, rnd(0.01, 0.04), 0), rnd(0.07, 0.11), 45, 0.002f, 0.96f, false, true, 0.12f, 0);
                case INSECT -> cube(p, R.nextBoolean() ? 0xD8A8FF : 0xFFFFFF, out.add(0, rnd(0, 0.03), 0), rnd(0.05, 0.08), 30, 0, 0.92f, true, true, 0.4f, 0);
                case LOVE -> cube(p, R.nextBoolean() ? 0xFF5FA2 : 0xFFC4DC, out.add(0, rnd(0.01, 0.05), 0), rnd(0.06, 0.1), 28, -0.001f);
                case SOUND -> cube(p, R.nextBoolean() ? 0xFFB040 : 0xE8C547, out.scale(2.5), rnd(0.05, 0.09), 16, 0.006f);
                case BEAST -> cube(p, R.nextBoolean() ? 0xC9CED6 : 0x5E6470, out.add(0, rnd(0.02, 0.08), 0), rnd(0.05, 0.1), 22, 0.012f, 0.92f, false, false, 0.25f, 0);
                case MOON -> cube(p, R.nextFloat() < 0.6f ? 0xB98AFF : 0xF3CF6A, out, rnd(0.04, 0.08), 26, 0, 0.92f, true, false, 0.35f, 0);
            }
        }
    }

    /** The volumetric layer: voxel clouds (smoke, dust, foam, blossoms, void) that give each style body. */
    static void volume(Style s, List<ArcPt> pts, double intensity) {
        if (s == Style.MIST) {
            mistBank(pts, intensity);
            return;
        }
        int m = Math.max(1, (int) Math.round(pts.size() * 0.2 * intensity));
        for (int i = 0; i < m; i++) {
            ArcPt q = pts.get(R.nextInt(pts.size()));
            Vec3 p = q.p, d = q.d;
            switch (s) {
                case WATER -> puff(p, R.nextBoolean() ? 0xA9D4FF : 0xE6F4FF, d.scale(0.05).add(0, 0.025, 0), rnd(0.16, 0.26), 28, 0.55f, 0.003f, 0.92f, 0.3f, 0.65f, 4);
                case FLAME, SUN -> {
                    int[] fire = {0xFFE08A, 0xFF9A1F, 0xFF4A10};
                    for (int k = 0; k < 3; k++) {
                        cube(p.add(rnd(-0.1, 0.1), k * 0.12, rnd(-0.1, 0.1)), fire[k], new Vec3(0, rnd(0.02, 0.04), 0), 0.16 - k * 0.03, (float) rnd(12, 20), -0.002f, 0.92f, true, false, 0.05f, 0);
                    }
                    puff(p.add(0, 0.3, 0), s == Style.SUN ? 0x4A3A2A : 0x2E2A2A, new Vec3(0, 0.025, 0), rnd(0.24, 0.34), 55, 0.5f, -0.0012f, 0.9f, 0.9f, 0.65f, 0);
                }
                case THUNDER -> {
                    for (int k = 0; k < 4; k++) cube(p.add(rnd(-0.2, 0.2), rnd(-0.2, 0.2), rnd(-0.2, 0.2)), 0xFFF3A0, Vec3.ZERO, rnd(0.06, 0.12), 4, 0, 0.92f, true, false, 0.6f, 1);
                }
                case WIND -> puff(p, 0xD6E8DC, d.scale(0.12).add(0, 0.01, 0), rnd(0.16, 0.24), 32, 0.4f, -0.0006f, 0.9f, 0.6f, 0.65f, 3);
                case STONE -> puff(p.add(0, -0.3, 0), 0xA89F8E, d.scale(0.04).add(0, 0.02, 0), rnd(0.3, 0.45), 70, 0.55f, -0.0004f, 0.9f, 0.8f, 0.65f, 0);
                case SERPENT -> puff(p, 0x6B4A8A, d.scale(0.03), rnd(0.2, 0.3), 40, 0.45f, -0.0006f, 0.9f, 0.5f, 0.65f, 4);
                case FLOWER -> puff(p, R.nextBoolean() ? 0xFFB7D9 : 0xFFE3F0, d.scale(0.03).add(0, 0.01, 0), rnd(0.14, 0.2), 36, 0.75f, 0.001f, 0.9f, 0.2f, 0.65f, 5);
                case INSECT -> {
                    for (int k = 0; k < 3; k++) cube(p.add(rnd(-0.3, 0.3), rnd(-0.2, 0.3), rnd(-0.3, 0.3)), k > 0 ? 0xE6C8FF : 0x9B6BFF, new Vec3(rnd(-0.02, 0.02), rnd(0.01, 0.03), rnd(-0.02, 0.02)), 0.09, 40, 0, 0.92f, true, true, 0.5f, 0);
                }
                case LOVE -> puff(p, R.nextBoolean() ? 0xFF9CC4 : 0xFFD1E3, d.scale(0.03).add(0, 0.015, 0), rnd(0.16, 0.24), 34, 0.6f, -0.0006f, 0.9f, 0.5f, 0.65f, 4);
                case SOUND -> puff(p, 0x5A5040, d.scale(0.08).add(0, 0.02, 0), rnd(0.25, 0.35), 40, 0.5f, -0.0006f, 0.9f, 1f, 0.65f, 0);
                case BEAST -> puff(p.add(0, -0.4, 0), 0x8A8070, d.scale(0.06).add(0, 0.015, 0), rnd(0.22, 0.32), 40, 0.45f, -0.0006f, 0.9f, 0.7f, 0.65f, 0);
                case MOON -> puff(p, R.nextFloat() < 0.7f ? 0x3A1E5E : 0x5E3A8E, d.scale(0.04), rnd(0.25, 0.4), 75, 0.45f, 0, 0.9f, 0.6f, 0.65f, 0);
                default -> { }
            }
        }
    }

    /** Mist: dense banks of voxel cloud that burst out from the cut, slow to a hover, swell, and linger for seconds. */
    static void mistBank(List<ArcPt> pts, double intensity) {
        int m = Math.max(2, (int) Math.round(pts.size() * 0.75 * intensity));
        for (int i = 0; i < m; i++) {
            ArcPt q = pts.get(R.nextInt(pts.size()));
            Vec3 p = q.p.add(rnd(-0.2, 0.2), rnd(-0.25, 0.25), rnd(-0.2, 0.2));
            Vec3 out = q.d.scale(rnd(0.05, 0.13)).add(rnd(-0.03, 0.03), rnd(-0.005, 0.02), rnd(-0.03, 0.03));
            puff(p, R.nextFloat() < 0.75f ? 0xEEF3F6 : 0xC9D6DE, out, rnd(0.32, 0.58), (float) rnd(95, 140), (float) rnd(0.28, 0.42), -0.0003f, 0.89f, 0.8f, 0.62f, 4 + R.nextInt(3));
        }
        // a low layer of ground fog rolling out under the cut
        for (int i = 0; i < m / 3; i++) {
            ArcPt q = pts.get(R.nextInt(pts.size()));
            Vec3 p = new Vec3(q.p.x, q.p.y - 0.85, q.p.z);
            puff(p, 0xDDE6EC, q.d.scale(rnd(0.06, 0.1)), rnd(0.4, 0.6), (float) rnd(110, 150), 0.28f, 0, 0.9f, 1f, 0.6f, 5);
        }
    }

    static List<ArcPt> around(Vec3 c, double radius, int n, double up) {
        List<ArcPt> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            Vec3 d = new Vec3(Math.cos(a), up, Math.sin(a)).normalize();
            out.add(new ArcPt(0, c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), d));
        }
        return out;
    }

    // ------------------------------------------------------------------ primitives

    static void arc(Style s, Vec3 c, double r, double yawDeg, double arcDeg, double tilt, boolean light, float life) {
        int[] col = COLORS[s.ordinal()];
        double yaw = Math.toRadians(yawDeg), width = Math.toRadians(arcDeg);
        int n = Math.max(24, (int) Math.round(width * r * 10));
        List<ArcPt> pts = arcPoints(c, r, yaw, width, tilt, n);
        double thick = 0.3 + r * 0.07;
        float[] k = rgb(col[1]);
        int inner = ((int) ((k[0] * 0.6f + 0.4f) * 255) << 16) | ((int) ((k[1] * 0.6f + 0.4f) * 255) << 8) | (int) ((k[2] * 0.6f + 0.4f) * 255);
        crescent(pts, thick, col[0], inner, life > 0 ? life : 14, light ? 1 : 3, 1, 0);
        if (light) {
            dress(s, pts, 0.25);
            return;
        }
        // two faint sheets above and below give the trail real thickness
        for (double dy : new double[]{-0.07, 0.07}) {
            List<ArcPt> layer = new ArrayList<>();
            for (ArcPt q : pts) layer.add(new ArcPt(q.t, q.p.add(0, dy, 0), q.d));
            crescent(layer, thick * 0.85, col[0], col[0], 12, 3, 0.4f, 0);
        }
        List<Vec3> path = new ArrayList<>();
        for (ArcPt q : pts) path.add(q.p);
        streak(path, 0.025, col[1], 0xFFFFFF, 10, 3, 1.2f, 1, 0, false, true);
        switch (s) {
            case WATER -> crescent(arcPoints(c.add(0, 0.18, 0), r * 0.92, yaw + 0.08, width * 0.95, -tilt + 0.25, n), thick * 0.7, 0x7FC4FF, 0xEAF6FF, 16, 4, 0.8f, 1);
            case FLAME, SUN -> crescent(arcPoints(c.add(0, 0.12, 0), r * 1.05, yaw, width, tilt, n), thick * 1.25, s == Style.SUN ? 0xFF4A00 : 0xC81E00, 0xFFB020, 12, 3, 0.7f, 1);
            case THUNDER -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 a = pts.get(R.nextInt(pts.size() / 2)).p, b = pts.get(pts.size() / 2 + R.nextInt(pts.size() / 2)).p;
                    bolt(a.add(0, rnd(-0.3, 0.3), 0), b.add(0, rnd(-0.3, 0.3), 0), i);
                }
            }
            case WIND -> {
                for (int k2 = 0; k2 < 3; k2++) {
                    List<Vec3> hel = new ArrayList<>();
                    for (ArcPt q : pts) {
                        double ph = q.t * Math.PI * 4 + k2 * 2.1;
                        hel.add(q.p.add(0, Math.sin(ph) * 0.35, 0).add(q.d.scale(Math.cos(ph) * 0.35)));
                    }
                    streak(hel, 0.03, 0xDFFFEF, 0xFFFFFF, 14, 4, 1.4f, 0.7f, k2, false, true);
                }
            }
            case SERPENT -> {
                List<Vec3> wv = new ArrayList<>();
                for (ArcPt q : pts) wv.add(q.p.add(0, Math.sin(q.t * Math.PI * 6) * 0.25, 0));
                streak(wv, 0.08, 0x9B5DE5, 0xE3C8FF, 16, 5, 1.4f, 1, 0, false, true);
            }
            case MIST -> crescent(arcPoints(c, r * 1.1, yaw, width * 1.1, tilt, n), thick * 2.2, 0xBFCFD8, 0xFFFFFF, 24, 4, 0.35f, 0);
            case SOUND -> ring(s, pts.get(pts.size() / 2).p, 0.9, true, false);
            case BEAST -> {
                List<ArcPt> saw = new ArrayList<>();
                for (ArcPt q : arcPoints(c.add(0, 0.25, 0), r * 0.95, yaw, width, tilt, n)) {
                    saw.add(new ArcPt(q.t, q.p.add(q.d.scale((((int) (q.t * 14)) % 2) * 0.1)), q.d));
                }
                crescent(saw, thick * 0.6, 0xC9CED6, 0xC9CED6, 12, 3, 1, 1);
            }
            case MOON -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 cc = c.add(rnd(-r, r) * 0.8, rnd(-0.4, 0.6), rnd(-r, r) * 0.8);
                    crescent(arcPoints(cc, rnd(0.3, 0.7), rnd(0, 6.28), rnd(1.6, 2.6), rnd(-0.3, 0.3), 18), 0.14, 0x8E44FF, 0xF3CF6A, 16, 2, 1, 2 + i * 2);
                }
            }
            default -> { }
        }
        dress(s, pts, 1);
    }

    static void ring(Style s, Vec3 c, double r, boolean vertical, boolean light) {
        int[] col = COLORS[s.ordinal()];
        int steps = light ? 1 : 3;
        float alpha = s == Style.STONE ? 0.5f : 0.9f;
        for (int st = 0; st < steps; st++) {
            double rr = r * (0.45 + 0.55 * (st + 1) / steps);
            int n = (int) Math.round(30 + rr * 14);
            List<Vec3[]> pairs = new ArrayList<>();
            for (int i = 0; i <= n; i++) {
                double a = (double) i / n * Math.PI * 2;
                Vec3 d = vertical ? new Vec3(Math.cos(a), Math.sin(a), 0) : new Vec3(Math.cos(a), 0, Math.sin(a));
                pairs.add(new Vec3[]{c.add(d.scale(rr - 0.12 - rr * 0.08)), c.add(d.scale(rr))});
            }
            ribbon(pairs, st == steps - 1 ? col[0] : col[1], col[1], 12 + st * 2, 1, 3, alpha, st * 2, false);
        }
        if (!light) dress(s, around(c.add(0, 0.05, 0), r, 24, 0.3), 0.8);
    }

    static void line(Style s, Vec3 a, Vec3 b) {
        int[] col = COLORS[s.ordinal()];
        int n = Math.max(10, (int) Math.round(a.distanceTo(b) * 6));
        List<Vec3> pts = new ArrayList<>();
        for (int i = 0; i <= n; i++) pts.add(a.lerp(b, (double) i / n));
        streak(pts, 0.16, col[0], col[1], 14, 2, 1.4f, 1, 0, false, true);
        streak(pts, 0.03, 0xFFFFFF, 0xFFFFFF, 9, 2, 1.4f, 1, 0, false, true);
        if (s == Style.THUNDER) {
            bolt(a, b, 0);
            bolt(a.add(0, 0.2, 0), b.add(0, -0.1, 0), 1);
        }
        if (s == Style.WATER) {
            List<Vec3> sp = new ArrayList<>();
            for (int i = 0; i <= n; i++) {
                double ph = (double) i / n * Math.PI * 5;
                sp.add(pts.get(i).add(0, Math.sin(ph) * 0.2, Math.cos(ph) * 0.2));
            }
            streak(sp, 0.06, 0x7FC4FF, 0xEAF6FF, 16, 3, 1.4f, 1, 0, false, true);
        }
        if (s == Style.FLAME || s == Style.SUN) streak(pts, 0.32, 0xC81E00, 0xFFB020, 12, 2, 1.4f, 0.6f, 0, false, true);
        List<ArcPt> ap = new ArrayList<>();
        for (Vec3 p : pts) ap.add(new ArcPt(0, p, new Vec3(rnd(-1, 1), 0.3, rnd(-1, 1)).normalize()));
        dress(s, ap, 1);
    }

    static void cross(Style s, Vec3 p, double size, double yawDeg) {
        double yaw = Math.toRadians(yawDeg);
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        line(s, p.add(side.scale(size)).add(0, size, 0), p.add(side.scale(-size)).add(0, -size, 0));
        line(s, p.add(side.scale(-size)).add(0, size, 0), p.add(side.scale(size)).add(0, -size, 0));
    }

    static void impact(Style s, Vec3 p) {
        int[] col = COLORS[s.ordinal()];
        for (int i = 0; i < 10; i++) {
            Vec3 d = new Vec3(rnd(-1, 1), rnd(-0.3, 1), rnd(-1, 1)).normalize().scale(rnd(0.08, 0.16));
            cube(p, i % 2 == 1 ? 0xFFFFFF : col[1], d, rnd(0.04, 0.07), 8, 0.01f, 0.8f, true, false, 0.25f, 0);
        }
        cube(p, col[0], Vec3.ZERO, 0.35, 5, 0, 0.92f, true, false, 0.6f, 1.5f);
        if (s == Style.FLAME || s == Style.SUN) {
            for (int i = 0; i < 8; i++) {
                cube(p.add(rnd(-0.3, 0.3), rnd(-0.6, 0.3), rnd(-0.3, 0.3)), 0xFF8A20, new Vec3(0, rnd(0.02, 0.05), 0), 0.1, 22, -0.002f, 0.92f, true, false, 0.25f, -0.5f);
            }
        }
        if (s == Style.SOUND) ring(s, p, 0.7, true, false);
        List<ArcPt> pts = List.of(new ArcPt(0, p, new Vec3(0, 1, 0)), new ArcPt(0, p, new Vec3(1, 0, 0)),
                new ArcPt(0, p, new Vec3(-1, 0, 0)), new ArcPt(0, p, new Vec3(0, 0, 1)));
        dress(s, pts, 4);
    }

    static void slam(Style s, Vec3 c, double r) {
        ring(s, c.add(0, 0.05, 0), r, false, false);
        ClientLevel level = Minecraft.getInstance().level;
        for (int i = 0; i < 40; i++) {
            double a = rnd(0, 6.28), d = rnd(0.2, r);
            Vec3 at = c.add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
            int color = 0x6A6A6A;
            if (level != null) {   // debris takes the color of the block it was knocked out of
                BlockPos bp = BlockPos.containing(at.x, at.y - 0.5, at.z);
                int map = level.getBlockState(bp).getMapColor(level, bp).col;
                if (map != 0) color = map;
            }
            cube(at, color, new Vec3(Math.cos(a) * 0.04, rnd(0.1, 0.22), Math.sin(a) * 0.04), rnd(0.1, 0.2), 40, 0.02f, 0.92f, false, false, 0.25f, 0);
        }
        for (int i = 0; i < 22; i++) {
            double a = rnd(0, 6.28), d = rnd(0.3, r);
            puff(c.add(Math.cos(a) * d, 0.25, Math.sin(a) * d), R.nextBoolean() ? 0xB0A898 : 0x8E8577,
                    new Vec3(Math.cos(a) * 0.07, 0.015, Math.sin(a) * 0.07), rnd(0.35, 0.5), (float) rnd(60, 90), 0.5f, -0.0006f, 0.9f, 0.9f, 0.65f, 0);
        }
    }

    // ------------------------------------------------------------------ packet entry

    public static void handle(Fx p) {
        Style s = Style.byId(p.style());
        float[] f = p.f();
        Vec3 at = new Vec3(f[0], f[1], f[2]);
        switch (p.kind()) {
            case Fx.ARC -> arc(s, at, f[4], f[3], f[5], f[6], f.length > 7 && f[7] > 0, f.length > 8 ? f[8] : 0);
            case Fx.RING -> ring(s, at, f[3], f.length > 4 && f[4] > 0, f.length > 5 && f[5] > 0);
            case Fx.LINE -> line(s, at, new Vec3(f[3], f[4], f[5]));
            case Fx.CROSS -> cross(s, at, f[3], f[4]);
            case Fx.IMPACT -> impact(s, at);
            case Fx.SLAM -> slam(s, at, f[3]);
            case Fx.DRESS -> dress(s, around(at, f[3], 30, 0.4), f[4]);
            default -> { }
        }
    }

    /** Trail behind a flying crescent slash. */
    public static void slashTrail(Style s, Vec3 p, Vec3 vel, boolean frost) {
        if (frost) {
            cube(p, R.nextBoolean() ? 0xDFF4FF : 0x9FD8FF, vel.scale(-0.05).add(0, -0.01, 0), rnd(0.04, 0.08), 16, 0.004f);
            return;
        }
        Vec3 side = vel.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : vel.normalize().cross(new Vec3(0, 1, 0));
        dress(s, List.of(new ArcPt(0, p.add(side.scale(rnd(-0.6, 0.6))), side)), 3);
    }

    // ------------------------------------------------------------------ tick + render

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientLevel level = mc.level;
        RIBBONS.removeIf(r -> ++r.age > r.life + r.delay);
        CUBES.removeIf(k -> {
            k.px = k.x; k.py = k.y; k.pz = k.z;
            k.vy -= k.gravity;
            k.vx *= k.drag; k.vy *= k.drag; k.vz *= k.drag;
            k.x += k.vx; k.y += k.vy; k.z += k.vz;
            if (level != null && k.gravity > 0) {
                BlockPos bp = BlockPos.containing(k.x, k.y - k.size / 2, k.z);
                if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) {
                    k.y = k.py;
                    k.vy = -k.vy * 0.35;
                    k.vx *= 0.6;
                    k.vz *= 0.6;
                }
            }
            k.rx += k.spin * 0.6f;
            k.ry += k.spin;
            return ++k.age >= k.life;
        });
    }

    public static void clear() {
        RIBBONS.clear();
        CUBES.clear();
    }

    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (RIBBONS.isEmpty() && CUBES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera cam = e.getCamera();
        Vec3 cp = cam.getPosition();
        PoseStack ps = e.getPoseStack() != null ? e.getPoseStack() : new PoseStack();
        ps.pushPose();
        ps.translate(-cp.x, -cp.y, -cp.z);
        PoseStack.Pose pose = ps.last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.GLOW);
        for (Ribbon r : RIBBONS) drawRibbon(glow, pose, r, pt);
        for (Cube k : CUBES) if (k.glow) drawCube(glow, null, pose, k, pt, 0);
        buffers.endBatch(FxRenderTypes.GLOW);

        RenderType solidType = RenderType.entityTranslucentCull(CUBE_TEX);
        VertexConsumer solid = buffers.getBuffer(solidType);
        ClientLevel level = mc.level;
        for (Cube k : CUBES) {
            if (k.glow) continue;
            int light = level == null ? 0xF000F0 : LevelRenderer.getLightColor(level, BlockPos.containing(k.x, k.y, k.z));
            drawCube(null, solid, pose, k, pt, light);
        }
        buffers.endBatch(solidType);
        ps.popPose();
    }

    private static void drawRibbon(VertexConsumer vc, PoseStack.Pose pose, Ribbon r, float pt) {
        float a0 = Math.max(0, r.age + pt - r.delay);
        if (r.age + pt < r.delay) return;
        float head = Math.min(1f, a0 / Math.max(0.01f, r.reveal)) * 1.15f;
        float fade = a0 < r.reveal ? 1f : Math.max(0f, 1f - (a0 - r.reveal) / Math.max(1f, r.life - r.reveal));
        float flick = r.flicker && R.nextFloat() < 0.3f ? 0.25f : 1f;
        float[] alpha = new float[r.n];
        for (int i = 0; i < r.n; i++) {
            float u = (float) i / (r.n - 1);
            float a = u <= head ? Math.max(0f, 1f - (head - u) / r.tail) : 0f;
            alpha[i] = a * fade * r.alpha * flick * (0.6f + 0.4f * Mth.sin((float) Math.PI * u));
        }
        for (int i = 0; i < r.n - 1; i++) {
            if (alpha[i] <= 0.003f && alpha[i + 1] <= 0.003f) continue;
            int j = i + 1;
            vtx(vc, pose, r.in, i, r.cIn, alpha[i]);
            vtx(vc, pose, r.out, i, r.cOut, alpha[i] * 0.55f);
            vtx(vc, pose, r.out, j, r.cOut, alpha[j] * 0.55f);
            vtx(vc, pose, r.in, j, r.cIn, alpha[j]);
        }
    }

    private static void vtx(VertexConsumer vc, PoseStack.Pose pose, double[] xyz, int i, float[] c, float a) {
        vc.addVertex(pose, (float) xyz[i * 3], (float) xyz[i * 3 + 1], (float) xyz[i * 3 + 2]).setColor(c[0], c[1], c[2], Mth.clamp(a, 0f, 1f));
    }

    private static final float[][] FACES = {
            // normal, then 4 corners (unit cube centered on 0)
            {0, 1, 0, -1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1},
            {0, -1, 0, -1, -1, -1, 1, -1, -1, 1, -1, 1, -1, -1, 1},
            {0, 0, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1},
            {0, 0, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1},
            {-1, 0, 0, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1},
            {1, 0, 0, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1}};
    private static final float[][] UV = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};

    private static void drawCube(VertexConsumer glow, VertexConsumer solid, PoseStack.Pose pose, Cube k, float pt, int light) {
        float t = Math.min(1f, (k.age + pt) / k.life);
        float size;
        float alpha;
        if (k.cloud) {
            size = k.size * (1 + k.grow * t);
            alpha = k.alpha * Math.min(1f, t / 0.04f) * (t > k.fadeAt ? 1 - (t - k.fadeAt) / (1 - k.fadeAt) : 1f);
        } else {
            size = k.size * (1 + k.grow * t) * (t > 0.6f ? 1 - (t - 0.6f) / 0.4f : 1f);
            alpha = k.glow ? 0.85f : 1f;
        }
        if (size <= 0.001f || alpha <= 0.003f) return;
        float hx = size / 2, hy = k.flat ? size / 8 : (k.cloud ? size * 0.36f : size / 2), hz = size / 2;
        double x = Mth.lerp(pt, k.px, k.x), y = Mth.lerp(pt, k.py, k.y), z = Mth.lerp(pt, k.pz, k.z);
        Quaternionf q = k.cloud ? new Quaternionf().rotationY(k.ry + k.spin * pt)
                : new Quaternionf().rotationXYZ(k.rx + k.spin * 0.6f * pt, k.ry + k.spin * pt, 0);
        Vector3f v = new Vector3f(), nrm = new Vector3f();
        for (float[] f : FACES) {
            nrm.set(f[0], f[1], f[2]).rotate(q);
            for (int c = 0; c < 4; c++) {
                v.set(f[3 + c * 3] * hx, f[4 + c * 3] * hy, f[5 + c * 3] * hz).rotate(q);
                float px = (float) (x + v.x), py = (float) (y + v.y), pz = (float) (z + v.z);
                if (glow != null) {
                    glow.addVertex(pose, px, py, pz).setColor(k.c[0], k.c[1], k.c[2], alpha);
                } else {
                    solid.addVertex(pose, px, py, pz).setColor(k.c[0], k.c[1], k.c[2], alpha).setUv(UV[c][0], UV[c][1])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nrm.x, nrm.y, nrm.z);
                }
            }
        }
    }

    private FxClient() {}
}
