package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** How Lower Six fights. Ticks match its clips in tools/anim (clips.py, six_arms.py). Faster, and freer with its hands, for every pair of arms it has lost. */
public final class SixFight extends Fight {
    public static final int RECOIL = 7;

    /** Order matters: the number of the move plus one is what clients are told. */
    public enum Move {
        FOLD("six_fold", 46), GRASP("six_grasp", 38), PALMS("six_palms", 44), CALL("six_call", 26), POUNCE("demon_pounce", 34), WAIL("demon_rage", 28);
        public final String clip;
        final int length;
        Move(String clip, int length) { this.clip = clip; this.length = length; }
    }

    private final LowerSix d;
    private Move move, last;
    private int t, rest = 24, repath, side = 1;
    private boolean landed, wail;
    private long nextArt;

    SixFight(LowerSix d) {
        this.d = d;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override String move() { return move == null ? "" : move.name(); }
    @Override boolean busy() { return move != null; }

    @Override
    boolean striking() {
        return move == Move.FOLD && (t >= 8 && t <= 12 || t >= 15 && t <= 18 || t >= 21 && t <= 24 || t >= 31 && t <= 35) || move == Move.POUNCE && t >= 14 && t <= 21;
    }

    @Override
    void cancel() {
        move = null;
        rest = 12 + d.getRandom().nextInt(6);
        d.glint(false);
    }

    /** After losing a pair of arms: everything else waits. */
    void wail() {
        cancel();
        wail = true;
        rest = 0;
    }

    private int lost() { return 2 - d.pairs(); }

    @Override public boolean canUse() { return d.getTarget() != null && d.getTarget().isAlive() && !d.severed(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() { d.setAggressive(true); }

    @Override
    public void stop() {
        d.setAggressive(false);
        d.getNavigation().stop();
        move = null;
        d.glint(false);
    }

    @Override
    public void tick() {
        LivingEntity target = d.getTarget();
        if (target == null) return;
        if (d.broken() || d.staggered() && move == null) {
            d.getNavigation().stop();
            return;
        }
        if (move != null) {
            strike(target);
            return;
        }
        if (wail && d.onGround()) {
            wail = false;
            begin(Move.WAIL);
            return;
        }
        if (rest > 0) rest--;
        double dist = d.distanceTo(target);
        d.getLookControl().setLookAt(target, 40, 40);
        boolean sees = d.getSensing().hasLineOfSight(target) && !MistField.hides(target, d);
        long now = d.level().getGameTime();
        var r = d.getRandom();
        if (rest <= 0 && sees && dist < 22 && now > nextArt && d.onGround() && (dist > 5 || r.nextFloat() < .4f)) {
            nextArt = now + 170 - 45L * lost();
            begin(last == Move.PALMS || last != Move.CALL && r.nextBoolean() ? Move.CALL : Move.PALMS);
        } else if (dist > 5 && dist < 11 && rest <= 0 && sees && d.onGround() && r.nextInt(10) == 0) {
            begin(Move.POUNCE);
        } else if (dist > 3.7) {
            if (--repath <= 0 && !MistField.hides(target, d)) {
                repath = dist > 14 ? 12 : 4;
                d.getNavigation().moveTo(target, dist > 7 ? 1.45 : 1.15);
            }
        } else {
            d.getNavigation().stop();
            d.face(target.position(), 16);
            if (rest <= 0 && sees) begin(last != Move.GRASP && r.nextFloat() < .38f ? Move.GRASP : Move.FOLD);
            else {
                if (r.nextInt(30) == 0) side = -side;
                d.getMoveControl().strafe(dist < 2.4 ? -.7f : dist > 3.2 ? .35f : 0f, .45f * side);
            }
        }
    }

    private void begin(Move m) {
        move = last = m;
        t = 0;
        landed = false;
        d.getNavigation().stop();
        d.act(m.ordinal() + 1);
        SlayerClips.play(d, m.clip);
        if (m == Move.GRASP || m == Move.POUNCE) {
            d.glint(true);
            Forms.sound(d, Reg.DEMON_WARN, 1.1f, .8f);
        }
        if (m == Move.PALMS || m == Move.CALL) Forms.sound(d, Reg.BLOOD_ART, 1f, m == Move.CALL ? 1.15f : .95f);
    }

    private void strike(LivingEntity target) {
        t++;
        d.getNavigation().stop();
        Vec3 to = target.position().subtract(d.position()).multiply(1, 0, 1);
        double gap = to.length() - 2.2;
        switch (move) {
            case FOLD -> {
                if (t < 8 || t > 11 && t < 15 || t > 18 && t < 21 || t > 24 && t < 31) d.face(target.position(), 13);
                if (t == 8 || t == 15 || t == 21) { landed = false; lunge(Mth.clamp(gap * .30, 0, .55)); roar(); }
                if (t == 30) { landed = false; lunge(Mth.clamp(gap * .36, 0, .85)); roar(); }
                if (t >= 9 && t <= 11 || t >= 22 && t <= 24 || t >= 16 && t <= 18 && d.pairs() == 2) claw(3.5, 62, 4, false);        // the second beat belongs to the high pair
                if (t >= 32 && t <= 35) claw(3.7, 52, 4 + d.pairs() * 1.5f, false);
            }
            case GRASP -> {
                if (t < 14) d.face(target.position(), 17);
                if (t == 15) { d.glint(false); lunge(Mth.clamp(to.length() * .22, .35, 1.1)); roar(); }
                if (t >= 16 && t <= 20 && !landed && claw(3.8, 46, 7, true)) {
                    Vec3 v = to.normalize();
                    target.setDeltaMovement(v.x * 1.0, .55, v.z * 1.0);
                    target.hurtMarked = true;
                }
            }
            case PALMS -> {
                if (t < 14) d.face(target.position(), 12);
                if (t == 16) {
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
                    Net.slamFx((ServerLevel) d.level(), d.position().add(f.scale(1.3)));
                    for (int fan = -1; fan <= 1; fan++) {
                        if (fan != 0 && lost() == 0) continue;
                        Vec3 v = f.yRot(fan * .42f);
                        double y = d.getY();
                        for (int i = 0; i < 9 + lost(); i++) {
                            double r = 2.4 + i * 1.35;
                            d.hand(d.getX() + v.x * r, y, d.getZ() + v.z * r, 9 + i * 2, 1.0f, 6);
                        }
                    }
                }
            }
            case CALL -> {
                d.face(target.position(), 10);
                if (t == 10) d.callUnder(3 + lost());
            }
            case POUNCE -> {
                if (t < 12) d.face(target.position(), 20);
                if (t == 13) {
                    d.glint(false);
                    double reach = Mth.clamp((to.length() - 1) * .165, .45, 1.5);
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
                    d.setDeltaMovement(f.x * reach, .42, f.z * reach);
                    d.hasImpulse = true;
                    roar();
                }
                if (t >= 14 && t <= 21) claw(2.7, 80, 6, true);
            }
            case WAIL -> {
                if (t == 11) {
                    Net.howlFx(d);
                    Forms.sound(d, Reg.SIX_WAIL, 1.8f, 1f);
                    for (ServerPlayer p : d.level().getEntitiesOfClass(ServerPlayer.class, d.getBoundingBox().inflate(6, 3, 6))) {
                        if (p.isSpectator() || p.isCreative()) continue;
                        Vec3 v = p.position().subtract(d.position()).multiply(1, 0, 1).normalize();
                        p.setDeltaMovement(v.x * 1.25, .38, v.z * 1.25);
                        p.hurtMarked = true;
                    }
                    ring(3.0, 9, 16);
                    if (lost() == 2) ring(6.2, 15, 30);
                }
            }
        }
        if (t >= move.length) {
            move = null;
            rest = 14 - lost() * 4 + d.getRandom().nextInt(12 - lost() * 3);
        }
    }

    private void ring(double r, int n, int delay) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            d.hand(d.getX() + Math.cos(a) * r, d.getY(), d.getZ() + Math.sin(a) * r, delay + i % 2, 1.0f, 6);
        }
    }

    private void roar() { Forms.sound(d, Reg.DEMON_ATTACK, 1f, .72f); }

    private void lunge(double v) {
        Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
        d.setDeltaMovement(d.getDeltaMovement().add(f.x * v, 0, f.z * v));
        d.hasImpulse = true;
    }

    /** True if it did damage. */
    private boolean claw(double reach, float half, float dmg, boolean unblockable) {
        if (landed) return false;
        LivingEntity target = d.getTarget();
        Vec3 to = target.position().subtract(d.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z) - target.getBbWidth() / 2;
        float a = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        if (flat > reach || Math.abs(to.y) > 2.8 || flat > .9 && Mth.degreesDifferenceAbs(d.getYRot(), a) > half) return false;
        landed = true;
        float before = target.getHealth();
        Ef.demonHit(d, target, dmg * 1.4f, unblockable);
        return target.getHealth() < before;
    }
}
