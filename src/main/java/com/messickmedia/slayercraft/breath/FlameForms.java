package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.messickmedia.slayercraft.breath.Forms.arc;
import static com.messickmedia.slayercraft.breath.Forms.at;
import static com.messickmedia.slayercraft.breath.Forms.ball;
import static com.messickmedia.slayercraft.breath.Forms.lane;
import static com.messickmedia.slayercraft.breath.Forms.sound;

/**
 * The Flame forms that are known: the First to the Fifth, and the Ninth. Few cuts, each of them heavy, and whatever they touch burns:
 * a demon alight cannot find its balance again. A Flame slayer is never pushed back in the middle of a form.
 */
public final class FlameForms {
    /** How long a cut from each form keeps a demon burning, in ticks. */
    public static int burns(Form f) {
        return switch (f) {
            case UNKNOWING_FIRE, RISING_SUN -> 100;
            case BLAZING_UNIVERSE, FLAME_TIGER -> 140;
            case RENGOKU -> 220;
            default -> 80;
        };
    }

    static void perform(LivingEntity e, Form f, float base) {
        switch (f) {
            // one step, one level cut at the neck
            case UNKNOWING_FIRE -> {
                at(e, 5, () -> sound(e, Reg.FLAME_DASH, 1f, 1f));
                for (int t = 7; t <= 10; t++) at(e, t, () -> arc(e, f, 4.0, 82, 2.0f * base, 30, 6));
            }
            // straight up through everything: what it hits leaves the ground
            case RISING_SUN -> {
                at(e, 6, () -> sound(e, Reg.FLAME_RISE, 1f, 1f));
                for (int t = 8; t <= 10; t++) at(e, t, () -> {
                    arc(e, f, 4.1, 42, 1.8f * base, 26, 6);
                    for (LivingEntity o : Forms.near(e, 4)) if (o.onGround() && ahead(e, 1.9).distanceTo(o.position()) < 2.6 && !(o instanceof StrayDemon d && d.broken())) {
                        o.setDeltaMovement(o.getDeltaMovement().x, 0.52, o.getDeltaMovement().z);
                        o.hurtMarked = true;
                    }
                });
            }
            // down from over his head
            case BLAZING_UNIVERSE -> {
                at(e, 8, () -> sound(e, Reg.FLAME_CUT, 0.8f, 0.8f));
                at(e, 11, () -> sound(e, Reg.FLAME_CRASH, 1.1f, 1f));
                for (int t = 12; t <= 13; t++) at(e, t, () -> lane(e, f, 5.2, 1.4, 2.4f * base, 40, 6, 0.32));
            }
            // a wheel of fire: cuts all round, and nothing comes through it
            case BLOOMING_FLAME -> {
                at(e, 3, () -> sound(e, Reg.FLAME_BLOOM, 1f, 1f));
                if (e instanceof ServerPlayer p) at(e, 3, () -> Reg.data(p).guardUntil = p.level().getGameTime() + 26);
                for (int t : new int[]{7, 12, 17, 21, 26}) at(e, t, () -> { sound(e, Reg.FLAME_CUT, 0.5f, 1.1f); ball(e, f, 3.9, 0.62f * base, 10); });
                for (int t = 3; t <= 28; t++) at(e, t, () -> {
                    for (Projectile p : e.level().getEntitiesOfClass(Projectile.class, e.getBoundingBox().inflate(3.6), p -> p.getOwner() != e && p.getDeltaMovement().lengthSqr() > 0.02)) {
                        if (e.level() instanceof net.minecraft.server.level.ServerLevel l) Net.clashFx(l, p.position(), 1);
                        sound(e, Reg.PARRY, 0.6f, 1.25f);
                        p.discard();
                    }
                });
            }
            // five cuts and a leap; what lands first is not the blade
            case FLAME_TIGER -> {
                at(e, 8, () -> sound(e, Reg.FLAME_TIGER, 1.2f, 1f));
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    at(e, 11 + (int) (i * 2.4), () -> { sound(e, Reg.FLAME_CUT, 0.7f, 0.95f + k * 0.05f); arc(e, f, 3.9, 72, 0.6f * base, 8, 1); });
                }
                at(e, 27, () -> { sound(e, Reg.FLAME_CRASH, 1f, 1.1f); lane(e, f, 4.4, 1.5, 1.5f * base, 22, 1, 0.3); });
                Vec3[] o = new Vec3[2];
                at(e, TIGER, () -> { o[0] = e.position(); o[1] = Vec3.directionFromRotation(0, e.getYRot()); });
                for (int i = 1; i <= 13; i++) {
                    double d = tiger(i), w = across(i);
                    at(e, TIGER + i, () -> strike(e, f, o[0].add(o[1].x * d - o[1].z * w, 0, o[1].z * d + o[1].x * w), 1.9, 1.3f * base, 20, 10));
                }
            }
            // a burning line across the ground, and he is at the end of it
            case RENGOKU -> {
                at(e, 1, () -> sound(e, Reg.FLAME_GATHER, 1f, 1f));
                at(e, 18, () -> sound(e, Reg.FLAME_NINTH, 1.4f, 1f));
                List<Vec3> line = new ArrayList<>();
                for (int t = 19; t <= 28; t++) at(e, t, () -> { line.add(e.position()); ball(e, f, 2.5, 1.6f * base, 26, 12); });
                at(e, 29, () -> { sound(e, Reg.FLAME_CRASH, 1.4f, 0.8f); arc(e, f, 5.6, 115, 3.6f * base, 62, 1); line.add(ahead(e, 2)); });
                for (int t = 36; t <= 120; t += 6) at(e, t, () -> {
                    if (!(e instanceof ServerPlayer p)) return;
                    for (Vec3 v : line) for (LivingEntity o : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(v, v).inflate(1.0, 0.8, 1.0), o -> Forms.enemy(e, o))) {
                        if (o instanceof StrayDemon d) d.ignite(p, 60);
                        else o.igniteForTicks(60);
                    }
                });
            }
            default -> { }
        }
    }

    /** Tick of the Fifth Form on which the tiger springs, and how far ahead it is i ticks later. FlameFx moves it by the same rule. */
    public static final int TIGER = 25;
    public static double tiger(double i) { return 1.9 + i * 0.84; }
    /** It springs from his right and crosses in front of him, where he can see it. */
    public static double across(double i) { return Math.max(-0.7, 2.7 - i * 0.36); }

    private static void strike(LivingEntity e, Form f, Vec3 c, double r, float dmg, float posture, int once) {
        for (LivingEntity t : e.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, 2.4, r), t -> Forms.enemy(e, t)))
            if (t.position().subtract(c).horizontalDistance() - t.getBbWidth() / 2 <= r) Forms.cut(e, t, f, dmg, posture, once);
    }

    private static Vec3 ahead(LivingEntity e, double d) { return e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(d)); }

    /** True while the Fourth Form is turning: the blow is swallowed and its owner thrown back. */
    public static boolean swallow(ServerPlayer p, net.minecraft.world.entity.Entity from) {
        SlayerData d = Reg.data(p);
        if (from == null || from == p || p.level().getGameTime() >= d.guardUntil) return false;
        Vec3 at = p.getEyePosition().add(from.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.9)).subtract(0, 0.3, 0);
        Net.clashFx(p.serverLevel(), at, 2);
        sound(p, Reg.PARRY, 0.9f, 0.9f);
        if (from instanceof StrayDemon demon && !demon.broken()) {
            d.practice(Form.Task.DEFLECT, 1);
            demon.recoil();
            demon.addPosture(p, 16);
            demon.ignite(p, 80);
        }
        return true;
    }

    private FlameForms() {}
}
