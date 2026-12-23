package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.Arts;
import com.messickmedia.slayercraft.entity.Swordsman;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Two Blood Demon Arts for a player: Thorn, which holds and drinks, and Shadow, which is never where you look. */
final class DemonArts {
    static void perform(ServerPlayer p, Form f, float base) {
        ServerLevel l = p.serverLevel();
        base = Math.max(base, 7);
        final float b = base;
        switch (f) {
            // three lengths of briar, out and across
            case BRIAR_LASH -> {
                Forms.at(p, 5, () -> {
                    Forms.sound(p, Reg.BRIAR, 1f, 1.1f);
                    for (int s = -1; s <= 1; s++) show(l, Arts.BRIAR, p, p.position().add(0, .1, 0), p.position().add(Vec3.directionFromRotation(0, p.getYRot() + s * 24).scale(s == 0 ? 9 : 7.5)), .8f, 2, 17);
                });
                for (int t = 8; t <= 10; t++) Forms.at(p, t, () -> Forms.arc(p, f, 8.2, 38, 1.7f * b, 20, 8));
            }
            // the ground opens in a line, and what comes out of it does not let go
            case THORN_FURROW -> {
                Forms.at(p, 7, () -> {
                    Vec3 dir = Vec3.directionFromRotation(0, p.getYRot());
                    Vec3 from = p.position().add(dir);
                    Forms.sound(p, Reg.BRIAR, 1.2f, .8f);
                    show(l, Arts.FURROW, p, from, from.add(dir.scale(15)), 1.5f, 3, 34);
                    for (int i = 0; i < 6; i++) {
                        Vec3 at = from.add(dir.scale(1.5 + i * 2.4));
                        Forms.at(p, 3 + i, () -> burst(p, f, at, 1.9, 1.9f * b, 26, 9, t -> hold(t, 36)));
                    }
                });
            }
            // a seed that opens where you look, drags everyone in, and bursts
            case BLOOD_ROSE -> Forms.at(p, 9, () -> {
                // under whoever he looks at; the ground behind them is only for when there is nobody
                LivingEntity who = ahead(p, 16);
                Vec3 at = ground(l, who != null ? who.position().add(0, .2, 0) : aim(p, 16));
                Forms.sound(p, Reg.ROSE, 1.2f, 1f);
                show(l, Arts.ROSE, p, at, p.getEyePosition(), 4.2f, 26, 16);
                for (int t = 8; t < 26; t += 2) Forms.at(p, t, () -> {
                    for (LivingEntity o : Forms.near(p, at, 6.5)) if (!o.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) && !(o instanceof com.messickmedia.slayercraft.entity.Moon)) {
                        Vec3 in = at.subtract(o.position()).multiply(1, 0, 1);
                        if (in.length() < .8) continue;
                        in = in.normalize().scale(.30);
                        o.setDeltaMovement(in.x, o.getDeltaMovement().y, in.z);
                        o.hurtMarked = true;
                    }
                });
                Forms.at(p, 26, () -> {
                    Forms.sound(p, Reg.BRIAR, 1.4f, 1.3f);
                    burst(p, f, at, 4.6, 3.2f * b, 44, 1, t -> hold(t, 20));
                });
            });
            // everything for ten blocks round is garden, and the garden is hungry
            case CROWN_OF_BRIARS -> Forms.at(p, 14, () -> {
                Vec3 at = p.position();
                Forms.sound(p, Reg.BRIAR, 1.8f, .6f);
                show(l, Arts.CROWN, p, at, at, 9.5f, 6, 110);
                for (int t = 6; t < 104; t += 12) {
                    boolean first = t == 6;
                    Forms.at(p, t, () -> {
                        int n = burst(p, f, at, 9.5, (first ? 2.4f : .8f) * b, first ? 40 : 10, 1, o -> hold(o, 14));
                        if (n > 0) p.heal(Math.min(8, 1.5f * n));
                    });
                }
            });
            // one hand, out of the ground, under whoever is ahead
            case GRASP -> Forms.at(p, 6, () -> {
                LivingEntity t = ahead(p, 14);
                Vec3 at = t != null ? t.position() : ground(l, aim(p, 9));
                Forms.sound(p, Reg.SHADE, 1f, 1f);
                show(l, Arts.SHADE, p, at, p.position(), 1.5f, 4, 26);
                Forms.at(p, 5, () -> burst(p, f, at, 2.1, 2.1f * b, 30, 1, o -> hold(o, 26)));
            });
            // down into his own shadow, and up out of somebody else's
            case UNDERSTEP -> {
                SlayerData d = Reg.data(p);
                show(l, Arts.POOL, p, p.position(), p.position(), 1.3f, 0, 26);
                Forms.sound(p, Reg.SHADE, .9f, 1.35f);
                Forms.at(p, 6, () -> {
                    d.rolled = p.level().getGameTime() + 2;
                    d.slipped = true;
                    LivingEntity t = ahead(p, 20);
                    Vec3 to = t != null ? t.position().subtract(Vec3.directionFromRotation(0, t.getYRot()).scale(1.7)) : ground(l, aim(p, 11));
                    Vec3 safe = fit(p, to, t);
                    float yaw = t == null ? p.getYRot() : (float) (Mth.atan2(t.getZ() - safe.z, t.getX() - safe.x) * Mth.RAD_TO_DEG) - 90;
                    show(l, Arts.POOL, p, safe, safe, 1.5f, 0, 22);
                    p.teleportTo(l, safe.x, safe.y, safe.z, yaw, t == null ? p.getXRot() : 8);
                    p.resetFallDistance();
                    Forms.sound(p, Reg.SHADE, 1f, .8f);
                    if (t instanceof Swordsman w) w.stagger(14);
                    Forms.at(p, 5, () -> Forms.arc(p, f, 3.8, 100, 2.8f * b, 36, 8));
                });
            }
            // out of the dark behind him, all at once, for as long as he likes
            case HUNDRED_HANDS -> Forms.at(p, 6, () -> {
                Vec3 dir = Vec3.directionFromRotation(0, p.getYRot());
                show(l, Arts.BARRAGE, p, p.position(), p.position().add(dir.scale(9)), 2.6f, 2, 30);
                for (int t = 2; t < 28; t += 3) Forms.at(p, t, () -> {
                    Forms.sound(p, Reg.FIST, .55f, 1.2f);
                    Forms.lane(p, f, 8.5, 2.2, .62f * b, 8, 2, 0);
                });
                Forms.at(p, 30, () -> { Forms.sound(p, Reg.SHADE, 1.2f, .7f); Forms.lane(p, f, 9.5, 2.6, 1.9f * b, 26, 1, 1.1); });
            });
            // the lamps go out
            case STARLESS_NIGHT -> Forms.at(p, 14, () -> {
                Vec3 at = p.position();
                Forms.sound(p, Reg.NIGHT, 1.8f, 1f);
                show(l, Arts.NIGHT, p, at, at, 11, 6, 126);
                for (int t = 8; t < 124; t += 10) Forms.at(p, t, () -> {
                    int n = 0;
                    for (LivingEntity o : Forms.near(p, at, 11)) {
                        if (o instanceof Swordsman w) w.blind(20);
                        else if (o instanceof ServerPlayer q) q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                        com.messickmedia.slayercraft.combat.Duel.push(o, Vec3.ZERO);
                        if (n++ > 5) continue;
                        show(l, Arts.SHADE, p, o.position(), at, .9f, 1, 9);
                        Forms.cut(p, o, f, .95f * b, 10, 2);
                    }
                });
            });
            default -> { }
        }
    }

    private static void show(ServerLevel l, int look, LivingEntity of, Vec3 a, Vec3 b, float size, int delay, int life) { Net.art(l, look, of.getId(), a, b, size, delay, life); }

    /** Everyone this close to a place. */
    private static int burst(ServerPlayer p, Form f, Vec3 at, double r, float dmg, float posture, int once, java.util.function.Consumer<LivingEntity> then) {
        int n = 0;
        for (LivingEntity o : Forms.near(p, at, r)) {
            Forms.cutThrough(p, o, f, dmg, posture, once);
            if (o.isAlive()) then.accept(o);
            n++;
        }
        return n;
    }

    private static void hold(LivingEntity t, int ticks) {
        if (t instanceof com.messickmedia.slayercraft.entity.Moon) ticks /= 3;
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
        if (t instanceof Swordsman w) w.stagger(ticks);
    }

    /** The enemy nearest to the line he is looking along. */
    private static LivingEntity ahead(ServerPlayer p, double reach) {
        LivingEntity best = null;
        double least = .82;
        for (LivingEntity o : Forms.near(p, reach)) {
            Vec3 to = o.getBoundingBox().getCenter().subtract(p.getEyePosition());
            double c = to.normalize().dot(p.getLookAngle());
            if (c > least && p.hasLineOfSight(o)) { least = c; best = o; }
        }
        return best;
    }

    private static Vec3 aim(ServerPlayer p, double reach) {
        Vec3 a = p.getEyePosition(), b = a.add(p.getLookAngle().scale(reach));
        HitResult h = p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return h.getType() == HitResult.Type.MISS ? b : h.getLocation().subtract(p.getLookAngle().scale(.3));
    }

    /** Down to whatever is under it. */
    private static Vec3 ground(ServerLevel l, Vec3 v) {
        BlockPos.MutableBlockPos q = BlockPos.containing(v).mutable();
        for (int i = 0; i < 12 && l.getBlockState(q).getCollisionShape(l, q).isEmpty(); i++) q.move(0, -1, 0);
        var s = l.getBlockState(q).getCollisionShape(l, q);
        return s.isEmpty() ? v : new Vec3(v.x, q.getY() + s.max(net.minecraft.core.Direction.Axis.Y), v.z);
    }

    /** Somewhere he can stand: there, or a little to one side, or failing that where he already is. */
    private static Vec3 fit(ServerPlayer p, Vec3 to, LivingEntity t) {
        for (int i = 0; i < 10; i++) {
            double a = i * 2.4, r = i * .22;
            for (double y : new double[]{0, .5, 1, -.5, -1}) {
                Vec3 at = to.add(Math.cos(a) * r, y, Math.sin(a) * r);
                if (p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at)) && !p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at.add(0, -.6, 0)))) return at;
            }
        }
        return p.position();
    }

    private DemonArts() {}
}
