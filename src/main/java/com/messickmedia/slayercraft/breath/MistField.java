package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/**
 * The mist lying on the ground, server side: a short list of round banks that fade by themselves.
 * Whoever stands in it cannot be seen from outside arm's reach, and demons caught in it turn slowly.
 */
public final class MistField {
    /** Within this distance a demon finds you by scent. */
    public static final double NEAR = 2.9;
    private static final int MOST = 26;

    private static final class Bank {
        ServerLevel level;
        double x, y, z;
        float r;
        long until;
        int owner;
    }

    private static final ArrayList<Bank> BANKS = new ArrayList<>();

    public static void spread(LivingEntity by, Vec3 at, float r, int life) {
        if (!(by.level() instanceof ServerLevel l)) return;
        long now = l.getGameTime();
        int mine = 0;
        Bank oldest = null;
        for (Bank b : BANKS) {
            if (b.owner != by.getId() || b.level != l) continue;
            mine++;
            if (oldest == null || b.until < oldest.until) oldest = b;
            double dx = b.x - at.x, dz = b.z - at.z;
            // standing still thickens nothing: an old bank here is simply kept alive
            if (dx * dx + dz * dz < b.r * b.r * 0.16 && Math.abs(b.y - at.y) < 1.5 && b.r >= r * 0.8f && b.until - now > life * 0.55) return;
        }
        if (mine >= MOST) BANKS.remove(oldest);
        Bank b = new Bank();
        b.level = l; b.x = at.x; b.y = at.y; b.z = at.z; b.r = r; b.until = now + life; b.owner = by.getId();
        BANKS.add(b);
        Net.mist(l, at, r, life + (by instanceof net.minecraft.server.level.ServerPlayer p && com.messickmedia.slayercraft.core.Reg.data(p).dark() ? 10000 : 0));
    }

    /** Is this body inside a bank? */
    public static boolean covers(Entity e) {
        if (BANKS.isEmpty()) return false;
        long now = e.level().getGameTime();
        for (Bank b : BANKS) {
            if (b.level != e.level() || b.until < now) continue;
            double dx = b.x - e.getX(), dz = b.z - e.getZ();
            if (dx * dx + dz * dz < b.r * b.r && Math.abs(e.getY() - b.y) < 2.8) return true;
        }
        return false;
    }

    /** Hidden by mist, or by the Seventh Form. */
    public static boolean hidden(LivingEntity e) {
        return e instanceof ServerPlayer p && (Reg.data(p).veilUntil > p.level().getGameTime() || covers(p));
    }

    /** This demon cannot make out its prey. */
    public static boolean hides(LivingEntity prey, StrayDemon from) {
        double near = NEAR * Mth.clamp(from.getScale(), 1, 1.3);
        return from.distanceToSqr(prey) > near * near && hidden(prey);
    }

    public static void tick(long ticks) {
        if (ticks % 10 == 0 && !BANKS.isEmpty()) BANKS.removeIf(b -> b.until < b.level.getGameTime());
    }

    public static void clear() { BANKS.clear(); }

    private MistField() {}
}
