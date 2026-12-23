package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** How the Lower Moons fight. Ticks match the clips in tools/anim/clips.py. Every neck cut that did not end it gives it something new. */
public final class MoonFight extends Fight {
    /** clip, length, from how near, to how far, how often, ticks before it can come again, how many times it must have been beaten first. */
    public enum Art {
        // hands
        FOLD("six_fold", 46, 0, 4.2, 10, 0, 0), SLAM("demon_slam", 40, 0, 4.4, 8, 60, 0), BACK("demon_leapback", 15, 0, 3.6, 6, 90, 0),
        // Ayatori: threads
        FAN("moon_weave", 36, 0, 12, 12, 40, 0), REEL("moon_pull", 34, 6, 16, 9, 90, 0), CAGE("moon_cage", 50, 0, 14, 8, 240, 1), CROSS("moon_weave", 36, 3, 14, 9, 110, 2),
        // Hanamari: balls
        THROW("moon_throw", 28, 4, 20, 12, 30, 0), JUGGLE("moon_throws", 52, 4, 20, 9, 110, 0), KICK("moon_kick", 40, 3, 18, 8, 130, 1), SHOWER("moon_throws", 52, 3, 18, 8, 220, 2),
        // Yamuki: arrows
        POINT("moon_point", 32, 3, 20, 11, 60, 0), VOLLEY("moon_lift", 34, 3, 22, 10, 70, 0), LIFT("moon_lift", 34, 2, 18, 8, 150, 1), HERD("moon_point", 32, 3, 18, 8, 200, 2),
        // Tsuzumaro: drums
        CLAWS("drum_one", 26, 0, 13, 12, 16, 0), TURN("drum_left", 26, 0, 20, 7, 110, 0), ROLL("drum_roll", 64, 0, 14, 8, 220, 1), STAMP("drum_one", 26, 0, 18, 8, 90, 2),
        // Utatane: sleep
        HUSH("moon_hush", 46, 2, 14, 10, 210, 0), FLESH("six_palms", 44, 0, 16, 11, 50, 0), BLOOM("moon_lift", 34, 2, 18, 9, 90, 0), CRADLE("moon_cage", 50, 0, 15, 8, 260, 1);

        public final String clip;
        final int length, weight, again, worse;
        final double near, far;

        Art(String clip, int length, double near, double far, int weight, int again, int worse) {
            this.clip = clip;
            this.length = length;
            this.near = near;
            this.far = far;
            this.weight = weight;
            this.again = again;
            this.worse = worse;
        }
    }

    public static Art[] of(DemonKind k) { return arts(k); }

    private static Art[] arts(DemonKind k) {
        return switch (k) {
            case LOWER_FIVE -> new Art[]{Art.FOLD, Art.FAN, Art.REEL, Art.CAGE, Art.CROSS};
            case LOWER_FOUR -> new Art[]{Art.FOLD, Art.BACK, Art.THROW, Art.JUGGLE, Art.KICK, Art.SHOWER};
            case LOWER_THREE -> new Art[]{Art.FOLD, Art.BACK, Art.POINT, Art.VOLLEY, Art.LIFT, Art.HERD};
            case LOWER_TWO -> new Art[]{Art.SLAM, Art.CLAWS, Art.TURN, Art.ROLL, Art.STAMP};
            default -> new Art[]{Art.FOLD, Art.HUSH, Art.FLESH, Art.BLOOM, Art.CRADLE};
        };
    }

    /** How far off it likes to stand. */
    private static double room(DemonKind k) { return switch (k) { case LOWER_FIVE -> 6; case LOWER_FOUR -> 9; case LOWER_THREE -> 9; case LOWER_TWO -> 5; default -> 7; }; }

    private final Moon d;
    private Art art, last;
    private int t, rest = 30, repath, side = 1;
    private boolean landed, shown;
    private LivingEntity mark;
    private final long[] ready = new long[Art.values().length];

