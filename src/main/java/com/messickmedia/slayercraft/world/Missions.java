package com.messickmedia.slayercraft.world;

import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.combat.Path;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.Moon;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.Swordsman;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * What the crow sends a slayer to do. The place is chosen from the world's shape without loading anything there;
 * the demons exist only while someone is near enough to fight them, and are put back if they are gone and still owed.
 */
public final class Missions {
    private static final int NEAR = 42, TRIES = 36;

    // ---------------------------------------------------------------- taking one
    public static void accept(ServerPlayer p, Mission m) {
        SlayerData d = Reg.data(p);
        if (m == null || d.mission != null || d.searching || !d.breathes()) return;
        if (m.moon != null && (!d.fit(m.moon) || m.moon != d.nextMoon())) return;
        if (p.level().dimension() != Level.OVERWORLD) {
            say(p, "not_here");
            return;
        }
        d.searching = true;
        look(p, m, 0, null, Double.MAX_VALUE);
    }

    /** One place a tick, so choosing is never felt: dry, fairly level, not far above or below. The best of the lot is taken. */
    private static void look(ServerPlayer p, Mission m, int n, BlockPos best, double worst) {
        SlayerData d = Reg.data(p);
        if (p.hasDisconnected() || p.level().dimension() != Level.OVERWORLD) {
            d.searching = false;
            return;
        }
        ServerLevel l = p.serverLevel();
        if (n >= TRIES || worst < 5 || best != null && n > 14) {
            d.searching = false;
            if (best == null) say(p, "no_word");
            else give(p, m, best);
            return;
        }
        double a = l.random.nextDouble() * Math.PI * 2, r = (m == Mission.HUNT ? 90 + l.random.nextInt(80) : 130 + l.random.nextInt(90)) * (n > 14 ? 1.7 : 1);
        int x = Mth.floor(p.getX() + Math.cos(a) * r), z = Mth.floor(p.getZ() + Math.sin(a) * r);
        double score = Double.MAX_VALUE;
        int h = height(l, x, z, Heightmap.Types.WORLD_SURFACE_WG);
        if (l.getWorldBorder().isWithinBounds(x, z) && h > l.getMinBuildHeight() + 1 && h == height(l, x, z, Heightmap.Types.OCEAN_FLOOR_WG)) {
            int lo = h, hi = h;
            for (int i = 0; i < 4; i++) {
                int k = height(l, x + (i < 2 ? i * 14 - 7 : 0), z + (i > 1 ? i * 14 - 35 : 0), Heightmap.Types.OCEAN_FLOOR_WG);
                lo = Math.min(lo, k);
                hi = Math.max(hi, k);
            }
            score = hi - lo + Math.abs(h - p.getY()) * .12;
        }
        boolean better = score < worst;
        BlockPos b = better ? new BlockPos(x, h, z) : best;
        double w = better ? score : worst;
        Timeline.in(1, () -> look(p, m, n + 1, b, w));
    }

    private static int height(ServerLevel l, int x, int z, Heightmap.Types t) { return l.getChunkSource().getGenerator().getBaseHeight(x, z, t, l, l.getChunkSource().randomState()); }

    /** Also used by the /slayer command. */
    public static void give(ServerPlayer p, Mission m, BlockPos at) {
        SlayerData d = Reg.data(p);
        d.mission = m;
        d.missionAt = at;
        d.missionLeft = m != Mission.HUNT ? 1 : d.demon() ? Math.min(6, 3 + d.blood / 40) : Math.min(7, 3 + d.hunts / 2);
        d.missionStep = 0;
        d.nextFoes = 0;
        d.dirty = true;
        caw(p, 1f);
    }

    public static void drop(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (d.mission == null) return;
        for (StrayDemon f : near(p.serverLevel(), d.missionAt, StrayDemon.class)) if (p.getUUID().equals(f.hunter)) {
            Net.ashFx(f, 10);
            f.discard();
        }
        for (Swordsman w : near(p.serverLevel(), d.missionAt, Swordsman.class)) if (p.getUUID().equals(w.hunter)) w.discard();
        d.mission = null;
        d.dirty = true;
    }

