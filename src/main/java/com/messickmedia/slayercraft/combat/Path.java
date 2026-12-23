package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.messickmedia.slayercraft.world.Teachers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Moves a player along: katana, first demon, teacher, forms. */
public final class Path {

    public static void katanaMade(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (d.stage != Stage.FORGE) return;
        d.stage = Stage.HUNT;
        d.dirty = true;
        title(p, "title.slayercraft.katana", "title.slayercraft.katana.sub", 0xE8E4DA);
    }

    public static void demonSlain(ServerPlayer p, com.messickmedia.slayercraft.entity.DemonKind kind) {
        SlayerData d = Reg.data(p);
        d.kills++;
        d.practice(Form.Task.SLAY, 1);
        d.dirty = true;
        Ranks.merit(p, kind == null ? 0 : Ranks.worth(kind));
        if (d.stage == Stage.HUNT || d.stage == Stage.FORGE) {
            d.stage = Stage.SEEK;
            Timeline.in(45, () -> {
                if (p.hasDisconnected()) return;
                title(p, "title.slayercraft.slayer", "title.slayercraft.slayer.sub", 0x9CD2F7);
                p.level().playSound(null, p.blockPosition(), Reg.LEARN.get(), SoundSource.PLAYERS, 0.8f, 0.8f);
                Ef.grantSkills(p);
                p.sendSystemMessage(Component.translatable("message.slayercraft.slayer").withStyle(ChatFormatting.AQUA));
                Teachers.pointToVillage(p);
            });
        }
    }

    /** Returns the form just learned, or null if the lesson is not finished. */
    public static Form learn(ServerPlayer p, Style s, boolean take) {
        SlayerData d = Reg.data(p);
        if (!d.lessonDone(s)) return null;
        Form f = d.lesson(s);
        if (d.stage == Stage.SEEK) d.stage = Stage.LEARN;
        // his breathing changes only if he said so, or if this is his first
        boolean change = take || d.style == s || d.forms() == 0;
        d.forms(s, d.forms(s) + 1);
        if (change) d.choose(f);
        else d.pick(f);
        if (d.forms(s) >= s.count()) com.messickmedia.slayercraft.world.Missions.word(p);
        Ranks.merit(p, Ranks.FORM + (d.forms(s) >= s.count() ? Ranks.STYLE : 0), f.length + 90);
        d.breath = d.maxBreath();
        if (change) dyeKatanas(p, s);
        Timeline.in(f.length + 6, () -> {
            if (p.hasDisconnected()) return;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
            p.connection.send(new ClientboundSetSubtitleTextPacket(f.title()));
            p.connection.send(new ClientboundSetTitleTextPacket(f.ordinalName().withColor(f.style.light)));
            p.level().playSound(null, p.blockPosition(), Reg.LEARN.get(), SoundSource.PLAYERS, 1f, 1f);
            Net.learnFx(p);
        });
        return f;
    }

    /** Take up another breathing; the blade follows. */
    public static void use(ServerPlayer p, Style s) {
        SlayerData d = Reg.data(p);
        if (d.style == s) return;
        d.use(s);
        dyeKatanas(p, s);
        Forms.sound(p, Reg.BREATH, 0.7f, s == Style.MIST ? 0.85f : s == Style.FLAME ? 1.2f : s == Style.THUNDER ? 1.35f : s == Style.INSECT ? 1.5f : s == Style.SERPENT ? .95f : 1.05f);
    }

    /** The wrap takes the color of the breath in use. */
    private static void dyeKatanas(ServerPlayer p, Style s) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack k = p.getInventory().getItem(i);
            if (NichirinKatana.is(k)) k.set(Reg.BLADE.get(), new BladeSpec(s.wrap, NichirinKatana.spec(k).quality()));
        }
    }

    public static void title(ServerPlayer p, String title, String sub, int color) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(sub).withStyle(ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(title).withColor(color)));
    }

    private Path() {}
}
