package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;

/**
 * Mist: banks that lie on the ground, loose puffs thrown off by the blade, and crescents of mist left hanging by a cut.
 * Puffs are flat pixel clouds turned to the eye; they thin out close to it, so nobody is ever blinded by their own mist.
 */
public final class MistFx {
    static final RenderType PUFF = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/mist_puff.png"), false),
            PUFF_DARK = Dusk.type("mist_puff"), VEIL_DARK = Dusk.type("mist"),
            VEIL = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/mist.png"), false);
    private static final RandomSource R = RandomSource.create();

    // ---------------------------------------------------------------- banks
    private static final class Bank {
        double x, y, z;
        float r;
        double start;
        int life;
        boolean dark;
        /** offset x, height above floor, offset z, size, phase, tile (+4: one of the high, thin ones) */
        float[] p;
    }

    private static final ArrayList<Bank> BANKS = new ArrayList<>();
    private static final int S = 6;

    public static void bank(Net.Mist m) {
        Bank b = new Bank();
        b.x = m.x(); b.y = m.y(); b.z = m.z(); b.r = m.r(); b.start = WaterFx.time; b.life = m.life() % 10000; b.dark = m.life() >= 10000;
        if (b.dark) WaterFx.darkAt = WaterFx.time + b.life;
        int n = Mth.clamp((int) (m.r() * m.r() * 1.15f) + 5, 9, 40);
        b.p = new float[n * S];
        for (int i = 0; i < n; i++) {
            // golden-angle spiral: even cover, no clumps
            double a = i * 2.39996 + R.nextDouble() * .5, d = Math.sqrt((i + .5) / n) * m.r();
            float ox = (float) (Math.cos(a) * d), oz = (float) (Math.sin(a) * d);
            // the clouds rest on the ground instead of being cut off by it
            float size = 1.05f + R.nextFloat() * .75f, up = size * .36f + (i % 3 == 0 ? .55f + R.nextFloat() * .45f : .04f + R.nextFloat() * .22f);
            b.p[i * S + 5] = i % 3 == 0 ? 4 : 0;
            b.p[i * S] = ox;
            b.p[i * S + 1] = WaterFx.ground(b.x + ox, b.y, b.z + oz) - (float) b.y + up;
            b.p[i * S + 2] = oz;
            b.p[i * S + 3] = size;
            b.p[i * S + 4] = R.nextFloat() * 6.28f;
            b.p[i * S + 5] += R.nextInt(4);
        }
        BANKS.add(b);
        if (BANKS.size() > 60) BANKS.removeFirst();
    }

    /** For the HUD: is this body inside a bank right now? */
    public static boolean covers(Entity e) {
        for (Bank b : BANKS) {
            double dx = b.x - e.getX(), dz = b.z - e.getZ();
            if (dx * dx + dz * dz < b.r * b.r && Math.abs(e.getY() - b.y) < 2.8 && WaterFx.time < b.start + b.life - 10) return true;
        }
        return false;
    }

    public static int banks() { return BANKS.size(); }

    // ---------------------------------------------------------------- loose puffs
    private static final int MAX = 320, F = 11;                 // x y z  vx vy vz  size  life max  tile
    private static final double[] C = new double[MAX * F];
    private static int next;

    static void puff(double x, double y, double z, double vx, double vy, double vz, float size, int life) {
        int i = next * F;
        C[i] = x; C[i + 1] = y; C[i + 2] = z; C[i + 3] = vx; C[i + 4] = vy; C[i + 5] = vz; C[i + 6] = size; C[i + 7] = C[i + 8] = life; C[i + 9] = R.nextInt(4); C[i + 10] = Dusk.making;
        next = (next + 1) % MAX;
        loose = Math.max(1, loose);
    }

    static void drop(double x, double y, double z, double vx, double vy, double vz) {
        puff(x + g(.06), y + g(.06), z + g(.06), vx * .7 + g(.012), vy * .4 + .006, vz * .7 + g(.012), .26f + R.nextFloat() * .3f, 13 + R.nextInt(11));
    }

