package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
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

import java.util.ArrayList;

/**
 * Wings. Butterflies that come off a stab and flutter away, a great pair that opens behind the slayer for the length of a dance, and a centipede that runs the ground behind him.
 * Also what poison looks like from outside: violet beads that leave a sick demon, more the more of it there is, and petals when it wins.
 */
public final class InsectFx {
    static final RenderType GAUZE = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/insect.png"), false), WINGS = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/wings.png"), false);
    static final RenderType GAUZE_DARK = Dusk.type("insect"), WINGS_DARK = Dusk.type("wings");
    static final int[] VIOLETS = {0x5A348C, 0x8A5FC8, 0xBE92E8, 0xECC4F6, 0xFCF4FF}, VENOM = {0x7A3FC0, 0xB06AF0, 0x56BEBE};
    private static final RandomSource R = RandomSource.create();

    private static double g(double s) { return R.nextGaussian() * s; }

    // ---------------------------------------------------------------- butterflies
    private static final int MAX = 110, F = 11;                         // x y z  vx vy vz  size phase  life max
    private static final double[] B = new double[MAX * F];
    private static int next, flying;

    static void butterfly(double x, double y, double z, double vx, double vy, double vz, float size, int life) {
        int i = next * F;
        B[i] = x; B[i + 1] = y; B[i + 2] = z; B[i + 3] = vx; B[i + 4] = vy; B[i + 5] = vz; B[i + 6] = size * (.75 + R.nextDouble() * .5); B[i + 7] = R.nextDouble() * 6.28; B[i + 8] = B[i + 9] = life + R.nextInt(life / 2 + 1);
        B[i + 10] = Dusk.making;
        next = (next + 1) % MAX;
        flying = Math.max(1, flying);
    }

    private static void swarm(Vec3 at, int n, double spread, double speed, float size, int life) { for (int i = 0; i < n; i++) butterfly(at.x + g(spread), at.y + g(spread), at.z + g(spread), g(speed), .02 + Math.abs(g(speed * .6)), g(speed), size, life); }

    static void dust(double x, double y, double z, double vx, double vy, double vz) { WaterFx.cube(x + g(.04), y + g(.04), z + g(.04), vx + g(.012), vy + g(.012), vz + g(.012), .018f + R.nextFloat() * .02f, 1, .0016f, 14 + R.nextInt(14), VIOLETS[1 + R.nextInt(4)], true); }

    // ---------------------------------------------------------------- wings on his back
    /** four: a dragonfly's two long pairs; otherwise a butterfly's. */
    private static final class Pair { LivingEntity owner; double start; int life; float size; boolean four; final int dark = Dusk.making; }

    private static final ArrayList<Pair> PAIRS = new ArrayList<>();

    private static void grow(LivingEntity e, int life, float size, boolean four) {
        Pair p = new Pair();
        p.owner = e; p.start = WaterFx.time; p.life = life; p.size = size; p.four = four;
        PAIRS.add(p);
    }

    // ---------------------------------------------------------------- the centipede: his own way over the ground, with legs
    private static final class Crawl { LivingEntity owner; final ArrayList<Vec3> way = new ArrayList<>(); double start; int run, life; final int dark = Dusk.making; }

    private static final ArrayList<Crawl> CRAWLS = new ArrayList<>();
    private static final int LINK = 26;

    // ---------------------------------------------------------------- one-shot events
    static void hit(Vec3 at, LivingEntity e) {
        swarm(at, 2, .12, .05, .17f, 26);
        for (int i = 0; i < 7; i++) WaterFx.cube(at.x + g(.1), at.y + g(.1), at.z + g(.1), g(.07), g(.05) + .03, g(.07), .03f + R.nextFloat() * .03f, 1, .010f, 14 + R.nextInt(8), VENOM[R.nextInt(3)], true);
    }

    static void wilt(Vec3 at, float scale) {
        Vec3 mid = at.add(0, 1.0 * scale, 0);
        for (int i = 0; i < 26; i++) {
            double a = i * .82, r = .35 + (i % 5) * .12;
            butterfly(at.x + Math.cos(a) * r, at.y + .15 + i * .07 * scale, at.z + Math.sin(a) * r, Math.cos(a) * .03 - Math.sin(a) * .05, .045 + i * .0012, Math.sin(a) * .03 + Math.cos(a) * .05, .24f, 42);
        }
        // wisteria: long, slow petals
        for (int i = 0; i < 46; i++) { double a = R.nextDouble() * 6.28, r = Math.sqrt(R.nextDouble()) * 1.3; WaterFx.cube(at.x + Math.cos(a) * r, at.y + 1.6 * scale + R.nextDouble() * 1.4, at.z + Math.sin(a) * r, g(.008), -.028 - R.nextDouble() * .02, g(.008), .035f, .45f, 0, 44 + R.nextInt(30), VIOLETS[1 + R.nextInt(3)], false); }
        WaterFx.ring(at.x, at.y, at.z, .2f, 2.6f, .06f, 22, 0xB288E0, false);
        WaterFx.burst(mid, 14, .06, VENOM, .05f, -.0008f, 26, true);
    }

    // ---------------------------------------------------------------- what each dance adds around the blade
    static void begin(LivingEntity e, Form f) {
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.5)).subtract(0, .14, 0);
        for (int i = 0; i < 6; i++) WaterFx.cube(m.x + g(.04), m.y + g(.03), m.z + g(.04), e.getLookAngle().x * .05, .010, e.getLookAngle().z * .05, .032f, 1, -.0006f, 16 + R.nextInt(8), VIOLETS[3], false);
    }

    /** A stab: a needle of light with a pale heart, and a puff of dust where it stops. */
    private static void needle(Vec3 from, Vec3 dir, double len, float width, int life) {
        Vec3 mid = from.add(dir.scale(len / 2)), tip = from.add(dir.scale(len));
        WaterFx.line(mid, dir, (float) len / 2, width, life, 0x9A62E0);
        WaterFx.line(mid, dir, (float) len / 2, width * .38f, life, 0xFFF6FF);
        for (int i = 0; i < 4; i++) dust(tip.x, tip.y, tip.z, dir.x * .06 + g(.04), dir.y * .06 + g(.04), dir.z * .06 + g(.04));
    }

    static void beat(LivingEntity e, Form f, int t) {
        boolean me = e == Minecraft.getInstance().player;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        float yaw = e.getYRot();
        Vec3 fwd = Vec3.directionFromRotation(0, yaw), side = new Vec3(-fwd.z, 0, fwd.x), chest = e.position().add(0, 1.2, 0);
        switch (f) {
            case CAPRICE -> {
                if (t == 5) { grow(e, 21, 1.35f, false); WaterFx.ring(x, y, z, .3f, 2.2f, .05f, 12, 0xB288E0, false); swarm(e.position().add(0, .4, 0), 9, .4, .07, .20f, 28); }
                if (t >= 6 && t <= 22 && t % 2 == 0) swarm(chest.add(0, .3, 0), 1, .5, .04, .19f, 30);
                if (t >= 11 && t <= 19 && t % 2 == 1) {
                    int k = (t - 11) / 2;
                    double a = new double[]{-.42, .46, -.06, -.62, .10}[k], down = new double[]{-.55, -.62, -.82, -.50, -.45}[k];
                    needle(chest.add(fwd.scale(.5)), fwd.add(side.scale(a)).add(0, down, 0).normalize(), 3.3, .075f, 6);
                    if (me) ClientState.shake(.10f);
                }
            }
            case TRUE_FLUTTER -> {
                if (t >= 2 && t <= 6) for (int i = 0; i < 3; i++) { double a = R.nextDouble() * 6.28; dust(x + Math.cos(a) * .9, y + .5 + R.nextDouble(), z + Math.sin(a) * .9, -Math.cos(a) * .09, 0, -Math.sin(a) * .09); }
                if (t == 4) grow(e, 13, .95f, true);
                if (t >= 7 && t <= 10) for (int i = 0; i < 2; i++) swarm(chest.subtract(fwd.scale(.5)), 1, .25, .05, .17f, 22);
                if (t == 8) {
                    needle(chest.add(fwd.scale(.3)), fwd, 5.2, .16f, 9);
                    // three rings it has gone through
                    for (int k = 1; k <= 3; k++) hex(chest.add(fwd.scale(.8 + k * 1.15)), side, .50 - k * .10, .028f, 7 + k * 2);
                    WaterFx.ring(x, y, z, .3f, 2.8f, .08f, 10, 0xB288E0, false);
                    if (me) ClientState.shake(.45f);
                }
            }
            case COMPOUND_EYE -> {
                if (t == 4) grow(e, 20, 1.15f, true);
                Vec3 eye = chest.add(fwd.scale(2.7)).add(0, .1, 0);
                if (t == 6) hex(eye, side, 1.15, .030f, 16);
                for (int i = 0; i < 6; i++) if (t == 8 + Math.round(i * 1.6f)) {
                    double a = Math.toRadians(new int[]{0, 120, 240, 60, 180, 300}[i]);
                    Vec3 at = eye.add(side.scale(Math.sin(a) * 1.15)).add(0, Math.cos(a) * 1.15, 0), from = chest.add(fwd.scale(.5));
                    needle(from, at.subtract(from).normalize(), at.distanceTo(from) + .7, .085f, 8);
                    hex(at, side, .40, .036f, 11);                                   // one cell of the eye lights up
                    if (me) ClientState.shake(.10f);
                }
                if (t == 17) {
                    hex(eye, side, 1.45, .055f, 12);
                    for (int i = 0; i < 6; i++) { double a = Math.toRadians(30 + i * 60); hex(eye.add(side.scale(Math.sin(a) * .70)).add(0, Math.cos(a) * .70, 0), side, .40, .020f, 10); }
                    swarm(eye, 8, .5, .08, .20f, 30);
                    if (me) ClientState.shake(.32f);
                }
            }
            case ZIGZAG -> {
                if (t == 3) {
                    Crawl c = new Crawl();
                    c.owner = e; c.start = WaterFx.time; c.run = 27; c.life = 50;
                    CRAWLS.add(c);
                }
                if (t >= 4 && t <= 24) {
                    if ((t - 4) % 3 == 0) { WaterFx.ring(x, y, z, .2f, 1.5f, .10f, 8, 0x8A66B8, false); if (me) ClientState.shake(.16f); }
                    for (int i = 0; i < 2; i++) WaterFx.cube(x + g(.3), y + .05, z + g(.3), g(.05), .07 + R.nextDouble() * .06, g(.05), .05f, 1, .016f, 14, i == 0 ? 0x5A4A5E : 0x7A6A72, false);
                }
                if (t == 28) {
                    Vec3 up = fwd.scale(.84).add(0, .56, 0).normalize();
                    needle(chest.add(fwd.scale(.2)).subtract(0, .4, 0), up, 5.6, .20f, 11);
                    needle(chest.add(fwd.scale(.2)).add(side.scale(.25)).subtract(0, .4, 0), up, 4.4, .06f, 8);
                    needle(chest.add(fwd.scale(.2)).add(side.scale(-.25)).subtract(0, .4, 0), up, 4.4, .06f, 8);
                    WaterFx.ring(x + fwd.x * 1.4, y, z + fwd.z * 1.4, .3f, 3.6f, .20f, 13, 0xB288E0, false);
                    swarm(chest.add(fwd.scale(2.2)).add(0, .7, 0), 12, .4, .10, .21f, 34);
                    if (me) ClientState.shake(.6f);
                }
            }
            default -> { }
        }
    }

    /** An upright hexagon, facing the way he does. */
    private static void hex(Vec3 c, Vec3 side, double r, float width, int life) {
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(k * 60), b = Math.toRadians(k * 60 + 60);
            Vec3 p = c.add(side.scale(Math.sin(a) * r)).add(0, Math.cos(a) * r, 0), q = c.add(side.scale(Math.sin(b) * r)).add(0, Math.cos(b) * r, 0);
            WaterFx.line(p.add(q).scale(.5), q.subtract(p).normalize(), (float) (r * .54), width, life, 0xC89AF4);
        }
    }

    // ---------------------------------------------------------------- ticking
    static void clear() {
        java.util.Arrays.fill(B, 0);
        flying = 0;
        PAIRS.clear();
        CRAWLS.clear();
    }

    static boolean any() { return flying > 0 || !PAIRS.isEmpty() || !CRAWLS.isEmpty(); }

    /** For the test scene. */
    public static int butterflies() { return flying; }

    static void tick() {
        double now = WaterFx.time;
        flying = 0;
        for (int i = 0; i < B.length; i += F) {
            if (B[i + 8] <= 0) continue;
            B[i + 8]--;
            flying++;
            B[i] += B[i + 3]; B[i + 1] += B[i + 4]; B[i + 2] += B[i + 5];
            // never a straight line
            B[i + 3] = B[i + 3] * .93 + g(.007); B[i + 4] = B[i + 4] * .90 + .0022 + Math.sin(now * .9 + B[i + 7]) * .008; B[i + 5] = B[i + 5] * .93 + g(.007);
        }
        PAIRS.removeIf(p -> now > p.start + p.life || p.owner.isRemoved());
        for (Crawl c : CRAWLS) if (now - c.start <= c.run && !c.owner.isRemoved()) for (int k = 0; k < 4; k++) {
            double q = k / 4.0, px = Mth.lerp(q, c.owner.xo, c.owner.getX()), pz = Mth.lerp(q, c.owner.zo, c.owner.getZ());
            Vec3 last = c.way.isEmpty() ? null : c.way.getLast();
            if (last == null || (last.x - px) * (last.x - px) + (last.z - pz) * (last.z - pz) > .045) c.way.add(new Vec3(px, WaterFx.ground(px, c.owner.getY(), pz), pz));
        }
        CRAWLS.removeIf(c -> now > c.start + c.life);
        // poison, seen from outside
        for (StrayDemon d : WaterFx.DEMONS) {
            int n = d.venom();
            if (n <= 0 || d.isRemoved() || d.severed() || d.isInvisible() || R.nextInt(12) >= n + 1) continue;
            double w = d.getBbWidth() * .6, a = R.nextDouble() * 6.28;
            WaterFx.cube(d.getX() + Math.cos(a) * w, d.getY() + .2 + R.nextDouble() * d.getBbHeight() * .8, d.getZ() + Math.sin(a) * w, g(.006), .018 + R.nextDouble() * .014, g(.006), .03f + n * .003f, 1, -.0004f, 20 + R.nextInt(12), VENOM[R.nextInt(3)], true);
            if (n >= StrayDemon.DEADLY && R.nextInt(14) == 0) butterfly(d.getX() + Math.cos(a) * w, d.getY() + 1.2, d.getZ() + Math.sin(a) * w, g(.02), .02, g(.02), .15f, 30);
        }
    }

    // ---------------------------------------------------------------- drawing
    static void wings(VertexConsumer vc, Vec3 cam, float pt, float bright, boolean dark) {
        double now = WaterFx.time - 1 + pt;
        float back = 1 - pt;
        for (int i = 0; i < B.length; i += F) {
            double life = B[i + 8] - pt;
            if (life <= 0 || B[i + 10] >= 0 != dark) continue;
            float x = (float) (B[i] - B[i + 3] * back - cam.x), y = (float) (B[i + 1] - B[i + 4] * back - cam.y), z = (float) (B[i + 2] - B[i + 5] * back - cam.z);
            if (x * x + y * y + z * z > 48 * 48) continue;
            float k = (float) (life / B[i + 9]), a = Math.min(1, Math.min(k * 3, (1 - k) * 8 + .3f)) * WaterFx.clear(x, y, z);
            if (a < .02f) continue;
            float flap = Mth.sin((float) (now * 1.35 + B[i + 7] * 3)) * .85f + .35f, h = (float) Math.atan2(B[i + 5], B[i + 3]);
            pair(vc, x, y, z, Mth.cos(h), Mth.sin(h), (float) B[i + 6], flap, .25f, 0, a, bright);
        }
        for (Pair p : PAIRS) {
            float age = (float) (now - p.start), k = Mth.clamp(age / 3f, 0, 1) * Mth.clamp((p.life - age) / 5f, 0, 1);
            if (k <= 0 || p.dark >= 0 != dark) continue;
            boolean mine = p.owner == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            if (mine) continue;                                                                  // they are behind him
            float yaw = Mth.rotLerp(pt, p.owner.yBodyRotO, p.owner.yBodyRot) * Mth.DEG_TO_RAD, fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
            Vec3 o = p.owner.getPosition(pt).subtract(cam);
            float x = (float) o.x - fx * .30f, y = (float) o.y + 1.12f, z = (float) o.z - fz * .30f, beat = p.four ? Mth.sin((float) now * 2.6f) * .22f : Mth.sin((float) now * .75f) * .50f;
            if (p.four) {
                stand(vc, x, y + .10f, z, fx, fz, p.size * k, .42f + beat, .5f, k * .92f, bright, .28f);
                stand(vc, x, y - .10f, z, fx, fz, p.size * k * .86f, .30f - beat, .5f, k * .75f, bright, -.18f);
            } else stand(vc, x, y, z, fx, fz, p.size * k, .55f + beat, 0, k * .92f, bright, .10f);
        }
    }

    /** Lying in the air, folding up and down along its own line of flight. */
    private static void pair(VertexConsumer vc, float x, float y, float z, float fx, float fz, float s, float flap, float nose, float u, float a, float sh) {
        float c = Mth.cos(flap), n = Mth.sin(flap);
        for (int side = -1; side <= 1; side += 2) {
            float ox = -fz * side * c * s, oz = fx * side * c * s, oy = n * s, hx = fx * s * .62f, hz = fz * s * .62f, hy = s * nose * .4f, l = side < 0 ? sh : sh * .86f;
            WaterFx.vertex(vc, x + hx, y + hy, z + hz, l, l, l, a, u, 0);
            WaterFx.vertex(vc, x + hx + ox, y + hy + oy, z + hz + oz, l, l, l, a, u + .5f, 0);
            WaterFx.vertex(vc, x - hx + ox, y - hy + oy, z - hz + oz, l, l, l, a, u + .5f, 1);
            WaterFx.vertex(vc, x - hx, y - hy, z - hz, l, l, l, a, u, 1);
        }
    }

    /** Upright, spread behind a back. fold: how far they lie back. */
    private static void stand(VertexConsumer vc, float x, float y, float z, float fx, float fz, float s, float fold, float u, float a, float sh, float lift) {
        float c = Mth.cos(fold), n = Mth.sin(fold);
        for (int side = -1; side <= 1; side += 2) {
            float ox = (-fz * side * c - fx * n) * s, oz = (fx * side * c - fz * n) * s, l = side < 0 ? sh : sh * .9f, h = s * .62f, rise = lift * s;
            float al = a * WaterFx.clear(x + ox * .5f, y, z + oz * .5f);
            WaterFx.vertex(vc, x, y + h, z, l, l, l, al, u, 0);
            WaterFx.vertex(vc, x + ox, y + h + rise, z + oz, l, l, l, al, u + .5f, 0);
            WaterFx.vertex(vc, x + ox, y - h + rise, z + oz, l, l, l, al, u + .5f, 1);
            WaterFx.vertex(vc, x, y - h, z, l, l, l, al, u, 1);
        }
    }

    /** The centipede follows the corners he cut, a little late, and sinks away when it has caught up. */
    static void legs(VertexConsumer vc, Vec3 cam, float pt) {
        double now = WaterFx.time - 1 + pt;
        for (Crawl c : CRAWLS) {
            Dusk.drawing = c.dark;
            float age = (float) (now - c.start), gone = Mth.clamp((age - c.run - 6) / (c.life - c.run - 6f), 0, 1), sink = gone * gone * .5f;
            int n = c.way.size();
            float head = age <= c.run ? n - 1 : n - 1 + 0f;
            for (int k = 0; k < LINK * 2; k++) {
                int i = (int) head - k;
                if (i < 1) break;
                Vec3 p = c.way.get(i), q = c.way.get(i - 1);
                float x = (float) (p.x - cam.x), y = (float) (p.y - cam.y) + .20f - sink, z = (float) (p.z - cam.z), dx = (float) (p.x - q.x), dz = (float) (p.z - q.z), l = Mth.sqrt(dx * dx + dz * dz) + 1.0e-4f;
                dx /= l; dz /= l;
                float al = (1 - gone) * Math.min(1, (LINK * 2 - k) / 8f) * WaterFx.clear(x, y, z), size = (k == 0 ? .21f : .155f) * Math.min(1, (LINK * 2 - k) / 14f + .3f);
                if (al < .02f) continue;
                float lift = Mth.sin(k * .7f - (float) now * 1.1f) * .03f;
                boolean dark = k % 2 == 0;
                WaterFx.box(vc, x, y + lift, z, size, size * .55f, dark ? .24f : .42f, dark ? .13f : .25f, dark ? .36f : .60f, al);
                // legs: up, out and down, each a beat behind the one in front of it
                for (int s = -1; s <= 1; s += 2) {
                    float step = Mth.sin(k * .9f + (s > 0 ? 1.6f : 0) - (float) now * 1.7f), sx = -dz * s, sz = dx * s, kx = x + sx * .30f + dx * step * .10f, ky = y + .14f + lift, kz = z + sz * .30f + dz * step * .10f, ex = x + sx * .52f + dx * step * .20f, ez = z + sz * .52f + dz * step * .20f, w = .022f;
                    WaterFx.quad(vc, x + sx * size + dx * w, y + lift, z + sz * size + dz * w, x + sx * size - dx * w, y + lift, z + sz * size - dz * w, kx - dx * w, ky, kz - dz * w, kx + dx * w, ky, kz + dz * w, .62f, .42f, .86f, al);
                    WaterFx.quad(vc, kx + dx * w, ky, kz + dz * w, kx - dx * w, ky, kz - dz * w, ex, y - .18f, ez, ex, y - .18f, ez, .84f, .66f, 1f, al);
                }
                if (k == 0) for (int s = -1; s <= 1; s += 2) {
                    // feelers and eyes
                    WaterFx.box(vc, x + dx * .17f - dz * s * .11f, y + .07f, z + dz * .17f + dx * s * .11f, .035f, .035f, 1f, .86f, .52f, al);
                    float w = .014f, ax = x + dx * .2f - dz * s * .08f, az = z + dz * .2f + dx * s * .08f, bx = x + dx * .62f - dz * s * .30f, bz = z + dz * .62f + dx * s * .30f;
                    WaterFx.quad(vc, ax - dz * w, y + .08f, az + dx * w, ax + dz * w, y + .08f, az - dx * w, bx, y + .26f, bz, bx, y + .26f, bz, .84f, .66f, 1f, al);
                }
            }
        }
        Dusk.drawing = -1;
    }

    private InsectFx() {}
}
