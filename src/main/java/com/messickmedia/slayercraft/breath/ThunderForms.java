package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.messickmedia.slayercraft.breath.Forms.arc;
import static com.messickmedia.slayercraft.breath.Forms.at;
import static com.messickmedia.slayercraft.breath.Forms.ball;
import static com.messickmedia.slayercraft.breath.Forms.cut;
import static com.messickmedia.slayercraft.breath.Forms.sound;

/**
 * The six Thunder forms. Light cuts, very many of them, from places nobody was looking at. What a cut leaves in one demon leaps on to the next one standing near,
 * so a Thunder slayer wants a crowd. He gives nothing for it but the ground he stands on: there is no guard anywhere in this breathing.
 */
public final class ThunderForms {
    /** How far lightning leaps between demons, and how much of the cut goes with it. */
    public static final double LEAP = 5.5;
    private static final float SHARE = 0.35f;

    static void perform(LivingEntity e, Form f, float base, int step) {
        switch (f) {
            // a crouch, a breath, and he is behind them. Pressed again at once there is no crouch
            case THUNDERCLAP -> {
                int go = step > 0 ? 2 : 8;
                if (step == 0) at(e, 1, () -> sound(e, Reg.THUNDER_CHARGE, 0.8f, 1f));
                at(e, go, () -> sound(e, Reg.THUNDER_CLAP, 1f, 1f + step * 0.045f));
                Vec3[] was = new Vec3[1];
                for (int t = go; t <= go + 6; t++) {
                    boolean first = t == go;
                    at(e, t, () -> {
                        if (first) was[0] = e.position();
                        sweep(e, f, was[0], (step > 0 ? 1.25f : 2.2f) * base, step > 0 ? 15 : 30, 7);
                        was[0] = e.position();
                    });
                }
            }
            // five cuts in the time of one
            case RICE_SPIRIT -> {
                int[] ts = {7, 9, 10, 12, 13};
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    at(e, ts[i], () -> { sound(e, Reg.THUNDER_CUT, 0.8f, 0.94f + k * 0.05f); ball(e, f, 4.0, 0.62f * base, 9); });
                }
            }
            // round and round it
            case THUNDER_SWARM -> {
                for (int i = 0; i < 7; i++) {
                    int k = i;
                    at(e, 6 + i * 3, () -> { sound(e, Reg.THUNDER_CUT, 0.7f, 0.95f + k % 3 * 0.06f); ball(e, f, 3.8, 0.52f * base, 8); });
                }
                at(e, 29, () -> sound(e, Reg.THUNDER_CLAP, 0.8f, 1.12f));
                at(e, 30, () -> arc(e, f, 4.6, 80, 1.7f * base, 28, 1));
            }
            // out of reach is not out of reach
            case DISTANT_THUNDER -> {
                at(e, 2, () -> sound(e, Reg.THUNDER_CHARGE, 0.7f, 1.15f));
                at(e, 11, () -> sound(e, Reg.THUNDER_CUT, 0.9f, 0.8f));
                List<LivingEntity> far = new ArrayList<>();
                at(e, 11, () -> far.addAll(ahead(e, 17, 40)));
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    at(e, 12 + i * 2, () -> {
                        far.removeIf(o -> !o.isAlive());
                        // everyone once; the rest falls on the nearest, never more than three on one
                        LivingEntity o = far.isEmpty() || k >= far.size() * 3 ? null : far.get(k % far.size());
                        Vec3 to = o != null ? o.position() : open(e, 4.5 + k * 2.4, (k % 2 == 0 ? 1 : -1) * k * 5);
                        if (e.level() instanceof ServerLevel l) Net.boltFx(l, e, to, 0);
                        e.level().playSound(null, to.x, to.y, to.z, Reg.THUNDER_FAR.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.94f + k * 0.04f);
                        if (o != null) cut(e, o, f, 1.0f * base, 14, 1);
                    });
                }
            }
            // up, and what it cuts comes with it; the sky answers
            case HEAT_LIGHTNING -> {
                at(e, 7, () -> sound(e, Reg.THUNDER_RISE, 1f, 1f));
                List<LivingEntity> up = new ArrayList<>();
                for (int t = 8; t <= 10; t++) at(e, t, () -> {
                    for (LivingEntity o : ahead(e, 4.4, 62)) {
                        cut(e, o, f, 1.8f * base, 24, 6);
                        if (up.contains(o)) continue;
                        up.add(o);
                        if (o instanceof StrayDemon d && (d.broken() || d.severed() || d.steady())) continue;
                        o.setDeltaMovement(o.getDeltaMovement().x * .2, 0.62, o.getDeltaMovement().z * .2);
                        o.hurtMarked = true;
                    }
                });
                at(e, 15, () -> {
                    up.removeIf(o -> !o.isAlive() || o.distanceTo(e) > 8);
                    for (LivingEntity o : up) {
                        if (e.level() instanceof ServerLevel l) Net.boltFx(l, e, o.position(), 1);
                        cut(e, o, f, 0.9f * base, 14, 1);
                    }
                    if (!up.isEmpty()) sound(up.getFirst(), Reg.THUNDER_FAR, 0.8f, 1.1f);
                });
                for (int t = 12; t <= 26; t++) at(e, t, e::resetFallDistance);
            }
            // gathered, scattered, nailed to the ground
            case RUMBLE_AND_FLASH -> {
                at(e, 1, () -> sound(e, Reg.THUNDER_CHARGE, 1f, 0.75f));
                at(e, 8, () -> sound(e, Reg.THUNDER_CHARGE, 0.8f, 1f));
                for (int i = 0; i < 4; i++) {
                    int k = i;
                    at(e, 17 + (int) (i * 2.6), () -> { sound(e, Reg.THUNDER_CUT, 0.8f, 0.9f + k * 0.05f); ball(e, f, 4.4, 0.55f * base, 9); });
                }
                at(e, 33, () -> sound(e, Reg.THUNDER_SKY, 1.5f, 1f));
                Vec3[] mid = new Vec3[1];
                at(e, 34, () -> { mid[0] = e.position(); ball(e, f, 3.4, 2.4f * base, 40, 1); });
                for (int i = 0; i < RINGS.length; i++) {
                    double in = i == 0 ? 0 : RINGS[i - 1] + .4, out = RINGS[i] + 1.2;
                    at(e, 36 + i * 3, () -> {
                        for (LivingEntity o : Forms.near(e, out + 1)) {
                            double d = o.position().subtract(mid[0]).horizontalDistance();
                            if (d < in || d > out) continue;
                            cut(e, o, f, 1.5f * base, 26, 1);
                            if (o.isAlive() && o.onGround() && !(o instanceof StrayDemon s && (s.broken() || s.steady()))) { o.push(0, 0.34, 0); o.hurtMarked = true; }
                        }
                    });
                }
                for (int t = 14; t <= 44; t++) at(e, t, e::resetFallDistance);
            }
            default -> { }
        }
    }

    /** Radii of the three rings of lightning in the Sixth Form; ThunderFx draws them at the same places. */
    public static final double[] RINGS = {3.2, 5.8, 8.4};

    /** Everything between where he was and where he is. */
    private static void sweep(LivingEntity e, Form f, Vec3 was, float dmg, float posture, int once) {
        Vec3 now = e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(0.9)), way = now.subtract(was).multiply(1, 0, 1);
        double len = way.length();
        for (LivingEntity t : Forms.near(e, len + 2.5)) {
            Vec3 to = t.position().subtract(was).multiply(1, 0, 1);
            double k = len < 1.0e-4 ? 0 : Math.clamp(to.dot(way) / (len * len), 0, 1);
            if (to.subtract(way.scale(k)).length() - t.getBbWidth() / 2 <= 1.6) cut(e, t, f, dmg, posture, once);
        }
    }

    /** Enemies in a fan ahead, nearest first, that can be seen. */
    private static List<LivingEntity> ahead(LivingEntity e, double reach, double half) {
        List<LivingEntity> out = new ArrayList<>();
        Vec3 look = Vec3.directionFromRotation(0, e.getYRot());
        double c = Math.cos(Math.toRadians(half));
        for (LivingEntity t : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(reach, Math.min(8, reach), reach), t -> Forms.enemy(e, t))) {
            Vec3 to = t.position().subtract(e.position()).multiply(1, 0, 1);
            double d = to.length();
            if (d - t.getBbWidth() / 2 > reach || d > 1 && to.dot(look) / d < c || !e.hasLineOfSight(t)) continue;
            out.add(t);
        }
        out.sort(Comparator.comparingDouble(e::distanceToSqr));
        return out;
    }

    /** Open ground this far ahead, or as far as the first wall. */
    private static Vec3 open(LivingEntity e, double d, float aside) {
        Vec3 eye = e.getEyePosition(), to = eye.add(Vec3.directionFromRotation(0, e.getYRot() + aside).scale(d));
        Vec3 hit = e.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation();
        return new Vec3(hit.x, e.getY(), hit.z);
    }

    /** What is left of the cut goes to one other demon close by. */
    public static void leap(ServerPlayer p, StrayDemon from, float dmg, float posture) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (now < d.nextLeap) return;
        StrayDemon to = null;
        double best = LEAP * LEAP;
        for (StrayDemon o : p.level().getEntitiesOfClass(StrayDemon.class, from.getBoundingBox().inflate(LEAP, 3, LEAP), o -> o != from && o.isAlive() && !o.severed() && !o.broken())) {
            double q = o.distanceToSqr(from);
            if (q < best && from.hasLineOfSight(o)) { best = q; to = o; }
        }
        if (to == null) return;
        d.nextLeap = now + 7;
        d.practice(Form.Task.ARC, 1);
        Net.leapFx(from, to);
        sound(to, Reg.THUNDER_JUMP, 0.7f, 1f);
        to.wound(p, dmg * SHARE, posture * SHARE);
    }

    private ThunderForms() {}
}