    // ---------------------------------------------------------------- being there. Once a second
    static void tick(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (d.mission == null) return;
        ServerLevel l = p.serverLevel();
        double dx = p.getX() - d.missionAt.getX(), dz = p.getZ() - d.missionAt.getZ();
        int step = dx * dx + dz * dz > (d.missionStep == 2 ? 64 * 64 : NEAR * NEAR) ? 0 : l.isDay() || l.getDifficulty() == Difficulty.PEACEFUL ? 1 : 2;
        if (step != d.missionStep) {
            if (step == 1) say(p, "wait");
            d.missionStep = step;
            d.dirty = true;
        }
        if (step != 2 || !p.isAlive() || p.isSpectator() || l.getGameTime() < d.nextFoes) return;
        if (d.mission == Mission.HUNT && d.demon()) prey(l, p, d);
        else if (d.mission == Mission.HUNT) hunt(l, p, d);
        else moon(l, p, d);
    }

    private static <T extends net.minecraft.world.entity.LivingEntity> List<T> near(ServerLevel l, BlockPos at, Class<T> c) { return l.getEntitiesOfClass(c, new AABB(at).inflate(112, 64, 112), net.minecraft.world.entity.LivingEntity::isAlive); }

    private static void hunt(ServerLevel l, ServerPlayer p, SlayerData d) {
        int here = 0;
        for (StrayDemon f : near(l, d.missionAt, StrayDemon.class)) if (p.getUUID().equals(f.hunter)) here++;
        int owed = d.missionLeft - here;
        if (owed <= 0 || StrayDemon.moonNear(l, d.missionAt.getX(), d.missionAt.getZ(), Moon.REALM + 40)) return;
        boolean first = d.nextFoes == 0;
        d.nextFoes = l.getGameTime() + 100;
        for (int i = 0; i < owed; i++) {
            StrayDemon f = Reg.DEMON.get().create(l);
            if (f == null || !place(l, f, d.missionAt, p, 10)) continue;
            // the longer someone has been at this, the less often it is a common one
            DemonKind k = DemonKind.roll(l.random);
            if (k == DemonKind.STRAY && l.random.nextInt(8) < d.hunts) k = DemonKind.roll(l.random);
            f.setKind(k);
            f.hunter = p.getUUID();
            f.setTarget(p);
            l.addFreshEntity(f);
            Net.riseFx(f);
        }
        if (first) {
            l.playSound(null, d.missionAt, Reg.DEMON_WARN.get(), SoundSource.HOSTILE, 2f, .8f);
            say(p, "here");
        }
    }

    /** A demon is sent after a patrol of the corps. The higher he stands, the better the men they send. */
    private static void prey(ServerLevel l, ServerPlayer p, SlayerData d) {
        int here = 0;
        for (Swordsman w : near(l, d.missionAt, Swordsman.class)) if (p.getUUID().equals(w.hunter)) here++;
        int owed = d.missionLeft - here;
        if (owed <= 0) return;
        boolean first = d.nextFoes == 0;
        d.nextFoes = l.getGameTime() + 100;
        int high = d.standing().ordinal();
        for (int i = 0; i < owed; i++) {
            Swordsman w = Reg.SWORDSMAN.get().create(l);
            if (w == null || !place(l, w, d.missionAt, p, 8)) continue;
            boolean lead = i == 0 && first;
            w.as(com.messickmedia.slayercraft.breath.Style.breathings()[l.random.nextInt(6)], lead && high >= 6 ? Swordsman.Tier.PILLAR : lead && high >= 1 || l.random.nextInt(16) < high ? Swordsman.Tier.SENIOR : Swordsman.Tier.CORPS);
            w.hunter = p.getUUID();
            w.restrictTo(d.missionAt, 60);
            l.addFreshEntity(w);
            w.setTarget(p);
        }
        if (first) {
            l.playSound(null, d.missionAt, Reg.KATANA_DRAW.get(), SoundSource.HOSTILE, 2f, .8f);
            say(p, "prey");
        }
    }

