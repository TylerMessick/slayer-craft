package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Map;
import java.util.TreeMap;

/** CI only: checks every village piece, then finds a naturally generated village of each kind in a normal world and looks at it. */
final class VillageTour {
    private static final String[] KINDS = {"plains", "taiga", "snowy", "savanna", "desert"};
    private static BlockPos at;
    private static BoundingBox whole, dojo, smith, square;

    private static void eye(double x, double y, double z, double tx, double ty, double tz) { SmokeDriver.cmd("tp @s %.2f %.2f %.2f facing %.2f %.2f %.2f".formatted(x, y - 1.62, z, tx, ty, tz)); }

    /** Every block name and state in every piece must exist, and no joined block may want to change once it is placed. */
    private static void pieces(ServerLevel l) throws Exception {
        int n = 0, wrong = 0;
        Map<String, Integer> loose = new TreeMap<>();
        for (var e : l.getServer().getResourceManager().listResources("structure/village", r -> r.getNamespace().equals(SlayerCraft.ID)).entrySet()) {
            CompoundTag t;
            try (var in = e.getValue().open()) { t = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()); }
            n++;
            for (Tag q : t.getList("palette", 10)) {
                CompoundTag c = (CompoundTag) q;
                ResourceLocation id = ResourceLocation.parse(c.getString("Name"));
                if (!BuiltInRegistries.BLOCK.containsKey(id)) { wrong++; SmokeDriver.log("SMOKE FAIL unknown block " + id + " in " + e.getKey()); continue; }
                Block b = BuiltInRegistries.BLOCK.get(id);
                for (String k : c.getCompound("Properties").getAllKeys()) {
                    var p = b.getStateDefinition().getProperty(k);
                    if (p == null || p.getValue(c.getCompound("Properties").getString(k)).isEmpty()) { wrong++; SmokeDriver.log("SMOKE FAIL bad state " + id + " " + k + "=" + c.getCompound("Properties").getString(k) + " in " + e.getKey()); }
                }
            }
            String path = e.getKey().getPath();
            if (path.contains("people")) continue;
            StructureTemplate s = l.getStructureManager().get(SlayerCraft.id(path.substring("structure/".length(), path.length() - 4))).orElseThrow();
            BlockPos p = new BlockPos(0, 220, 0);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(s.getSize()).offset(1, 1, 1))) if (!l.getBlockState(q).isAir()) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
            for (BlockPos q : BlockPos.betweenClosed(p.below(), p.offset(s.getSize().getX(), -1, s.getSize().getZ()))) l.setBlock(q, Blocks.STONE.defaultBlockState(), 2 | 16);
            s.placeInWorld(l, p, p, new StructurePlaceSettings().setKnownShape(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor.INSTANCE).setRotation(Rotation.NONE), l.random, 2 | 16);
            for (BlockPos q : BlockPos.betweenClosed(p, p.offset(s.getSize()))) {
                BlockState a = l.getBlockState(q), b = Block.updateFromNeighbourShapes(a, l, q);
                if (a != b && !a.is(Blocks.WHEAT)) loose.merge(path.replaceAll(".*/village/|.nbt", "") + ": " + BuiltInRegistries.BLOCK.getKey(a.getBlock()).getPath() + " at " + q.subtract(p).toShortString() + " " + diff(a, b), 1, Integer::sum);
            }
        }
        for (BlockPos q : BlockPos.betweenClosed(0, 218, 0, 40, 262, 40)) if (!l.getBlockState(q).isAir()) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
        int shown = 0;
        for (String s : loose.keySet()) if (shown++ < 60) SmokeDriver.log("SMOKE loose " + s);
        SmokeDriver.check(wrong == 0 && n > 100, n + " village pieces use only real blocks and states");
        SmokeDriver.check(loose.isEmpty(), "every joined block is already in its final shape (" + loose.size() + " are not)");
    }

    private static String diff(BlockState a, BlockState b) {
        if (a.getBlock() != b.getBlock()) return "would become " + BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
        StringBuilder s = new StringBuilder();
        for (var p : a.getProperties()) if (!a.getValue(p).equals(b.getValue(p))) s.append(p.getName()).append(' ').append(a.getValue(p)).append("->").append(b.getValue(p)).append(' ');
        return s.toString();
    }

    private static int settled;

    /** Goes there, waits until the land around has arrived and been drawn, then takes the picture. */
    private static void view(Runnable go, String shot) {
        Minecraft mc = Minecraft.getInstance();
        SmokeDriver.add(30, () -> { settled = 0; go.run(); });
        int[] left = {900};
        Runnable[] self = new Runnable[1];
        self[0] = () -> {
            boolean near = true;
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) near &= mc.level.getChunkSource().hasChunk((mc.player.getBlockX() >> 4) + dx, (mc.player.getBlockZ() >> 4) + dz);
            settled = near && mc.levelRenderer.hasRenderedAllSections() ? settled + 1 : 0;
            if (settled < 25 && --left[0] > 0) SmokeDriver.STEPS.addFirst(new SmokeDriver.Step(0, self[0]));
        };
        SmokeDriver.add(0, self[0]);
        if (shot != null) SmokeDriver.add(2, () -> SmokeDriver.shot(shot));
    }

    static void scene() {
        SmokeDriver.add(60, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.fov().set(70);
            SmokeDriver.cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "time set 2500", "weather clear", "gamemode spectator @s");
        });
        SmokeDriver.add(100, () -> SmokeDriver.server(p -> { try { pieces(p.serverLevel()); } catch (Exception e) { throw new RuntimeException(e); } }));
        for (String kind : KINDS) {
            SmokeDriver.add(10, () -> { at = null; whole = dojo = smith = square = null; SmokeDriver.server(p -> find(p.serverLevel(), kind)); });
            SmokeDriver.until(() -> at != null, 2400, "found a " + kind + " village");
            view(() -> { BlockPos c = square.getCenter(); eye(c.getX() - 46, square.minY() + 44, c.getZ() - 46, c.getX(), square.minY(), c.getZ()); }, kind + "_1_over");
            view(() -> { BlockPos c = square.getCenter(); eye(c.getX() + 30, square.minY() + 20, c.getZ() + 36, c.getX(), square.minY() + 2, c.getZ()); }, kind + "_2_square");
            view(() -> { BlockPos c = dojo.getCenter(); eye(c.getX() - 28, dojo.minY() + 20, c.getZ() - 28, c.getX(), dojo.minY() + 3, c.getZ()); }, kind + "_3_dojo");
            view(() -> { BlockPos c = smith.getCenter(); eye(c.getX() + 20, smith.minY() + 12, c.getZ() + 20, c.getX(), smith.minY() + 3, c.getZ()); }, null);
            view(VillageTour::smithy, kind + "_4_swordsmith");
            view(() -> SmokeDriver.cmd("tp @s " + square.getCenter().getX() + " " + (square.minY() + 1) + " " + (square.getCenter().getZ() + 4)), null);
            SmokeDriver.add(5, () -> SmokeDriver.server(p -> count(p.serverLevel(), kind)));
            // the corps: one a second walks in, until the village has its number
            SmokeDriver.until(() -> Minecraft.getInstance().level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.Swordsman.class, Minecraft.getInstance().player.getBoundingBox().inflate(110)).size() >= 3, 700, kind + " village has slayers living in it");
            SmokeDriver.add(100, () -> SmokeDriver.server(p -> {
                var all = p.serverLevel().getEntitiesOfClass(com.messickmedia.slayercraft.entity.Swordsman.class, net.minecraft.world.phys.AABB.of(whole).inflate(8, 30, 8));
                SmokeDriver.log("SMOKE " + kind + " slayers: " + all.size() + " " + all.stream().map(s -> s.getName().getString() + " at " + s.blockPosition().toShortString()).toList());
                SmokeDriver.check(all.size() >= 3 && all.size() <= 5, kind + " village has three to five of them");
            }));
            view(() -> Minecraft.getInstance().level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.Swordsman.class, Minecraft.getInstance().player.getBoundingBox().inflate(110)).stream().findFirst().ifPresent(s -> eye(s.getX() + 3, s.getY() + 1.4, s.getZ() + 3, s.getX(), s.getY() + 1.1, s.getZ())), kind + "_5_slayer");
        }
        SmokeDriver.add(10, () -> { SmokeDriver.log("SMOKE OK"); Minecraft.getInstance().stop(); });
    }

    /** Looks through the doorway of the workshop: the anvil stands just inside it. */
    private static void smithy() {
        for (BlockPos q : BlockPos.betweenClosed(smith.minX(), smith.minY(), smith.minZ(), smith.maxX(), smith.minY() + 4, smith.maxZ())) {
            if (!Minecraft.getInstance().level.getBlockState(q).is(Blocks.ANVIL)) continue;
            BlockPos a = q.immutable();
            // the front is the side whose edge is 10 blocks from the anvil
            int[][] d = {{0, -1, a.getZ() - smith.minZ()}, {0, 1, smith.maxZ() - a.getZ()}, {-1, 0, a.getX() - smith.minX()}, {1, 0, smith.maxX() - a.getX()}};
            for (int[] f : d) if (f[2] == 10) { eye(a.getX() + .5 + f[0] * 6.5 + f[1] * 1.5, a.getY() + 2, a.getZ() + .5 + f[1] * 6.5 - f[0] * 1.5, a.getX() + .5, a.getY() + .6, a.getZ() + .5); return; }
        }
        SmokeDriver.log("SMOKE FAIL no anvil in the swordsmith's");
    }

    private static void find(ServerLevel l, String kind) {
        var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var h = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.withDefaultNamespace("village_" + kind)));
        var r = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h), BlockPos.ZERO, 100, false);
        if (r == null) { SmokeDriver.log("SMOKE FAIL no " + kind + " village within reach"); return; }
        StructureStart s = l.structureManager().getStructureAt(r.getFirst(), h.value());
        if (!s.isValid()) s = l.getChunk(r.getFirst()).getStartForStructure(h.value());
        if (s == null || !s.isValid()) { SmokeDriver.log("SMOKE FAIL no start for " + kind); return; }
        whole = s.getBoundingBox();
        Map<String, Integer> n = new TreeMap<>();
        for (StructurePiece p : s.getPieces()) if (p instanceof PoolElementStructurePiece e) {
            String k = e.getElement().toString().replaceAll(".*village/|].*|\\).*", "");
            n.merge(k, 1, Integer::sum);
            if (k.endsWith("/dojo")) dojo = e.getBoundingBox();
            if (k.endsWith("/bell_square")) square = e.getBoundingBox();
            if (k.endsWith("/swordsmith") && (smith == null || square != null && e.getBoundingBox().getCenter().distSqr(square.getCenter()) < smith.getCenter().distSqr(square.getCenter()))) smith = e.getBoundingBox();
        }
        SmokeDriver.log("SMOKE " + kind + " at " + r.getFirst().toShortString() + " size " + whole.getXSpan() + "x" + whole.getZSpan() + " " + n);
        SmokeDriver.check(dojo != null && smith != null && square != null, kind + " village has a square, a dojo and a swordsmith");
        at = r.getFirst();
    }

    private static void count(ServerLevel l, String kind) {
        var box = net.minecraft.world.phys.AABB.of(whole).inflate(4, 30, 4);
        int v = l.getEntitiesOfClass(Villager.class, box).size(), g = l.getEntitiesOfClass(IronGolem.class, box).size();
        var t = l.getEntitiesOfClass(BreathTeacher.class, box);
        boolean home = !t.isEmpty() && dojo != null && dojo.isInside(t.getFirst().blockPosition());
        SmokeDriver.check(v >= 5 && g >= 1, kind + " village is lived in: " + v + " villagers, " + g + " golems");
        SmokeDriver.check(t.size() == 1 && home, kind + " teacher is in his dojo (" + t.size() + ", " + (t.isEmpty() ? "none" : t.getFirst().style().id()) + ")");
    }

    private VillageTour() {}
}
