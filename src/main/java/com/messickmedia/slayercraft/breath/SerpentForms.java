package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.messickmedia.slayercraft.breath.Forms.arc;
import static com.messickmedia.slayercraft.breath.Forms.at;
import static com.messickmedia.slayercraft.breath.Forms.ball;
import static com.messickmedia.slayercraft.breath.Forms.cut;
import static com.messickmedia.slayercraft.breath.Forms.sound;

/**
 * The five Serpent forms. The blade bends round a guard and the one holding it bends round the enemy. Every cut lays another coil on a demon (StrayDemon.coil);
 * with enough of them on it, it cannot lift an arm.
 */
public final class SerpentForms {
    /** Coils one cut lays. */
    public static int coils(Form f, float posture) { return f == Form.VENOM_FANGS || f == Form.WINDING_SLASH && posture > 15 ? 2 : 1; }

    static void perform(LivingEntity e, Form f, float base) {
        switch (f) {
            // three bends, and one level cut out of the last
            case WINDING_SLASH -> {
                at(e, 2, () -> sound(e, Reg.SERPENT_HISS, 0.7f, 1.1f));
                for (int t : new int[]{6, 10}) at(e, t, () -> arc(e, f, 3.5, 70, 0.45f * base, 6, 1));
                at(e, 12, () -> sound(e, Reg.SERPENT_CUT, 1f, 0.9f));
                for (int t = 13; t <= 16; t++) at(e, t, () -> arc(e, f, 5.0, 100, 1.8f * base, 24, 6));
            }
            // from behind, at the neck
            case VENOM_FANGS -> {
                at(e, 3, () -> sound(e, Reg.SERPENT_DART, 1f, 1f));
                for (int t = 9; t <= 12; t++) at(e, t, () -> {
                    for (LivingEntity o : Forms.near(e, 4.4)) {
                        Vec3 to = o.position().subtract(e.position());
                        double d = to.horizontalDistance() - o.getBbWidth() / 2;
                        if (d > 3.6 || Math.abs(to.y) > 2.6 || d > .8 && Mth.degreesDifferenceAbs(e.getYRot(), (float) Math.toDegrees(Math.atan2(-to.x, to.z))) > 75) continue;
                        // what it cannot see coming goes in deeper
                        boolean back = Vec3.directionFromRotation(0, o.yBodyRot).dot(to.multiply(1, 0, 1).normalize()) > .25;
                        cut(e, o, f, (back ? 2.7f : 1.9f) * base, back ? 38 : 26, 6);
                    }
                });
            }
            // round and round, closer every time
            case COIL_CHOKE -> {
                at(e, 2, () -> sound(e, Reg.SERPENT_COIL, 1f, 1f));
                for (int i = 0; i < 6; i++) {
                    int k = i;
                    at(e, 6 + i * 4, () -> { sound(e, Reg.SERPENT_CUT, 0.55f, 0.95f + k * 0.04f); ball(e, f, 4.0, 0.5f * base, 8); });
                }
                at(e, 31, () -> sound(e, Reg.SERPENT_PULL, 1.1f, 1f));
                at(e, 32, () -> {
                    ball(e, f, 4.4, 1.3f * base, 22);
                    if (e instanceof ServerPlayer p) for (LivingEntity o : Forms.near(e, 4.6)) if (o instanceof StrayDemon d && d.distanceTo(e) < 5) d.bind(p, 60);
                });
            }
            // one leap, two heads
            case TWIN_HEADED -> {
                at(e, 6, () -> sound(e, Reg.SERPENT_TWIN, 1f, 1f));
                for (int t = 9; t <= 11; t++) at(e, t, () -> arc(e, f, 4.6, 85, 1.35f * base, 18, 4));
                for (int t = 14; t <= 16; t++) at(e, t, () -> arc(e, f, 4.8, 85, 1.5f * base, 20, 4));
                for (int t = 8; t <= 20; t++) at(e, t, e::resetFallDistance);
            }
            // in between all of them
            case SLITHERING -> {
                at(e, 2, () -> sound(e, Reg.SERPENT_HISS, 1.1f, 0.85f));
                for (int t = 5; t <= 39; t += 2) at(e, t, () -> ball(e, f, 2.8, 0.66f * base, 9, 5));
                for (int t = 7; t <= 37; t += 6) at(e, t, () -> sound(e, Reg.SERPENT_CUT, 0.7f, 1f));
                at(e, 41, () -> sound(e, Reg.SERPENT_PULL, 1f, 0.9f));
                at(e, 42, () -> ball(e, f, 5.8, 1.6f * base, 26));
            }
            default -> { }
        }
    }

    private SerpentForms() {}
}
