package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** How the demon fights: closes in fast, circles, picks its moment. Attack ticks match the demon clips in tools/anim/clips.py. */
final class DemonFight extends Goal {
    private enum Attack {
        RAKE("demon_rake", 24), FRENZY("demon_frenzy", 40), POUNCE("demon_pounce", 34);
        final String clip;
        final int length;
        Attack(String clip, int length) { this.clip = clip; this.length = length; }
    }

    private final StrayDemon d;
    private Attack attack;
    private int t, rest = 10, repath, side = 1;
    private Attack last;
    private boolean landed;

    DemonFight(StrayDemon d) {
        this.d = d;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    boolean busy() { return attack != null; }

    boolean striking() {
        if (attack == null) return false;
        return switch (attack) {
            case RAKE -> t >= 8 && t <= 13;
            case FRENZY -> t >= 7 && t <= 11 || t >= 13 && t <= 17 || t >= 25 && t <= 30;
            case POUNCE -> t >= 14 && t <= 21;
        };
    }

    void cancel() {
        attack = null;
        rest = 14 + d.getRandom().nextInt(8);
        d.glint(false);
    }

    @Override
    public boolean canUse() { return d.getTarget() != null && d.getTarget().isAlive() && !d.severed(); }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() { d.setAggressive(true); }

    @Override
    public void stop() {
        d.setAggressive(false);
        d.getNavigation().stop();
        attack = null;
        d.glint(false);
    }

    @Override
    public void tick() {
        LivingEntity target = d.getTarget();
        if (target == null) return;
        if (d.broken() || d.staggered()) {
            d.getNavigation().stop();
            return;
        }
        if (attack != null) {
            strike(target);
            return;
        }
        if (rest > 0) rest--;
        double dist = d.distanceTo(target);
        d.getLookControl().setLookAt(target, 40, 40);
        boolean sees = d.getSensing().hasLineOfSight(target);
        if (dist > 4.2 && dist < 8.5 && rest <= 0 && sees && d.onGround() && d.getRandom().nextInt(14) == 0 && turnFree(target)) {
            begin(Attack.POUNCE);
        } else if (dist > 3.0) {
            if (--repath <= 0) {
                repath = dist > 14 ? 14 : 5;
                d.getNavigation().moveTo(target, 1.3);
            }
        } else {
            d.getNavigation().stop();
            d.face(target.position(), 18);
            if (rest <= 0 && sees && turnFree(target)) {
                Attack a = d.getRandom().nextFloat() < (last == Attack.FRENZY ? 0.15f : d.getHealth() < d.getMaxHealth() * 0.6f ? 0.6f : 0.4f) ? Attack.FRENZY : Attack.RAKE;
                begin(a);
            } else {
                if (d.getRandom().nextInt(30) == 0) side = -side;
                d.getMoveControl().strafe(dist < 2.0 ? -0.55f : dist > 2.7 ? 0.35f : 0f, 0.5f * side);
            }
        }
    }

    /** At most two demons swing at the same person at once. */
    private boolean turnFree(LivingEntity target) {
        int n = 0;
        for (StrayDemon o : d.level().getEntitiesOfClass(StrayDemon.class, target.getBoundingBox().inflate(9))) if (o != d && o.attacking() && o.getTarget() == target) n++;
        return n < 2;
    }

    private void begin(Attack a) {
        attack = last = a;
        t = 0;
        landed = false;
        d.getNavigation().stop();
        SlayerClips.play(d, a.clip);
        if (a == Attack.POUNCE) {
            d.glint(true);
            Forms.sound(d, Reg.DEMON_WARN, 1f, 1f);
        }
    }

    private void strike(LivingEntity target) {
        t++;
        d.getNavigation().stop();
        Vec3 to = target.position().subtract(d.position()).multiply(1, 0, 1);
        double gap = to.length() - 1.5;
        switch (attack) {
            case RAKE -> {
                if (t < 9) d.face(target.position(), 16);
                if (t == 9) { lunge(Mth.clamp(gap * 0.32, 0.12, 0.6)); roar(); }
                if (t >= 11 && t <= 13) claw(2.7, 60, 5, false);
            }
            case FRENZY -> {
                if (t < 8 || t > 11 && t < 14 || t > 17 && t < 26) d.face(target.position(), 14);
                if (t == 8 || t == 14) { landed = false; lunge(Mth.clamp(gap * 0.3, 0.1, 0.5)); roar(); }
                if (t == 26) { landed = false; lunge(Mth.clamp(gap * 0.34, 0.15, 0.7)); roar(); }
                if (t >= 9 && t <= 11 || t >= 15 && t <= 17) claw(2.6, 65, 4, false);
                if (t >= 27 && t <= 30) claw(2.8, 50, 6, false);
            }
            case POUNCE -> {
                if (t < 12) d.face(target.position(), 20);
                if (t == 13) {
                    d.glint(false);
                    double reach = Mth.clamp(to.length() * 0.165, 0.45, 1.25);
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
                    d.setDeltaMovement(f.x * reach, 0.40, f.z * reach);
                    d.hasImpulse = true;
                    roar();
                }
                if (t >= 14 && t <= 21) claw(2.1, 80, 7, true);
            }
        }
        if (t >= attack.length) {
            attack = null;
            rest = 7 + d.getRandom().nextInt(13);
        }
    }

    private void roar() { Forms.sound(d, Reg.DEMON_ATTACK, 0.9f, 1f); }

    private void lunge(double v) {
        Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
        d.setDeltaMovement(d.getDeltaMovement().add(f.x * v, 0, f.z * v));
        d.hasImpulse = true;
    }

    private void claw(double reach, float half, float dmg, boolean unblockable) {
        if (landed) return;
        LivingEntity target = d.getTarget();
        if (target == null) return;
        Vec3 to = target.position().subtract(d.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z) - target.getBbWidth() / 2;
        float a = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        if (flat > reach || Math.abs(to.y) > 2.2 || flat > 0.8 && Mth.degreesDifferenceAbs(d.getYRot(), a) > half) return;
        landed = true;
        Ef.demonHit(d, target, dmg * (float) (d.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) / 5.0), unblockable);
    }
}
