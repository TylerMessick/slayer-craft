package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.world.Squads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Slayers do not hurt each other. The one exception is a duel, agreed to by both, in front of a teacher: nobody dies in it, and whatever it cost in health is given back,
 * when it is decided, or once half a minute has gone by without a hit.
 */
public final class Duels {
    /** How near a teacher counts as being at his dojo; how far a duel may drift from where it began. */
    public static final double DOJO = 28, RING = 48;
    private static final int COUNT = 60, QUIET = 600, ASK = 600;
    /** A form is made for demons. Against another slayer only this much of it lands. */
    private static final float SOFT = 0.35f;

    private static final class Bout {
        ServerPlayer a, b;
        float hadA, hadB;
        long start, hitA, hitB;
        Vec3 at;
        ResourceKey<Level> where;

        ServerPlayer other(Player p) { return p.getUUID().equals(a.getUUID()) ? b : a; }
        ServerPlayer[] both() { return new ServerPlayer[]{a, b}; }
    }

    private record Asked(UUID by, long until) {}

    private static final Map<UUID, Bout> BOUTS = new HashMap<>();
    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    // ---------------------------------------------------------------- questions others ask
    /** May this one hurt that one? On the client this is only known for its own player. */
    public static boolean may(Player by, Player t) {
        if (Kin.demon(by) != Kin.demon(t)) return by.level().isClientSide || by.canHarmPlayer(t);                  // that is not a quarrel between friends
        if (by.level().isClientSide) return Net.client != null && t.getUUID().equals(Net.client.foe());
        if (by.level().getGameRules().getBoolean(Reg.FRIENDLY_FIRE)) return by.canHarmPlayer(t);
        Bout b = BOUTS.get(by.getUUID());
        return b != null && b.other(by).getUUID().equals(t.getUUID()) && by.level().getGameTime() >= b.start;
    }

    public static boolean in(Player p) { return BOUTS.containsKey(p.getUUID()); }

    /** The other one, from the moment the duel is agreed. */
    public static UUID foe(Player p) { return in(p) ? BOUTS.get(p.getUUID()).other(p).getUUID() : null; }

    /** Who has asked him, or null. */
    public static UUID asked(ServerPlayer p) {
        Asked a = ASKED.get(p.getUUID());
        if (a == null) return null;
        if (p.server.getTickCount() < a.until && p.server.getPlayerList().getPlayer(a.by) != null) return a.by;
        ASKED.remove(p.getUUID());
        return null;
    }

