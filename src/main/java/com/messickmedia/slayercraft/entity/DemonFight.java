package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** How the demon fights: closes in fast, circles, picks its moment. Attack ticks match the demon clips in tools/anim/clips.py. */
final class DemonFight extends Fight {
    private enum Attack {
        RAKE("demon_rake", 24), FRENZY("demon_frenzy", 40), POUNCE("demon_pounce", 34), SLAM("demon_slam", 40), LEAPBACK("demon_leapback", 15), HOWL("demon_rage", 28),
        LASH("lash", 34), DIG("sink_down", 20), UNDER(null, 80), RISE("sink_up", 26), SPIT("spit", 34), BLOAT("bloat", 34), GNAW("gnaw", 22);
        final String clip;
        final int length;
        Attack(String clip, int length) { this.clip = clip; this.length = length; }
    }

    private final StrayDemon d;
    private Attack attack;
    private int t, rest = 10, repath, side = 1;
    private Attack last;
    private boolean landed, baiting;
    private long nextHowl, nextTrick;
    private boolean caught;

    DemonFight(StrayDemon d) {
        this.d = d;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    String move() { return attack == null ? "" : attack.name(); }

    @Override
    boolean busy() { return attack != null; }

    @Override
    boolean striking() {
        if (attack == null) return false;
        return switch (attack) {
            case RAKE -> t >= 8 && t <= 13;
            case FRENZY -> t >= 7 && t <= 11 || t >= 13 && t <= 17 || t >= 25 && t <= 30;
            case POUNCE -> t >= 14 && t <= 21;
            case SLAM -> t >= 17 && t <= 20;
            case GNAW -> t >= 6 && t <= 12;
            default -> false;
        };
    }

    @Override
    void cancel() {
        if (attack == Attack.UNDER || attack == Attack.DIG) d.under(false);
        attack = null;
        baiting = false;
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
        d.under(false);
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
        boolean sees = d.getSensing().hasLineOfSight(target) && !MistField.hides(target, d);
        DemonKind kind = d.kind();
        if (!d.raged() && d.getHealth() < d.getMaxHealth() * 0.35f && d.onGround()) {
            d.enrage();
            begin(Attack.HOWL);
        } else if (kind == DemonKind.HOWLER && sees && dist < 18 && d.level().getGameTime() > nextHowl) {
            nextHowl = d.level().getGameTime() + 700;
            begin(Attack.HOWL);
        } else if (trick(target, kind, dist, sees)) {
            return;
        } else if (dist > 3.4 && dist < (kind == DemonKind.STALKER ? 10 : 8.5) && kind != DemonKind.BRUTE && kind.ordinal() < DemonKind.LASHER.ordinal() && rest <= 0 && sees && d.onGround() && (baiting || d.getRandom().nextInt(kind == DemonKind.STALKER ? 8 : 14) == 0 && dist > 4.2) && turnFree(target)) {
            baiting = false;
            begin(Attack.POUNCE);
        } else if (dist > 3.0) {
            if (--repath <= 0 && !MistField.hides(target, d)) {
                boolean way = d.getNavigation().moveTo(target, 1.3);
                // no way to get there: not asked again five times a second
                repath = !way || d.getNavigation().getPath() != null && !d.getNavigation().getPath().canReach() ? 30 + d.getRandom().nextInt(15) : dist > 14 ? 20 : dist > 7 ? 9 : 5;
            }
        } else {
            d.getNavigation().stop();
            d.face(target.position(), 18);
            if (rest <= 0 && sees && turnFree(target)) {
                baiting = false;
                Attack a = kind.pack() ? Attack.GNAW : kind.spits() || kind == DemonKind.LASHER ? Attack.RAKE : kind == DemonKind.BRUTE ? (last != Attack.SLAM && d.getRandom().nextFloat() < 0.6f ? Attack.SLAM : Attack.RAKE)
                        : kind == DemonKind.STALKER && last != Attack.LEAPBACK && last != Attack.POUNCE && d.getRandom().nextFloat() < 0.5f ? Attack.LEAPBACK
                        : d.getRandom().nextFloat() < (last == Attack.FRENZY ? 0.15f : d.getHealth() < d.getMaxHealth() * 0.6f ? 0.6f : 0.4f) ? Attack.FRENZY : Attack.RAKE;
                begin(a);
            } else {
                if (d.getRandom().nextInt(30) == 0) side = -side;
                d.getMoveControl().strafe(dist < 2.0 ? -0.8f : dist > 2.7 ? 0.35f : 0f, (kind == DemonKind.STALKER ? 0.9f : kind == DemonKind.BRUTE ? 0.2f : 0.5f) * side);
            }
        }
    }

    /** What only this kind does. True if it has decided what to do this tick. */
    private boolean trick(LivingEntity target, DemonKind kind, double dist, boolean sees) {
        long now = d.level().getGameTime();
        boolean ready = now > nextTrick && rest <= 0 && d.onGround() && turnFree(target);
        switch (kind) {
            case LASHER -> {
                if (!ready || !sees || dist < 3.2 || dist > 8) return false;
                nextTrick = now + 70 + d.getRandom().nextInt(50);
                begin(Attack.LASH);
                return true;
            }
            case SINKER -> {
                if (!ready || dist < 3.5 || dist > 16 || d.isInWater() || !d.level().getBlockState(d.blockPosition().below()).isSolidRender(d.level(), d.blockPosition().below())) return false;
                nextTrick = now + 150 + d.getRandom().nextInt(80);
                begin(Attack.DIG);
                return true;
            }
            case SPITTER, BLOATER -> {
                if (ready && sees && dist > 3 && dist < 13) {
                    boolean big = kind == DemonKind.BLOATER;
                    nextTrick = now + (big ? 85 : 42) + d.getRandom().nextInt(34);
                    begin(big ? Attack.BLOAT : Attack.SPIT);
                    return true;
                }
                if (dist > 9 || !sees || dist < 2.2 && rest <= 0) return false;
                // never closer than it has to be
                d.face(target.position(), 18);
                if (d.getRandom().nextInt(40) == 0) side = -side;
                d.getNavigation().stop();
                d.getMoveControl().strafe(dist < 6 ? -.9f : 0, .45f * side);
                return true;
            }
            case GNAWER, BITER -> {
                if (rest > 0 || !sees || dist > 4.6 || dist < 1.4 || !d.onGround() || !turnFree(target)) return false;
                begin(Attack.GNAW);
                return true;
            }
            default -> { return false; }
        }
    }

    /** At most two demons swing at the same person at once. */
    private boolean turnFree(LivingEntity target) {
        int n = 0;
        for (StrayDemon o : d.level().getEntitiesOfClass(StrayDemon.class, target.getBoundingBox().inflate(9))) if (o != d && o.attacking() && o.getTarget() == target) n++;
        return n < (d.kind().pack() ? 3 : 2);
    }

    private void begin(Attack a) {
        attack = last = a;
        t = 0;
        landed = false;
        d.getNavigation().stop();
        if (a.clip != null) SlayerClips.play(d, a.clip);
        if (a == Attack.DIG) {
            Forms.sound(d, Reg.DEMON_DIG, 1f, 1f);
            Net.trickFx(d, d.position(), 0);
        }
        if (a == Attack.POUNCE || a == Attack.SLAM || a == Attack.LASH) {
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
                if (t == 9) { lunge(Mth.clamp(gap * 0.32, 0, 0.6)); roar(); }
                if (t >= 11 && t <= 13) claw(2.7, 60, 5, false);
            }
            case FRENZY -> {
                if (t < 8 || t > 11 && t < 14 || t > 17 && t < 26) d.face(target.position(), 14);
                if (t == 8 || t == 14) { landed = false; lunge(Mth.clamp(gap * 0.3, 0, 0.5)); roar(); }
                if (t == 26) { landed = false; lunge(Mth.clamp(gap * 0.34, 0, 0.7)); roar(); }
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
            case SLAM -> {
                if (t < 15) d.face(target.position(), 9);
                if (t == 17) lunge(Mth.clamp((gap - 0.4) * 0.3, 0, 0.7));
                if (t == 19) {
                    d.glint(false);
                    roar();
                    slam();
                }
            }
            case LEAPBACK -> {
                if (t < 4) d.face(target.position(), 25);
                if (t == 4) {
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
                    d.setDeltaMovement(-f.x * 0.95, 0.34, -f.z * 0.95);
                    d.hasImpulse = true;
                }
            }
            case LASH -> {
                if (t < 13) d.face(target.position(), 14);
                if (t == 14) {
                    d.glint(false);
                    caught = lash(target);
                }
                // reeled in
                if (caught && t >= 16 && t <= 21 && target.distanceTo(d) > 2.1) {
                    Vec3 in = d.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(.62);
                    target.setDeltaMovement(in.x, Math.max(.05, target.getDeltaMovement().y), in.z);
                    target.hurtMarked = true;
                }
            }
            case DIG -> {
                if (t < 5) d.face(target.position(), 14);
                if (t == 18) d.under(true);
                if (t == 20) {
                    begin(Attack.UNDER);
                    return;
                }
            }
            case UNDER -> {
                double far = to.length();
                if (t % 4 == 1) d.getNavigation().moveTo(target, 2.1);
                if (t % 14 == 0) Forms.sound(d, Reg.DEMON_DIG, .7f, .8f);
                if (t < 74 && (far > .9 || t < 14)) return;
                // it has stopped right under him: the pool spreads for a moment first
                d.getNavigation().stop();
                begin(Attack.RISE);
                t = -11;
                Net.trickFx(d, d.position(), 0);
                return;
            }
            case RISE -> {
                if (t < 0) return;
                if (t == 0) {
                    d.under(false);
                    SlayerClips.play(d, "sink_up");
                }
                if (t == 3) {
                    Forms.sound(d, Reg.DEMON_ERUPT, 1.2f, 1f);
                    Net.trickFx(d, d.position(), 1);
                    for (LivingEntity e : d.level().getEntitiesOfClass(LivingEntity.class, d.getBoundingBox().inflate(1.3, .8, 1.3))) {
                        if (!(e == target || e instanceof net.minecraft.world.entity.player.Player) || e.position().subtract(d.position()).horizontalDistance() > 1.9) continue;
                        Ef.demonHit(d, e, 7, true);
                        e.setDeltaMovement(e.getDeltaMovement().x, .62, e.getDeltaMovement().z);
                        e.hurtMarked = true;
                    }
                }
            }
            case SPIT, BLOAT -> {
                if (t < 15) d.face(target.position(), 16);
                if (t == 17) {
                    Forms.sound(d, Reg.DEMON_SPIT, 1f, 1f);
                    spit(target, 0);
                    if (d.raged() || attack == Attack.BLOAT) for (int i = 1; i <= 2; i++) spit(target, i);
                }
            }
            case GNAW -> {
                if (t < 6) d.face(target.position(), 30);
                if (t == 6) {
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot());
                    double v = Mth.clamp(to.length() * .24, .3, .95);
                    d.setDeltaMovement(f.x * v, .30, f.z * v);
                    d.hasImpulse = true;
                    Forms.sound(d, Reg.DEMON_ATTACK, .6f, 1.7f);
                }
                if (t >= 7 && t <= 12) claw(1.5, 80, 5, false);
                if (t == 14) {
                    // and away again before anyone can answer
                    Vec3 f = Vec3.directionFromRotation(0, d.getYRot() + (d.getRandom().nextBoolean() ? 45 : -45));
                    d.setDeltaMovement(-f.x * .62, .26, -f.z * .62);
                    d.hasImpulse = true;
                }
            }
            case HOWL -> {
                if (t < 10) d.face(target.position(), 12);
                if (t == 10) howl(target);
            }
        }
        if (t >= attack.length) {
            baiting = attack == Attack.LEAPBACK;
            attack = null;
            rest = baiting ? 1 : (int) ((7 + d.getRandom().nextInt(13) + (d.kind() == DemonKind.BRUTE ? 7 : 0)) * (d.raged() ? 0.45f : 1f));
        }
    }

