package com.messickmedia.slayercraft.world;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.List;

/** One teacher per village, and each teaches a single breathing: in the dojo's yard, or by the bell in villages older than this mod. Placed the first time a player comes near. */
public final class Teachers extends SavedData {
    /** Villages that have their teacher, and what he teaches: written down, so later breathings never change a village someone knows. */
    private final Long2ByteOpenHashMap villages = new Long2ByteOpenHashMap();
    /** For each village, how many of the corps are alive there, and from when on another may come. */
    private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap corps = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap relief = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
    /** Dojos whose yard has its stone and its mats. */
    private final LongOpenHashSet yards = new LongOpenHashSet();

    private static Teachers of(ServerLevel l) {
        long seed = l.getSeed();
        return l.getDataStorage().computeIfAbsent(new Factory<>(Teachers::new, (t, r) -> {
            Teachers s = new Teachers();
            s.yards.addAll(new LongOpenHashSet(t.getLongArray("yards")));
            long[] posts = t.getLongArray("posts");
            int[] men = t.getIntArray("men");
            for (int i = 0; i < posts.length && i < men.length; i++) s.corps.put(posts[i], men[i]);
            long[] at = t.getLongArray("villages");
            byte[] what = t.getByteArray("teaches");
            LongOpenHashSet old = new LongOpenHashSet(t.getLongArray(t.contains("old") ? "old" : "villages"));
            // before 2.4 only the place was saved: water before Mist came, then one of the first two
            for (int i = 0; i < at.length; i++) s.villages.put(at[i], what.length == at.length ? what[i] : old.contains(at[i]) ? 0 : (byte) roll(seed, at[i], 2));
            return s;
        }), SlayerCraft.ID + "_teachers");
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        long[] at = villages.keySet().toLongArray();
        byte[] what = new byte[at.length];
        for (int i = 0; i < at.length; i++) what[i] = villages.get(at[i]);
        t.putLongArray("yards", yards.toLongArray());
        long[] posts = corps.keySet().toLongArray();
        int[] men = new int[posts.length];
        for (int i = 0; i < posts.length; i++) men[i] = corps.get(posts[i]);
        t.putLongArray("posts", posts);
        t.putIntArray("men", men);
        t.putLongArray("villages", at);
        t.putByteArray("teaches", what);
        return t;
    }

    private static int roll(long seed, long village, int of) { return new java.util.SplittableRandom(seed * 31 + village * 0x9E3779B97F4A7C15L).nextInt(of); }

    /** What is taught in the village that starts at this chunk. Fixed by the world's seed, so a village can be pointed out before anyone has seen it. */
    public static Style taught(ServerLevel l, ChunkPos village) {
        Teachers known = of(l);
        long v = village.toLong();
        return Style.byId(known.villages.containsKey(v) ? known.villages.get(v) : roll(l.getSeed(), v, Style.breathings().length));
    }

