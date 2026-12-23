package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Rank;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.DemonKind;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Merit, the ranks it buys, and what a slayer's lungs learn from a long fight. */
public final class Ranks {
    public static final int DEMON = 1, HARD_DEMON = 2, HUNT = 6, SIX = 25, SIX_AGAIN = 10, MOON = 15, FORM = 3, STYLE = 10;
    private static final ResourceLocation HEARTS = SlayerCraft.id("rank_hearts");

    static int worth(DemonKind k) { return k == DemonKind.BRUTE || k == DemonKind.STALKER || k == DemonKind.HOWLER ? HARD_DEMON : DEMON; }

    public static void merit(ServerPlayer p, int n) { merit(p, n, 40); }

    /** delay: when the title may come, so it never covers another one. */
    public static void merit(ServerPlayer p, int n, int delay) {
        SlayerData d = Reg.data(p);
        if (!d.slayer() || d.demon()) return;
        d.merit += n;
        d.dirty = true;
        check(p, delay);
    }

    /** Raises him if he has earned it. Called whenever something that counts has changed. */
    public static void check(ServerPlayer p, int delay) {
        SlayerData d = Reg.data(p);
        if (d.demon()) return;
        Rank r = Rank.of(d);
        if (r.ordinal() <= d.rank) return;
        boolean silent = d.rank < 0;                      // someone from before there were ranks: his deeds are counted, not announced one by one
        d.rank = r.ordinal();
        d.dirty = true;
        body(p, d);
        if (silent && r == Rank.MIZUNOTO) return;
        Timeline.in(delay, () -> {
            if (p.hasDisconnected() || d.rank != r.ordinal()) return;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 18));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.slayercraft.rank" + (r == Rank.HASHIRA ? ".hashira" : r == Rank.KINOTO ? ".swing" : ".heart"), d.style.title()).withStyle(net.minecraft.ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(r.sign + "  ").append(r.title()).withColor(r.color())));
            p.level().playSound(null, p.blockPosition(), Reg.RANK_UP.get(), SoundSource.PLAYERS, 1f, 1f);
            p.heal(p.getMaxHealth());
            if (r == Rank.HASHIRA) Net.markFx(p);
            if (r == Rank.HASHIRA) p.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.slayercraft.hashira", p.getDisplayName(), d.style.title()).withColor(r.color()), false);
        });
    }

    /** Hearts that come with the rank. Kept as one saved modifier, so a full bar is still full after logging in. */
    static void body(ServerPlayer p, SlayerData d) {
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        double want = d.slayer() ? d.hearts() * 2 : 0;
        AttributeModifier has = health.getModifier(HEARTS);
        if ((has == null ? 0 : has.amount()) == want) return;
        if (has != null) health.removeModifier(HEARTS);
        if (want > 0) health.addPermanentModifier(new AttributeModifier(HEARTS, want, AttributeModifier.Operation.ADD_VALUE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    // ---------------------------------------------------------------- Total Concentration
    /** Ticks for the breath to settle into a fight, and to lose it again. */
    private static final float SETTLE = 1f / 500, LOSE = 1f / 160;
    private static final float REGEN = 0.42f, CALM = 1.1f;

    /**
     * Breath, every tick. In a fight it comes back slowly at first; the longer the fight goes on without a pause the faster it comes,
     * and the more of a slayer's life has been spent fighting, the higher that climbs. At the last level it is no slower than resting, and does not stop even in the middle of a form.
     */
    static void breathe(ServerPlayer p, SlayerData d, long now) {
        boolean calm = now - d.lastCombat > 100;
        int level = d.focus();
        if (!calm && d.breathes()) {
            d.fought++;
            if (d.focus() > level) deeper(p, d);
            d.flow = Math.min(1, d.flow + SETTLE * (1 + level * .2f));
        } else d.flow = Math.max(0, d.flow - LOSE);
        if (now % 10 == 0 && (d.flow > 0 || d.shownFlow != d.flow)) { d.shownFlow = d.flow; d.dirty = true; }
        if (d.breath >= d.maxBreath()) return;
        boolean busy = now < d.busyUntil;
        if (busy && level < 3) return;
        d.breath = Math.min(d.maxBreath(), d.breath + regen(level, d.flow, calm) * (busy ? .5f : 1));
        if (now % 5 == 0) d.dirty = true;
    }

    /** Breath per tick. */
    public static float regen(int level, float flow, boolean calm) {
        float fight = REGEN * (1 + .12f * level) * (1 + flow * (.25f + .11f * level));
        return calm ? Math.max(fight, CALM * (1 + .06f * level)) : fight;
    }

    private static void deeper(ServerPlayer p, SlayerData d) {
        int n = d.focus();
        d.dirty = true;
        d.breath = d.maxBreath();
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.slayercraft.focus." + n).withStyle(net.minecraft.ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("focus.slayercraft").withColor(d.style.light)));
        p.level().playSound(null, p.blockPosition(), Reg.BREATH.get(), SoundSource.PLAYERS, 1.2f, .7f);
        p.playNotifySound(Reg.LEARN.get(), SoundSource.PLAYERS, .7f, .9f);
    }

    private Ranks() {}
}