    /** Pushed outward along the ground in a circle. */
    static void gust(double x, double y, double z, double r, double speed, int n, float size, int life) {
        for (int i = 0; i < n; i++) {
            double a = (i + R.nextDouble() * .7) * Math.PI * 2 / n, c = Math.cos(a), s = Math.sin(a), v = speed * (.8 + R.nextDouble() * .4);
            puff(x + c * r, y + .2 + R.nextDouble() * .35, z + s * r, c * v, .006, s * v, size * (.8f + R.nextFloat() * .5f), life / 2 + R.nextInt(life / 2 + 1));
        }
    }

    private static double g(double s) { return R.nextGaussian() * s; }

    // ---------------------------------------------------------------- crescents
    /** The shape of a cut that stays in the air: center, two axes of its plane, radius, how far it flies per tick. */
    record Crescent(Vec3 at, Vec3 fwd, Vec3 side, float rad, float half, float width, double start, int life, Vec3 fly, int dark) {}

    private static final ArrayList<Crescent> CRESCENTS = new ArrayList<>();

    /** roll: tilt of the cut in degrees, 0 is level. */
    static void crescent(Vec3 at, float yaw, float pitch, float roll, float rad, float width, int life, double fly) { CRESCENTS.add(shape(at, yaw, pitch, roll, rad, width, life, fly)); }

    static Crescent shape(Vec3 at, float yaw, float pitch, float roll, float rad, float width, int life, double fly) {
        Vec3 f = Vec3.directionFromRotation(pitch, yaw), r = Vec3.directionFromRotation(0, yaw + 90), u = r.cross(f).normalize();
        double a = roll * Mth.DEG_TO_RAD;
        return new Crescent(at, f, r.scale(Math.cos(a)).add(u.scale(Math.sin(a))), rad, 1.25f, width, WaterFx.time, life, f.scale(fly), Dusk.making);
    }

