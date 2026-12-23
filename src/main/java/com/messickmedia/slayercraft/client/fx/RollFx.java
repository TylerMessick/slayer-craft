package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** The roll as it is seen, and, for one's own body, the push that carries it. */
public final class RollFx {
    private static final int LONG = 11;
    /** Blocks a tick: a burst, then it runs out. A little over five blocks in all. */
    private static final double[] PUSH = {.62, .80, .78, .70, .60, .50, .40, .30, .20, .12};

    private static final class Roll {
        LivingEntity e;
        Vec3 dir;
        boolean back;
        int t, rgb;
    }

    private static final ArrayList<Roll> ROLLS = new ArrayList<>();
    private static float side;
    private static boolean behind;
    private static double began = -100, slipped = -100;

    static void start(LivingEntity e, float power) {
        if (e == null) return;
        Roll r = new Roll();
        r.back = power > 500;
        float yaw = r.back ? power - 1000 : power;
        r.e = e;
        r.dir = Vec3.directionFromRotation(0, yaw).scale(r.back ? -1 : 1);
        r.rgb = ClientState.WORN.get(e.getId()) instanceof Net.Worn w && w.wrap() >= 0 ? w.wrap() : 0xC8D8E4;
        ROLLS.removeIf(o -> o.e == e);
        ROLLS.add(r);
        WaterFx.ring(e.getX(), e.getY(), e.getZ(), .2f, 1.5f, .12f, 8, 0xA89C8C, false);
        for (int i = 0; i < 9; i++) MistFx.puff(e.getX() + WaterFx.g(.25), e.getY() + .1, e.getZ() + WaterFx.g(.25), -r.dir.x * .10 + WaterFx.g(.02), .02, -r.dir.z * .10 + WaterFx.g(.02), .34f, 13);
        if (e == Minecraft.getInstance().player) {
            Vec3 look = Vec3.directionFromRotation(0, e.getYRot());
            side = (float) (look.x * r.dir.z - look.z * r.dir.x);
            behind = look.dot(r.dir) < -.3;
            began = WaterFx.time;
        }
    }

    /** A blow went past. */
    static void slip(LivingEntity e, Vec3 at) {
        int rgb = e != null && ClientState.WORN.get(e.getId()) instanceof Net.Worn w && w.wrap() >= 0 ? w.wrap() : 0xE8F2FF;
        WaterFx.ring(at.x, at.y - .7, at.z, .3f, 3.4f, .10f, 12, rgb, false);
        WaterFx.burst(at, 18, .15, new int[]{0xFFFFFF, rgb, 0xDCE8F4}, .035f, .002f, 16, true);
        if (e != null) Ghosts.leave(e, 16, .95f, true);
        if (e == Minecraft.getInstance().player) {
            slipped = WaterFx.time;
            ClientState.shake(.18f);
        }
    }

    static void clear() { ROLLS.clear(); }

    static void tick() {
        for (int i = ROLLS.size() - 1; i >= 0; i--) {
            Roll r = ROLLS.get(i);
            if (r.e.isRemoved() || r.t >= LONG) {
                ROLLS.remove(i);
                continue;
            }
            if (r.e instanceof LocalPlayer p && r.t < PUSH.length && !p.isPassenger()) {
                Vec3 m = p.getDeltaMovement();
                p.setDeltaMovement(r.dir.x * PUSH[r.t], Math.min(m.y, .05), r.dir.z * PUSH[r.t]);
            }
            if (r.t == 1 || r.t == 3 || r.t == 5 || r.t == 7) Ghosts.leave(r.e, 9, .55f);
            // his colour, torn along the ground
            for (int k = 0; k < 3; k++) {
                double o = WaterFx.g(.22);
                WaterFx.cube(r.e.getX() - r.dir.z * o, r.e.getY() + .12 + Math.random() * .7, r.e.getZ() + r.dir.x * o, -r.dir.x * .05, .012, -r.dir.z * .05, .035f, 1, .0006f, 13, k == 0 ? 0xFFFFFF : r.rgb, true);
            }
            if (r.e.onGround() && r.t < 9) WaterFx.cube(r.e.getX() + WaterFx.g(.2), r.e.getY() + .06, r.e.getZ() + WaterFx.g(.2), -r.dir.x * .08, .06 + Math.random() * .05, -r.dir.z * .08, .05f, 1, .014f, 12, 0x7D7062, false);
            r.t++;
        }
    }

    // ---------------------------------------------------------------- from the eye
    private static float curve(float pt, double from, float len) {
        float k = (float) (WaterFx.time - 1 + pt - from) / len;
        return k <= 0 || k >= 1 ? 0 : Mth.sin(k * Mth.PI) * (1 - .35f * k) * 1.2f;
    }

    /** Down and over the shoulder, then up again: pitch, roll. The view never turns away from where he is looking. */
    public static float pitch(float pt) { return curve(pt, began, LONG) * (behind ? -13 : 1 - Math.abs(side) > .3f ? 21 : 9); }
    public static float roll(float pt) { return curve(pt, began, LONG) * side * 17; }
    /** Wider while it lasts, and for a moment after a blow has gone past. */
    public static float fov(float pt) { return 1 + curve(pt, began, LONG) * .13f - curve(pt, slipped, 9) * .07f; }
    public static boolean rolling() { return WaterFx.time - began < LONG; }

    private RollFx() {}
}
