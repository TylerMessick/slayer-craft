package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.ThunderForms;
import com.messickmedia.slayercraft.client.ClientState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/**
 * Lightning. Every bolt is a solid, crooked bar with a white core inside a gold one, bent anew every other tick until it goes out; what runs along the ground
 * keeps to the ground and stays a little longer. Nothing here ever whitens the screen: the light is in the bolts, not in front of the eye.
 */
public final class ThunderFx {
    static final RenderType SHEET = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/thunder.png"), false);
    static final RenderType SHEET_DARK = Dusk.type("thunder");
    static final int[] GOLDS = {0xFFB92A, 0xFFD85A, 0xFFF0A8, 0xFFFFF0};
    private static final RandomSource R = RandomSource.create();
    private static final int MOST = 96;

    /** One bolt and its forks. Points are kept relative to a, so floats stay exact far from the origin. */
    private static final class Bolt {
        Vec3 a, b;
        float width, jag;
        double start;
        int life, forks;
        boolean ground;
        /** Each path: x y z per point. The first is the bolt itself. */
        float[][] paths;
        final int dark = Dusk.making;
    }

    private static final ArrayList<Bolt> BOLTS = new ArrayList<>();
    private static final ArrayList<MistFx.Crescent> CUTS = new ArrayList<>();

    private static double g(double s) { return R.nextGaussian() * s; }

    // ---------------------------------------------------------------- making them
    static void bolt(Vec3 a, Vec3 b, float width, float jag, int forks, int life) { add(a, b, width, jag, forks, life, false); }

    private static void add(Vec3 a, Vec3 b, float width, float jag, int forks, int life, boolean ground) {
        if (BOLTS.size() >= MOST) BOLTS.removeFirst();
        Bolt q = new Bolt();
        q.a = a; q.b = b; q.width = width; q.jag = jag; q.forks = forks; q.life = life; q.start = WaterFx.time; q.ground = ground;
        bend(q);
        BOLTS.add(q);
    }

    /** Light running along the floor, up and down with it. */
    static void crack(double x, double y, double z, double dx, double dz, double len, float width, int life) { add(new Vec3(x, y, z), new Vec3(x + dx * len, y, z + dz * len), width, .20f, 2, life, true); }

    private static void bend(Bolt q) {
        Vec3 d = q.b.subtract(q.a);
        double len = d.length();
        int n = Mth.clamp((int) (len / .55), 3, 22);
        q.paths = new float[1 + q.forks][];
        q.paths[0] = path(q, Vec3.ZERO, d, n, q.jag * (float) Math.min(1.4, .5 + len * .12));
        for (int k = 0; k < q.forks; k++) {
            // a fork leaves the bolt somewhere along it and goes more or less the same way
            int at = 1 + R.nextInt(Math.max(1, n - 1));
            Vec3 o = new Vec3(q.paths[0][at * 3], q.paths[0][at * 3 + 1], q.paths[0][at * 3 + 2]);
            double l = len * (.18 + R.nextDouble() * .22);
            Vec3 to = o.add(d.normalize().scale(l * .9)).add(g(l * .34), q.ground ? 0 : g(l * .28), g(l * .34));
            q.paths[k + 1] = path(q, o, to, Mth.clamp((int) (l / .4), 2, 6), q.jag * .7f);
        }
    }

