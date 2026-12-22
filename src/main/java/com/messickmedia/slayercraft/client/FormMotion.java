package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.WaterForm;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How each form carries the body. Runs on the player's own client, so it stays smooth at any ping. */
final class FormMotion {
    private static WaterForm form;
    private static int t;
    private static float yaw;

    static void start(WaterForm f) {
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
        }
        Vec3 dir = Vec3.directionFromRotation(0, yaw);
        if (fwd > 0 && form != WaterForm.WATER_WHEEL && blocked(p, dir)) fwd = 0.02;
        double side = form == WaterForm.FLOWING_DANCE ? p.input.leftImpulse * 0.10 : 0;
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
