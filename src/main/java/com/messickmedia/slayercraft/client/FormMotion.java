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
    private static boolean beside;

    static void start(Form f) {
        form = f;
        t = 0;
        beside = false;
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
            case LOW_CLOUDS -> fwd = gap(p, ramp(5, 8, 0.95));
            case EIGHT_LAYERS -> {
                yaw = p.getYRot();
                fwd = gap(p, t >= 3 && t <= 18 ? 0.10 : ramp(19, 22, 0.30));
            }
            case SCATTERING_SPLASH -> fwd = t >= 4 && t <= 16 ? 0.06 : 0;
            case SHIFTING_FLOW -> {
                fwd = t >= 5 && t <= 10 ? 1.15 : t > 10 && t < 15 ? 0.30 - (t - 11) * 0.07 : 0;
                through = true;
            }
            case SEA_OF_CLOUDS -> {
                yaw = p.getYRot();
                fwd = gap(p, t >= 3 && t <= 25 ? 0.33 : ramp(27, 31, 0.46));
            }
            case LUNAR_MIST -> {
                yaw = p.getYRot();
                if (t == 5) up = 0.66;
                else if (t >= 10 && t <= 16) up = Math.max(p.getDeltaMovement().y, -0.05);      // hangs over them while it cuts
                else if (t >= 18 && !p.onGround()) up = -0.75;
                fwd = t >= 5 && t <= 17 ? 0.20 : 0;
                p.fallDistance = 0;
                if (t >= 19) FirstPerson.keepReach(p);
            }
            case UNKNOWING_FIRE -> fwd = gap(p, ramp(6, 9, 1.35));
            case RISING_SUN -> fwd = gap(p, ramp(6, 9, 0.42));
            case BLAZING_UNIVERSE -> {
                if (t == 7) up = 0.30;
                fwd = gap(p, t >= 7 && t <= 11 ? 0.34 : 0);
                p.fallDistance = 0;
            }
            case BLOOMING_FLAME -> {
                yaw = p.getYRot();
                fwd = gap(p, t >= 5 && t <= 28 ? 0.09 : 0);
            }
            case FLAME_TIGER -> {
                yaw = p.getYRot();
                if (t == 22) up = 0.36;
                fwd = gap(p, t >= 10 && t <= 21 ? 0.27 : ramp(22, 27, 0.55));
                p.fallDistance = 0;
            }
            case RENGOKU -> {
                // he chooses the line while he gathers it; after that nothing turns him
                if (t < 19) yaw = p.getYRot();
                else if (t < 29) p.setYRot(yaw);
                fwd = t >= 19 && t <= 27 ? 1.05 : t == 28 ? 0.4 : 0;
                through = true;
                p.fallDistance = 0;
            }
            case OBSCURING_CLOUDS -> {
                // drifting while they watch, sudden when they do not
                yaw = p.getYRot();
                LivingEntity prey = prey(p, 7);
                if (prey == null) {
                    fwd = t < 12 ? 0.05 : ramp(12, 15, 0.70) + ramp(21, 24, 0.70) + ramp(33, 36, 0.80) + 0.05;
                    through = true;
                } else {
                    // round the enemy: out to one side, across to the other, then straight in
                    Vec3 to = prey.position().subtract(p.position()).multiply(1, 0, 1);
                    double dist = to.length();
                    float want = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                    boolean moving = t >= 10 && t <= 17 || t >= 20 && t <= 26 || t >= 32 && t <= 37;
                    if (moving) p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(want - p.getYRot()), 16));
                    yaw = want;
                    double round = ramp(11, 15, 1.05) - ramp(20, 24, 1.35);
                    fwd = Math.clamp((dist - (t < 32 ? 2.7 : 2.0)) * 0.35, -0.12, t >= 33 && t <= 36 ? 0.8 : 0.35);
                    Vec3 f = to.normalize();
                    p.setDeltaMovement(f.x * fwd + f.z * round, p.getDeltaMovement().y, f.z * fwd - f.x * round);
                    return;
                }
            }
        }
        Vec3 dir = Vec3.directionFromRotation(0, yaw);
        if (fwd > 0 && form != Form.WATER_WHEEL && form != Form.LUNAR_MIST && form.style != com.messickmedia.slayercraft.breath.Style.FLAME && !through && blocked(p, dir)) fwd = 0.02;
        double side = form == Form.FLOWING_DANCE || form == Form.SEA_OF_CLOUDS || form == Form.FLAME_TIGER || form == Form.BLOOMING_FLAME ? p.input.leftImpulse * 0.10 : form == Form.OBSCURING_CLOUDS ? p.input.leftImpulse * 0.16 : 0;
        // past the enemy's shoulder, not through its chest
        if (form == Form.SHIFTING_FLOW && (t == 5 || t == 6) && (beside = beside || prey(p, 5) != null)) side = 0.48;
        if (form == Form.SHIFTING_FLOW && (t == 9 || t == 10) && beside) side = -0.48;
        // the Ninth goes by the first one it meets, not through its face
        if (form == Form.RENGOKU && (t == 19 || t == 20) && (beside = beside || prey(p, 7) != null)) side = 0.50;
        if (form == Form.RENGOKU && (t == 26 || t == 27) && beside) side = -0.50;
        double y = Double.isNaN(up) ? p.getDeltaMovement().y : up;
        p.setDeltaMovement(dir.x * fwd + dir.z * side, y, dir.z * fwd - dir.x * side);
    }

    /** Never closer than sword's length to whoever stands ahead. */
    private static double gap(LocalPlayer p, double fwd) {
        FirstPerson.keepReach(p);
        LivingEntity e = prey(p, 4);
        return e == null ? fwd : Math.min(fwd, Math.max(0, e.position().subtract(p.position()).horizontalDistance() - 1.9));
    }

    /** The nearest enemy more or less in front. */
    private static LivingEntity prey(LocalPlayer p, double reach) {
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        LivingEntity best = null;
        double near = reach * reach;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach, 2, reach), e -> e != p && Forms.enemy(p, e))) {
            Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
            if (to.lengthSqr() >= near || to.normalize().dot(look) < 0.2 || e instanceof com.messickmedia.slayercraft.entity.StrayDemon d && d.severed()) continue;
            near = to.lengthSqr();
            best = e;
        }
        return best;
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
