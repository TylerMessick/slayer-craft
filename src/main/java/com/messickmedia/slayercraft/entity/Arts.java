package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerRoll;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The pieces Blood Demon Arts are made of. Everything that hurts is shown on the ground first, for as long as it takes to step out of it. */
public final class Arts {
    /** What a client draws. Order is the wire format. */
    public static final int THREADS = 0, CLAWS = 1, BALL = 2, ARROW = 3, FLESH = 4, HUSH = 5, CAGE = 6, REEL = 7, SHOVE = 8, TURN = 9, SHAFT = 10, WAVE = 11, SASH = 12, SICKLE = 13, FISH = 14, PRISON = 15, GALE = 16, BOLT = 17, WOOD = 18, FIST = 19, LOTUS = 20, FROST = 21, ICE = 22, CRESCENT = 23, MOONS = 24, TIDE = 25, PETAL = 26,
            // a player's own
            BRIAR = 27, FURROW = 28, ROSE = 29, CROWN = 30, SHADE = 31, POOL = 32, BARRAGE = 33, NIGHT = 34;

    static void show(Moon d, int look, Vec3 a, Vec3 b, float size, int delay, int life) { show(d, look, d.getId(), a, b, size, delay, life); }

    static void show(Moon d, int look, int who, Vec3 a, Vec3 b, float size, int delay, int life) { Net.art((ServerLevel) d.level(), look, who, a, b, size, delay, life); }

    private static boolean gone(Moon d) { return d.isRemoved() || !d.isAlive() || d.broken() || d.severed(); }