    /** One of them is dead, whoever did it. */
    public static void fell(Swordsman w) {
        if (w.hunter == null || !(w.level().getPlayerByUUID(w.hunter) instanceof ServerPlayer p)) return;
        SlayerData d = Reg.data(p);
        if (d.mission != Mission.HUNT || !d.demon()) return;
        d.dirty = true;
        if (--d.missionLeft > 0) return;
        d.mission = null;
        d.hunts++;
        d.blood += 10;
        com.messickmedia.slayercraft.combat.Kin.check(p);
        Timeline.in(50, () -> {
            if (p.hasDisconnected()) return;
            Path.title(p, "title.slayercraft.prey_done", "title.slayercraft.prey_done.sub", 0xE0344C);
            p.playNotifySound(Reg.BLOOD_ART.get(), SoundSource.PLAYERS, .7f, 1.1f);
        });
    }

    private static void moon(ServerLevel l, ServerPlayer p, SlayerData d) {
        d.nextFoes = l.getGameTime() + 60;
        if (!near(l, d.missionAt, Moon.class).isEmpty()) return;                      // yours, or the one a friend was sent for
        Moon b = Reg.moon(d.mission.moon).create(l);
        if (b == null || !place(l, b, d.missionAt, p, 4)) return;
        b.hunter = p.getUUID();
        b.against((int) l.players().stream().filter(o -> !o.isSpectator() && Reg.data(o).slayer() && o.distanceToSqr(b) < 64 * 64).count());
        l.addFreshEntity(b);
        Net.riseFx(b);
        l.playSound(null, b.blockPosition(), Reg.SIX_WAIL.get(), SoundSource.HOSTILE, 2f, 1f);
        for (ServerPlayer o : l.players()) if (o.distanceToSqr(b) < 64 * 64) Path.title(o, "title.slayercraft." + d.mission.id(), "title.slayercraft." + d.mission.id() + ".sub", 0xD8483E);
    }

