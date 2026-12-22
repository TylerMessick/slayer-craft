package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.SlayerCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** CI only: builds every village building in a flat world, then a whole street of them, and photographs both. */
final class VillageGallery {
    private static final String[] ALL = {"small_house", "farmhouse", "townhouse", "merchant_house", "swordsmith", "shrine", "scroll_house", "bell_square", "rice_terraces", "dojo", "tea_house", "pagoda"};
    private static final int GROUND = -61;
    private static final Map<String, Vec3i> SIZE = new ConcurrentHashMap<>();

    private static Vec3i place(ServerLevel l, String name, int x, int z, Rotation r) {
        StructureTemplate t = l.getStructureManager().get(SlayerCraft.id("village/plains/" + name)).orElse(null);
        if (t == null) { SmokeDriver.log("SMOKE FAIL no building " + name); return new Vec3i(10, 10, 10); }
        BlockPos corner = new BlockPos(x, GROUND, z), at = t.getZeroPositionWithTransform(corner, Mirror.NONE, r);
        boolean ok = t.placeInWorld(l, at, at, new StructurePlaceSettings().setRotation(r), l.random, 2);
        SmokeDriver.check(ok, "built " + name + " " + t.getSize());
        SIZE.put(name, t.getSize());
        return t.getSize();
    }

    private static void inside(String n, int i, double ex, double ez, double tx, double tz) {
        SmokeDriver.add(60, () -> eye(i * 80 + ex, GROUND + 3.9, ez, i * 80 + tx, GROUND + 2.9, tz));
        SmokeDriver.add(2, () -> SmokeDriver.shot("y_" + n + "_inside"));
    }

    private static void eye(double x, double y, double z, double tx, double ty, double tz) {
        SmokeDriver.cmd("tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f".formatted(x, y - 1.62, z, tx, ty, tz));
    }

    static void scene() {
        SmokeDriver.add(60, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.fov().set(60);
            SmokeDriver.cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule randomTickSpeed 0", "gamerule sendCommandFeedback false", "time set 2500", "weather clear",
                    "gamemode spectator @s", "kill @e[type=!player]");
        });
        SmokeDriver.add(1500, () -> {});                                                   // Epic Fight's version notice goes away
        for (int i = 0; i < ALL.length; i++) {
            String n = ALL[i];
            int x = i * 80, z = 0, no = i + 1;
            SmokeDriver.add(30, () -> SmokeDriver.cmd("tp @s " + x + " -40 -30"));
            SmokeDriver.add(10, () -> SmokeDriver.server(p -> place(p.serverLevel(), n, x, z, Rotation.NONE)));
            SmokeDriver.add(60, () -> {
                Vec3i s = SIZE.get(n);
                double r = Math.sqrt(s.getX() * s.getX() + s.getY() * s.getY() + s.getZ() * s.getZ()) * .88, cx = x + s.getX() / 2.0, cy = GROUND + s.getY() * .42, cz = z + s.getZ() / 2.0;
                eye(cx - r * .50, cy + r * .33, cz - r * .80, cx, cy, cz);
            });
            SmokeDriver.add(2, () -> SmokeDriver.shot("v%02d_%s".formatted(no, n)));
            SmokeDriver.add(25, () -> {
                Vec3i s = SIZE.get(n);
                eye(x + s.getX() * .32, GROUND + 3.4, z - 5.5, x + s.getX() * .5, GROUND + Math.min(6, s.getY() * .35), z + s.getZ() * .6);
            });
            SmokeDriver.add(2, () -> SmokeDriver.shot("w%02d_%s_street".formatted(no, n)));
        }
        // inside three of them
        inside("small_house", 0, 12.4, 8.5, 6, 13); inside("swordsmith", 4, 15.4, 14.6, 7.5, 11); inside("dojo", 9, 8.2, 31, 17, 23);
        // a whole street, 300 blocks south
        int Z = 300;
        SmokeDriver.add(40, () -> SmokeDriver.cmd("tp @s 0 -20 " + Z));
        SmokeDriver.add(20, () -> SmokeDriver.server(p -> {
            ServerLevel l = p.serverLevel();
            for (int x = -100; x <= 100; x++) for (int z = -2; z <= 2; z++) {
                int k = l.random.nextInt(9);
                l.setBlock(new BlockPos(x, GROUND, Z + z), (k == 0 ? Blocks.GRAVEL : k == 1 ? Blocks.COBBLESTONE : k == 2 && Math.abs(z) == 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT_PATH).defaultBlockState(), 2);
            }
            for (int x = -96; x <= 96; x += 12) for (int s = -3; s <= 3; s += 6) if (Math.abs(x) > 12) {
                BlockPos b = new BlockPos(x, GROUND + 1, Z + s);
                l.setBlock(b, Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                l.setBlock(b.above(), Blocks.OCHRE_FROGLIGHT.defaultBlockState(), 2);
                l.setBlock(b.above(2), Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
            }
            place(l, "bell_square", -11, Z - 11, Rotation.NONE);
            row(l, new String[]{"swordsmith", "small_house", "merchant_house"}, -13, -1, Z, true);
            row(l, new String[]{"tea_house", "shrine", "pagoda"}, 13, 1, Z, true);
            row(l, new String[]{"townhouse", "scroll_house", "farmhouse", "small_house"}, -13, -1, Z, false);
            row(l, new String[]{"townhouse", "farmhouse", "dojo"}, 13, 1, Z, false);
        }));
        SmokeDriver.add(140, () -> eye(-40, -14, Z - 62, 6, -58, Z + 2));
        SmokeDriver.add(2, () -> SmokeDriver.shot("x1_village_day"));
        SmokeDriver.add(80, () -> eye(-8, -22, Z + 58, 26, -54, Z - 4));
        SmokeDriver.add(2, () -> SmokeDriver.shot("x2_village_east"));
        SmokeDriver.add(60, () -> eye(-34, -57.6, Z + .5, 20, -55.5, Z));
        SmokeDriver.add(2, () -> SmokeDriver.shot("x3_street_day"));
        SmokeDriver.add(60, () -> { SmokeDriver.cmd("time set 12700"); eye(-34, -57.6, Z + .5, 20, -55.5, Z); });
        SmokeDriver.add(2, () -> SmokeDriver.shot("x4_street_dusk"));
        SmokeDriver.add(60, () -> { SmokeDriver.cmd("time set 13300"); eye(-40, -14, Z - 62, 6, -58, Z + 2); });
        SmokeDriver.add(2, () -> SmokeDriver.shot("x5_village_night"));
        SmokeDriver.add(10, () -> { SmokeDriver.log("SMOKE OK"); Minecraft.getInstance().stop(); });
    }

    /** Buildings side by side along the street, outward from the square; south ones face it as drawn, north ones are turned round. */
    private static void row(ServerLevel l, String[] names, int from, int dir, int z, boolean south) {
        int x = from;
        for (String n : names) {
            Vec3i s = l.getStructureManager().get(SlayerCraft.id("village/plains/" + n)).map(StructureTemplate::getSize).orElse(new Vec3i(1, 1, 1));
            place(l, n, dir > 0 ? x : x - s.getX(), south ? z + 4 : z - 3 - s.getZ(), south ? Rotation.NONE : Rotation.CLOCKWISE_180);
            x += dir * (s.getX() + 1);
        }
    }

    private VillageGallery() {}
}
