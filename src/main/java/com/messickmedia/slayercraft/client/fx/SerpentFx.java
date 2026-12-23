package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Parts;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayList;

/**
 * A snake made of light. Its head follows a path of its own for each form, three steps a tick, and the body goes exactly where the head has been.
 * A small one runs off the blade in ordinary cuts, and one lies wound round every demon that has been caught.
 */
public final class SerpentFx {
    static final RenderType HIDE = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/snake.png"), false), BLADE = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/serpent.png"), false),
            HIDE_DARK = Dusk.type("snake"), BLADE_DARK = Dusk.type("serpent"), GLOW = RenderType.eyes(Parts.GRAIN);
    static final int[] GREENS = {0x2C6A48, 0x4E9A66, 0x8CCB86, 0xD2F0B0, 0xFBFFE8};
    private static final RandomSource R = RandomSource.create();
    private static final int STEPS = 3, SIDES = 8, RINGS = 30;

    // ---------------------------------------------------------------- one snake
    private static final class Snake {
        LivingEntity owner;
        int dark = Dusk.making;
        Form form;                                  // null: off an ordinary cut
        int side = 1, from, run, age;
        float r, len;
        Vec3 around;                                // what it winds round
        double turn;
        final ArrayList<Vec3> way = new ArrayList<>();
        float jaw, jawWas;

        /** Ticks it takes to go once its head has stopped. */
        int fade() { return form == null ? 5 : form == Form.SLITHERING ? 12 : 9; }
    }

    private record Coil(StrayDemon on, double start, int ticks) {}

    private static final ArrayList<Snake> SNAKES = new ArrayList<>();
    private static final ArrayList<Coil> COILS = new ArrayList<>();

    /** Tick, then ahead, to the side and up from the one who cuts. */
    private static final double[][] WINDING = {{3, -.6, .6, .8}, {5, .7, -1.0, 1.25}, {7, 1.5, 1.0, .95}, {9, 2.2, -1.0, 1.25}, {11, 2.1, 1.0, 1.0}, {13, 1.5, 2.9, 1.1}, {14.5, 3.3, 1.9, 1.1}, {15.7, 4.0, 0, 1.1}, {17, 3.2, -2.3, 1.15}, {19, 1.1, -3.2, 1.45}, {22, -1.2, -2.0, 2.1}},
            FANGS = {{2, -.5, .7, 1.7}, {5, .3, -.5, 1.4}, {8, .8, .5, 1.45}, {10, 2.0, .1, 1.45}, {12, 3.3, 0, 1.3}, {15, 4.8, -.3, 1.1}, {19, 6.0, .4, 1.6}},
            TWIN = {{5, -.6, 1.0, .5}, {8, .7, 1.9, 2.0}, {10, 2.2, 1.5, 2.0}, {12, 3.7, -.1, 1.1}, {14, 4.3, -1.7, 1.0}, {16.5, 2.9, -2.6, 1.6}, {19, .6, -2.3, 2.4}},
            LAST = {{37, 1.6, 0, 1.4}, {39.5, 1.2, 0, 3.0}, {41, 2.4, 0, 2.5}, {42.5, 3.6, 0, .7}, {45, 5.4, .3, .7}, {49, 7.0, -.6, 1.3}};

    private static Vec3 along(double[][] k, double t) {
        int i = 0;
        while (i < k.length - 2 && t > k[i + 1][0]) i++;
        double[] a = k[Math.max(0, i - 1)], b = k[i], c = k[i + 1], d = k[Math.min(k.length - 1, i + 2)];
        double s = Mth.clamp((t - b[0]) / (c[0] - b[0]), 0, 1);
        return new Vec3(spline(s, a[1], b[1], c[1], d[1]), spline(s, a[2], b[2], c[2], d[2]), spline(s, a[3], b[3], c[3], d[3]));
    }

    private static double spline(double s, double a, double b, double c, double d) { return .5 * (2 * b + (c - a) * s + (2 * a - 5 * b + 4 * c - d) * s * s + (3 * b - a - 3 * c + d) * s * s * s); }

    /** Where the head is at this moment of its form. */
    private static Vec3 head(Snake s, double t, float pt) {
        Vec3 o = s.owner.getPosition(pt), f = Vec3.directionFromRotation(0, s.owner.getViewYRot(pt)), side = new Vec3(-f.z, 0, f.x);
        Vec3 k = switch (s.form) {
            case WINDING_SLASH -> along(WINDING, t);
            case VENOM_FANGS -> along(FANGS, t);
            case TWIN_HEADED -> { Vec3 v = along(TWIN, t - (s.side < 0 ? 3 : 0)); yield new Vec3(v.x, v.y * s.side, v.z); }
            case SLITHERING -> {
                Vec3 weave = new Vec3(1.9 + Math.sin(t * .3) * .4, Math.sin(t * .52) * 1.7, 1.05 + Math.sin(t * .37) * .45);
                double mix = Mth.clamp((t - 35) / 3, 0, 1);
                yield weave.lerp(along(LAST, t), mix * mix * (3 - 2 * mix));
            }
            default -> Vec3.ZERO;
        };
        if (s.form == Form.COIL_CHOKE) {
            Vec3 c = s.around == null ? o.add(f.scale(2.2)) : s.around;
            double in = Mth.clamp((t - 4) / 26, 0, 1), a = s.turn + (t - 4) * .60, r = Mth.lerp(in * in, 2.7, t > 30 ? .75 : 1.05);
            double y = t < 30 ? .35 + in * 1.55 : 1.9 - Mth.clamp((t - 30) / 3, 0, 1) * .8;
            return new Vec3(c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r);
        }
        return o.add(f.scale(k.x)).add(side.scale(k.y)).add(0, k.z, 0);
    }

    private static Snake add(LivingEntity e, Form f, int from, int run, float r, float len, int side) {
        Snake s = new Snake();
        s.owner = e; s.form = f; s.from = from; s.run = run; s.r = r; s.len = len; s.side = side;
        SNAKES.add(s);
        return s;
    }

    static void begin(LivingEntity e, Form f) {
        switch (f) {
            case WINDING_SLASH -> add(e, f, 3, 22, .17f, 5.2f, 1);
            case VENOM_FANGS -> add(e, f, 2, 19, .16f, 5.2f, 1);
            case COIL_CHOKE -> {
                Snake s = add(e, f, 4, 34, .18f, 9.5f, 1);
                Vec3 look = Vec3.directionFromRotation(0, e.getYRot());
                LivingEntity best = null;
                for (LivingEntity o : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(7, 2, 7), o -> o != e && (e instanceof Player ? Forms.enemy(e, o) : o instanceof StrayDemon))) {
                    if (look.dot(o.position().subtract(e.position()).normalize()) < .2 || best != null && o.distanceTo(e) > best.distanceTo(e)) continue;
                    best = o;
                }
                s.around = best == null ? null : best.position();
                Vec3 c = best == null ? e.position().add(look.scale(2.2)) : best.position();
                s.turn = Math.atan2(e.getZ() - c.z, e.getX() - c.x);
            }
            case TWIN_HEADED -> { add(e, f, 5, 19, .18f, 5.0f, 1); add(e, f, 8, 22, .18f, 5.0f, -1); }
            case SLITHERING -> add(e, f, 3, 49, .32f, 11f, 1);
            default -> { }
        }
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.5)).subtract(0, .14, 0);
        for (int i = 0; i < 6; i++) WaterFx.cube(m.x + g(.04), m.y + g(.03), m.z + g(.04), e.getLookAngle().x * .05, .010, e.getLookAngle().z * .05, .032f, 1, -.0006f, 16 + R.nextInt(8), GREENS[3], false);
    }

    private static double g(double s) { return R.nextGaussian() * s; }

    /** When its mouth is open: just before it reaches something. */
    private static float bite(Form f, int t) {
        return switch (f) {
            case WINDING_SLASH -> t >= 12 && t <= 17 ? 1 : 0;
            case VENOM_FANGS -> t >= 6 && t <= 11 ? 1 : t == 12 ? .1f : 0;
            case COIL_CHOKE -> t >= 27 && t <= 31 ? 1 : 0;
            case TWIN_HEADED -> t >= 7 && t <= 12 || t >= 13 && t <= 16 ? 1 : 0;
            case SLITHERING -> t % 12 >= 7 && t < 34 ? .7f : t >= 38 && t <= 42 ? 1.15f : 0;
            default -> 0;
        };
    }

    static void beat(LivingEntity e, Form f, int t) {
        boolean me = e == Minecraft.getInstance().player;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        Vec3 fwd = Vec3.directionFromRotation(0, e.getYRot());
        switch (f) {
            case WINDING_SLASH -> { if (t == 14) { WaterFx.ring(x, y, z, .5f, 4.8f, .07f, 12, GREENS[2], false); if (me) ClientState.shake(.28f); } }
            case VENOM_FANGS -> {
                if (t == 5) WaterFx.ring(x, y, z, .2f, 2.0f, .06f, 9, GREENS[2], false);
                if (t == 11) { Vec3 a = e.position().add(fwd.scale(2)).add(0, 1.3, 0); WaterFx.burst(a, 12, .13, GREENS, .05f, .010f, 14, true); if (me) ClientState.shake(.34f); }
            }
            case COIL_CHOKE -> {
                if (t == 32) {
                    Vec3 c = e.position().add(fwd.scale(2.3));
                    WaterFx.ring(c.x, c.y, c.z, 3.0f, .5f, .10f, 9, GREENS[3], false);
                    WaterFx.burst(c.add(0, 1, 0), 22, .16, GREENS, .06f, .012f, 18, true);
                    if (me) ClientState.shake(.45f);
                }
            }
            case TWIN_HEADED -> {
                if (t == 7) WaterFx.ring(x, y, z, .3f, 2.4f, .08f, 11, GREENS[2], false);
                if (t == 10 || t == 15) { WaterFx.burst(e.position().add(fwd.scale(2.6)).add(0, 1.1, 0), 9, .15, GREENS, .05f, .012f, 14, true); if (me) ClientState.shake(.26f); }
            }
            case SLITHERING -> {
                if (t > 4 && t < 38 && t % 6 == 0) WaterFx.ring(x, y, z, .3f, 2.2f, .05f, 11, GREENS[1], false);
                if (t == 42) {
                    Vec3 c = e.position().add(fwd.scale(3.2));
                    WaterFx.ring(c.x, c.y, c.z, .4f, 5.0f, .18f, 15, GREENS[2], false);
                    WaterFx.ring(c.x, c.y, c.z, .2f, 3.2f, .08f, 12, GREENS[4], false);
                    WaterFx.burst(c.add(0, .4, 0), 34, .22, GREENS, .08f, .020f, 20, true);
                    if (me) ClientState.shake(.7f);
                }
            }
            default -> { }
        }
    }

    static void hit(Vec3 at) {
        for (int i = 0; i < 9; i++) WaterFx.cube(at.x + g(.1), at.y + g(.1), at.z + g(.1), g(.09), g(.06) + .04, g(.09), .035f + R.nextFloat() * .03f, 1, .012f, 13 + R.nextInt(8), GREENS[1 + R.nextInt(4)], true);
    }

    static void scale(double x, double y, double z, double vx, double vy, double vz) { WaterFx.cube(x + g(.05), y + g(.05), z + g(.05), vx + g(.015), vy + g(.015), vz + g(.015), .024f + R.nextFloat() * .022f, 1, .004f, 13 + R.nextInt(10), GREENS[1 + R.nextInt(4)], true); }

    static void bind(LivingEntity e, int ticks) {
        if (!(e instanceof StrayDemon d)) return;
        COILS.removeIf(c -> c.on == d);
        COILS.add(new Coil(d, WaterFx.time, ticks));
        WaterFx.burst(d.position().add(0, .9 * d.getScale(), 0), 16, .12, GREENS, .05f, .006f, 18, true);
    }

    static boolean any() { return !SNAKES.isEmpty() || !COILS.isEmpty(); }

    static void clear() {
        SNAKES.clear();
        COILS.clear();
    }

    // ---------------------------------------------------------------- ticking: after everything has moved
    static void tick() {
        double now = WaterFx.time;
        COILS.removeIf(c -> now > c.start + c.ticks + 6 || c.on.isRemoved());
        for (int i = SNAKES.size() - 1; i >= 0; i--) {
            Snake s = SNAKES.get(i);
            s.age++;
            if (s.owner.isRemoved() || s.age > s.run + s.fade()) {
                SNAKES.remove(i);
                continue;
            }
            s.jawWas = s.jaw;
            s.jaw += ((s.form == null ? .8f : bite(s.form, s.age)) - s.jaw) * .6f;
            if (s.form != null && s.age > s.from && s.age <= s.run) for (int k = 1; k <= STEPS; k++) {
                float pt = k / (float) STEPS;
                s.way.add(head(s, s.age - 1 + pt, pt));
            }
            if (s.way.size() > 3 && (s.age > s.run || R.nextInt(2) == 0)) {
                Vec3 p = s.way.get(Math.max(0, s.way.size() - 1 - R.nextInt(Math.min(s.way.size(), 18))));
                Dusk.in(s.dark, () -> { for (int k = 0; k < (s.age > s.run && s.form != null ? 3 : 1); k++) scale(p.x + g(s.r), p.y + g(s.r), p.z + g(s.r), 0, .01, 0); });
            }
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) for (Player p : mc.level.players()) if (mc.player != null && p.distanceToSqr(mc.player) < 32 * 32) cuts(p);
    }

    /** An ordinary cut by someone whose blade is wrapped for Serpent: a small one rides the tip. */
    private static void cuts(Player p) {
        if (!(ClientState.WORN.get(p.getId()) instanceof Net.Worn w) || w.wrap() != Style.SERPENT.wrap || !NichirinKatana.holding(p) || p.isInvisible()) return;
        Snake s = null;
        for (Snake o : SNAKES) if (o.owner == p && o.form == null && o.age <= o.run) s = o;
        if (!cutting(p) || Trails.busy(p)) {
            if (s != null && s.age > s.run + 4) s.run = s.age - 1;
            return;
        }
        if (s == null) {
            s = add(p, null, 0, 40, .135f, 3.9f, 1);
            s.dark = Dusk.of(p, Style.SERPENT);
            if (s.dark >= 0) WaterFx.darkAt = WaterFx.time;
        }
        s.run = s.age + 2;
        Vec3[] ab = new Vec3[2];
        for (int k = 1; k <= STEPS; k++) if (Trails.blade(p, k / (float) STEPS, ab)) s.way.add(ab[1].add(ab[1].subtract(ab[0]).normalize().scale(.32)));
    }

    private static boolean cutting(Player p) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(p, LivingEntityPatch.class);
        if (patch == null || patch.getAnimator().getPlayerFor(null) == null) return false;
        var player = patch.getAnimator().getPlayerFor(null);
        var real = player.getRealAnimation();
        if (real == null || real.registryName() == null || !(real.get() instanceof AttackAnimation a) || player.getAnimation().get().isLinkAnimation()) return false;
        float t = player.getElapsedTime();
        AttackAnimation.Phase f = a.getPhaseByTime(t);
        return t > f.preDelay - .08f && t < f.contact + .08f;
    }

    // ---------------------------------------------------------------- drawing
    private static final Vec3[] LINE = new Vec3[RINGS];
    private static final float[][] RING = new float[RINGS][SIDES * 3];
    private static final float[] ARC = new float[RINGS];
    private static int rings;
    private static float headR;
    private static Vec3 hx, hy, hz, hp;

    /** Three passes over the same few snakes: hide, head, and the light round them. */
    static void render(net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
        for (int turn = 0; turn < 4; turn++) {
            boolean dark = turn == 3;                                       // the hides of a demon's snakes, all bone
            int pass = dark ? 0 : turn;
            if (dark && SNAKES.stream().noneMatch(s -> s.dark >= 0)) break;
            RenderType type = dark ? HIDE_DARK : pass == 0 ? HIDE : pass == 1 ? WaterFx.GRAIN : GLOW;
            VertexConsumer vc = buf.getBuffer(type);
            for (Snake s : SNAKES) {
                if (pass == 0 && s.dark >= 0 != dark) continue;
                Dusk.drawing = pass == 0 ? -1 : s.dark;
                float over = Math.max(0, s.age - 1 + pt - s.run), left = Mth.clamp(1 - over / s.fade(), 0, 1), grown = Math.min(1, (s.age + pt - s.from) / 3f);
                if (left <= 0 || !lay(s, cam, pt, left)) continue;
                boolean mine = s.owner == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                draw(vc, pass, s.r * Mth.clamp(grown, .2f, 1) * (.55f + .45f * left), left, Mth.lerp(pt, s.jawWas, s.jaw), mine);
            }
            Dusk.drawing = -1;
            if (!dark) for (Coil c : COILS) {
                float age = (float) (WaterFx.time - 1 + pt - c.start), left = Mth.clamp((c.ticks + 6 - age) / 6f, 0, 1);
                if (left <= 0 || age < 0) continue;
                wind(c, cam, pt, age);
                draw(vc, pass, .115f * c.on.getScale() * (.5f + .5f * left), left, age < 6 ? 1 : .15f, false);
            }
            buf.endBatch(type);
        }
    }

    /** Points a fixed way apart, back from the head along where it has been. */
    private static boolean lay(Snake s, Vec3 cam, float pt, float left) {
        ArrayList<Vec3> w = s.way;
        float back = s.age <= s.run ? (1 - pt) * STEPS : 0;
        int i = w.size() - 1 - (int) back;
        if (i < 2) return false;
        Vec3 at = w.get(i).lerp(w.get(i - 1), back - (int) back);
        float gap = s.len * (.25f + .75f * left) / (RINGS - 1), need = gap;
        rings = 0;
        LINE[rings] = at.subtract(cam);
        ARC[rings++] = 0;
        for (i--; i >= 0 && rings < RINGS; i--) {
            Vec3 to = w.get(i);
            double d = to.distanceTo(at);
            while (d >= need && rings < RINGS) {
                at = at.add(to.subtract(at).scale(need / d));
                d -= need;
                need = gap;
                LINE[rings] = at.subtract(cam);
                ARC[rings] = ARC[rings - 1] + gap;
                rings++;
            }
            need -= (float) d;
            at = to;
        }
        return rings > 3;
    }

    /** Two and a half turns round a demon, from the feet up, closing in the first moments. */
    private static void wind(Coil c, Vec3 cam, float pt, float age) {
        Vec3 o = c.on.getPosition(pt).subtract(cam);
        float k = c.on.getScale(), close = Mth.clamp(age / 5f, 0, 1), r = (c.on.getBbWidth() * .5f + .16f * k) + (1 - close) * (1 - close) * .9f, pull = Mth.sin(age * .5f) * .012f;
        rings = RINGS;
        for (int i = 0; i < RINGS; i++) {
            float u = 1 - i / (RINGS - 1f), a = u * 2.6f * Mth.TWO_PI + (float) Math.toRadians(c.on.yBodyRot) - 1.2f + (1 - close) * 2f, y = (.12f + u * 1.42f) * k;
            float rr = r * (1.05f - .18f * u) + pull;
            LINE[i] = new Vec3(o.x + Mth.cos(a) * rr, o.y + y, o.z + Mth.sin(a) * rr);
            ARC[i] = i == 0 ? 0 : ARC[i - 1] + (float) LINE[i].distanceTo(LINE[i - 1]);
        }
    }

    private static void draw(VertexConsumer vc, int pass, float r, float alpha, float jaw, boolean mine) {
        // from farther off, half as many rings and no halo
        double off = LINE[0].lengthSqr();
        if (off > 16 * 16) {
            if (pass == 2) return;
            if (rings > 9) {
                int n = 0;
                for (int i = 0; i < rings; i += 2) { LINE[n] = LINE[i]; ARC[n++] = ARC[i]; }
                rings = n;
            }
        }
        float grow = pass == 2 ? 1.75f : 1;
        float now = (float) WaterFx.time;
        for (int i = 0; i < rings; i++) {
            Vec3 t = LINE[Math.max(0, i - 1)].subtract(LINE[Math.min(rings - 1, i + 1)]);
            t = t.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : t.normalize();
            Vec3 side = new Vec3(-t.z, 0, t.x);
            side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = side.cross(t).normalize();
            if (up.y < 0) up = up.scale(-1);
            float s = i / (rings - 1f), fat = (1 - (float) Math.pow(s, 2.4)) * (.66f + .34f * Mth.clamp(s * 5, 0, 1)) + .03f, q = r * fat * grow;
            if (i == 0) { hz = t; hx = side; hy = up; hp = LINE[0]; headR = r; }
            for (int k = 0; k < SIDES; k++) {
                double a = -Math.PI / 2 + k * Math.PI * 2 / SIDES;               // from the belly, round the back
                double c = Math.cos(a) * q, n = Math.sin(a) * q * .84;
                RING[i][k * 3] = (float) (LINE[i].x + side.x * c + up.x * n);
                RING[i][k * 3 + 1] = (float) (LINE[i].y + side.y * c + up.y * n);
                RING[i][k * 3 + 2] = (float) (LINE[i].z + side.z * c + up.z * n);
            }
        }
        if (pass != 1) for (int i = 0; i < rings - 1; i++) for (int k = 0; k < SIDES; k++) {
            int l = (k + 1) % SIDES;
            float v0 = k / (float) SIDES, v1 = (k + 1) / (float) SIDES;
            point(vc, pass, i, k, v0, alpha, now, mine, r);
            point(vc, pass, i, l, v1, alpha, now, mine, r);
            point(vc, pass, i + 1, l, v1, alpha, now, mine, r);
            point(vc, pass, i + 1, k, v0, alpha, now, mine, r);
        }
        if (pass == 1) skull(vc, alpha, jaw, mine, now);
    }

    private static void point(VertexConsumer vc, int pass, int i, int k, float v, float alpha, float now, boolean mine, float r) {
        float x = RING[i][k * 3], y = RING[i][k * 3 + 1], z = RING[i][k * 3 + 2], see = seen(x, y, z, mine);
        // light runs through it from the head back
        float pulse = .5f + .5f * Mth.sin(ARC[i] * 3.2f - now * .75f);
        if (pass == 0) {
            float s = .80f + .20f * pulse;
            WaterFx.vertex(vc, x, y, z, s, s, s, alpha * see * .93f, ARC[i] / (r * 9), v);
        } else {
            float s = alpha * see * (.09f + .13f * pulse) * (1 - i / (float) rings * .6f);
            if (Dusk.drawing >= 0) WaterFx.vertex(vc, x, y, z, s, s * .16f, s * .14f, 1, .5f, .5f);
            else WaterFx.vertex(vc, x, y, z, s * .45f, s, s * .50f, 1, .5f, .5f);
        }
    }

    /** Never in front of the eye of the one who made it. */
    private static float seen(float x, float y, float z, boolean mine) { return mine ? .85f * Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - .9f) / .9f, 0, 1) : WaterFx.clear(x, y, z); }

    // the head: an upper and a lower half hinged at the back
    private static float bob, turnUp, open, light;

    private static void skull(VertexConsumer vc, float alpha, float jaw, boolean mine, float now) {
        light = alpha * seen((float) hp.x, (float) hp.y, (float) hp.z, mine);
        if (light < .02f) return;
        float r = headR;
        open = -jaw * .34f;
        part(vc, 0, .06f, .55f, 1.02f, .46f, 1.0f, r, 0x3F8556);           // skull
        part(vc, 0, .02f, 1.85f, .74f, .34f, .62f, r, 0x4E9A66);         // snout
        part(vc, 0, .42f, .75f, .50f, .10f, .95f, r, 0x24573C);           // the dark mark on top
        part(vc, 0, -.32f, 1.35f, .70f, .06f, 1.05f, r, 0xE9F6CC);      // upper lip
        for (int s = -1; s <= 1; s += 2) {
            part(vc, s * .80f, .30f, 1.02f, .26f, .20f, .30f, r, 0x24573C);     // brow
            part(vc, s * .88f, .16f, 1.10f, .20f, .19f, .24f, r, 0xFFD84E);     // eye, a slit in it
            part(vc, s * 1.05f, .16f, 1.14f, .05f, .19f, .06f, r, 0x14100A);
            part(vc, s * .30f, .20f, 2.46f, .08f, .07f, .05f, r, 0x14301F);     // nostrils
            part(vc, s * .46f, -.72f, 2.12f, .075f, .40f, .075f, r, 0xFFFFF4);   // fangs
        }
        open = jaw * .62f;
        part(vc, 0, -.52f, 1.15f, .78f, .13f, 1.15f, r, 0xBFE3A2);
        part(vc, 0, -.38f, 1.15f, .58f, .04f, 1.0f, r, 0xC4566A);
        for (int s = -1; s <= 1; s += 2) part(vc, s * .5f, -.26f, 2.05f, .05f, .16f, .05f, r, 0xFFFFF4);
        // a tongue that flickers
        float out = Math.max(0, Mth.sin(now * .55f)) * .9f + jaw * .3f;
        open *= .5f;
        if (out > .1f) {
            part(vc, 0, -.34f, 2.2f + out * .5f, .055f, .03f, out * .55f, r, 0xE0405C);
            for (int s = -1; s <= 1; s += 2) part(vc, s * .11f, -.34f, 2.2f + out * 1.12f, .045f, .03f, .16f, r, 0xE0405C);
        }
    }

    /** A box in the head's own space, in head sizes; everything ahead of the hinge swings by `open`. */
    private static void part(VertexConsumer vc, float x, float y, float z, float w, float h, float l, float r, int rgb) {
        float cr = (rgb >> 16 & 255) / 255f, cg = (rgb >> 8 & 255) / 255f, cb = (rgb & 255) / 255f, c = Mth.cos(open), n = Mth.sin(open);
        for (int i = 0; i < 8; i++) {
            float px = (x + ((i & 1) == 0 ? -w : w)) * r, py = (y + ((i & 2) == 0 ? -h : h)) * r, pz = (z + ((i & 4) == 0 ? -l : l)) * r, qy = py * c - pz * n, qz = pz * c + py * n;
            P[i * 3] = (float) (hp.x + hx.x * px + hy.x * qy + hz.x * qz);
            P[i * 3 + 1] = (float) (hp.y + hx.y * px + hy.y * qy + hz.y * qz);
            P[i * 3 + 2] = (float) (hp.z + hx.z * px + hy.z * qy + hz.z * qz);
        }
        face(vc, 2, 6, 7, 3, 1f, cr, cg, cb);
        face(vc, 0, 1, 5, 4, .55f, cr, cg, cb);
        face(vc, 4, 5, 7, 6, .92f, cr, cg, cb);
        face(vc, 0, 2, 3, 1, .7f, cr, cg, cb);
        face(vc, 0, 4, 6, 2, .8f, cr, cg, cb);
        face(vc, 1, 3, 7, 5, .8f, cr, cg, cb);
    }

    private static final float[] P = new float[24];

    private static void face(VertexConsumer vc, int a, int b, int c, int d, float s, float cr, float cg, float cb) {
        a *= 3; b *= 3; c *= 3; d *= 3;
        WaterFx.quad(vc, P[a], P[a + 1], P[a + 2], P[b], P[b + 1], P[b + 2], P[c], P[c + 1], P[c + 2], P[d], P[d + 1], P[d + 2], cr * s, cg * s, cb * s, light);
    }

    private SerpentFx() {}
}
