package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import static com.messickmedia.slayercraft.breath.Forms.arc;
import static com.messickmedia.slayercraft.breath.Forms.at;
import static com.messickmedia.slayercraft.breath.Forms.ball;
import static com.messickmedia.slayercraft.breath.Forms.lane;
import static com.messickmedia.slayercraft.breath.Forms.sound;

/** The seven Mist forms, and the breath that lays mist on the ground. */
public final class MistForms {
    private static final int EVERY = 4;
    private static final float SPREAD_COST = 1.7f;

    static void perform(LivingEntity e, Form f, float base) {
        switch (f) {
            // a straight thrust out of a step nobody sees
            case LOW_CLOUDS -> {
                at(e, 3, () -> sound(e, Reg.MIST_THRUST, 1f, 1f));
                for (int t = 6; t <= 8; t++) at(e, t, () -> lane(e, f, 4.8, 0.8, 1.7f * base, 22, 6, 0));
                at(e, 9, () -> MistField.spread(e, behind(e, 1.6), 2.2f, 120));
            }
            // eight cuts laid over one another
            case EIGHT_LAYERS -> {
                for (int i = 0; i < 7; i++) {
                    int k = i;
                    at(e, 4 + i * 2, () -> { if (k % 2 == 0) sound(e, Reg.MIST_CUT, 0.8f, 0.95f + k * 0.04f); arc(e, f, 3.9, 62, 0.34f * base, 5, 1); });
                }
                at(e, 20, () -> { sound(e, Reg.MIST_CUT, 1.1f, 0.8f); arc(e, f, 4.2, 80, 1.1f * base, 16, 1); });
                at(e, 21, () -> MistField.spread(e, ahead(e, 1.6), 2.8f, 150));
            }
            // a turning cut that blows everything away, arrows too
            case SCATTERING_SPLASH -> {
                at(e, 4, () -> sound(e, Reg.MIST_SWIRL, 1f, 1f));
                for (int t : new int[]{7, 11, 15}) at(e, t, () -> {
                    ball(e, f, 4.0, 0.6f * base, 9);
                    for (LivingEntity t2 : Forms.near(e, 4)) if (!(t2 instanceof StrayDemon d && d.broken())) {
                        Vec3 out = t2.position().subtract(e.position()).multiply(1, 0, 1).normalize();
                        t2.push(out.x * 0.55, 0.16, out.z * 0.55);
                        t2.hurtMarked = true;
                    }
                });
                for (int t = 5; t <= 17; t++) at(e, t, () -> {
                    for (Projectile p : e.level().getEntitiesOfClass(Projectile.class, e.getBoundingBox().inflate(4.5), p -> p.getOwner() != e && !p.onGround())) {
                        Vec3 out = p.position().subtract(e.position()).normalize();
                        p.setDeltaMovement(out.scale(Math.max(0.6, p.getDeltaMovement().length() * 0.8)));
                        p.setOwner(e);
                        p.hurtMarked = true;
                    }
                });
                at(e, 13, () -> MistField.spread(e, e.position(), 4.6f, 200));
            }
            // low and through: he is behind it before it has turned
            case SHIFTING_FLOW -> {
                at(e, 3, () -> sound(e, Reg.MIST_SHIFT, 1f, 1f));
                for (int t = 5; t <= 11; t++) at(e, t, () -> ball(e, f, 2.1, 1.9f * base, 26, 9));
                for (int t = 5; t <= 11; t += 3) at(e, t, () -> MistField.spread(e, e.position(), 2.1f, 150));
            }
            // a rush that drags a whole sea of mist behind it
            case SEA_OF_CLOUDS -> {
                at(e, 3, () -> sound(e, Reg.MIST_SEA, 1f, 1f));
                for (int t : new int[]{6, 10, 19, 23}) at(e, t, () -> { sound(e, Reg.MIST_CUT, 0.6f, 1.05f); arc(e, f, 3.9, 85, 0.6f * base, 8, 1); });
                at(e, 15, () -> { sound(e, Reg.MIST_CUT, 0.7f, 0.9f); ball(e, f, 3.9, 0.7f * base, 9); });
                for (int t = 2; t <= 34; t += 6) at(e, t, () -> MistField.spread(e, e.position(), 3.4f, 260));
                at(e, 30, () -> { sound(e, Reg.MIST_CUT, 1.1f, 0.75f); lane(e, f, 5.5, 1.7, 1.6f * base, 26, 1, 0.5); });
                at(e, 32, () -> MistField.spread(e, ahead(e, 1), 5.2f, 280));
            }
            // from above, turned over like the moon in a pond
            case LUNAR_MIST -> {
                at(e, 4, () -> sound(e, Reg.MIST_LUNAR, 1f, 1f));
                for (int t = 9; t <= 17; t += 2) at(e, t, () -> { sound(e, Reg.MIST_CUT, 0.45f, 1.2f); below(e, f, 4.4, 0.55f * base, 8); });
                at(e, 22, () -> { ball(e, f, 4.2, 1.1f * base, 16); MistField.spread(e, e.position(), 5.0f, 220); });
            }
            // slow while they look, gone when they strike
            case OBSCURING_CLOUDS -> {
                at(e, 2, () -> { sound(e, Reg.MIST_VEIL, 1.1f, 1f); MistField.spread(e, e.position(), 7.0f, 320); });
                if (e instanceof ServerPlayer p) at(e, 4, () -> {
                    Reg.data(p).veilUntil = p.level().getGameTime() + 90;
                    for (StrayDemon d : p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(11, 5, 11))) d.lose(p, 40);
                });
                at(e, 15, () -> { sound(e, Reg.MIST_CUT, 1f, 1f); arc(e, f, 4.4, 95, 1.1f * base, 14, 1); });
                at(e, 24, () -> { sound(e, Reg.MIST_CUT, 1f, 0.92f); arc(e, f, 4.4, 95, 1.1f * base, 14, 1); });
                at(e, 34, () -> sound(e, Reg.MIST_THRUST, 1.1f, 0.75f));
                at(e, 36, () -> { arc(e, f, 5.2, 100, 2.7f * base, 38, 1); });
            }
            default -> { }
        }
    }

    /** Everything under and around someone in the air. */
    private static void below(LivingEntity e, Form f, double r, float dmg, float posture) {
        for (LivingEntity t : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(r, 0, r).expandTowards(0, -5, 0), t -> Forms.enemy(e, t)))
            if (t.position().subtract(e.position()).horizontalDistance() - t.getBbWidth() / 2 <= r) Forms.cut(e, t, f, dmg, posture, 1);
    }

    private static Vec3 ahead(LivingEntity e, double d) { return e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(d)); }

    private static Vec3 behind(LivingEntity e, double d) { return ahead(e, -d); }

    /** Held: breathe mist out along the ground, wherever you walk. */
    public static void spread(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (d.style != Style.MIST || d.forms() == 0 || !NichirinKatana.holding(p) || now < d.busyUntil || now < d.spreadUntil - 2 || p.isSpectator()) return;
        boolean free = p.getAbilities().instabuild;
        if (d.breath < SPREAD_COST && !free) return;
        if (!free) d.breath -= SPREAD_COST;
        d.dirty = true;
        if (now > d.spreadUntil + 4) {
            sound(p, Reg.MIST_SPREAD, 0.7f, 1f);
            d.spreadClip = 0;
        }
        if (now >= d.spreadClip) {
            if (d.spreadClip > 0) sound(p, Reg.MIST_SPREAD, 0.5f, 0.95f);
            SlayerClips.play(p, "mist_spread");
            d.spreadClip = now + 24;
        }
        d.spreadUntil = now + EVERY + 1;
        MistField.spread(p, p.position(), 2.7f, 240);
    }

    private MistForms() {}
}
