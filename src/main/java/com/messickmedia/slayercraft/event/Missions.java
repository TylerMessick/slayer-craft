package com.messickmedia.slayercraft.event;

import com.messickmedia.slayercraft.data.Moons;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.KasugaiCrow;
import com.messickmedia.slayercraft.entity.demon.DemonLogic;
import com.messickmedia.slayercraft.entity.demon.EnderDemon;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.messickmedia.slayercraft.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The crow's missions: at night it sends you after the next Moon your rank allows. */
public final class Missions {
    private static final String[] DIRS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    static void say(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal("[Crow] ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("CAW! CAW! ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(msg).withStyle(ChatFormatting.WHITE)));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PARROT_AMBIENT, SoundSource.NEUTRAL, 1f, 0.5f);
    }

    static String bearing(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        double ang = Math.toDegrees(Math.atan2(dx, -dz));
        int idx = (int) Math.floorMod(Math.round(ang / 45.0), 8);
        return (int) Math.sqrt(dx * dx + dz * dz) + " blocks " + DIRS[idx];
    }

    public static KasugaiCrow findCrow(ServerPlayer p, SlayerData d) {
        if (d.crow == null) return null;
        Entity e = p.serverLevel().getEntity(d.crow);
        return e instanceof KasugaiCrow c && c.isAlive() ? c : null;
    }

    public static void assignCrow(ServerPlayer p, SlayerData d) {
        KasugaiCrow crow = ModEntities.CROW.get().create(p.serverLevel());
        if (crow == null) return;
        crow.tame(p);
        crow.setCustomName(Component.literal(p.getName().getString() + "'s Crow"));
        crow.moveTo(p.getX() + 1, p.getY() + 2, p.getZ() + 1, p.getYRot(), 0);
        p.serverLevel().addFreshEntity(crow);
        d.crow = crow.getUUID();
        d.markDirty();
        say(p, "I am your Kasugai crow! I will bring you your missions. Press G to call me.");
    }

    /** G key: summon the crow to you (or a new one), then hear its report. */
    public static void callCrow(ServerPlayer p) {
        SlayerData d = ModAttachments.get(p);
        if (!d.forged && d.crow == null) {
            p.displayClientMessage(Component.literal("Forge your first Nichirin blade and a crow will be assigned to you.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        KasugaiCrow crow = findCrow(p, d);
        if (crow == null) {
            assignCrow(p, d);
            return;
        }
        if (crow.distanceToSqr(p) > 12 * 12) crow.teleportTo(p.getX(), p.getY() + 2.5, p.getZ());
        crow.setOrderedToSit(false);
        crow.setInSittingPose(false);
        report(p, crow);
    }

    public static void report(ServerPlayer p, KasugaiCrow crow) {
        SlayerData d = ModAttachments.get(p);
        if (d.missionMoon >= 0) {
            Entity target = d.missionEntity == null ? null : p.serverLevel().getEntity(d.missionEntity);
            if (target != null && target.isAlive()) {
                say(p, Moons.full(d.missionMoon) + " is " + bearing(p.position(), target.position()) + "!");
                Vec3 from = crow.position().add(0, 0.3, 0);
                Vec3 dir = target.position().subtract(from).normalize();
                DemonLogic.line(p.serverLevel(), from, from.add(dir.scale(6)), 0x202024);
            } else {
                say(p, "The trail of " + Moons.full(d.missionMoon) + " has gone cold. Search where I last sent you!");
            }
            return;
        }
        int next = nextTarget(d);
        if (next >= 0) {
            say(p, "No mission yet. When night falls I will find " + Moons.TITLE[next] + " for you.");
        } else if ((d.defeated & 0xFC0) == 0xFC0 && (d.defeated & (1 << Moons.ENDER)) == 0) {
            say(p, "Every Upper Moon has fallen! Craft the Demon King's Summons and end this at night.");
        } else if (d.rank < Progression.HASHIRA) {
            say(p, "No mission. Train! Your rank is " + Progression.rankName(d.rank) + ".");
        } else {
            say(p, "No mission. The night is quiet.");
        }
    }

    /** First undefeated Moon the player's rank allows, or -1. */
    public static int nextTarget(SlayerData d) {
        for (int i = 0; i < 12; i++) {
            if (!d.hasDefeated(i) && d.rank >= Moons.MISSION_RANK[i]) return i;
        }
        return -1;
    }

    /** Every 100 ticks per player. */
    static void tick(ServerPlayer p, SlayerData d) {
        if (d.crow == null || p.level().dimension() != Level.OVERWORLD) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        boolean night = EnderDemon.isNight(level);

        if (d.missionMoon >= 0) {
            if (!night) {
                say(p, "Dawn has come. " + Moons.full(d.missionMoon) + " fled into the shadows. We hunt again tonight.");
                d.missionMoon = -1;
                d.missionEntity = null;
                d.nextMission = now + 2400;
                d.markDirty();
            }
            return;
        }
        if (!night || now < d.nextMission || level.random.nextFloat() > 0.35f) return;
        int target = nextTarget(d);
        if (target < 0) return;

        double a = level.random.nextDouble() * Math.PI * 2;
        double dist = 40 + level.random.nextDouble() * 16;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * dist), z = (int) Math.floor(p.getZ() + Math.sin(a) * dist);
        if (!level.hasChunkAt(new net.minecraft.core.BlockPos(x, 64, z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        Mob demon = ModEntities.MOONS.get(target).get().create(level);
        if (demon == null) return;
        demon.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
        demon.setPersistenceRequired();
        level.addFreshEntity(demon);

        d.missionMoon = target;
        d.missionEntity = demon.getUUID();
        d.markDirty();
        say(p, "Mission! " + Moons.full(target) + " has been sighted " + bearing(p.position(), demon.position()) + ". Slay it before dawn!");
    }

    public static void onMoonSlain(ServerPlayer p, SlayerData d, Mob m) {
        if (d.missionEntity != null && d.missionEntity.equals(m.getUUID())) {
            d.missionMoon = -1;
            d.missionEntity = null;
            d.nextMission = p.level().getGameTime() + 1200;
            Progression.addXp(p, d, 100);
            say(p, "Mission complete! The Corps salutes you.");
        }
    }

    private Missions() {}
}