    /** Called once a second for players in the overworld. */
    static void visit(ServerPlayer p, boolean tidy) {
        ServerLevel l = p.serverLevel();
        if (!l.isVillage(p.blockPosition())) return;
        StructureStart start = l.structureManager().getStructureWithPieceAt(p.blockPosition(), StructureTags.VILLAGE);
        if (!start.isValid()) return;
        Teachers saved = of(l);
        long key = start.getChunkPos().toLong();
        garrison(l, p, start, saved, key);
        if (!tidy && saved.villages.containsKey(key)) return;                      // settled: only looked over every ten seconds
        Style style = taught(l, start.getChunkPos());
        BoundingBox all = start.getBoundingBox();
        List<BreathTeacher> here = l.getEntitiesOfClass(BreathTeacher.class, new net.minecraft.world.phys.AABB(all.minX(), all.minY() - 8, all.minZ(), all.maxX(), all.maxY() + 24, all.maxZ()), t -> !t.hasCustomName() && !t.away());
        if (here.size() > 1) {                                                     // one is enough: the one who teaches this village's breathing stays
            BreathTeacher stays = here.stream().filter(t -> t.style() == style).findFirst().orElse(here.getFirst());
            for (BreathTeacher t : here) if (t != stays) t.discard();
        }
        if (tidy && saved.villages.containsKey(key) && !here.isEmpty() && !saved.yards.contains(key)) furnish(l, start, saved, key);
        if (saved.villages.containsKey(key)) {
            // he has gone off with somebody: another of his school looks after the dojo until he is back
            if (tidy && here.isEmpty() && !style.id().equals(Reg.data(p).companion)) stand(l, start, style);
            return;
        }
        if (!here.isEmpty()) {
            saved.villages.put(key, (byte) here.getFirst().style().ordinal());
            saved.setDirty();
            return;
        }
        for (var piece : start.getPieces()) {
            if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece e) || !e.getElement().toString().contains("/dojo")) continue;
            BoundingBox yard = e.getBoundingBox();
            BlockPos mid = yard.getCenter();
            if (!l.isLoaded(mid)) return;                                       // not reached yet: look again when the dojo is near
            if (inYard(l, yard, style) != null) {
                saved.villages.put(key, (byte) style.ordinal());
                saved.setDirty();
            }
            return;
        }
        BoundingBox b = start.getBoundingBox();
        BlockPos center = l.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), p.blockPosition(), 64, PoiManager.Occupancy.ANY).orElse(p.blockPosition());
        if (!b.isInside(new BlockPos(center.getX(), b.getCenter().getY(), center.getZ()))) center = p.blockPosition();
        if (place(l, center, style) != null) {
            saved.villages.put(key, (byte) style.ordinal());
            saved.setDirty();
        }
    }

    /** Three to five to a village, always the same number for the same one. They come once; when one falls, another walks in a day later. One a second at most. */
    private static void garrison(ServerLevel l, ServerPlayer p, StructureStart start, Teachers saved, long key) {
        int want = 3 + roll(l.getSeed() + 7, key, 3), have = saved.corps.get(key);
        if (have >= want || l.getGameTime() < saved.relief.get(key)) return;
        BoundingBox b = start.getBoundingBox();
        BlockPos c = b.getCenter();
        for (int i = 0; i < 24; i++) {
            // on the streets first, then anywhere under the sky that is not somebody's roof
            BoundingBox q = b;
            if (i < 16) {
                var all = start.getPieces();
                var piece = all.get(l.random.nextInt(all.size()));
                if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece e) || !e.getElement().toString().contains("street")) continue;
                q = e.getBoundingBox();
            }
            int x = q.minX() + l.random.nextInt(Math.max(1, q.getXSpan())), z = q.minZ() + l.random.nextInt(Math.max(1, q.getZSpan()));
            if (p.distanceToSqr(x, p.getY(), z) < 10 * 10 || p.distanceToSqr(x, p.getY(), z) > 90 * 90 || !l.hasChunksAt(x - 2, z - 2, x + 2, z + 2)) continue;
            BlockPos at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!l.getFluidState(at.below()).isEmpty() || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP) || !l.canSeeSky(at) || i >= 16 && Math.abs(at.getY() - l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 3, z)) > 1) continue;
            var w = Reg.SWORDSMAN.get().create(l);
            if (w == null) return;
            // most of them train with the village's teacher; the first is the one the others listen to
            w.as(l.random.nextInt(3) > 0 ? taught(l, start.getChunkPos()) : Style.breathings()[l.random.nextInt(6)], have == 0 ? com.messickmedia.slayercraft.entity.Swordsman.Tier.SENIOR : com.messickmedia.slayercraft.entity.Swordsman.Tier.CORPS);
            w.moveTo(x + .5, at.getY(), z + .5, l.random.nextFloat() * 360, 0);
            if (!l.noCollision(w)) continue;
            w.village = key;
            w.restrictTo(new BlockPos(c.getX(), at.getY(), c.getZ()), Math.max(18, Math.min(52, Math.max(b.getXSpan(), b.getZSpan()) / 2)));
            if (!l.addFreshEntity(w)) return;
            saved.corps.put(key, have + 1);
            saved.setDirty();
            return;
        }
    }

    /** One of a village's own is dead. */
    public static void lost(ServerLevel l, long key) {
        Teachers saved = of(l);
        saved.corps.put(key, Math.max(0, saved.corps.get(key) - 1));
        saved.relief.put(key, l.getGameTime() + 24000);
        saved.setDirty();
    }

    /** A stone to cut and two mats to sit on, in the yard of the dojo; once for each, so what is taken away stays away. */
    private static void furnish(ServerLevel l, StructureStart start, Teachers saved, long key) {
        for (var piece : start.getPieces()) {
            if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece e) || !e.getElement().toString().contains("/dojo")) continue;
            BoundingBox b = e.getBoundingBox();
            if (!l.hasChunksAt(b.minX() - 4, b.minZ() - 4, b.maxX() + 4, b.maxZ() + 4)) return;
            saved.yards.add(key);
            saved.setDirty();
            int y = b.minY() + 1;
            boolean stone = false;
            for (int i = 0; i < 400 && !stone; i++) {
                int x = b.minX() + 3 + l.random.nextInt(Math.max(1, b.getXSpan() - 6)), z = b.minZ() + 3 + l.random.nextInt(Math.max(1, b.getZSpan() - 6));
                boolean flat = true;
                for (int q = 0; q < 25 && flat; q++) flat = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x - 2 + q % 5, z - 2 + q / 5) == y;
                if (!flat) continue;
                var rock = Reg.BOULDER.get().create(l);
                if (rock == null) return;
                rock.rooted = true;
                rock.moveTo(x + .5, y, z + .5, l.random.nextInt(4) * 90, 0);
                if (!l.noCollision(rock) || !l.getEntitiesOfClass(BreathTeacher.class, rock.getBoundingBox().inflate(.5)).isEmpty()) continue;
                stone = l.addFreshEntity(rock);
            }
            for (int i = 0, n = 0; i < 300 && n < 2; i++) {
                BlockPos at = new BlockPos(b.minX() + 2 + l.random.nextInt(Math.max(1, b.getXSpan() - 4)), y, b.minZ() + 2 + l.random.nextInt(Math.max(1, b.getZSpan() - 4)));
                if (l.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) != y || !l.getBlockState(at).isAir() || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP)
                        || !l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(at).inflate(1.2)).isEmpty()) continue;
                l.setBlockAndUpdate(at, Reg.MAT.get().defaultBlockState());
                n++;
            }
            return;
        }
    }

    private static void stand(ServerLevel l, StructureStart start, Style style) {
        for (var piece : start.getPieces()) {
            if (!(piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece e) || !e.getElement().toString().contains("/dojo")) continue;
            // only when all of the yard is here to be looked at: he may simply not be loaded
            BoundingBox b = e.getBoundingBox();
            if (l.hasChunksAt(b.minX() - 16, b.minZ() - 16, b.maxX() + 16, b.maxZ() + 16) && l.areEntitiesLoaded(new ChunkPos(b.getCenter()).toLong())) inYard(l, b, style);
            return;
        }
    }

    /** The open ground inside the dojo's walls: the surface there is the plot's own ground layer, everywhere else is roof, tree or lantern. */
    private static BreathTeacher inYard(ServerLevel l, BoundingBox b, Style style) {
        for (int i = 0; i < 200; i++) {
            int x = b.minX() + 2 + l.random.nextInt(b.getXSpan() - 4), z = b.minZ() + 2 + l.random.nextInt(b.getZSpan() - 4), y = b.minY() + 1;
            if (l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) != y) continue;
            BreathTeacher t = Reg.TEACHER.get().create(l);
            if (t == null) return null;
            t.style(style);
            t.moveTo(x + 0.5, y, z + 0.5, l.random.nextFloat() * 360, 0);
            if (!l.noCollision(t)) continue;
            t.restrictTo(new BlockPos(x, y, z), 8);
            l.addFreshEntity(t);
            return t;
        }
        return null;
    }

    public static BreathTeacher place(ServerLevel l, BlockPos center, Style style) {
        for (int i = 0; i < 40; i++) {
            int r = 3 + i / 8;
            int x = center.getX() + l.random.nextInt(r * 2 + 1) - r, z = center.getZ() + l.random.nextInt(r * 2 + 1) - r;
            if (!l.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(at.getY() - center.getY()) > 5 || !l.getFluidState(at.below()).isEmpty() || !l.getBlockState(at.below()).isSolidRender(l, at.below())) continue;
            BreathTeacher t = Reg.TEACHER.get().create(l);
            if (t == null) return null;
            t.style(style);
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
        find(p, null, at -> {
            if (d.stage != Stage.SEEK) return;
            d.goal = at;
            d.dirty = true;
            p.sendSystemMessage(Component.translatable(at == null ? "message.slayercraft.no_village" : "message.slayercraft.village",
                    at == null ? 0 : away(p, at), at == null ? "" : taught(p.serverLevel(), new ChunkPos(at)).title()).withStyle(ChatFormatting.AQUA));
        });
    }

    private static int away(ServerPlayer p, BlockPos at) { return (int) Math.sqrt(at.distSqr(new BlockPos(p.getBlockX(), at.getY(), p.getBlockZ()))); }

    // ---------------------------------------------------------------- "Where is another teacher?"
    /** Looks outward, ring by ring, for a village that teaches this. One look a tick: each can take the game a while in country nobody has been to. */
    private static final class Search {
        final ServerPlayer p;
        final Style want;
        final java.util.function.Consumer<BlockPos> then;
        BlockPos best;
        int ring, i;

        Search(ServerPlayer p, Style want, java.util.function.Consumer<BlockPos> then) { this.p = p; this.want = want; this.then = then; }

        /** True when it is over. */
        boolean step() {
            int n = Math.max(1, ring * 6);                       // as close together far out as near by, or a village is passed over
            double a = Math.PI * 2 * i / n + ring;
            BlockPos from = p.blockPosition().offset((int) (Math.cos(a) * ring * 560), 0, (int) (Math.sin(a) * ring * 560));
            BlockPos at = p.serverLevel().findNearestMapStructure(StructureTags.VILLAGE, from, 2, false);        // near by only: the next look covers the rest
            if (at != null && (want == null || taught(p.serverLevel(), new ChunkPos(at)) == want) && (best == null || at.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) best = at;
            if (++i < n) return false;
            i = 0;
            return best != null || ++ring > 8;
        }
    }

    private static final java.util.ArrayDeque<Search> SEARCHES = new java.util.ArrayDeque<>();

    private static int pace;

    static void tick() {
        Search s = SEARCHES.peek();
        if (s == null || ++pace % 2 != 0) return;
        if (s.p.hasDisconnected() || s.p.level().dimension() != Level.OVERWORLD) SEARCHES.poll();
        else if (s.step()) {
            SEARCHES.poll();
            s.then.accept(s.best);
        }
    }

    static void clear() { SEARCHES.clear(); }

    /** Finds the nearest village that teaches this, over the next second or two, and says where, or null. */
    public static void find(ServerPlayer p, Style want, java.util.function.Consumer<BlockPos> then) {
        if (p.level().dimension() != Level.OVERWORLD) return;
        for (Search s : SEARCHES) if (s.p == p && s.want == want) return;
        SEARCHES.add(new Search(p, want, then));
    }

    /** The same at once, for the test client. */
    public static BlockPos nearest(ServerPlayer p, Style want) {
        Search s = new Search(p, want, b -> { });
        while (!s.step()) { }
        return s.best;
    }

    public static void pointTo(ServerPlayer p, Style want) {
        find(p, want, best -> {
            SlayerData d = Reg.data(p);
            d.goal = best;
            d.goalStyle = want;
            d.dirty = true;
            p.sendSystemMessage(Component.translatable(best == null ? "message.slayercraft.no_teacher" : "message.slayercraft.village", best == null ? want.title() : away(p, best), want.title()).withStyle(ChatFormatting.AQUA));
        });
    }

    private Teachers() {}
}
