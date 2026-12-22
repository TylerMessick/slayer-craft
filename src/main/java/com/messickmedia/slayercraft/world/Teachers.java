package com.messickmedia.slayercraft.world;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.WaterTeacher;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;

/** One water teacher per village: in the dojo's yard, or by the bell in villages older than this mod. Placed the first time a player comes near. */
public final class Teachers extends SavedData {
    private final LongOpenHashSet villages = new LongOpenHashSet();

    private static Teachers of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(new Factory<>(Teachers::new, (t, r) -> {
            Teachers s = new Teachers();
            for (long v : t.getLongArray("villages")) s.villages.add(v);
            return s;
        }), SlayerCraft.ID + "_teachers");
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putLongArray("villages", villages.toLongArray());
        return t;
    }

    /** Called once a second for players in the overworld. */
    static void visit(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        if (!l.isVillage(p.blockPosition())) return;
        StructureStart start = l.structureManager().getStructureWithPieceAt(p.blockPosition(), StructureTags.VILLAGE);
        if (!start.isValid()) return;
        Teachers saved = of(l);
        long key = start.getChunkPos().toLong();
        if (saved.villages.contains(key)) return;
        for (var piece : start.getPieces()) {
            if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece e) || !e.getElement().toString().contains("/dojo")) continue;
            BoundingBox yard = e.getBoundingBox();
            BlockPos mid = yard.getCenter();
            if (!l.isLoaded(mid)) return;                                       // not reached yet: look again when the dojo is near
            if (inYard(l, yard) != null) {
                saved.villages.add(key);
                saved.setDirty();
            }
            return;
        }
        BoundingBox b = start.getBoundingBox();
        BlockPos center = l.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), p.blockPosition(), 64, PoiManager.Occupancy.ANY).orElse(p.blockPosition());
        if (!b.isInside(new BlockPos(center.getX(), b.getCenter().getY(), center.getZ()))) center = p.blockPosition();
        if (place(l, center) != null) {
            saved.villages.add(key);
            saved.setDirty();
        }
    }

    /** The open ground inside the dojo's walls: the surface there is the plot's own ground layer, everywhere else is roof, tree or lantern. */
    private static WaterTeacher inYard(ServerLevel l, BoundingBox b) {
        for (int i = 0; i < 200; i++) {
            int x = b.minX() + 2 + l.random.nextInt(b.getXSpan() - 4), z = b.minZ() + 2 + l.random.nextInt(b.getZSpan() - 4), y = b.minY() + 1;
            if (l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) != y) continue;
            WaterTeacher t = Reg.TEACHER.get().create(l);
            if (t == null) return null;
            t.moveTo(x + 0.5, y, z + 0.5, l.random.nextFloat() * 360, 0);
            if (!l.noCollision(t)) continue;
            t.restrictTo(new BlockPos(x, y, z), 8);
            l.addFreshEntity(t);
            return t;
        }
        return null;
    }

    public static WaterTeacher place(ServerLevel l, BlockPos center) {
        for (int i = 0; i < 40; i++) {
            int r = 3 + i / 8;
            int x = center.getX() + l.random.nextInt(r * 2 + 1) - r, z = center.getZ() + l.random.nextInt(r * 2 + 1) - r;
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(at.getY() - center.getY()) > 5 || !l.getFluidState(at.below()).isEmpty() || !l.getBlockState(at.below()).isSolidRender(l, at.below())) continue;
            WaterTeacher t = Reg.TEACHER.get().create(l);
            if (t == null) return null;
            t.moveTo(x + 0.5, at.getY(), z + 0.5, l.random.nextFloat() * 360, 0);
            if (!l.noCollision(t)) continue;
            t.restrictTo(at, 10);
            l.addFreshEntity(t);
            return t;
        }
        return null;
    }

    /** Sets the objective to the nearest village. */
    public static void pointToVillage(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (p.level().dimension() != Level.OVERWORLD || d.stage != Stage.SEEK) return;
        BlockPos at = p.serverLevel().findNearestMapStructure(StructureTags.VILLAGE, p.blockPosition(), 60, false);
        d.goal = at;
        d.dirty = true;
        p.sendSystemMessage(Component.translatable(at == null ? "message.slayercraft.no_village" : "message.slayercraft.village",
                at == null ? 0 : (int) Math.sqrt(at.distSqr(new BlockPos(p.getBlockX(), at.getY(), p.getBlockZ())))).withStyle(ChatFormatting.AQUA));
    }

    private Teachers() {}
}
