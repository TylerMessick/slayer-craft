package com.messickmedia.slayercraft.world;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.combat.Duels;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Slayers who travel together. Kept with the world, so a squad is still one tomorrow. Everyone in it knows where the others are. */
public final class Squads extends SavedData {
    public static final int MOST = 8;
    public static final int INVITE = 0, JOIN = 1, REFUSE = 2, LEAVE = 3, DUEL = 4, NO_DUEL = 5;
    private static final int ASK = 1200;

    /** Members in the order they came, with the name each had when last seen. */
    private final List<Map<UUID, String>> squads = new ArrayList<>();

    private record Asked(UUID by, long until) {}

    private static final Map<UUID, Asked> ASKED = new HashMap<>();
    /** What everyone was last told, so nothing is said twice. */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();

    private static Squads of(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Squads::new, (t, r) -> {
            Squads q = new Squads();
            for (Tag g : t.getList("squads", Tag.TAG_LIST)) {
                Map<UUID, String> m = new LinkedHashMap<>();
                for (Tag e : (ListTag) g) m.put(((CompoundTag) e).getUUID("id"), ((CompoundTag) e).getString("name"));
                if (m.size() > 1) q.squads.add(m);
            }
            return q;
        }), SlayerCraft.ID + "_squads");
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        ListTag all = new ListTag();
        for (Map<UUID, String> m : squads) {
            ListTag g = new ListTag();
            m.forEach((id, name) -> {
                CompoundTag e = new CompoundTag();
                e.putUUID("id", id);
                e.putString("name", name);
                g.add(e);
            });
            all.add(g);
        }
        t.put("squads", all);
        return t;
    }

    private Map<UUID, String> with(UUID id) {
        for (Map<UUID, String> m : squads) if (m.containsKey(id)) return m;
        return null;
    }

    public static boolean together(ServerPlayer a, ServerPlayer b) {
        Map<UUID, String> m = of(a.server).with(a.getUUID());
        return m != null && m.containsKey(b.getUUID());
    }

    // ---------------------------------------------------------------- what a player asks for
    public static void act(ServerPlayer p, int what, UUID who) {
        ServerPlayer q = p.server.getPlayerList().getPlayer(who);
        switch (what) {
            case INVITE -> invite(p, q);
            case JOIN -> join(p);
            case REFUSE -> {
                ASKED.remove(p.getUUID());
                tell(p);
            }
            case LEAVE -> leave(p);
            case DUEL -> Duels.ask(p, q);
            case NO_DUEL -> Duels.refuse(p);
            default -> { }
        }
    }

    private static UUID asked(ServerPlayer p) {
        Asked a = ASKED.get(p.getUUID());
        if (a == null) return null;
        if (p.server.getTickCount() < a.until && p.server.getPlayerList().getPlayer(a.by) != null) return a.by;
        ASKED.remove(p.getUUID());
        return null;
    }

    private static void invite(ServerPlayer p, ServerPlayer q) {
        if (q == null || q == p) return;
        Map<UUID, String> mine = of(p.server).with(p.getUUID());
        if (mine != null && (mine.containsKey(q.getUUID()) || mine.size() >= MOST)) return;
        if (q.getUUID().equals(asked(p))) {                                        // both had the same thought
            join(p);
            return;
        }
        ASKED.put(q.getUUID(), new Asked(p.getUUID(), p.server.getTickCount() + ASK));
        p.displayClientMessage(Component.translatable("squad.slayercraft.sent", q.getDisplayName()), true);
        q.displayClientMessage(Component.translatable("squad.slayercraft.asked", p.getDisplayName()), true);
        q.playNotifySound(Reg.SQUAD_JOIN.get(), SoundSource.PLAYERS, .7f, 1.2f);
        tell(q);
    }

    private static void join(ServerPlayer p) {
        UUID by = asked(p);
        ASKED.remove(p.getUUID());
        if (by == null) return;
        ServerPlayer q = p.server.getPlayerList().getPlayer(by);
        Squads all = of(p.server);
        Map<UUID, String> m = all.with(by), old = all.with(p.getUUID());
        if (m != null && (m == old || m.size() >= MOST)) return;
        if (old != null) leave(p);                                                // one squad at a time
        if (m == null) {
            m = new LinkedHashMap<>();
            m.put(by, q.getGameProfile().getName());
            all.squads.add(m);
        }
        m.put(p.getUUID(), p.getGameProfile().getName());
        all.setDirty();
        for (UUID id : m.keySet()) if (p.server.getPlayerList().getPlayer(id) instanceof ServerPlayer o) {
            o.displayClientMessage(Component.translatable("squad.slayercraft.joined", p.getDisplayName()), true);
            o.playNotifySound(Reg.SQUAD_JOIN.get(), SoundSource.PLAYERS, .9f, 1f);
            tell(o);
        }
    }

    private static void leave(ServerPlayer p) {
        Squads all = of(p.server);
        Map<UUID, String> m = all.with(p.getUUID());
        if (m == null) return;
        m.remove(p.getUUID());
        if (m.size() < 2) all.squads.remove(m);
        all.setDirty();
        for (UUID id : m.keySet()) if (p.server.getPlayerList().getPlayer(id) instanceof ServerPlayer o) {
            o.displayClientMessage(Component.translatable("squad.slayercraft.left", p.getDisplayName()), true);
            tell(o);
        }
        tell(p);
    }

    // ---------------------------------------------------------------- what everyone is told, twice a second
    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 10 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) tell(p);
    }

    public static void tell(ServerPlayer p) {
        if (p.hasDisconnected()) return;
        CompoundTag t = new CompoundTag();
        Squads all = of(p.server);
        Map<UUID, String> m = all.with(p.getUUID());
        ListTag mates = new ListTag();
        if (m != null) for (var e : m.entrySet()) {
            if (e.getKey().equals(p.getUUID())) continue;
            CompoundTag c = new CompoundTag();
            c.putUUID("id", e.getKey());
            ServerPlayer o = p.server.getPlayerList().getPlayer(e.getKey());
            c.putString("name", o != null ? o.getGameProfile().getName() : e.getValue());
            if (o != null) {
                c.putFloat("x", Math.round(o.getX() * 4) / 4f);
                c.putFloat("y", Math.round(o.getY() * 4) / 4f);
                c.putFloat("z", Math.round(o.getZ() * 4) / 4f);
                c.putString("dim", o.level().dimension().location().toString());
                c.putFloat("hp", o.getHealth() / o.getMaxHealth());
                c.putInt("rank", Reg.data(o).slayer() ? Reg.data(o).rank().ordinal() : -1);
                c.putInt("style", Reg.data(o).breathes() ? Reg.data(o).style.ordinal() : -1);
            }
            mates.add(c);
        }
        if (!mates.isEmpty()) t.put("mates", mates);
        UUID in = asked(p), duel = Duels.asked(p), foe = Duels.foe(p);
        if (in != null) t.putUUID("invite", in);
        if (duel != null) t.putUUID("duel", duel);
        if (foe != null) t.putUUID("foe", foe);
        if (p.server.getPlayerCount() > 1 && dojo(p)) t.putBoolean("dojo", true);
        int hash = t.hashCode();
        Integer was = TOLD.put(p.getUUID(), hash);
        if (was == null ? !t.isEmpty() : was != hash) Net.band(p, t);
    }

    private static boolean dojo(ServerPlayer p) {
        var d = Reg.data(p);
        if (p.tickCount - d.dojoAt >= 40 || p.tickCount < d.dojoAt) {
            d.dojoAt = p.tickCount;
            d.dojo = Duels.dojo(p);
        }
        return d.dojo;
    }

    static void left(ServerPlayer p) {
        TOLD.remove(p.getUUID());
        ASKED.remove(p.getUUID());
    }

    static void clear() {
        TOLD.clear();
        ASKED.clear();
    }

    private Squads() {}
}