    private void roar() { Forms.sound(d, Reg.DEMON_ATTACK, 0.9f, 1f); }

    /** Both fists into the ground: a ring that hits everyone standing in it. Jumping or stepping out is the answer. */
    private void slam() {
        Vec3 at = d.position().add(Vec3.directionFromRotation(0, d.getYRot()).scale(1.5));
        com.messickmedia.slayercraft.core.Net.slamFx((net.minecraft.server.level.ServerLevel) d.level(), at);
        for (LivingEntity e : d.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(3.4, 1.4, 3.4))) {
            if (e instanceof StrayDemon || !e.onGround() || e.position().subtract(at).horizontalDistance() > 3.3 || !(e == d.getTarget() || e instanceof net.minecraft.world.entity.player.Player)) continue;
            Ef.demonHit(d, e, 9 * d.kind().damage / 7f, true);
        }
    }

    /** Every demon that can hear it comes, and knows where you are. */
    private void howl(LivingEntity target) {
        Forms.sound(d, Reg.DEMON_WARN, 1.6f, d.kind() == DemonKind.HOWLER ? 0.7f : 0.9f);
        com.messickmedia.slayercraft.core.Net.howlFx(d);
        if (d.kind() != DemonKind.HOWLER) return;
        for (StrayDemon o : d.level().getEntitiesOfClass(StrayDemon.class, d.getBoundingBox().inflate(30, 12, 30))) if (o != d && o.getTarget() == null) o.setTarget(target);
    }

    /** Straight out of its mouth. A slayer in the middle of a form cuts it off short. */
    private boolean lash(LivingEntity target) {
        Forms.sound(d, Reg.DEMON_LASH, 1f, 1f);
        Vec3 from = d.position().add(0, d.getBbHeight() * .62, 0), at = target.position().add(0, target.getBbHeight() * .6, 0), to = at.subtract(from);
        float a = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        boolean hit = to.length() < 8.8 && Mth.degreesDifferenceAbs(d.getYRot(), a) < 13 && d.hasLineOfSight(target);
        Net.trickFx(d, hit ? at : from.add(Vec3.directionFromRotation(4, d.getYRot()).scale(8)), 2);
        if (!hit) return false;
        if (target instanceof net.minecraft.server.level.ServerPlayer p && d.level().getGameTime() < Reg.data(p).busyUntil) {
            Forms.sound(d, Reg.DEMON_HURT, 1f, 1.3f);
            d.addPosture(p, 40);
            cancel();
            d.stagger(20);
            return false;
        }
        float was = target.getHealth();
        Ef.demonHit(d, target, 3, true);
        return target.getHealth() < was;
    }

    /** Where he will be, not where he is. It can be walked out of. */
    private void spit(LivingEntity target, int n) {
        Vec3 v = target instanceof net.minecraft.world.entity.player.Player ? target.position().subtract(target.xOld, target.yOld, target.zOld).multiply(1, 0, 1) : target.getDeltaMovement().multiply(1, 0, 1);
        if (v.length() > .5) v = v.normalize().scale(.5);
        Vec3 at = target.position().add(v.scale(9)).add(n == 0 ? Vec3.ZERO : new Vec3(d.getRandom().nextGaussian() * 1.8, 0, d.getRandom().nextGaussian() * 1.8));
        var l = (net.minecraft.server.level.ServerLevel) d.level();
        Net.trickFx(d, at, 3);
        com.messickmedia.slayercraft.breath.Timeline.in(18, () -> {
            l.playSound(null, at.x, at.y, at.z, Reg.DEMON_SPLAT.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1f, 1f);
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.6, 1.4, 1.6))) if (d.isAlive()) Ef.demonHit(d, e, 5, true);
        });
        for (int i = 0; i < 7; i++) com.messickmedia.slayercraft.breath.Timeline.in(24 + i * 10, () -> {
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.4, .7, 1.4))) if (!e.isSpectator()) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 15, 1, false, false));
        });
    }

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