    private static Iterable<LivingEntity> near(Moon d, AABB box) {
        return d.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !(e instanceof StrayDemon) && (e == d.getTarget() || e instanceof ServerPlayer p && !p.isSpectator() && !p.isCreative()));
    }

    /** True if it drew blood. */
    static boolean hit(Moon d, LivingEntity e, float dmg, boolean unblockable) {
        float before = e.getHealth() + e.getAbsorptionAmount();
        Ef.demonHit(d, e, dmg, unblockable);
        return e.getHealth() + e.getAbsorptionAmount() < before;
    }

    /** CI only. */
    public static void shoveTest(Moon d, LivingEntity e) { throwBack(e, new Vec3(0, 1, -2)); }

    static void throwBack(LivingEntity e, Vec3 v) {
        if (SlayerRoll.past(e, null)) return;
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    /** A strip of ground, from here, that way: marked now, cut after the delay. High enough that only stepping aside, or a guard, helps. */
    static void strip(Moon d, int look, Vec3 from, Vec3 dir, double len, double half, int delay, float dmg, double up) {
        Vec3 f = dir.multiply(1, 0, 1).normalize(), to = from.add(f.scale(len));
        show(d, look, from, to, (float) half, delay, 12);
        Timeline.in(delay, () -> {
            if (gone(d)) return;
            for (LivingEntity e : near(d, new AABB(from, to).inflate(half + .4, 2.6, half + .4))) {
                Vec3 v = e.position().subtract(from);
                double along = v.x * f.x + v.z * f.z, off = Math.abs(v.x * f.z - v.z * f.x);
                if (along < -.3 || along > len + .3 || off > half + e.getBbWidth() / 2 || Math.abs(v.y) > 3) continue;
                if (hit(d, e, dmg, false)) throwBack(e, new Vec3(f.x * .35, up, f.z * .35));
            }
        });
    }

    /** A round patch of ground. */
    static void patch(Moon d, int look, Vec3 at, double r, int delay, float dmg, double up) {
        Vec3 on = floor(d, at);
        if (on == null) return;
        show(d, look, on, on, (float) r, delay, 16);
        Timeline.in(delay, () -> {
            if (gone(d)) return;
            for (LivingEntity e : near(d, new AABB(on, on).inflate(r + .4, 2.2, r + .4)))
                if (e.position().subtract(on).horizontalDistance() < r + e.getBbWidth() / 2 && e.getY() - on.y < 1.7 && hit(d, e, dmg, true)) throwBack(e, new Vec3(e.getDeltaMovement().x * .2, up, e.getDeltaMovement().z * .2));
        });
    }

    static Vec3 floor(Moon d, Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 2; k >= -5; k--) {
            p.set(at.x, Math.floor(at.y + .1) + k, at.z);
            VoxelShape s = d.level().getBlockState(p).getCollisionShape(d.level(), p);
            if (!s.isEmpty()) return k == 2 ? null : new Vec3(at.x, p.getY() + s.max(net.minecraft.core.Direction.Axis.Y), at.z);
        }
        return null;
    }

    /** A ball that goes straight for someone, passes, and comes back at him: harder each time. A guard turns it, and then it is spent. */
    static void ball(Moon d, Vec3 from, LivingEntity at, int bounces, float dmg, float r, double speed) { ball(d, BALL, from, at, bounces, dmg, r, speed); }

    static void ball(Moon d, int look, Vec3 from, LivingEntity at, int bounces, float dmg, float r, double speed) {
        if (gone(d) || at == null || !at.isAlive()) return;
        Vec3 aim = at.position().add(at instanceof ServerPlayer p ? p.getKnownMovement().multiply(4, 0, 4) : Vec3.ZERO).add(0, at.getBbHeight() * .55, 0), to = aim.add(aim.subtract(from).normalize().scale(3.4));
        var seen = d.level().clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, d));
        Vec3 end = seen.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? to : seen.getLocation().subtract(to.subtract(from).normalize().scale(r));
        int ticks = Math.max(3, (int) Math.ceil(from.distanceTo(end) / speed));
        show(d, look, from, end, r, 0, ticks);
        boolean[] spent = {false};
        for (int i = 1; i <= ticks; i++) {
            Vec3 a = from.lerp(end, (i - 1) / (double) ticks), b = from.lerp(end, i / (double) ticks);
            Timeline.in(i, () -> {
                if (spent[0] || gone(d)) return;
                for (LivingEntity e : near(d, new AABB(a, b).inflate(r + .3))) {
                    if (e.getBoundingBox().inflate(r + .1).clip(a, b).isEmpty() && !e.getBoundingBox().inflate(r + .1).contains(b)) continue;
                    spent[0] = true;
                    boolean hurt = hit(d, e, dmg, false);
                    if (hurt && look == SICKLE && e instanceof LivingEntity v) v.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 1));
                    if (hurt && look != FISH) throwBack(e, end.subtract(from).normalize().multiply(.8, 0, .8).add(0, .28, 0));
                    else if (!hurt) Net.clashFx((ServerLevel) d.level(), b, 3);
                }
            });
        }
        Timeline.in(ticks, () -> {
            if (gone(d)) return;
            if (look != FISH) d.level().playSound(null, end.x, end.y, end.z, look == SICKLE ? Reg.SASH.get() : Reg.TEMARI.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1f, 1.1f + .1f * d.getRandom().nextFloat());
            if (bounces > 0 && !spent[0]) ball(d, look, end, at, bounces - 1, dmg * 1.12f, r, speed * 1.12);
        });
    }

    /** An arrow lays itself on him, and he goes where it points. */
    static void shove(Moon d, LivingEntity e, Vec3 way, int ticks, double force) {
        Vec3 v = way.normalize();
        show(d, SHOVE, e.getId(), e.position(), v, 1, 6, ticks);
        for (int i = 0; i < ticks; i++) Timeline.in(6 + i, () -> {
            if (gone(d) || !e.isAlive() || e instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) return;
            Vec3 m = e.getDeltaMovement();
            throwBack(e, new Vec3(m.x * .4 + v.x * force, v.y > .3 ? v.y * force * .9 : m.y + v.y * force, m.z * .4 + v.z * force));
        });
        // thrown against something: that is what hurts
        Timeline.in(7 + ticks, () -> { if (!gone(d) && e.horizontalCollision && e.distanceToSqr(d) < 900) hit(d, e, d.power() * .7f, true); });
    }

    /** Threads all round, closing. Outside or right up against the weaver are the only good places. */
    static void cage(Moon d, Vec3 at, double r, int close, float dmg) {
        Vec3 on = floor(d, at);
        if (on == null) return;
        show(d, CAGE, on, on, (float) r, close, 12);
        // the wall itself: walking through it is a bad idea all the while
        for (int i = 8; i < close; i += 4) {
            double now = r * (1 - .72 * i / close);
            Timeline.in(i, () -> {
                if (gone(d)) return;
                for (LivingEntity e : near(d, new AABB(on, on).inflate(now + 1.2, 3.4, now + 1.2))) {
                    double off = e.position().subtract(on).horizontalDistance();
                    if (Math.abs(off - now) > .55) continue;
                    Vec3 in = on.subtract(e.position()).multiply(1, 0, 1).normalize();
                    if (hit(d, e, dmg * .4f, true)) throwBack(e, new Vec3(in.x * .4, .12, in.z * .4));
                }
            });
        }
        Timeline.in(close, () -> {
            if (gone(d)) return;
            for (LivingEntity e : near(d, new AABB(on, on).inflate(r, 3.2, r))) if (e.position().subtract(on).horizontalDistance() < r * .34 && e.getY() - on.y < 2.2) hit(d, e, dmg, true);
        });
    }

    /** A thread finds him, and he comes along. */
    static void reel(Moon d, LivingEntity e, float dmg) {
        if (e.distanceTo(d) > 17 || !d.hasLineOfSight(e)) return;
        if (e instanceof ServerPlayer p && p.level().getGameTime() < Reg.data(p).busyUntil) {        // a form cuts it
            Net.clashFx((ServerLevel) d.level(), e.position().add(0, 1.2, 0), 3);
            d.addPosture(p, 30);
            return;
        }
        show(d, REEL, e.getId(), d.position(), e.position(), 1, 0, 14);
        for (int i = 9; i < 14; i++) Timeline.in(i, () -> {
            if (gone(d) || !e.isAlive() || e.distanceTo(d) < 2.6) return;
            Vec3 in = d.position().subtract(e.position()).multiply(1, 0, 1).normalize();
            throwBack(e, new Vec3(in.x * 1.05, .10, in.z * 1.05));
        });
        Timeline.in(16, () -> { if (!gone(d) && e.distanceTo(d) < 5) hit(d, e, dmg, false); });
    }

    /** A ball of water that has no floor. Fighting it is the way out, and so is a friend's blade. */
    static void prison(Moon d, LivingEntity e, int ticks) {
        if (e.distanceTo(d) > 22 || !d.hasLineOfSight(e)) return;
        show(d, PRISON, e.getId(), e.position(), e.position(), 1.5f, 12, ticks);
        Vec3 was = e.position();
        Timeline.in(12, () -> {
            if (gone(d) || e.position().distanceTo(was) > 2.2 || SlayerRoll.past(e, d)) return;                       // he moved in time
            if (e instanceof ServerPlayer p) sleepless(p, ticks);
            for (int i = 0; i < ticks; i += 10) Timeline.in(1 + i, () -> { if (!gone(d) && e.isAlive() && (!(e instanceof ServerPlayer p) || p.level().getGameTime() < Reg.data(p).asleep)) hit(d, e, d.power() * .16f, true); });
        });
    }

    /** Held, but wide awake: no form, no footing. Shaken off like sleep. */
    private static void sleepless(ServerPlayer p, int ticks) {
        SlayerData s = Reg.data(p);
        long now = p.level().getGameTime();
        if (now < s.wakeful || p.isCreative()) return;
        s.asleep = now + ticks;
        s.drowning = true;
        Net.asleep(p, -ticks);
    }

    /** Everything in front of it is somewhere else a moment later. */
    static void gust(Moon d, Vec3 way, double len, double half, double force, double up, float dmg) {
        Vec3 from = d.position(), f = way.multiply(1, 0, 1).normalize();
        show(d, GALE, from, from.add(f.scale(len)), (float) half, 12, 14);
        Timeline.in(12, () -> {
            if (gone(d)) return;
            for (LivingEntity e : near(d, new AABB(from, from.add(f.scale(len))).inflate(half, 4, half))) {
                Vec3 v = e.position().subtract(from);
                double along = v.x * f.x + v.z * f.z, off = Math.abs(v.x * f.z - v.z * f.x);
                if (along < -.5 || along > len || off > half * (.4 + .6 * along / len) + .5) continue;
                hit(d, e, dmg, false);
                throwBack(e, new Vec3(f.x * force, up, f.z * force));
            }
        });
    }

    /** Cold that stays: it slows, then it bites. */
    static void frost(Moon d, Vec3 at, double r, int life) {
        Vec3 on = floor(d, at);
        if (on == null) return;
        show(d, FROST, on, on, (float) r, 14, life);
        for (int i = 14; i < life; i += 10) Timeline.in(i, () -> {
            if (d.isRemoved() || !d.isAlive()) return;
            for (LivingEntity e : near(d, new AABB(on, on).inflate(r, 3, r))) {
                if (e.position().subtract(on).horizontalDistance() > r || SlayerRoll.rolling(e)) continue;
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 24, 1, false, false));
                e.setTicksFrozen(Math.min(180, e.getTicksFrozen() + 40));
                hit(d, e, d.power() * .12f, true);
            }
        });
    }

    /** It was there. It is here. */
    static void rush(Moon d, Vec3 to, int ticks) {
        Vec3 from = d.position(), v = to.subtract(from).multiply(1, 0, 1);
        double each = Math.min(v.length(), 18) / ticks;
        Vec3 step = v.normalize().scale(each);
        for (int i = 0; i < ticks; i++) Timeline.in(1 + i, () -> {
            if (gone(d)) return;
            d.setDeltaMovement(step.x, d.onGround() ? .04 : d.getDeltaMovement().y, step.z);
            d.hasImpulse = true;
        });
        Timeline.in(ticks + 1, () -> { if (!d.isRemoved()) d.setDeltaMovement(0, d.getDeltaMovement().y, 0); });
    }

    /** The room goes round, and everybody in it goes with it. */
    static void turn(Moon d, float deg, double force) {
        show(d, TURN, d.position(), new Vec3(deg, 0, 0), 24, 0, 8);
        for (LivingEntity e : near(d, d.getBoundingBox().inflate(24, 10, 24))) {
            Vec3 v = e.position().subtract(d.position()).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-v.z, 0, v.x).scale(Math.signum(deg) * force);
            for (int i = 0; i < 6; i++) Timeline.in(1 + i, () -> { if (!gone(d) && e.isAlive()) throwBack(e, new Vec3(side.x, Math.max(e.getDeltaMovement().y, .06), side.z)); });
        }
    }

    /** Her voice. Whoever is in front of her when it gets there falls asleep on his feet. */
    static void lull(Moon d, Vec3 way, double len, double half) {
        Vec3 from = d.position(), f = way.multiply(1, 0, 1).normalize();
        show(d, HUSH, from, from.add(f.scale(len)), (float) half, 14, 20);
        java.util.HashSet<Integer> heard = new java.util.HashSet<>();
        for (int i = 0; i < 10; i++) {
            double at = len * i / 9;
            Timeline.in(14 + i * 2, () -> {
                if (gone(d)) return;
                for (LivingEntity e : near(d, new AABB(from, from.add(f.scale(len))).inflate(half, 4, half))) {
                    Vec3 v = e.position().subtract(from);
                    double along = v.x * f.x + v.z * f.z, off = Math.abs(v.x * f.z - v.z * f.x);
                    if (Math.abs(along - at) > 1.4 || off > half * (.35 + .65 * at / len) || heard.contains(e.getId()) || SlayerRoll.past(e, d)) continue;
                    heard.add(e.getId());
                    if (e instanceof ServerPlayer p) sleep(p, 70 + 12 * d.worse());
                }
            });
        }
    }

    // ---------------------------------------------------------------- sleep
    /** He cannot breathe a form or raise his sword until he wakes: pain wakes him, and so does fighting it. */
    public static void sleep(ServerPlayer p, int ticks) {
        SlayerData s = Reg.data(p);
        long now = p.level().getGameTime();
        if (now < s.wakeful || now < s.asleep || p.isCreative()) return;
        s.asleep = now + ticks;
        Net.asleep(p, ticks);
        Forms.sound(p, Reg.LULLABY, .8f, 1.2f);
    }

    /** One pull toward waking. */
    public static void stir(ServerPlayer p, int by) {
        SlayerData s = Reg.data(p);
        long now = p.level().getGameTime();
        if (now >= s.asleep) return;
        s.asleep -= by;
        if (now < s.asleep) return;
        wake(p, s, now);
    }

    public static void wake(ServerPlayer p, SlayerData s, long now) {
        s.asleep = 0;
        s.drowning = false;
        s.wakeful = now + 100;
        Net.asleep(p, 0);
    }

    public static void sleeping(ServerPlayer p, SlayerData s, long now) {
        if (s.asleep == 0) return;
        if (now >= s.asleep || !p.isAlive()) {
            wake(p, s, now);
            return;
        }
        if (s.drowning) {
            p.setDeltaMovement(0, .02, 0);
            p.setAirSupply(Math.max(0, p.getAirSupply() - 4));
            if (now % 4 == 0) p.hurtMarked = true;
            return;
        }
        p.setDeltaMovement(p.getDeltaMovement().multiply(.3, 1, .3));
        if (now % 5 == 0) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 8, 5, false, false, false));
    }

    static Vec3 rot(Vec3 v, double deg) { return v.yRot((float) (-deg * Mth.DEG_TO_RAD)); }

    private Arts() {}
}
