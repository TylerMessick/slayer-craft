package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.world.entity.LivingEntity;

import static com.messickmedia.slayercraft.breath.Forms.at;
import static com.messickmedia.slayercraft.breath.Forms.ball;
import static com.messickmedia.slayercraft.breath.Forms.lane;
import static com.messickmedia.slayercraft.breath.Forms.sound;

/**
 * The four dances of the Insect. Not one of them can take off a head: they are stabs, light ones, and every stab leaves poison behind. The poison does the rest.
 * What it does once it is in a demon is kept by the demon itself (StrayDemon.envenom).
 */
public final class InsectForms {
    /** Doses one stab leaves. The two that are a single stab with everything behind it leave the most. */
    public static int doses(Form f, float posture) { return f == Form.TRUE_FLUTTER ? 4 : f == Form.ZIGZAG && posture > 20 ? 5 : f == Form.COMPOUND_EYE && posture > 8 ? 2 : 1; }

    static void perform(LivingEntity e, Form f, float base) {
        switch (f) {
            // down out of the air, five times, no two in the same place
            case CAPRICE -> {
                at(e, 5, () -> sound(e, Reg.INSECT_WINGS, 0.9f, 1f));
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    at(e, 11 + i * 2, () -> { sound(e, Reg.INSECT_STING, 0.75f, 0.94f + k * 0.05f); ball(e, f, 4.3, 0.42f * base, 5); });
                }
                for (int t = 8; t <= 26; t++) at(e, t, e::resetFallDistance);
            }
            // one
            case TRUE_FLUTTER -> {
                at(e, 4, () -> sound(e, Reg.INSECT_LUNGE, 1f, 1f));
                for (int t = 7; t <= 11; t++) at(e, t, () -> lane(e, f, 4.7, 0.9, 1.6f * base, 18, 8, 0));
            }
            // six corners of a hexagon
            case COMPOUND_EYE -> {
                at(e, 6, () -> sound(e, Reg.INSECT_SWARM, 1f, 1f));
                for (int i = 0; i < 6; i++) {
                    boolean last = i == 5;
                    at(e, 8 + Math.round(i * 1.6f), () -> lane(e, f, 4.6, 1.25, (last ? 0.8f : 0.36f) * base, last ? 12 : 5, 1, 0));
                }
            }
            // from side to side too fast to follow, and then up from underneath
            case ZIGZAG -> {
                at(e, 2, () -> sound(e, Reg.INSECT_LEGS, 1.1f, 1f));
                for (int t = 5; t <= 23; t += 2) at(e, t, () -> ball(e, f, 2.3, 0.35f * base, 4, 7));
                at(e, 26, () -> sound(e, Reg.INSECT_LUNGE, 1.2f, 0.82f));
                for (int t = 27; t <= 29; t++) at(e, t, () -> {
                    lane(e, f, 5.0, 1.3, 2.3f * base, 32, 4, 0);
                    for (LivingEntity o : Forms.near(e, 4)) if (o.onGround() && o.distanceTo(e) < 3.6 && !(o instanceof StrayDemon d && (d.broken() || d.steady() || d.severed()))) { o.push(0, 0.34, 0); o.hurtMarked = true; }
                });
            }
            default -> { }
        }
    }

    private InsectForms() {}
}