    // ---------------------------------------------------------------- what each form adds around the blade
    static void begin(LivingEntity e, Form f) {
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.5)).subtract(0, .12, 0);
        for (int i = 0; i < 4; i++) puff(m.x + g(.05), m.y + g(.03), m.z + g(.05), e.getLookAngle().x * .05, .004, e.getLookAngle().z * .05, .20f + R.nextFloat() * .12f, 16 + R.nextInt(8));
        if (f != Form.SHIFTING_FLOW) gust(e.getX(), e.getY(), e.getZ(), .35, .035, 8, .5f, 20);
    }

    static void beat(LivingEntity e, Form f, int t) {
        boolean me = e == Minecraft.getInstance().player;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        float yaw = e.getYRot();
        Vec3 fwd = Vec3.directionFromRotation(0, yaw), chest = e.position().add(0, 1.15, 0);
        switch (f) {
            case LOW_CLOUDS -> {
                if (t >= 4 && t <= 8) { if (t % 2 == 0) Ghosts.leave(e, 12, .55f); for (int i = 0; i < 4; i++) puff(x + g(.2), y + .3 + R.nextDouble() * .9, z + g(.2), -fwd.x * .03, .01, -fwd.z * .03, .6f, 18); }
                if (t == 6) {
                    WaterFx.line(chest.add(fwd.scale(2.6)), fwd, 2.7f, .07f, 6, 0xF2FBFB);
                    // three rings the point has passed through
                    for (int k = 1; k <= 3; k++) hoop(chest.add(fwd.scale(k * 1.3)), fwd, .16 + k * .10, 7 + k * 2);
                    if (me) ClientState.shake(.22f);
                }
            }
            case EIGHT_LAYERS -> {
                if (t >= 4 && t <= 16 && t % 2 == 0) crescent(chest.add(fwd.scale(.35)), yaw + (float) g(7), (t - 10) * 1.6f, (t / 2 % 2 == 0 ? 1 : -1) * (14 + (t * 7) % 34), 1.9f + t * .03f, .62f, 15, .012);
                if (t == 20) {
                    crescent(chest.add(fwd.scale(.4)), yaw, 0, 0, 2.7f, .95f, 16, .05);
                    gust(x + fwd.x * 1.6, y, z + fwd.z * 1.6, .4, .10, 16, .75f, 24);
                    if (me) ClientState.shake(.35f);
                }
            }
            case SCATTERING_SPLASH -> {
                if (t == 6 || t == 10 || t == 14) { gust(x, y, z, .8, .24, 20, .8f, 22); if (me) ClientState.shake(.2f); }
                if (t > 4 && t < 18) for (int i = 0; i < 3; i++) {
                    double a = t * .95 + i * 2.1, r = 1.2 + (t - 4) * .13;
                    puff(x + Math.cos(a) * r, y + .3 + (t - 4) * .09, z + Math.sin(a) * r, -Math.sin(a) * .11, .02, Math.cos(a) * .11, .62f, 20);
                }
                if (t == 15) WaterFx.ring(x, y, z, .6f, 5.2f, .10f, 15, 0xBFD8D8, true);
            }
            case SHIFTING_FLOW -> {
                if (t == 4) gust(x, y, z, .3, .09, 14, .7f, 22);
                if (t >= 5 && t <= 11) { Ghosts.leave(e, 14, .7f); for (int i = 0; i < 3; i++) puff(x + g(.25), y + .15 + R.nextDouble() * .5, z + g(.25), 0, .008, 0, .85f, 26); }
                if (t == 6) { WaterFx.line(chest.add(fwd.scale(2.4)).subtract(0, .35, 0), fwd, 3.6f, .09f, 7, 0xF2FBFB); if (me) ClientState.shake(.3f); }
            }
            case SEA_OF_CLOUDS -> {
                if (t > 3 && t < 34 && t % 2 == 0) for (int s = -1; s <= 1; s += 2) puff(x + fwd.z * s * .8, y + .3, z - fwd.x * s * .8, fwd.z * s * .09 - fwd.x * .04, .012, -fwd.x * s * .09 - fwd.z * .04, .95f, 30);
                if (t == 15) gust(x, y, z, .8, .16, 18, .8f, 26);
                if (t == 30) {
                    crescent(chest.add(fwd.scale(.5)), yaw, 0, 78, 2.6f, 1.1f, 16, .16);
                    gust(x + fwd.x * 2, y, z + fwd.z * 2, .5, .20, 24, 1.05f, 32);
                    if (me) ClientState.shake(.5f);
                }
            }
            case LUNAR_MIST -> {
                if (t == 5) gust(x, y, z, .3, .12, 16, .7f, 22);
                if (t >= 8 && t <= 18) for (int k = 0; k < 2; k++) {
                    float a = yaw + t * 67 + k * 180;
                    crescent(chest.add(0, -.3, 0), a, 52 + (float) g(9), (float) g(16), 1.5f, .55f, 13, .30);
                }
                if (t == 22) { gust(x, y, z, .5, .24, 26, .95f, 28); WaterFx.ring(x, y, z, .4f, 4.6f, .12f, 14, 0xBFD8D8, true); if (me) ClientState.shake(.45f); }
            }
            case OBSCURING_CLOUDS -> {
                if (t == 3) for (int k = 0; k < 3; k++) gust(x, y, z, .4 + k * .5, .10 + k * .07, 18, 1.0f, 34);
                if (t >= 8 && t <= 36 && (t % 4 == 0 || t >= 12 && t <= 16 || t >= 20 && t <= 25 || t >= 33)) Ghosts.leave(e, t % 4 == 0 ? 24 : 12, .75f);
                if (t == 15) crescent(chest.add(fwd.scale(.3)), yaw, 0, 12, 2.5f, .8f, 14, .05);
                if (t == 24) crescent(chest.add(fwd.scale(.3)), yaw, 0, -12, 2.5f, .8f, 14, .05);
                if (t == 15 || t == 24) if (me) ClientState.shake(.25f);
                if (t == 36) {
                    crescent(chest.add(fwd.scale(.4)), yaw, 0, 34, 3.5f, 1.3f, 20, .07);
                    crescent(chest.add(fwd.scale(.4)), yaw, 0, 24, 2.7f, .9f, 24, .03);
                    gust(x + fwd.x, y, z + fwd.z, .6, .30, 30, 1.0f, 30);
                    WaterFx.line(chest.add(fwd.scale(2.6)), new Vec3(fwd.z, .62, -fwd.x).normalize(), 2.6f, .055f, 7, 0xFFFFFF);
                    if (me) ClientState.shake(.6f);
                }
            }
            default -> { }
        }
    }

    /** An upright ring of small puffs around a thrust. */
    private static void hoop(Vec3 c, Vec3 dir, double r, int life) {
        Vec3 s = new Vec3(dir.z, 0, -dir.x);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9, cx = Math.cos(a), sy = Math.sin(a);
            puff(c.x + s.x * cx * r, c.y + sy * r, c.z + s.z * cx * r, s.x * cx * .035, sy * .035, s.z * cx * .035, .34f, life + 6);
        }
    }

    // ---------------------------------------------------------------- ticking and drawing
    static void clear() {
        BANKS.clear();
        CRESCENTS.clear();
        loose = 0;
        java.util.Arrays.fill(C, 0);
        Ghosts.clear();
    }

    private static int loose;

    static boolean any() { return loose > 0 || !BANKS.isEmpty() || !CRESCENTS.isEmpty() || Ghosts.any(); }

    static void tick() {
        double now = WaterFx.time;
        loose = 0;
        BANKS.removeIf(b -> now > b.start + b.life);
        CRESCENTS.removeIf(c -> now > c.start + c.life);
        for (int i = 0; i < C.length; i += F) {
            if (C[i + 7] <= 0) continue;
            C[i + 7]--;
            loose++;
            C[i] += C[i + 3]; C[i + 1] += C[i + 4]; C[i + 2] += C[i + 5];
            C[i + 3] *= .88; C[i + 4] *= .94; C[i + 5] *= .88;
        }
        Ghosts.tick();
    }

    private static final Vector3f LEFT = new Vector3f(), UP = new Vector3f();

    static void render(VertexConsumer vc, Vec3 cam, Quaternionf eye, float pt, float bright, boolean dark) {
        LEFT.set(-1, 0, 0).rotate(eye);
        UP.set(0, 1, 0).rotate(eye);
        double now = WaterFx.time - 1 + pt;
        for (Bank b : BANKS) {
            if (b.dark != dark) continue;
            double dx = b.x - cam.x, dy = b.y - cam.y, dz = b.z - cam.z;
            if (dx * dx + dz * dz > 60 * 60 || !WaterFx.seen(b.x, b.y, b.z, b.r + 1.5, 3)) continue;
            float age = (float) (now - b.start), k = Mth.clamp(age / 14f, 0, 1) * Mth.clamp((b.life - age) / 45f, 0, 1);
            if (k <= 0) continue;
            float open = .55f + .45f * Mth.sin(Mth.clamp(age / 22f, 0, 1) * Mth.HALF_PI);
            for (int i = 0; i < b.p.length; i += S) {
                float ph = b.p[i + 4], sway = (float) (now * .021);
                float x = (float) dx + b.p[i] * open + Mth.sin(sway + ph) * .22f, y = (float) dy + b.p[i + 1] + Mth.sin(sway * 1.4f + ph * 2) * .07f, z = (float) dz + b.p[i + 2] * open + Mth.cos(sway * .8f + ph) * .22f;
                boolean high = b.p[i + 5] >= 4;
                float thick = high ? .24f : .48f;
                quad(vc, x, y, z, b.p[i + 3] * (.7f + .3f * open), .62f, (int) b.p[i + 5] & 3, thick * k * near(x, y, z), Math.min(1, bright * (high ? 1.08f : 1f)));
            }
        }
        float back = 1 - pt;
        for (int i = 0; i < C.length; i += F) {
            double life = C[i + 7] - pt;
            if (life <= 0 || C[i + 10] >= 0 != dark) continue;
            float k = (float) (life / C[i + 8]), grow = 1.25f - .5f * k;
            float x = (float) (C[i] - C[i + 3] * back - cam.x), y = (float) (C[i + 1] - C[i + 4] * back - cam.y), z = (float) (C[i + 2] - C[i + 5] * back - cam.z);
            if (x * x + y * y + z * z > 48 * 48) continue;
            quad(vc, x, y, z, (float) C[i + 6] * grow, .8f, (int) C[i + 9], Math.min(1, k * 1.9f) * .62f * near(x, y, z), bright);
        }
    }

    /** Clear right in front of the eye. */
    private static float near(float x, float y, float z) { return Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - .9f) / 1.9f, 0, 1); }

    private static void quad(VertexConsumer vc, float x, float y, float z, float s, float squash, int tile, float a, float sh) {
        if (a < .012f) return;
        float h = s * squash, u = tile * .25f;
        float lx = LEFT.x * s, ly = LEFT.y * s, lz = LEFT.z * s, ux = UP.x * h, uy = UP.y * h, uz = UP.z * h;
        WaterFx.vertex(vc, x + lx - ux, y + ly - uy, z + lz - uz, sh, sh, sh, a, u, 1);
        WaterFx.vertex(vc, x - lx - ux, y - ly - uy, z - lz - uz, sh, sh, sh, a, u + .25f, 1);
        WaterFx.vertex(vc, x - lx + ux, y - ly + uy, z - lz + uz, sh, sh, sh, a, u + .25f, 0);
        WaterFx.vertex(vc, x + lx + ux, y + ly + uy, z + lz + uz, sh, sh, sh, a, u, 0);
    }

    static void crescents(VertexConsumer vc, Vec3 cam, float pt, float bright, boolean dark) { crescents(vc, CRESCENTS, cam, pt, bright, 0, dark); }

    /** run: how fast the texture travels along the cut. */
    static void crescents(VertexConsumer vc, java.util.List<Crescent> all, Vec3 cam, float pt, float bright, float run, boolean dark) {
        int n = 14;
        for (Crescent c : all) {
            if (c.dark >= 0 != dark) continue;
            float t = (float) (WaterFx.time - 1 + pt - c.start) / c.life;
            if (t < 0 || t > 1) continue;
            float open = Mth.clamp(t * 5f, 0, 1), rad = c.rad * (1 + t * .16f), al = (1 - t * t) * .9f;
            Vec3 o = c.at.add(c.fly.scale(t * c.life)).subtract(cam);
            for (int i = 0; i < n; i++) {
                float a0 = (i * 2f / n - 1), a1 = ((i + 1) * 2f / n - 1);
                if (a0 > open * 2 - 1) break;                                    // drawn from one end to the other, like the cut itself
                float w0 = c.width * (1 - a0 * a0) * (1 + t * .5f), w1 = c.width * (1 - a1 * a1) * (1 + t * .5f);
                float x0 = Mth.sin(a0 * c.half), z0 = Mth.cos(a0 * c.half), x1 = Mth.sin(a1 * c.half), z1 = Mth.cos(a1 * c.half);
                float u0 = i * .11f + (float) c.start * .13f + t * c.life * run, u1 = u0 + .11f;
                arcPoint(vc, o, c, x0, z0, rad - w0, bright, al, u0, .06f);
                arcPoint(vc, o, c, x1, z1, rad - w1, bright, al, u1, .06f);
                arcPoint(vc, o, c, x1, z1, rad, bright, al, u1, .97f);
                arcPoint(vc, o, c, x0, z0, rad, bright, al, u0, .97f);
            }
        }
    }

    private static void arcPoint(VertexConsumer vc, Vec3 o, Crescent c, float s, float f, float r, float sh, float a, float u, float v) {
        float x = (float) (o.x + (c.side.x * s + c.fwd.x * f) * r), y = (float) (o.y + (c.side.y * s + c.fwd.y * f) * r), z = (float) (o.z + (c.side.z * s + c.fwd.z * f) * r);
        WaterFx.vertex(vc, x, y, z, sh, sh, sh, a * Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - .7f) / 1.1f, 0, 1), u, v);
    }

    private MistFx() {}
}