    MoonFight(Moon d) {
        this.d = d;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override String move() { return art == null ? "" : art.name(); }
    @Override boolean busy() { return art != null; }

    @Override
    boolean striking() { return art == Art.FOLD && (t >= 8 && t <= 12 || t >= 15 && t <= 18 || t >= 21 && t <= 24 || t >= 31 && t <= 35) || art == Art.SLAM && t >= 17 && t <= 20; }

    @Override
    void cancel() {
        art = null;
        rest = 16;
        d.glint(false);
    }

    @Override public boolean canUse() { return d.getTarget() != null && d.getTarget().isAlive() && !d.severed(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() { d.setAggressive(true); }

    @Override
    public void stop() {
        d.setAggressive(false);
        d.getNavigation().stop();
        art = null;
        d.glint(false);
    }

    void show(Art a, LivingEntity at) {
        d.setTarget(at);
        begin(a);
    }

    @Override
    public void tick() {
        LivingEntity target = d.getTarget();
        if (target == null) return;
        if (d.broken() || d.staggered() && art == null) {
            d.getNavigation().stop();
            return;
        }
        if (art != null) {
            strike(target);
            return;
        }
        if (rest > 0) rest--;
        double dist = d.distanceTo(target);
        d.getLookControl().setLookAt(target, 40, 40);
        boolean sees = d.getSensing().hasLineOfSight(target) && !MistField.hides(target, d);
        if (rest <= 0 && sees && d.onGround()) {
            Art a = choose(dist);
            if (a != null) {
                begin(a);
                return;
            }
        }
        double room = room(d.kind());
        if (dist > room + 2.5 || !sees) {
            if (--repath <= 0 && !MistField.hides(target, d)) {
                repath = dist > 14 ? 12 : 5;
                if (!d.getNavigation().moveTo(target, dist > 14 ? 1.5 : 1.1)) repath = 25;
            }
        } else {
            d.getNavigation().stop();
            d.face(target.position(), 18);
            if (d.getRandom().nextInt(34) == 0) side = -side;
            d.getMoveControl().strafe(dist < room - 2 && dist > 3 ? -.6f : 0, .5f * side);
        }
    }

    private Art choose(double dist) {
        long now = d.level().getGameTime();
        int sum = 0;
        for (Art a : arts(d.kind())) sum += chance(a, dist, now);
        if (sum == 0) return null;
        int n = d.getRandom().nextInt(sum);
        for (Art a : arts(d.kind())) if ((n -= chance(a, dist, now)) < 0) return a;
        return null;
    }

    private int chance(Art a, double dist, long now) {
        if (d.worse() < a.worse || now < ready[a.ordinal()] || dist < a.near || dist > a.far) return 0;
        // close up it uses its hands; whatever it has just learned it likes best
        int w = a.far < 5 ? 26 : a.worse > 0 && a.worse == d.worse() ? a.weight * 2 : a.weight;
        return a == last ? w / 3 : w;
    }

    private void begin(Art a) {
        art = last = a;
        t = 0;
        landed = shown = false;
        ready[a.ordinal()] = d.level().getGameTime() + a.length + (long) (a.again * (1 - .2 * d.worse()));
        d.getNavigation().stop();
        SlayerClips.play(d, a.clip);
        mark = d.getTarget();
        switch (a) {
            case SLAM, KICK, CAGE, CRADLE, REEL -> {
                d.glint(true);
                Forms.sound(d, Reg.DEMON_WARN, 1.1f, .9f);
            }
            case FAN, CROSS -> Forms.sound(d, Reg.THREAD, 1f, 1f);
            case HUSH -> Forms.sound(d, Reg.LULLABY, 1.6f, 1f);
            default -> { }
        }
    }

    private Vec3 ahead() { return Vec3.directionFromRotation(0, d.getYRot()); }
    private Vec3 hand(double up) { return d.position().add(ahead().scale(.7)).add(0, d.getBbHeight() * up, 0); }
    private RandomSource r() { return d.getRandom(); }

    private void strike(LivingEntity target) {
        t++;
        d.getNavigation().stop();
        Vec3 to = target.position().subtract(d.position()).multiply(1, 0, 1), f = ahead();
        double gap = to.length() - 2;
        int w = d.worse();
        float p = d.power();
        switch (art) {
            case FOLD -> {
                if (t < 8 || t > 11 && t < 15 || t > 18 && t < 21 || t > 24 && t < 31) d.face(target.position(), 14);
                if (t == 8 || t == 15 || t == 21) { landed = false; lunge(Mth.clamp(gap * .32, 0, .6)); roar(); }
                if (t == 30) { landed = false; lunge(Mth.clamp(gap * .38, 0, .9)); roar(); }
                if (t >= 9 && t <= 11 || t >= 16 && t <= 18 || t >= 22 && t <= 24) claw(3.2, 62, p * .6f);
                if (t >= 32 && t <= 35) claw(3.4, 52, p);
            }
            case SLAM -> {
                if (t < 15) d.face(target.position(), 10);
                if (t == 17) lunge(Mth.clamp(gap * .3, 0, .8));
                if (t == 11) Arts.patch(d, Arts.WAVE, d.position().add(f.scale(1.8)), 3.8, 8, p * 1.2f, .5);
                if (t == 19) { d.glint(false); roar(); com.messickmedia.slayercraft.core.Net.slamFx((net.minecraft.server.level.ServerLevel) d.level(), d.position().add(f.scale(1.6))); }
            }
            case BACK -> {
                if (t < 4) d.face(target.position(), 25);
                if (t == 4) { d.setDeltaMovement(-f.x * 1.15, .36, -f.z * 1.15); d.hasImpulse = true; }
            }

            // ---------------------------------------------------------------- threads
            case FAN -> {
                if (t < 6) d.face(target.position(), 24);
                if (t == 6) for (int i = -1 - w; i <= 1 + w; i++) Arts.strip(d, Arts.THREADS, d.position(), Arts.rot(f, i * 17), 13, .62, 10, p, .12);
                if (t == 16) Forms.sound(d, Reg.THREAD_CUT, 1.2f, 1f);
            }
            case CROSS -> {
                if (t < 6) d.face(target.position(), 24);
                if (t % 6 == 2 && t < 28) {                      // a line through him, from any side
                    Vec3 v = Arts.rot(new Vec3(1, 0, 0), r().nextInt(360));
                    Arts.strip(d, Arts.THREADS, target.position().subtract(v.scale(8)), v, 16, .7, 13, p, .12);
                }
                if (t >= 15 && t % 6 == 3) Forms.sound(target, Reg.THREAD_CUT, 1f, 1f + .1f * r().nextFloat());
            }
            case REEL -> {
                if (t < 9) d.face(target.position(), 24);
                if (t == 10) { d.glint(false); Forms.sound(d, Reg.THREAD, 1.2f, 1.3f); Arts.reel(d, target, p); }
                if (t == 22) Arts.strip(d, Arts.THREADS, d.position(), f, 6, 1.4, 7, p * .8f, .2);
            }
            case CAGE -> {
                d.face(target.position(), 14);
                if (t == 4) { Forms.sound(d, Reg.THREAD, 1.4f, .7f); Arts.cage(d, target.position(), 7.5, 34, p * 1.5f); }
                if (t == 38) { d.glint(false); Forms.sound(target, Reg.THREAD_CUT, 1.4f, .8f); }
            }

            // ---------------------------------------------------------------- balls
            case THROW -> {
                if (t < 12) d.face(target.position(), 24);
                if (t == 12) toss(target, 1 + w, 1.15);
            }
            case JUGGLE -> {
                d.face(target.position(), 20);
                if (t == 12 || t == 22 || t == 32) toss(target, 1 + w, 1.05 + .1 * (t / 10));
            }
            case SHOWER -> {
                d.face(target.position(), 20);
                if (t == 12 || t == 22 || t == 32) for (int i = -1; i <= 1; i++) {
                    Vec3 from = hand(.75).add(Arts.rot(f, 90).scale(i * 1.4));
                    Timeline.in(1 + Math.abs(i) * 3, () -> Arts.ball(d, from, target, 1, d.power() * .75f, .32f, 1.15));
                }
                if (t == 12 || t == 22 || t == 32) Forms.sound(d, Reg.TEMARI, 1.2f, .9f);
            }
            case KICK -> {
                if (t < 15) d.face(target.position(), 24);
                if (t == 4) { Vec3 at = target.position().subtract(d.position()).multiply(1, 0, 1); Arts.show(d, Arts.WAVE, d.position().add(at.normalize().scale(1.2)), d.position(), 1.2f, 12, 2); }
                if (t == 16) { d.glint(false); Forms.sound(d, Reg.TEMARI, 1.6f, .6f); Arts.ball(d, hand(.6), target, 3 + w, p * 1.35f, .62f, 1.5); }
            }

            // ---------------------------------------------------------------- arrows
            case POINT -> {
                if (t < 13) d.face(target.position(), 24);
                if (t == 9 && d.hasLineOfSight(target)) {
                    Vec3 v = Arts.rot(to.normalize(), r().nextBoolean() ? 80 : -80);
                    Forms.sound(d, Reg.ARROW, 1.2f, 1f);
                    Arts.shove(d, target, v.add(0, .05, 0), 9 + 2 * w, .95);
                    Vec3 lands = target.position().add(v.scale(8));
                    for (int i = 0; i < 2 + w; i++) Arts.patch(d, Arts.SHAFT, lands.add(r().nextGaussian() * 1.6, 0, r().nextGaussian() * 1.6), 1.2, 22 + i * 4, p * .8f, .1);
                }
            }
            case VOLLEY -> {
                d.face(target.position(), 18);
                if (t == 13) Forms.sound(d, Reg.ARROW, 1.2f, 1.2f);
                if (t >= 13 && t <= 13 + 4 * (3 + w) && (t - 13) % 4 == 0) {
                    Vec3 lead = target instanceof net.minecraft.server.level.ServerPlayer q ? q.getKnownMovement().multiply(9, 0, 9) : Vec3.ZERO;
                    Arts.patch(d, Arts.SHAFT, target.position().add(lead), 1.35, 15, p * .9f, .1);
                    if (w > 0) Arts.patch(d, Arts.SHAFT, target.position().add(r().nextGaussian() * 2.6, 0, r().nextGaussian() * 2.6), 1.2, 18, p * .8f, .1);
                }
            }
            case LIFT -> {
                d.face(target.position(), 18);
                if (t == 9 && d.hasLineOfSight(target)) {
                    Forms.sound(d, Reg.ARROW, 1.2f, .8f);
                    Arts.shove(d, target, new Vec3(0, 1, 0), 9, .62);                    // straight up, and then not up
                    Timeline.in(24, () -> { if (!d.broken() && d.isAlive()) { Arts.shove(d, target, new Vec3(0, -1, 0), 6, .5); Forms.sound(target, Reg.ARROW, 1f, 1.4f); } });
                    Timeline.in(26, () -> Arts.patch(d, Arts.SHAFT, target.position().subtract(0, 3, 0), 2.4, 12, d.power(), .15));
                }
            }
            case HERD -> {
                d.face(target.position(), 18);
                if (t == 9) Forms.sound(d, Reg.ARROW, 1.4f, .7f);
                if (t == 9 && d.hasLineOfSight(target)) for (int i = 0; i < 3; i++) {
                    int k = i;
                    Timeline.in(1 + i * 15, () -> { if (!d.broken() && d.isAlive()) Arts.shove(d, target, Arts.rot(to.normalize(), k == 0 ? 90 : k == 1 ? -90 : 180).add(0, .06, 0), 6, .95); });
                }
                if (t == 12) for (int i = 0; i < 6; i++) Arts.strip(d, Arts.ARROW, d.position(), Arts.rot(f, i * 60), 14, .7, 24, p, .15);
            }

            // ---------------------------------------------------------------- drums
            case CLAWS -> {
                if (t < 5) d.face(target.position(), 30);
                if (t == 2) Arts.strip(d, Arts.CLAWS, d.position().add(f.scale(.6)), f, 13, 1.5, 9, p, .18);
                if (t == 9 && w > 0) { Arts.strip(d, Arts.CLAWS, d.position(), Arts.rot(to.normalize(), 26), 13, 1.4, 9, p, .18); Arts.strip(d, Arts.CLAWS, d.position(), Arts.rot(to.normalize(), -26), 13, 1.4, 9, p, .18); }
                if (t == 9) drum(1);
                if (t == 11 || t == 18 && w > 0) Forms.sound(d, Reg.CLAW_RIP, 1.2f, 1f);
            }
            case TURN -> {
                if (t == 9) { drum(.75f); Arts.turn(d, (r().nextBoolean() ? 1 : -1) * (90 + 30 * w), .55); }
            }
            case ROLL -> {
                if (t >= 9 && t <= 33 && (t - 9) % 6 == 0) {
                    drum(1 + (t - 9) * .015f);
                    Arts.strip(d, Arts.CLAWS, d.position(), Arts.rot(to.normalize(), r().nextGaussian() * 9), 14, 1.3, 11, p * .8f, .18);
                    Forms.sound(d, Reg.CLAW_RIP, .8f, 1.1f);
                }
                if (t == 34) for (int i = 0; i < 8; i++) Arts.strip(d, Arts.CLAWS, d.position(), Arts.rot(f, i * 45), 11, .95, 13, p * 1.1f, .3);
                if (t == 47) { drum(.6f); Forms.sound(d, Reg.CLAW_RIP, 1.6f, .7f); }
            }
            case STAMP -> {
                if (t == 2) Arts.patch(d, Arts.WAVE, target.position(), 3.2, 12, p * 1.1f, .7);
                if (t == 9) { drum(.6f); Arts.turn(d, 180, .3); }
            }

            // ---------------------------------------------------------------- sleep
            case HUSH -> {
                if (t < 14) d.face(target.position(), 16);
                if (t == 8) Arts.lull(d, f, 15, 3.4);
            }
            case FLESH -> {
                if (t < 12) d.face(target.position(), 14);
                if (t == 10) { Forms.sound(d, Reg.BLOOD_ART, 1f, .7f); for (int k = -1; k <= 1; k++) for (int i = 0; i < 5; i++) if (k == 0 || w > 0) Arts.patch(d, Arts.FLESH, d.position().add(Arts.rot(f, k * 28).scale(2.6 + i * 2.3)), 1.25, 9 + i * 4, p, .45); }
                if (t >= 14 && t < 32 && t % 6 == 2) Forms.sound(d, Reg.BLOOD_HAND, 1f, .6f);
            }
            case BLOOM -> {
                d.face(target.position(), 14);
                if (t == 13) Forms.sound(d, Reg.BLOOD_ART, 1f, .8f);
                if (t >= 13 && t <= 29 && t % 5 == 3) { Arts.patch(d, Arts.FLESH, target.position(), 1.5, 16, p * .9f, .5); Forms.sound(target, Reg.BLOOD_HAND, .8f, .6f); }
            }
            case CRADLE -> {
                d.face(target.position(), 10);
                if (t == 4) for (int i = 0; i < 12; i++) { Vec3 v = Arts.rot(new Vec3(1, 0, 0), i * 30); Arts.patch(d, Arts.FLESH, d.position().add(v.scale(10.5)), 1.6, 12 + i % 2 * 3, p * .8f, .5); }
                if (t == 18) for (int i = 0; i < 9; i++) { Vec3 v = Arts.rot(new Vec3(1, 0, 0), i * 40 + 12); Arts.patch(d, Arts.FLESH, d.position().add(v.scale(6.8)), 1.6, 14, p * .8f, .5); }
                if (t == 32) for (int i = 0; i < 6; i++) { Vec3 v = Arts.rot(new Vec3(1, 0, 0), i * 60); Arts.patch(d, Arts.FLESH, d.position().add(v.scale(3.4)), 1.6, 12, p, .5); }
                if (t == 16 || t == 32 || t == 44) Forms.sound(d, Reg.BLOOD_HAND, 1.4f, .5f);
                if (t == 38) d.glint(false);
            }
        }
        if (art != null && t >= art.length) {
            art = null;
            d.glint(false);
            rest = 14 - 4 * w + r().nextInt(12 - 3 * w);
        }
    }

    private void toss(LivingEntity target, int bounces, double speed) {
        Forms.sound(d, Reg.TEMARI, 1.2f, 1f);
        Arts.ball(d, hand(.75), target, bounces, d.power() * .85f, .32f, speed);
    }

    private void drum(float pitch) { Forms.sound(d, Reg.DRUM, 1.8f, pitch); }
    private void roar() { Forms.sound(d, Reg.DEMON_ATTACK, 1f, d.getVoicePitch()); }

    private void lunge(double v) {
        Vec3 f = ahead();
        d.setDeltaMovement(d.getDeltaMovement().add(f.x * v, 0, f.z * v));
        d.hasImpulse = true;
    }

    private void claw(double reach, float half, float dmg) {
        if (landed) return;
        LivingEntity target = d.getTarget();
        Vec3 to = target.position().subtract(d.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z) - target.getBbWidth() / 2;
        float a = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        if (flat > reach || Math.abs(to.y) > 2.8 || flat > .9 && Mth.degreesDifferenceAbs(d.getYRot(), a) > half) return;
        landed = true;
        Arts.hit(d, target, dmg, false);
    }
}
