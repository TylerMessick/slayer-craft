package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.FlameForms;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;

/**
 * Fire: loose tongues that climb and break up, burnt ground that goes on glowing, crescents thrown off by a cut,
 * the tiger of the Fifth Form and the coil of the Ninth. Everything thins out right in front of the eye.
 */
public final class FlameFx {
    static final RenderType BODY = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/flame.png"), false),
            PUFF = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/flame_puff.png"), false),
            BODY_DARK = Dusk.type("flame"), PUFF_DARK = Dusk.type("flame_puff"), HIDES_DARK = Dusk.type("tiger"), SCORCH_DARK = Dusk.type("scorch"),
            HIDES = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/tiger.png"), false),
            SCORCH = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/scorch.png"), false);
    static final int[] EMBER = {0xFFE9A8, 0xFFC04A, 0xF8842A, 0xD8401C}, SOOT = {0x2C1012, 0x401818, 0x1C0E10};
    private static final RandomSource R = RandomSource.create();

    // ---------------------------------------------------------------- loose fire
    private static final int MAX = 420, F = 11;                 // x y z  vx vy vz  size  life max  shape
    private static final double[] C = new double[MAX * F];
    private static int next;

    private static double g(double s) { return R.nextGaussian() * s; }

    static void lick(double x, double y, double z, double vx, double vy, double vz, float size, int life) {
        int i = next * F;
        C[i] = x; C[i + 1] = y; C[i + 2] = z; C[i + 3] = vx; C[i + 4] = vy; C[i + 5] = vz; C[i + 6] = size * (.72 + R.nextDouble() * .62); C[i + 7] = C[i + 8] = life; C[i + 9] = R.nextInt(4); C[i + 10] = Dusk.making;
        next = (next + 1) % MAX;
        loose = Math.max(1, loose);
    }

    static void ember(double x, double y, double z, double vx, double vy, double vz) {
        WaterFx.cube(x, y, z, vx + g(.02), vy + Math.abs(g(.03)), vz + g(.02), .022f + R.nextFloat() * .03f, 1, -.0016f, 12 + R.nextInt(16), EMBER[R.nextInt(4)], true);
    }

    /** What the edge of the blade throws off. */
    static void drop(double x, double y, double z, double vx, double vy, double vz, boolean spark) {
        if (spark) ember(x + g(.05), y + g(.05), z + g(.05), vx * .8, vy * .5 + .02, vz * .8);
        else lick(x + g(.05), y - .12 + g(.05), z + g(.05), vx * .35, .025 + R.nextDouble() * .02, vz * .35, .30f + R.nextFloat() * .26f, 9 + R.nextInt(8));
    }

    /** A circle of fire pushed outward along the ground. */
    static void burst(double x, double y, double z, double r, double speed, int n, float size, int life) {
        for (int i = 0; i < n; i++) {
            double a = (i + R.nextDouble() * .7) * Math.PI * 2 / n, c = Math.cos(a), s = Math.sin(a), v = speed * (.7 + R.nextDouble() * .5);
            lick(x + c * r, WaterFx.ground(x + c * r, y, z + s * r), z + s * r, c * v, .012, s * v, size * (.75f + R.nextFloat() * .5f), life / 2 + R.nextInt(life / 2 + 1));
            if (i % 2 == 0) ember(x + c * r, y + .3, z + s * r, c * v * 1.3, .10, s * v * 1.3);
        }
    }

    // ---------------------------------------------------------------- burnt ground
    private record Burn(double x, double z, float[] y, float r, float turn, double start, int fire, int life, int dark) {}

    private static final ArrayList<Burn> BURNS = new ArrayList<>();

    /** fire: ticks it keeps burning; the soot stays a little longer. */
    static void scorch(double x, double y, double z, float r, int fire) {
        float turn = R.nextFloat() * 6.28f;
        float[] h = new float[5];
        float mid = WaterFx.ground(x, y, z);
        for (int k = 0; k < 4; k++) {
            double a = turn + k * Math.PI / 2;
            h[k] = WaterFx.ground(x + Math.cos(a) * r, y, z + Math.sin(a) * r);
            if (Math.abs(h[k] - mid) > .7f) h[k] = mid;
        }
        h[4] = mid;
        BURNS.add(new Burn(x, z, h, r, turn, WaterFx.time, fire, fire + 60, Dusk.making));
        if (BURNS.size() > 48) BURNS.removeFirst();
    }

    // ---------------------------------------------------------------- the tiger, the coil
    private static final class Tiger { LivingEntity owner; Vec3 from; float yaw; double start, y; final int dark = Dusk.making; }

    private static final class Coil { LivingEntity owner; Vec3 from, dir; float len; double start, stop = -1; final int dark = Dusk.making; }