    public static boolean dojo(ServerPlayer p) { return !p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(DOJO, 12, DOJO), t -> !t.away()).isEmpty(); }

    // ---------------------------------------------------------------- agreeing to one
    public static void ask(ServerPlayer p, ServerPlayer q) {
        if (q == null || p == q || in(p)) return;
        String no = in(q) ? "busy" : p.level() != q.level() || p.distanceTo(q) > DOJO ? "far" : !dojo(p) || !dojo(q) ? "dojo" : !fit(p) || !fit(q) ? "not_now" : !p.server.isPvpAllowed() ? "pvp" : null;
        if (no != null) {
            p.displayClientMessage(Component.translatable("duel.slayercraft.no." + no, q.getDisplayName()).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (q.getUUID().equals(asked(p))) {
            begin(q, p);
            return;
        }
        ASKED.put(q.getUUID(), new Asked(p.getUUID(), p.server.getTickCount() + ASK));
        p.displayClientMessage(Component.translatable("duel.slayercraft.sent", q.getDisplayName()), true);
        q.displayClientMessage(Component.translatable("duel.slayercraft.asked", p.getDisplayName()), true);
        q.playNotifySound(Reg.DUEL_DRUM.get(), SoundSource.PLAYERS, .8f, 1.2f);
        Squads.tell(q);
    }

    private static boolean fit(ServerPlayer p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    public static void refuse(ServerPlayer p) {
        UUID by = asked(p);
        ASKED.remove(p.getUUID());
        if (by != null && p.server.getPlayerList().getPlayer(by) instanceof ServerPlayer q) q.displayClientMessage(Component.translatable("duel.slayercraft.refused", p.getDisplayName()), true);
        Squads.tell(p);
    }

    private static void begin(ServerPlayer a, ServerPlayer b) {
        ASKED.remove(a.getUUID());
        ASKED.remove(b.getUUID());
        Bout d = new Bout();
        d.a = a;
        d.b = b;
        d.hadA = a.getHealth();
        d.hadB = b.getHealth();
        d.start = d.hitA = d.hitB = a.level().getGameTime() + COUNT;
        d.at = a.position().add(b.position()).scale(.5);
        d.where = a.level().dimension();
        BOUTS.put(a.getUUID(), d);
        BOUTS.put(b.getUUID(), d);
        for (ServerPlayer p : d.both()) {
            Reg.data(p).breath = Reg.data(p).maxBreath();
            Reg.data(p).dirty = true;
            Squads.tell(p);
        }
    }

    // ---------------------------------------------------------------- while it lasts
    static void tick(MinecraftServer s) {
        if (BOUTS.isEmpty()) return;
        for (Bout d : new ArrayList<>(new HashSet<>(BOUTS.values()))) {
            long now = d.a.level().getGameTime(), left = d.start - now;
            if (left >= 0 && left % 20 == 0) for (ServerPlayer p : d.both()) {
                title(p, left == 0 ? Component.translatable("duel.slayercraft.go") : Component.literal(String.valueOf(left / 20)), Component.translatable("duel.slayercraft.against", d.other(p).getDisplayName()), left == 0 ? 0xFFE27A : 0xF2F2EA, 0, 18, 4);
                p.playNotifySound(Reg.DUEL_DRUM.get(), SoundSource.PLAYERS, 1f, left == 0 ? .8f : 1.1f);
            }
            for (ServerPlayer p : d.both()) if (BOUTS.get(p.getUUID()) == d && (!p.isAlive() || p.level().dimension() != d.where || p.position().distanceTo(d.at) > RING)) end(d, p, "left");
            if (BOUTS.get(d.a.getUUID()) != d || left > 0) continue;
            // untouched for half a minute: what he has lost comes back
            if (now - d.hitA == QUIET) mend(d.a, d.hadA);
            if (now - d.hitB == QUIET) mend(d.b, d.hadB);
            if (now - d.hitA >= QUIET && now - d.hitB >= QUIET) end(d, null, "draw");
        }
    }

    private static void mend(ServerPlayer p, float had) {
        if (p.getHealth() >= had) return;
        p.setHealth(Math.min(had, p.getMaxHealth()));
        p.displayClientMessage(Component.translatable("duel.slayercraft.mended"), true);
    }

    /** One beat of a form on another slayer. */
    static void formLands(ServerPlayer p, ServerPlayer q, Form f, float dmg) {
        if (!may(p, q)) return;
        q.invulnerableTime = 0;
        if (!q.hurt(Reg.damage(p.level(), Reg.NICHIRIN, p), dmg) || !in(q)) return;
        // each breathing keeps a little of what it does
        if (f.style == Style.FLAME) q.igniteForTicks(30);
        else if (f.style == Style.INSECT) q.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 0, false, true));
        else if (f.style == Style.SERPENT) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, true));
    }

    static boolean forbidden(ServerPlayer hurt, ServerPlayer by) { return by != hurt && !may(by, hurt); }

    static float soften(float amount, boolean form) { return form ? amount * SOFT : amount; }

    /** What would have killed him ends it instead. Returns the damage that is really done. */
    static float hit(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float amount) {
        Bout d = BOUTS.get(p.getUUID());
        if (d == null || amount <= 0) return amount;
        long now = p.level().getGameTime();
        if (src.getEntity() == d.other(p)) {
            if (p == d.a) d.hitA = now;
            else d.hitB = now;
        }
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || amount < p.getHealth()) return amount;
        end(d, p, "won");
        return 0;
    }

    // ---------------------------------------------------------------- and when it is over
    private static void end(Bout d, ServerPlayer lost, String how) {
        BOUTS.remove(d.a.getUUID());
        BOUTS.remove(d.b.getUUID());
        for (ServerPlayer p : d.both()) {
            if (p.isAlive()) p.setHealth(Math.min(p.getMaxHealth(), Math.max(p.getHealth(), p == d.a ? d.hadA : d.hadB)));
            p.clearFire();
            p.removeEffect(MobEffects.POISON);
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (p.hasDisconnected()) continue;
            title(p, Component.translatable("duel.slayercraft." + (lost == null ? "draw" : p == lost ? "lost" : "won")), Component.translatable("duel.slayercraft.mended"), lost == null ? 0xD8DCE4 : p == lost ? 0xB9B4A8 : 0xFFE27A, 4, 46, 14);
            p.playNotifySound(Reg.DUEL_END.get(), SoundSource.PLAYERS, 1f, p == lost ? .85f : 1f);
            Squads.tell(p);
        }
        if (lost != null) for (ServerPlayer o : lost.server.getPlayerList().getPlayers()) if (o.level().dimension() == d.where && o.position().distanceTo(d.at) < 64)
            o.sendSystemMessage(Component.translatable("duel.slayercraft.word." + how, d.other(lost).getDisplayName(), lost.getDisplayName()).withStyle(ChatFormatting.GRAY));
    }

    static void left(ServerPlayer p) {
        Bout d = BOUTS.get(p.getUUID());
        if (d != null) end(d, p, "left");
        ASKED.remove(p.getUUID());
    }

    static void clear() {
        BOUTS.clear();
        ASKED.clear();
    }

    private static void title(ServerPlayer p, Component t, Component sub, int color, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub.copy().withStyle(ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(t.copy().withColor(color)));
    }

    private Duels() {}
}
