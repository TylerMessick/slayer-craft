package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Blood;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.Swordsman;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The other way to be strong: the king's blood, what it makes of a man, and what it asks for. */
public final class Kin {
    /** Ticks between drinking and being asked what to become. */
    public static final int TURNING = 70;

    public static boolean demon(LivingEntity e) {
        if (!(e instanceof Player p)) return e instanceof StrayDemon;
        return p instanceof ServerPlayer s ? Reg.data(s).demon() : Net.client != null && Net.client.demon(p);
    }

    /** Demons leave each other alone, unless one of them has come for the other's seat. */
    public static boolean leaves(StrayDemon d, LivingEntity t) {
        if (!(t instanceof ServerPlayer p) || !Reg.data(p).demon()) return false;
        Mission m = Reg.data(p).mission;
        return !(d.kind().moon() > 0 && m != null && m.moon == d.kind());
    }

    // ---------------------------------------------------------------- turning
    public static void drink(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (d.demon()) {                                                 // more of the same: it only makes him stronger
            d.blood += 20;
            d.dirty = true;
            Net.turnFx(p, 1);
            Forms.sound(p, Reg.BLOOD_TURN, .7f, 1.3f);
            check(p);
            return;
        }
        if (!d.slayer()) {
            d.stage = Stage.LEARN;
            Ef.grantSkills(p);
        }
        com.messickmedia.slayercraft.world.Missions.drop(p);
        d.companion = "";
        d.goal = null;
        d.nature = SlayerData.UNCHOSEN;
        d.turnedAt = now;
        d.bloodRank = 0;
        d.dirty = true;
        SlayerClips.play(p, "blood_turn");
        Net.turnFx(p, 0);
        Forms.sound(p, Reg.BLOOD_TURN, 1.4f, 1f);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TURNING, 6, true, false, false));
        p.displayClientMessage(Component.translatable("title.slayercraft.turn").withColor(0xE0344C), true);
        Timeline.in(TURNING - 10, () -> { if (!p.hasDisconnected() && p.isAlive()) { Ranks.body(p, d); p.setHealth(p.getMaxHealth()); } });
    }

    /** Which kind of demon. Once, and for good. */
    public static void choose(ServerPlayer p, int nature) {
        SlayerData d = Reg.data(p);
        if (d.nature != SlayerData.UNCHOSEN || nature < SlayerData.DARK || nature > SlayerData.SHADOW) return;
        Style own = null;
        for (Style s : Style.breathings()) if (d.forms(s) > 0 && (own == null || s == d.style)) own = s;
        if (nature == SlayerData.DARK && own == null) return;
        become(p, nature, own);
        Path.title(p, nature == SlayerData.DARK ? "style.slayercraft.dark." + own.id() : "style.slayercraft." + d.style.id(), "title.slayercraft.chosen.sub", nature == SlayerData.DARK ? 0xE0344C : d.style.light);
        Net.turnFx(p, 2);
        Forms.sound(p, Reg.BLOOD_ART, 1.2f, .8f);
        p.sendSystemMessage(Component.translatable("message.slayercraft.demon." + (nature == SlayerData.DARK ? "dark" : "art")).withStyle(ChatFormatting.RED));
    }

    /** Also used by the /slayer command. */
    public static void become(ServerPlayer p, int nature, Style own) {
        SlayerData d = Reg.data(p);
        if (!d.slayer()) { d.stage = Stage.LEARN; Ef.grantSkills(p); }
        d.nature = nature;
        if (d.art() != null) {
            if (d.forms(d.art()) == 0) d.forms(d.art(), 1);
            d.use(d.art());
        } else if (own != null) Path.use(p, own);
        d.goal = null;
        d.breath = d.maxBreath();
        d.dirty = true;
        Ranks.body(p, d);
        p.setHealth(p.getMaxHealth());
        arts(p, d, false);
    }

    /** A human being again. */
    public static void revert(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (!d.demon()) return;
        com.messickmedia.slayercraft.world.Missions.drop(p);
        d.nature = SlayerData.HUMAN;
        for (Style s : Style.breathings()) if (d.style.art() && d.forms(s) > 0) d.use(s);
        if (d.style.art()) d.use(Style.WATER);
        d.dirty = true;
        p.removeEffect(MobEffects.NIGHT_VISION);
        Ranks.body(p, d);
    }

    // ---------------------------------------------------------------- living as one
    static void tick(ServerPlayer p, SlayerData d, long now) {
        if (!d.demon() || !p.isAlive() || p.isSpectator()) return;
        if (now % 10 != 0) return;
        boolean sun = !d.standing().equals(Blood.UPPER_ONE) && !p.getAbilities().invulnerable && p.level().dimension() == Level.OVERWORLD && p.level().isDay() && !p.level().isRainingAt(p.blockPosition())
                && !p.isInWater() && p.level().canSeeSky(BlockPos.containing(p.getX(), p.getEyeY(), p.getZ()));
        d.sunned = sun ? d.sunned + 10 : 0;
        if (d.sunned == 10) p.displayClientMessage(Component.translatable("message.slayercraft.sun").withStyle(ChatFormatting.GOLD), true);
        if (d.sunned >= 30) {
            p.invulnerableTime = 0;
            p.hurt(Reg.damage(p.level(), Reg.SUNLIGHT, null), 1 + p.getMaxHealth() * .055f);
            Net.burnFx(p);
            d.lastHurt = now;
        } else if (p.getHealth() < p.getMaxHealth()) p.heal(now - d.lastHurt > 30 ? 1 + p.getMaxHealth() * .012f : .6f);          // it closes while you look at it
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(6);
        if (now % 100 == 0 && (d.nature != SlayerData.UNCHOSEN || now - d.turnedAt > 40)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, true, false, false));
    }

    // ---------------------------------------------------------------- feeding
    /** A swordsman is dead, and it was him. */
    public static void feed(ServerPlayer p, Swordsman w) {
        SlayerData d = Reg.data(p);
        if (!d.demon()) return;
        d.blood += w.tier().blood;
        d.kills++;
        d.breath = Math.min(d.maxBreath(), d.breath + 25);
        d.dirty = true;
        p.heal(6 + w.tier().blood);
        Net.feedFx(p, w);
        if (d.dark()) take(p, d, w.style());
        check(p);
    }

    /** What his victim's hands knew. One dead swordsman gives up the first form of his breathing; every two after that the next. */
    private static void take(ServerPlayer p, SlayerData d, Style s) {
        if (d.forms(s) >= s.count()) return;
        if (++d.taken[s.ordinal()] < (d.forms(s) == 0 ? 1 : 2)) return;
        d.taken[s.ordinal()] = 0;
        Form f = s.form(d.forms(s));
        d.forms(s, d.forms(s) + 1);
        if (s == d.style) d.choose(f);
        else d.pick(f);
        told(p, f, true, "title.slayercraft.taken");
    }

    private static void arts(ServerPlayer p, SlayerData d, boolean tell) {
        Style a = d.art();
        if (a == null) return;
        int[] need = {0, 10, 30, 60};
        while (d.forms(a) < a.count() && d.blood >= need[d.forms(a)]) {
            Form f = a.form(d.forms(a));
            d.forms(a, d.forms(a) + 1);
            d.choose(f);
            if (tell) told(p, f, false, "form.slayercraft.art");
        }
    }

    private static void told(ServerPlayer p, Form f, boolean dark, String line) {
        Timeline.in(30, () -> {
            if (p.hasDisconnected()) return;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(line).withStyle(ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(f.title(dark).withColor(dark ? 0xE0344C : f.style.light)));
            p.playNotifySound(Reg.BLOOD_ART.get(), SoundSource.PLAYERS, .8f, 1.2f);
        });
    }

    /** Higher, if he has earned it. */
    public static void check(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (!d.demon()) return;
        arts(p, d, true);
        Blood b = d.standing();
        if (b.ordinal() <= d.bloodRank) return;
        d.bloodRank = b.ordinal();
        d.dirty = true;
        Ranks.body(p, d);
        Timeline.in(b.seat() ? 100 : 95, () -> {
            if (p.hasDisconnected() || d.bloodRank != b.ordinal()) return;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 18));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(b == Blood.UPPER_ONE ? "title.slayercraft.blood.sun" : b == Blood.CHOSEN ? "title.slayercraft.blood.chosen" : "title.slayercraft.blood.more").withStyle(ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(b.title().withColor(b.color())));
            p.level().playSound(null, p.blockPosition(), Reg.BLOOD_TURN.get(), SoundSource.PLAYERS, .9f, 1.25f);
            Net.turnFx(p, 1);
            p.setHealth(p.getMaxHealth());
        });
    }

    private Kin() {}
}