    private static float[] path(Bolt q, Vec3 a, Vec3 b, int n, float jag) {
        float[] p = new float[(n + 1) * 3];
        Vec3 d = b.subtract(a);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, s = jag * Math.min(1, Math.min(i, n - i) * .8) * (i % 2 == 0 ? 1 : -1);
            double x = a.x + d.x * t + s * (.35 + R.nextDouble() * .75) * (d.x * d.x > d.z * d.z && !q.ground ? .5 : 1), z = a.z + d.z * t + g(jag * .55) * Math.min(1, Math.min(i, n - i));
            p[i * 3] = (float) x;
            p[i * 3 + 2] = (float) z;
            p[i * 3 + 1] = q.ground ? floor(q, x, z) : (float) (a.y + d.y * t + (Math.abs(d.y) > d.horizontalDistance() ? 0 : g(jag * .6) * Math.min(1, Math.min(i, n - i))));
        }
        return p;
    }

    private static float floor(Bolt q, double x, double z) {
        float y = (float) (WaterFx.ground(q.a.x + x, q.a.y, q.a.z + z) - q.a.y);
        return (Math.abs(y) > 1.6f ? 0 : y) + .05f;
    }

    static void spark(double x, double y, double z, double vx, double vy, double vz) { WaterFx.cube(x, y, z, vx + g(.05), vy + g(.05) + .02, vz + g(.05), .016f + R.nextFloat() * .022f, 1 + R.nextInt(3), .012f, 6 + R.nextInt(8), GOLDS[R.nextInt(4)], true); }

    private static void sparks(Vec3 at, int n, double v) { for (int i = 0; i < n; i++) spark(at.x + g(.1), at.y + g(.1), at.z + g(.1), g(v), Math.abs(g(v)), g(v)); }

    private static void cut(Vec3 at, float yaw, float pitch, float roll, float rad, float width, int life, double fly) { CUTS.add(MistFx.shape(at, yaw, pitch, roll, rad, width, life, fly)); }

    /** Out of the sky, or from under the roof when there is one. */
    private static void fall(Vec3 at, float width, int forks, int life) {
        var l = Minecraft.getInstance().level;
        Vec3 from = at.add(g(1.6), 12 + R.nextDouble() * 4, g(1.6)), low = at.add(0, .6, 0);
        if (l != null && Minecraft.getInstance().player != null) {
            var hit = l.clip(new ClipContext(low, from, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
            if (hit.getType() != HitResult.Type.MISS) from = hit.getLocation();
        }
        bolt(from, at, width, .46f, forks, life);
    }

    /** Where it lands: spokes of light over the ground, a burnt mark, a low ring. */
    private static void land(Vec3 at, float r, int spokes) {
        double turn = R.nextDouble() * 6.28;
        for (int k = 0; k < spokes; k++) {
            double a = turn + k * Math.PI * 2 / spokes + g(.2);
            crack(at.x, at.y, at.z, Math.cos(a), Math.sin(a), r * (.7 + R.nextDouble() * .6), .05f, 11 + R.nextInt(6));
        }
        FlameFx.scorch(at.x, at.y, at.z, r * .55f, 2);
        WaterFx.ring(at.x, at.y, at.z, .2f, r * 1.25f, .06f, 9, 0xFFC02C, false);
        sparks(at.add(0, .15, 0), 7, .16);
    }

    // ---------------------------------------------------------------- one-shot events
    static void hit(Vec3 at) {
        sparks(at, 9, .17);
        for (int i = 0; i < 2; i++) bolt(at.add(g(.15), g(.2), g(.15)), at.add(g(.75), g(.6), g(.75)), .030f, .16f, 0, 5);
    }

    static void leap(Vec3 from, LivingEntity to) {
        if (to == null) return;
        Vec3 at = to.position().add(0, to.getBbHeight() * .6, 0);
        bolt(from, at, .055f, .30f, 2, 7);
        bolt(from, at, .026f, .42f, 0, 6);
        sparks(at, 8, .14);
    }

    static void strike(LivingEntity by, Vec3 at, int how) {
        if (how == 0 && by != null) {
            Vec3 f = Vec3.directionFromRotation(0, by.getYRot()), o = by.position().add(f.scale(1.4)), d = at.subtract(o).multiply(1, 0, 1);
            double len = d.length();
            if (len > .5) for (int i = 0; i < 2; i++) add(o, new Vec3(at.x, o.y, at.z), .060f - i * .026f, .30f, 3 - i, 9, true);
        }
        fall(at, .072f, 3, 8);
        fall(at, .032f, 1, 6);
        land(at, 1.5f, 5);
    }

    // ---------------------------------------------------------------- what each form adds around the blade
    static void begin(LivingEntity e, Form f) {
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.5)).subtract(0, .14, 0);
        for (int i = 0; i < 5; i++) WaterFx.cube(m.x + g(.04), m.y + g(.03), m.z + g(.04), e.getLookAngle().x * .06, .008, e.getLookAngle().z * .06, .035f, 1, -.0006f, 14 + R.nextInt(8), GOLDS[3], false);
    }

    /** Small lightning over the body and into the ground by his feet. */
    private static void crawl(LivingEntity e, double r) {
        double a = R.nextDouble() * 6.28, h = .3 + R.nextDouble() * 1.2, c = a + g(.9);
        bolt(new Vec3(e.getX() + Math.cos(a) * .34, e.getY() + h, e.getZ() + Math.sin(a) * .34), new Vec3(e.getX() + Math.cos(c) * r, WaterFx.ground(e.getX() + Math.cos(c) * r, e.getY(), e.getZ() + Math.sin(c) * r) + .03, e.getZ() + Math.sin(c) * r), .022f, .13f, 0, 4);
    }

    /** The line he has just taken, lit up. */
    private static void streak(LivingEntity e, float width, int life) {
        Vec3 was = new Vec3(e.xo, e.yo + 1.0, e.zo), now = e.position().add(0, 1.0, 0);
        if (was.distanceToSqr(now) < .09) return;
        bolt(was, now, width, .22f, 2, life);
        bolt(was.add(0, g(.35), 0), now.add(0, g(.35), 0), width * .45f, .34f, 1, life - 2);
        Vec3 d = now.subtract(was).multiply(1, 0, 1);
        double l = d.length();
        if (l > .3) crack(e.xo, e.yo, e.zo, d.x / l, d.z / l, l, .045f, life + 6);
    }

    static void beat(LivingEntity e, Form f, int t, int step) {
        boolean me = e == Minecraft.getInstance().player;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        float yaw = e.getYRot();
        Vec3 fwd = Vec3.directionFromRotation(0, yaw), chest = e.position().add(0, 1.15, 0);
        switch (f) {
            case THUNDERCLAP -> {
                int go = step > 0 ? 3 : 9;
                if (t < go && step == 0) {
                    // drawn in to the hilt, faster and faster
                    if (t >= 2) crawl(e, .7 + R.nextDouble() * .5);
                    if (t >= 5) crawl(e, 1.0);
                    for (int i = 0; i < t / 2; i++) { double a = R.nextDouble() * 6.28, r = 1.2; spark(x + Math.cos(a) * r, y + .2 + R.nextDouble() * 1.2, z + Math.sin(a) * r, -Math.cos(a) * .14, 0, -Math.sin(a) * .14); }
                    if (t == 4 || t == 7) WaterFx.ring(x, y, z, 1.8f, .4f, .04f, 7, 0xFFC02C, false);
                    if (me) ClientState.shake(t * .012f);
                }
                if (t == go) {
                    Ghosts.leave(e, 11, .8f, true);
                    land(new Vec3(e.xo, e.yo, e.zo), 1.7f, step > 0 ? 4 : 7);
                    if (step == 0) WaterFx.ring(e.xo, e.yo, e.zo, .4f, 4.0f, .16f, 10, 0xFFC83A, false);
                    if (me) ClientState.shake(step > 0 ? .34f : .6f);
                }
                if (t >= go && t <= go + 3) {
                    streak(e, step > 0 ? .056f : .070f, 9);
                    if (t > go) Ghosts.leave(e, 9, .62f, true);
                }
                if (t == go + 1) cut(chest.add(fwd.scale(.2)), yaw, 0, step % 2 == 0 ? 6 : -10, 3.0f, .72f, 7, .10);
                if (t == go + 3) sparks(chest, 14, .20);
            }
            case RICE_SPIRIT -> {
                int k = t == 7 ? 0 : t == 9 ? 1 : t == 10 ? 2 : t == 12 ? 3 : t == 13 ? 4 : -1;
                if (t >= 2 && t < 7) crawl(e, .8);
                if (k >= 0) {
                    float turn = yaw + new float[]{0, 72, -100, 150, -30}[k];
                    cut(chest, turn, 0, new float[]{24, -30, 8, -14, 40}[k], 2.9f, .62f, 7, .03);
                    // each cut is also a bolt laid across its own arc
                    Vec3 a = chest.add(Vec3.directionFromRotation(0, turn - 62).scale(3.4)), b = chest.add(Vec3.directionFromRotation(0, turn + 62).scale(3.4));
                    Vec3 mid = chest.add(Vec3.directionFromRotation(0, turn).scale(3.9)).add(0, g(.5), 0);
                    bolt(a.add(0, g(.6), 0), mid, .050f, .26f, 1, 6);
                    bolt(mid, b.add(0, g(.6), 0), .050f, .26f, 1, 6);
                    if (me) ClientState.shake(.17f);
                }
                if (t == 13) { land(e.position(), 3.0f, 8); WaterFx.ring(x, y, z, .5f, 4.4f, .10f, 11, 0xFFC83A, false); }
            }
            case THUNDER_SWARM -> {
                if (t >= 3 && t <= 29) {
                    streak(e, .055f, 7);
                    if (t % 3 == 0) Ghosts.leave(e, 10, .6f, true);
                    if (t % 3 == 1 && t > 5) { cut(chest.add(fwd.scale(.5)), yaw, 0, t % 2 == 0 ? 26 : -24, 2.3f, .56f, 6, .05); if (me) ClientState.shake(.13f); }
                    if (t % 4 == 0) crawl(e, 1.1);
                }
                if (t == 30) {
                    cut(chest.add(fwd.scale(.3)), yaw, 0, 16, 3.2f, .95f, 10, .10);
                    Vec3 hit = e.position().add(fwd.scale(2.2));
                    fall(hit, .085f, 4, 9);
                    fall(hit, .034f, 2, 7);
                    land(hit, 2.4f, 8);
                    if (me) ClientState.shake(.6f);
                }
            }
            case DISTANT_THUNDER -> {
                // it comes down to the point of the raised blade
                if (t >= 3 && t <= 10) {
                    Vec3 tip = e.position().add(0, 2.9, 0);
                    if (t % 2 == 1) bolt(tip.add(g(1.5), 1.2 + R.nextDouble() * 1.4, g(1.5)), tip, .030f, .20f, 1, 4);
                    crawl(e, .9);
                    if (t == 9) fall(tip, .07f, 3, 6);
                    if (me) ClientState.shake(t * .008f);
                }
                if (t == 11) {
                    cut(chest.add(fwd.scale(.2)), yaw, 4, 90, 2.6f, .75f, 8, .08);
                    land(e.position().add(fwd.scale(1.5)), 1.8f, 6);
                    if (me) ClientState.shake(.45f);
                }
                if (t > 11 && t < 23 && t % 2 == 0) crawl(e, 1.2);
            }
            case HEAT_LIGHTNING -> {
                if (t >= 3 && t < 8) crawl(e, .8);
                Vec3 at = e.position().add(fwd.scale(1.7));
                if (t == 8) {
                    cut(chest.add(fwd.scale(.15)).add(0, .3, 0), yaw, -14, 88, 2.9f, .85f, 10, .05);
                    land(new Vec3(at.x, y, at.z), 1.8f, 7);
                    // the ground sends one up
                    Vec3 low = new Vec3(at.x, WaterFx.ground(at.x, y, at.z), at.z);
                    bolt(low, low.add(g(.8), 9, g(.8)), .080f, .44f, 4, 9);
                    bolt(low, low.add(g(1.4), 7, g(1.4)), .034f, .50f, 2, 8);
                    if (me) ClientState.shake(.5f);
                }
                if (t >= 9 && t <= 12) { double a = t * 1.9; bolt(new Vec3(at.x + Math.cos(a) * .7, y + (t - 9) * .7, at.z + Math.sin(a) * .7), new Vec3(at.x - Math.cos(a) * .6, y + 1.2 + (t - 9) * .9, at.z - Math.sin(a) * .6), .036f, .20f, 1, 5); }
            }
            case RUMBLE_AND_FLASH -> {
                if (t <= 13) {
                    // it gathers under him: the circle closes, the light climbs
                    crawl(e, 1.8 - t * .07);
                    if (t > 5) crawl(e, 1.4);
                    double a = t * .8;
                    if (t % 2 == 0) for (int k = 0; k < 2; k++) { double b = a + k * Math.PI, r = 3.6 - t * .17; crack(x + Math.cos(b) * r, y, z + Math.sin(b) * r, -Math.cos(b), -Math.sin(b), r * .8, .045f, 8); }
                    for (int i = 0; i < 1 + t / 4; i++) spark(x + g(.8), y + .1, z + g(.8), 0, .13, 0);
                    if (t == 5 || t == 10) WaterFx.ring(x, y, z, 3.4f, .6f, .07f, 9, 0xFFC02C, false);
                    if (me) ClientState.shake(t * .009f);
                }
                if (t == 15) { land(e.position(), 2.6f, 8); Ghosts.leave(e, 14, .8f, true); if (me) ClientState.shake(.4f); }
                if (t >= 16 && t <= 30) {
                    // scattered: out of him to the ground on every side
                    for (int k = 0; k < (t % 2 == 0 ? 2 : 1); k++) {
                        double a = R.nextDouble() * 6.28, r = 2.4 + R.nextDouble() * 3.2, gx = x + Math.cos(a) * r, gz = z + Math.sin(a) * r;
                        bolt(chest.add(Math.cos(a) * .5, 0, Math.sin(a) * .5), new Vec3(gx, WaterFx.ground(gx, y - 1.6, gz), gz), .046f, .36f, 2, 6);
                    }
                    if (t % 5 == 3) { cut(chest, yaw + t * 63, 0, t % 2 == 0 ? 30 : -26, 2.8f, .66f, 7, .04); if (me) ClientState.shake(.18f); }
                }
                if (t == 34) {
                    for (int i = 0; i < 3; i++) fall(e.position().add(g(.35), 0, g(.35)), .105f - i * .028f, 4 - i, 12);
                    land(e.position(), 4.2f, 12);
                    WaterFx.ring(x, y, z, .6f, 6.0f, .30f, 14, 0xFFC83A, false);
                    sparks(e.position().add(0, .4, 0), 34, .30);
                    if (me) ClientState.shake(1f);
                }
                for (int i = 0; i < ThunderForms.RINGS.length; i++) if (t == 36 + i * 3) {
                    int n = 5 + i * 3;
                    double turn = R.nextDouble() * 6.28;
                    for (int k = 0; k < n; k++) {
                        double a = turn + k * Math.PI * 2 / n, r = ThunderForms.RINGS[i] + g(.3), gx = x + Math.cos(a) * r, gz = z + Math.sin(a) * r;
                        Vec3 at = new Vec3(gx, WaterFx.ground(gx, y, gz), gz);
                        fall(at, .052f, 2, 8);
                        if (k % 2 == 0) land(at, 1.2f, 3); else sparks(at, 4, .16);
                    }
                    WaterFx.ring(x, y, z, (float) ThunderForms.RINGS[i] - 1.6f, (float) ThunderForms.RINGS[i] + 1.2f, .22f, 9, 0xFFC02C, false);
                    if (me) ClientState.shake(.6f - i * .12f);
                }
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- ticking
    static void clear() {
        BOLTS.clear();
        CUTS.clear();
    }

    static boolean any() { return !BOLTS.isEmpty() || !CUTS.isEmpty(); }

    /** For the test scene. */
    public static int alive() { return BOLTS.size(); }

    static void tick() {
        double now = WaterFx.time;
        CUTS.removeIf(c -> now > c.start() + c.life());
        BOLTS.removeIf(q -> now > q.start + q.life);
        for (Bolt q : BOLTS) {
            int age = (int) (now - q.start);
            if (!q.ground && age > 0 && age % 2 == 0 && age < q.life - 1) bend(q);
        }
    }

    // ---------------------------------------------------------------- drawing
    static void cuts(VertexConsumer vc, Vec3 cam, float pt, boolean dark) { MistFx.crescents(vc, CUTS, cam, pt, 1, .0f, dark); }

    static void bolts(VertexConsumer vc, Vec3 cam, float pt) {
        double now = WaterFx.time - 1 + pt;
        // the core first: drawn after the glow it would be hidden inside it
        for (int pass = 1; pass >= 0; pass--) for (Bolt q : BOLTS) {
            float t = (float) (now - q.start) / q.life;
            Dusk.drawing = -1;
            if (t < 0 || t > 1) continue;
            float ox = (float) (q.a.x - cam.x), oy = (float) (q.a.y - cam.y), oz = (float) (q.a.z - cam.z);
            if (ox * ox + oy * oy + oz * oz > 80 * 80) continue;
            Dusk.drawing = q.dark;
            // full at once, a dip, and out
            float al = (t < .25f ? 1 : t < .4f ? .7f : 1 - (t - .4f) / .6f), w = q.width * (1.15f - t * .75f);
            for (int k = 0; k < q.paths.length; k++) {
                float s = w * (k == 0 ? 1 : .5f);
                if (q.ground) flat(vc, q.paths[k], ox, oy + pass * .012f, oz, pass == 0 ? s * 2.5f : s, pass, al);
                else bar(vc, q.paths[k], ox, oy, oz, pass == 0 ? s * 1.9f : s * .72f, pass, al);
            }
        }
        Dusk.drawing = -1;
    }

    private static final float[] GOLD = {1f, .74f, .16f}, CORE = {1f, .985f, .86f};

    /** A square bar through the points, thinner toward its end. */
    private static void bar(VertexConsumer vc, float[] p, float ox, float oy, float oz, float s, int pass, float al) {
        int n = p.length / 3 - 1;
        float[] c = pass == 0 ? GOLD : CORE;
        float a0 = al * (pass == 0 ? .30f : 1f);
        float sx = 0, sz = 0, tx = 0, ty = 0, tz = 0;
        for (int i = 0; i < n; i++) {
            float x0 = ox + p[i * 3], y0 = oy + p[i * 3 + 1], z0 = oz + p[i * 3 + 2], x1 = ox + p[i * 3 + 3], y1 = oy + p[i * 3 + 4], z1 = oz + p[i * 3 + 5];
            float a = a0 * WaterFx.clear((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, h = Mth.sqrt(dx * dx + dz * dz), l = Mth.sqrt(dx * dx + dy * dy + dz * dz) + 1.0e-5f;
            if (i == 0 || h > .02f) { sx = h < 1.0e-4f ? 1 : -dz / h; sz = h < 1.0e-4f ? 0 : dx / h; }
            tx = (dy * sz) / l; ty = (dz * sx - dx * sz) / l; tz = (-dy * sx) / l;
            if (a < .02f) continue;
            float r0 = s * (1 - .45f * i / n), r1 = s * (1 - .45f * (i + 1) / n);
            for (int f = 0; f < 4; f++) {
                float u0 = f == 0 || f == 3 ? 1 : -1, v0 = f < 2 ? 1 : -1, u1 = f == 0 || f == 1 ? -1 : 1, v1 = f == 0 || f == 3 ? 1 : -1;
                float lit = pass == 1 ? 1 : .82f + .06f * f;
                WaterFx.quad(vc, x0 + (sx * u0 + tx * v0) * r0, y0 + ty * v0 * r0, z0 + (sz * u0 + tz * v0) * r0, x0 + (sx * u1 + tx * v1) * r0, y0 + ty * v1 * r0, z0 + (sz * u1 + tz * v1) * r0,
                        x1 + (sx * u1 + tx * v1) * r1, y1 + ty * v1 * r1, z1 + (sz * u1 + tz * v1) * r1, x1 + (sx * u0 + tx * v0) * r1, y1 + ty * v0 * r1, z1 + (sz * u0 + tz * v0) * r1, c[0] * lit, c[1] * lit, c[2] * lit, a);
            }
        }
    }

    private static void flat(VertexConsumer vc, float[] p, float ox, float oy, float oz, float s, int pass, float al) {
        int n = p.length / 3 - 1;
        float[] c = pass == 0 ? GOLD : CORE;
        float a = al * (pass == 0 ? .5f : 1f);
        for (int i = 0; i < n; i++) {
            float x0 = ox + p[i * 3], y0 = oy + p[i * 3 + 1], z0 = oz + p[i * 3 + 2], x1 = ox + p[i * 3 + 3], y1 = oy + p[i * 3 + 4], z1 = oz + p[i * 3 + 5];
            if (Math.abs(y1 - y0) > .6f) continue;                                            // it does not climb walls
            float dx = x1 - x0, dz = z1 - z0, h = Mth.sqrt(dx * dx + dz * dz) + 1.0e-5f, sx = -dz / h, sz = dx / h, r0 = s * (1 - .6f * i / n), r1 = s * (1 - .6f * (i + 1) / n);
            WaterFx.quad(vc, x0 + sx * r0, y0, z0 + sz * r0, x1 + sx * r1, y1, z1 + sz * r1, x1 - sx * r1, y1, z1 - sz * r1, x0 - sx * r0, y0, z0 - sz * r0, c[0], c[1], c[2], a);
        }
    }

    private ThunderFx() {}
}