    private static final ArrayList<Tiger> TIGERS = new ArrayList<>();
    private static final ArrayList<Coil> COILS = new ArrayList<>();
    private static final ArrayList<MistFx.Crescent> CUTS = new ArrayList<>();
    private static final int TIGER_LIFE = 15;

    private static void cut(Vec3 at, float yaw, float pitch, float roll, float rad, float width, int life, double fly) { CUTS.add(MistFx.shape(at, yaw, pitch, roll, rad, width, life, fly)); }

    // ---------------------------------------------------------------- what each form adds around the blade
    static void begin(LivingEntity e, Form f) {
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.5)).subtract(0, .14, 0);
        for (int i = 0; i < 8; i++) ember(m.x + g(.05), m.y + g(.03), m.z + g(.05), e.getLookAngle().x * .07, .012, e.getLookAngle().z * .07);
        if (f != Form.RENGOKU) burst(e.getX(), e.getY(), e.getZ(), .45, .035, 9, .42f, 13);
    }

    static void beat(LivingEntity e, Form f, int t) {
        boolean me = e == Minecraft.getInstance().player;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        float yaw = e.getYRot();
        Vec3 fwd = Vec3.directionFromRotation(0, yaw), side = new Vec3(-fwd.z, 0, fwd.x), chest = e.position().add(0, 1.15, 0);
        switch (f) {
            case UNKNOWING_FIRE -> {
                if (t == 6) { burst(x, y, z, .4, .15, 16, .55f, 14); scorch(x, y, z, .8f, 26); }
                if (t >= 6 && t <= 10) {
                    // two rows of fire where his feet have been
                    for (int s = -1; s <= 1; s += 2) lick(x + side.x * s * .3, y, z + side.z * s * .3, side.x * s * .02, .015, side.z * s * .02, .62f + R.nextFloat() * .25f, 17);
                    if (t % 2 == 0) scorch(x, y, z, .6f, 24);
                }
                if (t == 8) {
                    cut(chest.add(fwd.scale(.35)), yaw, 0, 3, 3.0f, 1.0f, 12, .16);
                    WaterFx.line(chest.add(fwd.scale(1.9)), side, 2.4f, .06f, 5, 0xFFF4CC);
                    if (me) ClientState.shake(.42f);
                }
            }
            case RISING_SUN -> {
                if (t == 6) for (int i = 0; i < 5; i++) ember(x - fwd.x * .6 + g(.2), y + .1, z - fwd.z * .6 + g(.2), fwd.x * .1, .06, fwd.z * .1);
                if (t >= 7 && t <= 11) for (int i = 0; i < 4; i++) {
                    double d = 1.1 + (t - 7) * .28;
                    lick(x + fwd.x * d + side.x * g(.22), y + (t - 7) * .55 + R.nextDouble() * .4, z + fwd.z * d + side.z * g(.22), fwd.x * .02, .13, fwd.z * .02, .72f + R.nextFloat() * .3f, 14);
                }
                if (t == 9) {
                    cut(chest.add(fwd.scale(.15)).add(0, .2, 0), yaw, -16, 88, 2.8f, 1.1f, 14, .05);
                    scorch(x + fwd.x * 1.7, y, z + fwd.z * 1.7, 1.0f, 30);
                    WaterFx.ring(x + fwd.x * 1.5, y, z + fwd.z * 1.5, .2f, 2.2f, .12f, 10, 0xE8641C, false);
                    if (me) ClientState.shake(.38f);
                }
            }
            case BLAZING_UNIVERSE -> {
                // fire climbs the raised blade
                if (t >= 3 && t <= 10) for (int i = 0; i < 3; i++) lick(x + g(.16), y + 1.9 + R.nextDouble() * .9, z + g(.16), 0, .05, 0, .5f + t * .03f, 10);
                if (t == 12) {
                    cut(chest.add(fwd.scale(.2)), yaw, 6, 90, 3.0f, 1.3f, 13, .07);
                    Vec3 hit = e.position().add(fwd.scale(2.0));
                    scorch(hit.x, hit.y, hit.z, 1.9f, 60);
                    WaterFx.ring(hit.x, hit.y, hit.z, .4f, 4.2f, .26f, 13, 0xF07A24, false);
                    burst(hit.x, hit.y, hit.z, .5, .20, 22, .8f, 20);
                    // and runs on along the ground ahead of him
                    for (int k = 0; k < 14; k++) {
                        double d = 1.4 + k * .32, w = g(.10 + k * .035);
                        lick(x + fwd.x * d + side.x * w, WaterFx.ground(x + fwd.x * d, y, z + fwd.z * d), z + fwd.z * d + side.z * w, fwd.x * .06, .02, fwd.z * .06, 1.25f - k * .045f, 16 + k / 2);
                    }
                    for (int k = 0; k < 16; k++) WaterFx.cube(hit.x + g(.3), hit.y + .1, hit.z + g(.3), g(.14), .14 + R.nextDouble() * .16, g(.14), .06f, 1, .024f, 20, SOOT[k % 3], false);
                    if (me) ClientState.shake(.7f);
                }
            }
            case BLOOMING_FLAME -> {
                if (t >= 3 && t <= 28) for (int i = 0; i < 3; i++) {
                    double a = t * .55 + i * Math.PI * 2 / 3, r = 1.75 + .2 * Math.sin(t * .4);
                    lick(x + Math.cos(a) * r, y + .15 + (t % 7) * .12, z + Math.sin(a) * r, -Math.sin(a) * .10, .03, Math.cos(a) * .10, .66f + R.nextFloat() * .22f, 12);
                }
                switch (t) {
                    case 7 -> cut(chest, yaw, 0, 40, 2.4f, .9f, 14, .02);
                    case 12 -> cut(chest, yaw, 0, -40, 2.4f, .9f, 14, .02);
                    case 16 -> cut(chest.subtract(0, .15, 0), yaw + 70, 0, 4, 2.6f, .9f, 14, .01);
                    case 19 -> cut(chest.subtract(0, .15, 0), yaw + 190, 0, -4, 2.6f, .9f, 14, .01);
                    case 22 -> cut(chest.subtract(0, .15, 0), yaw + 300, 0, 4, 2.6f, .9f, 14, .01);
                    case 26 -> { cut(chest, yaw, -8, 58, 2.9f, 1.15f, 16, .05); burst(x, y, z, 1.1, .17, 24, .75f, 18); WaterFx.ring(x, y, z, .6f, 4.4f, .14f, 14, 0xE8641C, false); scorch(x, y, z, 1.7f, 34); }
                    default -> { }
                }
                if (me && (t == 7 || t == 12 || t == 17 || t == 26)) ClientState.shake(t == 26 ? .4f : .18f);
            }
            case FLAME_TIGER -> {
                if (t >= 2 && t <= 9 && t % 2 == 0) for (int i = 0; i < 5; i++) { double a = R.nextDouble() * 6.28, r = 1.1; lick(x + Math.cos(a) * r, y, z + Math.sin(a) * r, -Math.cos(a) * .05, .03, -Math.sin(a) * .05, .5f + t * .04f, 12); }
                if (t == 9) { burst(x, y, z, .4, .12, 14, .6f, 15); scorch(x, y, z, .9f, 24); }
                for (int k = 0; k < 5; k++) if (t == 11 + (int) (k * 2.4)) {
                    cut(chest.add(fwd.scale(.3)), yaw, 0, new int[]{38, -36, 6, -22, 48}[k], 2.4f, .85f, 10, .06);
                    if (me) ClientState.shake(.18f);
                }
                if (t >= 10 && t <= 24 && t % 2 == 0) { scorch(x, y, z, .55f, 20); lick(x + g(.2), y, z + g(.2), 0, .02, 0, .7f, 15); }
                if (t == FlameForms.TIGER) {
                    Tiger q = new Tiger();
                    q.owner = e; q.from = e.position(); q.yaw = yaw; q.start = WaterFx.time; q.y = y;
                    TIGERS.add(q);
                }
                if (t == 28) {
                    cut(chest.add(fwd.scale(.2)), yaw, 8, 90, 2.8f, 1.1f, 12, .08);
                    burst(x + fwd.x * 1.6, y, z + fwd.z * 1.6, .4, .16, 16, .7f, 16);
                    if (me) ClientState.shake(.55f);
                }
            }
            case RENGOKU -> {
                if (t <= 18) {
                    // it is drawn in from all sides, faster and faster, and climbs round him
                    int n = 1 + t / 4;
                    for (int i = 0; i < n; i++) {
                        double a = t * .38 + i * Math.PI * 2 / n, r = 2.7 - t * .085;
                        lick(x + Math.cos(a) * r, y + t * .035, z + Math.sin(a) * r, -Math.sin(a) * .11 - Math.cos(a) * .04, .035 + t * .002, Math.cos(a) * .11 - Math.sin(a) * .04, .50f + t * .032f, 14);
                    }
                    for (int i = 0; i < 1 + t / 5; i++) ember(x + g(.9), y + .1 + R.nextDouble() * .5, z + g(.9), 0, .07 + t * .004, 0);
                    if (t == 5 || t == 11 || t == 17) WaterFx.ring(x, y, z, 3.0f - t * .06f, .8f, .10f + t * .006f, 9, 0xF07A24, false);
                    if (t == 14) scorch(x, y, z, 1.5f, 60);
                    if (me) ClientState.shake(t * .0065f);
                }
                if (t == 19) {
                    Coil c = new Coil();
                    c.owner = e; c.from = e.position(); c.dir = fwd; c.start = WaterFx.time;
                    COILS.add(c);
                    burst(x, y, z, .5, .26, 26, .95f, 20);
                    WaterFx.ring(x, y, z, .5f, 4.6f, .3f, 13, 0xF8983A, false);
                    if (me) ClientState.shake(.5f);
                }
                if (t >= 19 && t <= 28) {
                    scorch(x, y, z, 1.15f, 92);
                    if (me) for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) {
                        // rushing past on both sides
                        double w = .95 + R.nextDouble() * .7, d = 2.6 + R.nextDouble() * 1.6;
                        lick(x + fwd.x * d + side.x * s * w, y + .2 + R.nextDouble() * 1.7, z + fwd.z * d + side.z * s * w, -fwd.x * .30, .01, -fwd.z * .30, .8f, 8);
                    }
                    if (t % 3 == 0) cut(chest.subtract(fwd.scale(.2)), yaw, 0, 90, 1.9f, .8f, 9, .10);
                    for (int s = -1; s <= 1; s += 2) lick(x + side.x * s * .7, y, z + side.z * s * .7, side.x * s * .07, .03, side.z * s * .07, 1.05f + R.nextFloat() * .3f, 20);
                }
                if (t == 29) {
                    cut(chest.add(fwd.scale(.3)), yaw, 0, 26, 3.9f, 1.7f, 18, .10);
                    cut(chest.add(fwd.scale(.3)), yaw, 0, 14, 3.0f, 1.2f, 22, .04);
                    Vec3 hit = e.position().add(fwd.scale(2));
                    scorch(hit.x, hit.y, hit.z, 2.4f, 92);
                    burst(hit.x, hit.y, hit.z, .6, .30, 34, 1.2f, 26);
                    WaterFx.ring(hit.x, hit.y, hit.z, .6f, 6.2f, .4f, 16, 0xF8983A, false);
                    WaterFx.line(chest.add(fwd.scale(2.2)), side.add(0, .42, 0).normalize(), 3.6f, .09f, 7, 0xFFF8DC);
                    for (int k = 0; k < 26; k++) WaterFx.cube(hit.x + g(.4), hit.y + .1, hit.z + g(.4), g(.18), .16 + R.nextDouble() * .24, g(.18), .075f, 1, .026f, 24, SOOT[k % 3], false);
                    if (me) ClientState.shake(1f);
                }
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- ticking
    static void clear() {
        java.util.Arrays.fill(C, 0);
        BURNS.clear();
        loose = 0;
        TIGERS.clear();
        COILS.clear();
        CUTS.clear();
    }

    private static int loose;

    static boolean any() { return loose > 0 || !TIGERS.isEmpty() || !COILS.isEmpty() || !CUTS.isEmpty() || burnt(); }

    static boolean burnt() { return !BURNS.isEmpty(); }

    static void tick() {
        double now = WaterFx.time;
        loose = 0;
        for (int i = 0; i < C.length; i += F) {
            if (C[i + 7] <= 0) continue;
            C[i + 7]--;
            loose++;
            C[i] += C[i + 3]; C[i + 1] += C[i + 4]; C[i + 2] += C[i + 5];
            C[i + 3] *= .86; C[i + 4] = C[i + 4] * .95 + .0022; C[i + 5] *= .86;
        }
        CUTS.removeIf(c -> now > c.start() + c.life());
        BURNS.removeIf(b -> now > b.start + b.life);
        for (Burn b : BURNS) {
            Dusk.making = b.dark;
            double age = now - b.start;
            if (b.fire < 3 || age > b.fire || R.nextFloat() > (.10f + b.r * .17f) * (1 - .6f * age / b.fire)) continue;
            double a = R.nextDouble() * 6.28, r = Math.sqrt(R.nextDouble()) * b.r * .72;
            lick(b.x + Math.cos(a) * r, b.y[4], b.z + Math.sin(a) * r, 0, .008, 0, (.42f + R.nextFloat() * .4f) * (1.1f - .5f * (float) (age / b.fire)), 14 + R.nextInt(8));
            if (R.nextInt(4) == 0) ember(b.x + Math.cos(a) * r, b.y[4] + .1, b.z + Math.sin(a) * r, 0, .05, 0);
        }
        Dusk.making = -1;
        for (Coil c : COILS) if (c.stop < 0) {
            c.len = (float) Math.max(c.len, c.owner.position().subtract(c.from).dot(c.dir));
            if (now - c.start >= 10 || c.owner.isRemoved()) c.stop = now;
        }
        COILS.removeIf(c -> c.stop >= 0 && now > c.stop + 15);
        for (int n = TIGERS.size() - 1; n >= 0; n--) {
            Tiger q = TIGERS.get(n);
            Dusk.making = q.dark;
            double age = now - q.start;
            Vec3 f = Vec3.directionFromRotation(0, q.yaw - 23), at = place(q, age);
            q.y = Mth.lerp(.6, q.y, WaterFx.ground(at.x, q.y, at.z));
            if (age > TIGER_LIFE) {                                                  // it does not stop: it comes apart
                burst(at.x, q.y, at.z, .4, .26, 30, 1.1f, 24);
                scorch(at.x, q.y, at.z, 1.8f, 60);
                WaterFx.ring(at.x, q.y, at.z, .4f, 3.6f, .22f, 12, 0xF07A24, false);
                TIGERS.remove(n);
                continue;
            }
            for (int k = 0; k < 4; k++) { double d = -.4 - R.nextDouble() * 1.5; lick(at.x + f.x * d + g(.2), at.y + .55 + R.nextDouble() * .8, at.z + f.z * d + g(.2), f.x * .34, .03, f.z * .34, .45f + R.nextFloat() * .45f, 9 + k); }
            if ((int) age % 3 == 0) scorch(at.x, q.y, at.z, .8f, 30);
        }
        Dusk.making = -1;
        // demons that are alight
        for (StrayDemon d : WaterFx.DEMONS) {
            if (!d.alight() || d.isRemoved()) continue;
            double w = d.getBbWidth() * .52, h = d.getBbHeight();
            for (int k = 0; k < 2; k++) {
                double a = R.nextDouble() * 6.28;
                lick(d.getX() + Math.cos(a) * w, d.getY() + .1 + R.nextDouble() * h * .78, d.getZ() + Math.sin(a) * w, d.getDeltaMovement().x * .5, .03, d.getDeltaMovement().z * .5, .30f + R.nextFloat() * .28f, 9 + R.nextInt(6));
            }
            if (d.tickCount % 3 == 0) ember(d.getRandomX(.5), d.getY() + h * .7, d.getRandomZ(.5), 0, .06, 0);
        }
    }

    private static Vec3 place(Tiger q, double age) {
        Vec3 f = Vec3.directionFromRotation(0, q.yaw);
        double d = FlameForms.tiger(age), w = FlameForms.across(age), leap = Math.sin(Mth.clamp((age - 2) / 11, 0, 1) * Math.PI) * 1.35;
        return new Vec3(q.from.x + f.x * d - f.z * w, q.y + leap, q.from.z + f.z * d + f.x * w);
    }

    // ---------------------------------------------------------------- drawing
    private static final Vector3f SIDE = new Vector3f(), UP = new Vector3f();

    static void ground(VertexConsumer vc, Vec3 cam, float pt, boolean dark) {
        double now = WaterFx.time - 1 + pt;
        for (Burn b : BURNS) {
            float age = (float) (now - b.start), x = (float) (b.x - cam.x), z = (float) (b.z - cam.z);
            if (b.dark >= 0 != dark || age < 0 || x * x + z * z > 48 * 48 || !WaterFx.seen(b.x, b.y[4], b.z, b.r, 1)) continue;
            float open = Mth.clamp(age / 4f, .3f, 1), soot = Mth.clamp((b.life - age) / 40f, 0, 1), hot = (b.fire < 3 ? 0 : Mth.clamp(1.15f - age / b.fire, 0, 1)) * (.82f + .18f * Mth.sin((float) now * .5f + b.turn * 3));
            for (int pass = 0; pass < 2; pass++) {
                float u = pass == 0 ? .5f : 0, a = pass == 0 ? soot * .85f : hot, lift = .016f + pass * .008f;
                if (a < .02f) continue;
                for (int k = 0; k < 4; k++) {
                    float t = b.turn + k * Mth.HALF_PI;
                    WaterFx.vertex(vc, x + Mth.cos(t) * b.r * open, (float) (Mth.lerp(open, b.y[4], b.y[k]) - cam.y) + lift, z + Mth.sin(t) * b.r * open, 1, 1, 1, a, u + (k == 1 || k == 2 ? .5f : 0), k >= 2 ? 1 : 0);
                }
            }
        }
    }

    static void loose(VertexConsumer vc, Vec3 cam, Quaternionf eye, float pt, boolean dark) {
        SIDE.set(-1, 0, 0).rotate(eye);
        UP.set(0, 1, 0).rotate(eye).lerp(new Vector3f(0, 1, 0), .6f).normalize();
        float back = 1 - pt;
        for (int i = 0; i < C.length; i += F) {
            double life = C[i + 7] - pt;
            if (life <= 0 || C[i + 10] >= 0 != dark) continue;
            float k = (float) (life / C[i + 8]), x = (float) (C[i] - C[i + 3] * back - cam.x), y = (float) (C[i + 1] - C[i + 4] * back - cam.y), z = (float) (C[i + 2] - C[i + 5] * back - cam.z);
            if (x * x + y * y + z * z > 48 * 48) continue;
            float a = Math.min(1, k * 3.5f) * .94f * WaterFx.clear(x, y + (float) C[i + 6] * .5f, z);
            if (a < .02f) continue;
            int shape = (int) C[i + 9], col = Math.min(3, (int) ((1 - k) * 4));
            float grow = k > .8f ? .55f + (1 - k) * 2.25f : 1, s = (float) C[i + 6] * .5f * grow, h = (float) C[i + 6] * grow;
            float u0 = col * .25f, u1 = u0 + .25f, v0 = (shape & 1) * .5f, v1 = v0 + .5f;
            if ((shape & 2) != 0) { float q = u0; u0 = u1; u1 = q; }
            float lx = Mth.clamp((float) -C[i + 3] * 5.5f, -.8f, .8f) * h + Mth.sin((float) life * .5f + shape * 2) * .10f * h, lz = Mth.clamp((float) -C[i + 5] * 5.5f, -.8f, .8f) * h;
            WaterFx.vertex(vc, x + SIDE.x * s, y + SIDE.y * s, z + SIDE.z * s, 1, 1, 1, a, u0, v1);
            WaterFx.vertex(vc, x - SIDE.x * s, y - SIDE.y * s, z - SIDE.z * s, 1, 1, 1, a, u1, v1);
            WaterFx.vertex(vc, x - SIDE.x * s + UP.x * h + lx, y - SIDE.y * s + UP.y * h, z - SIDE.z * s + UP.z * h + lz, 1, 1, 1, a, u1, v0);
            WaterFx.vertex(vc, x + SIDE.x * s + UP.x * h + lx, y + SIDE.y * s + UP.y * h, z + SIDE.z * s + UP.z * h + lz, 1, 1, 1, a, u0, v0);
        }
    }

    static void bodies(VertexConsumer vc, Vec3 cam, float pt, boolean dark) {
        MistFx.crescents(vc, CUTS, cam, pt, 1, .05f, dark);
        for (Coil c : COILS) if (c.dark >= 0 == dark) coil(vc, c, cam, pt);
        for (Tiger q : TIGERS) if (q.dark >= 0 == dark) mane(vc, q, cam, pt);
    }

    /** Two bands of fire wound round the line he took. */
    private static void coil(VertexConsumer vc, Coil c, Vec3 cam, float pt) {
        double now = WaterFx.time - 1 + pt;
        float gone = c.stop < 0 ? 0 : Mth.clamp((float) (now - c.stop) / 15f, 0, 1), al = (1 - gone * gone), len = c.len + 2.6f;
        int n = Math.min(64, (int) (len * 6) + 2);
        Vec3 o = c.from.add(0, 1.15, 0).subtract(cam);
        float sx = (float) -c.dir.z, sz = (float) c.dir.x;
        for (int band = 0; band < 2; band++) {
            float[] was = null;
            for (int i = 0; i <= n; i++) {
                float s = len * i / n, taper = Mth.sin(Mth.clamp(s / len, .02f, .98f) * Mth.PI) * .35f + .65f, a = s * 1.25f + band * Mth.PI - (float) (now - c.start) * .42f, r = (1.0f + gone * .9f) * taper, w = r + .85f * taper;
                float ca = Mth.cos(a), sa = Mth.sin(a), px = (float) (o.x + c.dir.x * s), pz = (float) (o.z + c.dir.z * s), py = (float) o.y, lean = .28f;
                float[] cur = {px + sx * ca * r, py + sa * r, pz + sz * ca * r, px + sx * ca * w - (float) c.dir.x * lean, py + sa * w, pz + sz * ca * w - (float) c.dir.z * lean, s * .19f - (float) now * .06f};
                if (was != null) {
                    put(vc, was[0], was[1], was[2], al, was[6], .04f); put(vc, cur[0], cur[1], cur[2], al, cur[6], .04f);
                    put(vc, cur[3], cur[4], cur[5], al, cur[6], .98f); put(vc, was[3], was[4], was[5], al, was[6], .98f);
                }
                was = cur;
            }
        }
    }

    private static void put(VertexConsumer vc, float x, float y, float z, float a, float u, float v) { WaterFx.vertex(vc, x, y, z, 1, 1, 1, a * WaterFx.clear(x, y, z), u, v); }

    // ---- the tiger: blocks, like every animal here. x forward, y up, z to its right; feet at 0.
    private static final int HIDE = 0xF0701E, BACK = 0xD8461A, PALE = 0xFFCB5C, DARK = 0x3A1012, HOT = 0xFFF0B8, MAW = 0x7A1016;
    private static final float[][] TRUNK = {{-1.05f, .72f, -.34f, .55f, 1.32f, .34f, HIDE}, {.35f, .68f, -.40f, .95f, 1.42f, .40f, HIDE}, {-1.0f, .66f, -.26f, .85f, .76f, .26f, PALE}, {-1.02f, 1.30f, -.22f, .92f, 1.40f, .22f, BACK},
            // stripes
            {-.88f, 1.10f, -.352f, -.74f, 1.412f, .352f, DARK}, {-.85f, .82f, -.352f, -.79f, 1.10f, .352f, DARK}, {-.54f, 1.16f, -.352f, -.42f, 1.412f, .352f, DARK}, {-.50f, .92f, -.352f, -.45f, 1.16f, .352f, DARK}, {-.20f, 1.08f, -.352f, -.06f, 1.412f, .352f, DARK}, {-.16f, .80f, -.352f, -.10f, 1.08f, .352f, DARK},
            {.14f, 1.14f, -.352f, .25f, 1.412f, .352f, DARK}, {.17f, .92f, -.352f, .22f, 1.14f, .352f, DARK}, {.52f, 1.12f, -.412f, .66f, 1.432f, .412f, DARK}, {.56f, .84f, -.412f, .62f, 1.12f, .412f, DARK}, {.80f, 1.16f, -.412f, .89f, 1.432f, .412f, DARK}};
    private static final float[][] HEAD = {{0, -.26f, -.33f, .56f, .34f, .33f, HIDE}, {.50f, -.22f, -.20f, .84f, .04f, .20f, PALE}, {.80f, -.06f, -.09f, .87f, .05f, .09f, DARK}, {-.06f, -.30f, -.40f, .14f, .30f, .40f, PALE}, {.02f, .30f, -.34f, .14f, .52f, -.14f, HIDE}, {.02f, .30f, .14f, .14f, .52f, .34f, HIDE},
            {.545f, .06f, -.25f, .575f, .16f, -.10f, HOT}, {.545f, .06f, .10f, .575f, .16f, .25f, HOT}, {.545f, .20f, -.04f, .57f, .345f, .04f, DARK}, {.545f, .22f, -.20f, .57f, .345f, -.13f, DARK}, {.545f, .22f, .13f, .57f, .345f, .20f, DARK}, {.20f, -.10f, -.336f, .30f, .20f, .336f, DARK},
            {.70f, -.34f, -.17f, .77f, -.20f, -.10f, HOT}, {.70f, -.34f, .10f, .77f, -.20f, .17f, HOT}};
    private static final float[][] JAW = {{0, -.12f, -.18f, .40f, .0f, .18f, PALE}, {.02f, -.01f, -.14f, .36f, .02f, .14f, MAW}, {.30f, .0f, -.14f, .36f, .11f, -.08f, HOT}, {.30f, .0f, .08f, .36f, .11f, .14f, HOT}};
    private static final float[][] THIGH = {{-.15f, -.44f, -.13f, .17f, .16f, .13f, HIDE}, {-.155f, -.26f, -.135f, .175f, -.16f, .135f, DARK}}, SHANK = {{-.10f, -.40f, -.10f, .12f, .04f, .10f, HIDE}, {-.12f, -.46f, -.13f, .22f, -.34f, .13f, PALE}}, TAIL = {{-.38f, -.06f, -.06f, 0, .06f, .06f, HIDE}, {-.22f, -.065f, -.065f, -.12f, .065f, .065f, DARK}};

    static void tigers(VertexConsumer vc, Vec3 cam, float pt, boolean dark) {
        for (Tiger q : TIGERS) {
            if (q.dark >= 0 != dark) continue;
            float age = (float) (WaterFx.time - 1 + pt - q.start), al = al(age);
            if (al <= 0) continue;
            Matrix4f m = stand(q, age, cam);
            float run = age * .95f, open = Mth.clamp((age - 5) / 4f, .25f, 1);
            part(vc, TRUNK, m, al);
            Matrix4f neck = new Matrix4f(m).translate(.92f, 1.22f, 0).rotateZ(.10f + .10f * Mth.sin(run + 1));
            part(vc, HEAD, neck, al);
            part(vc, JAW, new Matrix4f(neck).translate(.44f, -.22f, 0).rotateZ(-.62f * open), al);
            for (int leg = 0; leg < 4; leg++) {
                boolean front = leg < 2;
                float ph = run + (front ? 0 : 2.5f) + (leg % 2) * .5f, swing = Mth.sin(ph) * .85f;
                Matrix4f hip = new Matrix4f(m).translate(front ? .68f : -.78f, .86f, (leg % 2 == 0 ? -1 : 1) * .25f).rotateZ(swing);
                part(vc, THIGH, hip, al);
                part(vc, SHANK, hip.translate(0, -.42f, 0).rotateZ(front ? -.25f - .5f * Math.max(0, -Mth.cos(ph)) : .35f - .6f * Math.max(0, Mth.cos(ph))), al);
            }
            Matrix4f tail = new Matrix4f(m).translate(-1.02f, 1.24f, 0);
            for (int k = 0; k < 4; k++) { tail.rotateZ(-.30f + .16f * Mth.sin(run - k)).rotateY(.12f * Mth.sin(run * .7f + k)); part(vc, TAIL, tail, al); tail.translate(-.36f, 0, 0); }
        }
    }

    private static float al(float age) { return age < 0 ? 0 : Mth.clamp(age / 2.5f, 0, 1) * Mth.clamp((TIGER_LIFE + 1 - age) / 3f, 0, 1); }

    private static Matrix4f stand(Tiger q, float age, Vec3 cam) {
        Vec3 at = place(q, age).subtract(cam);
        float size = 1.12f * (.45f + .55f * Mth.clamp(age / 4f, 0, 1)), pitch = .10f * Mth.sin(age * .95f + .8f) + (age > 2 ? .42f * Mth.cos(Math.min(1, (age - 2) / 11) * Mth.PI) : 0);
        // +x is ahead: a quarter turn from Minecraft's yaw
        return new Matrix4f().translate((float) at.x, (float) at.y, (float) at.z).rotateY(-(q.yaw - (age < 9.4f ? 23 : 23 * Math.max(0, 1 - (age - 9.4f) / 2)) + 90) * Mth.DEG_TO_RAD).scale(size).translate(0, .8f, 0).rotateZ(pitch).translate(0, -.8f, 0);
    }

    private static final Vector3f[] P = new Vector3f[8];
    static { for (int i = 0; i < 8; i++) P[i] = new Vector3f(); }
    /** corners by bit x=1 y=2 z=4, and how bright each side is */
    private static final int[][] FACE = {{2, 6, 7, 3}, {0, 1, 5, 4}, {0, 2, 3, 1}, {5, 7, 6, 4}, {4, 6, 2, 0}, {1, 3, 7, 5}};
    private static final float[] LIT = {1f, .62f, .84f, .84f, .74f, .92f};

    private static void part(VertexConsumer vc, float[][] boxes, Matrix4f m, float al) {
        for (float[] b : boxes) {
            for (int i = 0; i < 8; i++) m.transformPosition(P[i].set((i & 1) == 0 ? b[0] : b[3], (i & 2) == 0 ? b[1] : b[4], (i & 4) == 0 ? b[2] : b[5]));
            int c = (int) b[6], tile = c == HIDE || c == BACK ? 0 : c == PALE ? 1 : c == DARK ? 2 : 3;
            if (tile < 3) c = 0xFFFFFF;
            float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, bl = (c & 255) / 255f;
            float a = al * WaterFx.clear(P[0].x, P[0].y, P[0].z);
            if (a < .02f) continue;
            for (int f = 0; f < 6; f++) {
                float l = tile == 3 ? 1 : .25f + .75f * LIT[f];
                Vector3f p = P[FACE[f][0]], q = P[FACE[f][1]], s = P[FACE[f][2]], t = P[FACE[f][3]];
                // the hide is laid on at 20 pixels to the block, a different patch for each box
                float w = Math.min(.24f, p.distance(q) * .156f), h = Math.min(.98f, q.distance(s) * .62f), u = tile * .25f + .004f + Math.min(.24f - w, (b[0] + 2) * .037f % .1f), v = Math.min(.98f - h, (b[1] + 1) * .13f % .3f);
                WaterFx.vertex(vc, p.x, p.y, p.z, r * l, g * l, bl * l, a, u, v);
                WaterFx.vertex(vc, q.x, q.y, q.z, r * l, g * l, bl * l, a, u + w, v);
                WaterFx.vertex(vc, s.x, s.y, s.z, r * l, g * l, bl * l, a, u + w, v + h);
                WaterFx.vertex(vc, t.x, t.y, t.z, r * l, g * l, bl * l, a, u, v + h);
            }
        }
    }

    /** Fire standing up along its neck and spine, and streaming off its flanks. */
    private static void mane(VertexConsumer vc, Tiger q, Vec3 cam, float pt) {
        float age = (float) (WaterFx.time - 1 + pt - q.start), al = al(age);
        if (al <= 0) return;
        Matrix4f m = stand(q, age, cam);
        Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f(), d = new Vector3f();
        for (int row = 0; row < 3; row++) {
            float side = (row - 1) * .24f, tilt = (row - 1) * .30f, high = row == 1 ? .85f : .6f;
            for (int k = 0; k < 6; k++) {
                float x0 = -1.0f + k * .36f, x1 = x0 + .36f, u0 = k * .14f + row * .3f + age * .09f, u1 = u0 + .14f, h0 = high * (.55f + .45f * k / 6f), h1 = high * (.55f + .45f * (k + 1) / 6f);
                m.transformPosition(a.set(x0, 1.30f, side)); m.transformPosition(b.set(x1, 1.30f, side)); m.transformPosition(c.set(x1 - .30f, 1.30f + h1, side + tilt)); m.transformPosition(d.set(x0 - .30f, 1.30f + h0, side + tilt));
                put(vc, a.x, a.y, a.z, al, u0, .30f); put(vc, b.x, b.y, b.z, al, u1, .30f); put(vc, c.x, c.y, c.z, al, u1, .99f); put(vc, d.x, d.y, d.z, al, u0, .99f);
            }
        }
    }

    private FlameFx() {}
}
