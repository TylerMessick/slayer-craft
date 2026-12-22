package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Form;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How each form carries the body. Runs on the player's own client, so it stays smooth at any ping. */
final class FormMotion {
    private static Form form;
    private static int t;
    private static float yaw;

    static void start(Form f) {
        form = f;
        t = 0;
        yaw = net.minecraft.client.Minecraft.getInstance().player.getYRot();
    }

    static void tick(LocalPlayer p) {
        if (form == null) return;
        t++;
        if (t > form.lock || p.isPassenger() || p.getAbilities().flying) {
            form = null;
            return;
        }
        double fwd = 0, up = Double.NaN;
        boolean through = false;
        switch (form) {
            case SURFACE_SLASH -> fwd = ramp(5, 9, 0.52);
            case WATER_WHEEL -> {
                if (t == 6) up = 0.52;
                fwd = t >= 6 && t <= 14 ? 0.36 : t > 14 && t < 18 ? 0.10 : 0;
                p.fallDistance = 0;
            }
            case FLOWING_DANCE -> {
                yaw = p.getYRot();                                  // steered by where you look
                fwd = t >= 3 && t <= 33 ? 0.21 : 0;
            }
            case STRIKING_TIDE -> {
                yaw = p.getYRot();
                fwd = ramp(5, 8, 0.40) + ramp(12, 15, 0.40) + ramp(19, 23, 0.58);
            }
            case BLESSED_RAIN -> fwd = t >= 12 && t <= 19 ? 0.13 : 0;
            case LOW_CLOUDS -> fwd = ramp(5, 8, 0.95);
            case EIGHT_LAYERS -> {
                yaw = p.getYRot();
                fwd = t >= 3 && t <= 18 ? 0.10 : ramp(19, 22, 0.30);
            }
            case SCATTERING_SPLASH -> fwd = t >= 4 && t <= 16 ? 0.06 : 0;
            case SHIFTING_FLOW -> {
                fwd = t >= 5 && t <= 10 ? 1.15 : t > 10 && t < 15 ? 0.30 - (t - 11) * 0.07 : 0;
                through = true;
            }
            case SEA_OF_CLOUDS -> {
                yaw = p.getYRot();
                fwd = t >= 3 && t <= 25 ? 0.33 : ramp(27, 31, 0.46);
                through = t <= 25;
            }
            case LUNAR_MIST -> {
                yaw = p.getYRot();
                if (t == 5) up = 0.66;
                else if (t >= 10 && t <= 16) up = Math.max(p.getDeltaMovement().y, -0.05);      // hangs over them while it cuts
                else if (t >= 18 && !p.onGround()) up = -0.75;
                fwd = t >= 5 && t <= 17 ? 0.20 : 0;
                p.fallDistance = 0;
            }
            case OBSCURING_CLOUDS -> {
                // drifting while they watch, sudden when they do not
                yaw = p.getYRot();
                fwd = t < 12 ? 0.05 : ramp(12, 15, 0.70) + ramp(21, 24, 0.70) + ramp(33, 36, 0.80) + 0.05;
                through = true;
            }
        }
        Vec3 dir = Vec3.directionFromRotation(0, yaw);
        if (fwd > 0 && form != Form.WATER_WHEEL && form != Form.LUNAR_MIST && !through && blocked(p, dir)) fwd = 0.02;
        double side = form == Form.FLOWING_DANCE || form == Form.SEA_OF_CLOUDS ? p.input.leftImpulse * 0.10 : form == Form.OBSCURING_CLOUDS ? p.input.leftImpulse * 0.16 : 0;
        double y = Double.isNaN(up) ? p.getDeltaMovement().y : up;
        p.setDeltaMovement(dir.x * fwd + dir.z * side, y, dir.z * fwd - dir.x * side);
    }

    private static double ramp(int from, int to, double v) { return t < from || t > to ? 0 : v * (1 - (t - from) / (double) (to - from + 1) * 0.7); }

    /** Never slide through the one you are cutting. */
    private static boolean blocked(LocalPlayer p, Vec3 dir) {
        AABB ahead = p.getBoundingBox().move(dir.scale(1.0)).inflate(0.15, 0, 0.15);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, ahead, e -> e != p && Forms.enemy(p, e))) return true;
        return false;
    }

    private FormMotion() {}
}
