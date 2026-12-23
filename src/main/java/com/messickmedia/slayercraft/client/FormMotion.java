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
    private static int step;
    /** Thunder: whom he is going for, whom he has just passed, and how far this dash is. */
    private static LivingEntity mark, passed;
    private static double reach;
    /** Serpent: the way round it, and whom it has already gone past. */
    private static double from, turn;
    private static final it.unimi.dsi.fastutil.ints.IntArrayList BEEN = new it.unimi.dsi.fastutil.ints.IntArrayList();

    static void start(Form f, int n) {
        form = f;
        step = n;
        if (n == 0) mark = passed = null;
        t = 0;
        beside = false;
        yaw = net.minecraft.client.Minecraft.getInstance().player.getYRot();
    }

    static void tick(LocalPlayer p) {
        if (form == null) return;
        t++;
        if (t > form.lock(step) || p.isPassenger() || p.getAbilities().flying) {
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
            case THUNDERCLAP -> {
                int go = step > 0 ? 3 : 9;
                if (t == 1 && step > 0) {
                    passed = mark;
                    mark = next(p, 11);
                }
                if (t < go) {
                    if (step > 0 && mark != null) {
                        yaw = toward(p, mark);
                        p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()), 74));
                    } else yaw = p.getYRot();
                } else if (t == go) {
                    if (step == 0) mark = prey(p, 10);
                    // straight at whoever he is nearly looking at, and out the other side
                    if (mark != null && Math.abs(net.minecraft.util.Mth.wrapDegrees(toward(p, mark) - p.getYRot())) < (step > 0 ? 95 : 26)) yaw = toward(p, mark);
                    else mark = null;
                    reach = mark == null ? step > 0 ? 6.5 : 8.5 : Math.min(11, mark.position().subtract(p.position()).horizontalDistance() + 2.9);
                }
                if (t >= go && t <= go + 3) {
                    p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()), 30));
                    fwd = reach * new double[]{.42, .30, .19, .09}[t - go];
                    if (!p.onGround()) up = Math.max(0, p.getDeltaMovement().y);
                    p.fallDistance = 0;
                } else fwd = t < go ? 0 : 0.03;
                through = true;
            }
            case RICE_SPIRIT -> {
                yaw = p.getYRot();
                fwd = gap(p, t >= 6 && t <= 13 ? 0.10 : 0);
            }
            case THUNDER_SWARM -> {
                yaw = p.getYRot();
                if (mark == null || !mark.isAlive() || mark.distanceTo(p) > 9) mark = prey(p, 8);
                if (mark == null) fwd = t >= 3 && t <= 30 ? 0.27 : 0;
                else {
                    // in short jumps from side to side of it, always facing in
                    Vec3 from = p.position().subtract(mark.position()).multiply(1, 0, 1);
                    double r = Math.max(.1, from.length()), want = t < 28 ? 2.5 : 2.1, turn = t < 4 || t > 27 ? 0 : Math.toRadians(t % 3 == 0 ? 36 : 11);
                    double a = Math.atan2(from.z, from.x) + turn, k = r + Math.clamp(want - r, -1.3, .8);
                    Vec3 go = new Vec3(Math.cos(a) * k - from.x, 0, Math.sin(a) * k - from.z);
                    if (go.length() > 1.6) go = go.normalize().scale(1.6);
                    if (t > 2 && t < 32) p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(toward(p, mark) - p.getYRot()), 30));
                    p.setDeltaMovement(go.x, p.getDeltaMovement().y, go.z);
                    return;
                }
            }
            case DISTANT_THUNDER -> yaw = p.getYRot();
            case HEAT_LIGHTNING -> {
                fwd = gap(p, ramp(6, 9, 0.45));
                if (t == 8) up = 0.60;
                else if (t >= 12 && t <= 16 && !p.onGround()) up = Math.max(p.getDeltaMovement().y, -0.05);
                p.fallDistance = 0;
            }
            case RUMBLE_AND_FLASH -> {
                yaw = p.getYRot();
                if (t == 15) up = 0.82;
                else if (t >= 19 && t <= 32 && !p.onGround()) up = Math.max(p.getDeltaMovement().y, 0.0);
                else if (t >= 33 && t <= 44 && !p.onGround()) up = -1.5;
                fwd = t >= 16 && t <= 30 && p.input.forwardImpulse > 0 ? 0.14 : 0;
                p.fallDistance = 0;
            }
            case CAPRICE -> {
                yaw = p.getYRot();
                if (t == 6) up = 0.68;
                else if (t >= 11 && t <= 20 && !p.onGround()) up = Math.max(p.getDeltaMovement().y, -0.03);       // it hangs there while it stings
                else if (t > 21 && !p.onGround()) up = -0.6;
                LivingEntity prey = prey(p, 6);
                fwd = prey == null ? t >= 6 && t <= 14 ? 0.22 : 0 : Math.clamp((prey.position().subtract(p.position()).horizontalDistance() - 1.7) * .3, -.10, t >= 6 ? .42 : 0);
                p.fallDistance = 0;
                through = true;
            }
            case TRUE_FLUTTER -> fwd = gap(p, ramp(7, 10, 1.55));
            case COMPOUND_EYE -> {
                yaw = p.getYRot();
                fwd = gap(p, ramp(7, 9, 0.40) + (t > 9 && t < 18 ? 0.05 : 0));
            }
            case ZIGZAG -> {
                yaw = p.getYRot();
                if (t >= 4 && t <= 24) {
                    // sharp corners: three ticks one way, three the other
                    int leg = (t - 4) / 3;
                    double aside = (leg % 2 == 0 ? 1 : -1) * new double[]{.95, .62, .28}[(t - 4) % 3] * (leg == 0 || leg == 6 ? .55 : 1);
                    LivingEntity prey = prey(p, 12);
                    if (prey != null) yaw = toward(p, prey);
                    double on = prey == null ? .46 : Math.clamp((prey.position().subtract(p.position()).horizontalDistance() - 2.2) * .4, -.05, .62);
                    if (prey != null) p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()), 14));
                    Vec3 f = Vec3.directionFromRotation(0, yaw);
                    p.setDeltaMovement(f.x * on + f.z * aside, p.getDeltaMovement().y, f.z * on - f.x * aside);
                    return;
                }
                fwd = gap(p, ramp(26, 28, 0.75));
            }
            case WINDING_SLASH -> {
                yaw = p.getYRot();
                // it never comes at you in a straight line
                if (t >= 3 && t <= 11) {
                    double aside = Math.cos((t - 3) * .78) * .34, on = gap(p, .16);
                    Vec3 f = Vec3.directionFromRotation(0, yaw);
                    p.setDeltaMovement(f.x * on - f.z * aside, p.getDeltaMovement().y, f.z * on + f.x * aside);
                    return;
                }
                fwd = gap(p, ramp(12, 15, 0.55));
            }
            case VENOM_FANGS -> {
                if (t == 4) {
                    mark = prey(p, 9);
                    if (mark != null) {
                        // the short way round, and out behind it
                        from = Math.atan2(p.getZ() - mark.getZ(), p.getX() - mark.getX());
                        reach = Math.hypot(p.getX() - mark.getX(), p.getZ() - mark.getZ());
                        double back = Math.toRadians(mark.yBodyRot - 90);
                        turn = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(back - from));
                        if (Math.abs(turn) > 170) turn = Math.abs(turn) * (p.getRandom().nextBoolean() ? 1 : -1);
                    }
                }
                if (mark != null && mark.isAlive() && t >= 5 && t <= 11) {
                    double s = Math.min(1, (t - 4) / 5.0), e = s * s * (3 - 2 * s), a = from + Math.toRadians(turn) * e, r = net.minecraft.util.Mth.lerp(e, reach, 1.9 * Math.max(1, mark.getScale())) + Math.sin(Math.PI * e) * Math.max(0, 2.3 - reach) * .6;
                    double dx = mark.getX() + Math.cos(a) * r - p.getX(), dz = mark.getZ() + Math.sin(a) * r - p.getZ(), l = Math.max(1, Math.hypot(dx, dz) / 2.0);
                    p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(toward(p, mark) - p.getYRot()), 48));
                    p.setDeltaMovement(dx / l, p.getDeltaMovement().y, dz / l);
                    p.fallDistance = 0;
                    return;
                }
                if (mark == null) {
                    yaw = p.getYRot();
                    double on = t >= 5 && t <= 9 ? .85 : 0, aside = t >= 5 && t <= 9 ? Math.cos((t - 5) * .8) * .5 : 0;
                    Vec3 f = Vec3.directionFromRotation(0, yaw);
                    p.setDeltaMovement(f.x * on - f.z * aside, p.getDeltaMovement().y, f.z * on + f.x * aside);
                    return;
                }
                fwd = 0;
            }
            case COIL_CHOKE -> {
                yaw = p.getYRot();
                if (mark == null || !mark.isAlive() || mark.distanceTo(p) > 9) mark = prey(p, 7);
                if (mark == null) fwd = t >= 4 && t <= 30 ? 0.20 : 0;
                else {
                    Vec3 at = p.position().subtract(mark.position()).multiply(1, 0, 1);
                    double r = Math.max(.1, at.length()), want = (t < 30 ? 2.7 - t * .02 : 2.0) * Math.max(1, mark.getScale() * .9), spin = t < 4 || t > 30 ? 0 : -Math.toRadians(15);
                    double a = Math.atan2(at.z, at.x) + spin, k = r + Math.clamp(want - r, -.9, .5);
                    Vec3 go = new Vec3(Math.cos(a) * k - at.x, 0, Math.sin(a) * k - at.z);
                    if (go.length() > 1.1) go = go.normalize().scale(1.1);
                    if (t > 2 && t < 35) p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(toward(p, mark) - p.getYRot()), 24));
                    p.setDeltaMovement(go.x, p.getDeltaMovement().y, go.z);
                    return;
                }
            }
            case TWIN_HEADED -> {
                yaw = p.getYRot();
                if (t == 6) up = 0.56;
                else if (t >= 10 && t <= 15 && !p.onGround()) up = Math.max(p.getDeltaMovement().y, -0.06);
                else if (t > 16 && !p.onGround()) up = -0.5;
                fwd = gap(p, ramp(6, 11, 0.52));
                p.fallDistance = 0;
            }
            case SLITHERING -> {
                if (t == 1) BEEN.clear();
                if (t >= 4 && t <= 37) {
                    // between them and past them: one shoulder, then the other
                    if (mark != null && (!mark.isAlive() || mark.position().subtract(p.position()).horizontalDistance() < 1.9 || BEEN.size() > 40)) {
                        BEEN.add(mark.getId());
                        mark = null;
                    }
                    if (mark == null && (t < 33)) {
                        double near = 81;
                        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9, 3, 9), e -> e != p && Forms.enemy(p, e))) {
                            if (BEEN.contains(e.getId()) || e.distanceToSqr(p) >= near || e instanceof com.messickmedia.slayercraft.entity.StrayDemon d && d.severed()) continue;
                            near = e.distanceToSqr(p);
                            mark = e;
                        }
                        // everyone has been passed: round again, but not straight back at the last one
                        if (mark == null && !BEEN.isEmpty()) BEEN.subList(0, Math.max(1, BEEN.size() - 1)).clear();
                    }
                    if (mark != null) {
                        Vec3 to = mark.position().subtract(p.position()).multiply(1, 0, 1), dir = to.normalize();
                        double s = BEEN.size() % 2 == 0 ? 1.25 : -1.25;
                        Vec3 go = to.add(-dir.z * s, 0, dir.x * s);
                        yaw = net.minecraft.util.Mth.approachDegrees(yaw, yaw + net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-go.x, go.z)) - yaw), 34);
                        p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()), 26));
                    } else yaw = net.minecraft.util.Mth.approachDegrees(yaw, yaw + net.minecraft.util.Mth.wrapDegrees(p.getYRot() - yaw), 20);
                    double aside = mark == null ? Math.cos(t * .52) * .42 : 0;
                    Vec3 f = Vec3.directionFromRotation(0, yaw);
                    p.setDeltaMovement(f.x * .56 - f.z * aside, p.getDeltaMovement().y, f.z * .56 + f.x * aside);
                    return;
                }
                yaw = p.getYRot();
                if (t == 38) {
                    LivingEntity e = prey(p, 7);
                    if (e == null) e = next(p, 7);
                    mark = e;
                }
                if (mark != null && t < 43) p.setYRot(net.minecraft.util.Mth.approachDegrees(p.getYRot(), p.getYRot() + net.minecraft.util.Mth.wrapDegrees(toward(p, mark) - p.getYRot()), 40));
                fwd = gap(p, ramp(39, 42, 0.45));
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
        if (fwd > 0 && form != Form.WATER_WHEEL && form != Form.LUNAR_MIST && form.style != com.messickmedia.slayercraft.breath.Style.FLAME && form.style != com.messickmedia.slayercraft.breath.Style.THUNDER && !through && blocked(p, dir)) fwd = 0.02;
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

    private static float toward(LocalPlayer p, LivingEntity e) { return (float) Math.toDegrees(Math.atan2(-(e.getX() - p.getX()), e.getZ() - p.getZ())); }

    /** Whom Thunder goes for next: the nearest one it has not just come through, or that one again if there is nobody else. */
    private static LivingEntity next(LocalPlayer p, double reach) {
        LivingEntity best = null;
        double near = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach, 3, reach), e -> e != p && Forms.enemy(p, e))) {
            if (e instanceof com.messickmedia.slayercraft.entity.StrayDemon d && d.severed() || !p.hasLineOfSight(e)) continue;
            double d = e.distanceTo(p) + (e == passed ? 40 : 0);
            if (d >= near || e.distanceTo(p) > reach) continue;
            near = d;
            best = e;
        }
        return best;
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