    /** On solid ground near the marked place, not on top of anybody. */
    private static boolean place(ServerLevel l, net.minecraft.world.entity.Mob f, BlockPos at, ServerPlayer p, int spread) {
        RandomSource r = l.random;
        for (int i = 0; i < 24; i++) {
            int x = at.getX() + r.nextInt(spread * 2 + 1) - spread, z = at.getZ() + r.nextInt(spread * 2 + 1) - spread;
            if (i > 15) { x += r.nextInt(25) - 12; z += r.nextInt(25) - 12; }
            if (!l.isLoaded(new BlockPos(x, at.getY(), z))) continue;
            BlockPos g = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!l.getFluidState(g.below()).isEmpty() || p.distanceToSqr(x + .5, g.getY(), z + .5) < 25) continue;
            f.moveTo(x + .5, g.getY(), z + .5, (float) (Mth.atan2(p.getZ() - z, p.getX() - x) * Mth.RAD_TO_DEG) - 90, 0);
            f.yBodyRot = f.yHeadRot = f.getYRot();
            if (l.noCollision(f)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the end of one
    public static void slain(StrayDemon f) {
        if (!(f.level() instanceof ServerLevel l)) return;
        int rank = f.kind().moon();
        if (rank > 0) {
            if (!f.severed()) return;                                                     // only a blade at the neck counts
            Mission m = Mission.of(f.kind());
            for (ServerPlayer p : l.players()) {
                SlayerData d = Reg.data(p);
                boolean sent = d.mission == m;
                if (!d.slayer() || p.isSpectator() || p.distanceToSqr(f) > 64 * 64 && !(sent && p.getUUID().equals(f.hunter))) continue;
                if (d.demon()) {
                    // his seat is empty, and somebody has to sit in it
                    if (!sent) continue;
                    boolean new_ = (d.seats >> rank - 1 & 1) == 0;
                    d.seats |= 1 << rank - 1;
                    d.blood += 5 + rank * 2;
                    d.mission = null;
                    d.breath = d.maxBreath();
                    d.dirty = true;
                    com.messickmedia.slayercraft.combat.Kin.check(p);
                    if (!new_) Timeline.in(60, () -> { if (!p.hasDisconnected()) Path.title(p, "title.slayercraft." + m.id(), "title.slayercraft.seat_kept", 0xE0344C); });
                    continue;
                }
                boolean first = (d.moons >> rank - 1 & 1) == 0;
                d.moons |= 1 << rank - 1;
                if (rank == 1) d.lowerSix++;
                com.messickmedia.slayercraft.combat.Ranks.merit(p, first ? com.messickmedia.slayercraft.combat.Ranks.SIX + (rank - 1) * com.messickmedia.slayercraft.combat.Ranks.MOON : com.messickmedia.slayercraft.combat.Ranks.SIX_AGAIN, 170);
                if (sent) d.mission = null;
                d.breath = d.maxBreath();
                d.dirty = true;
                Timeline.in(70, () -> {
                    if (p.hasDisconnected()) return;
                    Path.title(p, "title.slayercraft." + m.id(), "title.slayercraft." + m.id() + "_slain", 0xF2D9A0);
                    p.playNotifySound(Reg.LEARN.get(), SoundSource.PLAYERS, 1f, .8f);
                    reward(p, (first ? 8 : 4) + rank, 200 + 40 * rank);
                    if (f.kind().upper()) blood(p);
                    if (first && d.moons != (1 << DemonKind.moons().length) - 1) word(p);
                });
            }
            return;
        }
        if (f.hunter == null || !(l.getPlayerByUUID(f.hunter) instanceof ServerPlayer p)) return;
        SlayerData d = Reg.data(p);
        if (d.mission != Mission.HUNT) return;
        d.dirty = true;
        if (--d.missionLeft > 0) return;
        d.mission = null;
        d.hunts++;
        com.messickmedia.slayercraft.combat.Ranks.merit(p, com.messickmedia.slayercraft.combat.Ranks.HUNT, 145);
        Timeline.in(50, () -> {
            if (p.hasDisconnected()) return;
            Path.title(p, "title.slayercraft.hunt_done", "title.slayercraft.hunt_done.sub", 0xE8E4DA);
            p.playNotifySound(Reg.LEARN.get(), SoundSource.PLAYERS, .7f, 1.1f);
            reward(p, 2 + Math.min(2, d.hunts / 4) + d.rank().ordinal() / 3, 45 + d.rank().ordinal() * 6);
        });
    }

    /** The crow lets it fall at your feet. */
    private static void reward(ServerPlayer p, int ingots, int xp) {
        ServerLevel l = p.serverLevel();
        ItemEntity e = new ItemEntity(l, p.getX(), p.getY() + 2.6, p.getZ(), new ItemStack(Reg.SCARLET_INGOT.get(), ingots), 0, 0, 0);
        e.setTarget(p.getUUID());
        l.addFreshEntity(e);
        ExperienceOrb.award(l, p.position(), xp);
        caw(p, 1.05f);
    }

    /** The Upper Moons carry the king's own blood. */
    private static void blood(ServerPlayer p) {
        ItemEntity e = new ItemEntity(p.serverLevel(), p.getX(), p.getY() + 1.2, p.getZ(), new ItemStack(Reg.KINGS_BLOOD.get()), 0, .1, 0);
        e.setTarget(p.getUUID());
        e.setGlowingTag(true);
        p.serverLevel().addFreshEntity(e);
        p.sendSystemMessage(Component.translatable("message.slayercraft.blood").withStyle(net.minecraft.ChatFormatting.RED));
    }

    /** Called when the last form of a breathing is learned. */
    public static void word(ServerPlayer p) {
        Timeline.in(150, () -> { if (!p.hasDisconnected()) say(p, "six"); });
    }

    private static void say(ServerPlayer p, String line) {
        p.displayClientMessage(Component.translatable("crow.slayercraft.say." + line), true);
        caw(p, 1f);
    }

    private static void caw(ServerPlayer p, float pitch) { p.level().playSound(null, p.getX(), p.getY() + 2, p.getZ(), Reg.CROW_CAW.get(), SoundSource.NEUTRAL, .8f, pitch); }

    private Missions() {}
}
