package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.breath.WaterForm;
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

/** Moves a player along: katana, first demon, teacher, five forms. */
public final class Path {

    public static void katanaMade(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (d.stage != Stage.FORGE) return;
        d.stage = Stage.HUNT;
        d.dirty = true;
        title(p, "title.slayercraft.katana", "title.slayercraft.katana.sub", 0xE8E4DA);
    }

    public static void demonSlain(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        d.kills++;
        d.practice(WaterForm.Task.SLAY, 1);
        d.dirty = true;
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
    public static WaterForm learn(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (!d.lessonDone()) return null;
        WaterForm f = d.lesson();
        d.forms++;
        d.progress = 0;
        d.selected = f.ordinal();
        d.breath = SlayerData.MAX_BREATH;
        if (d.forms >= WaterForm.values().length) d.stage = Stage.MASTER;
        d.dirty = true;
        if (d.forms == 1) dyeKatanas(p);
        Timeline.in(f.length + 6, () -> {
            if (p.hasDisconnected()) return;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
            p.connection.send(new ClientboundSetSubtitleTextPacket(f.title()));
            p.connection.send(new ClientboundSetTitleTextPacket(f.ordinalName().withColor(0x8CC8F5)));
            p.level().playSound(null, p.blockPosition(), Reg.LEARN.get(), SoundSource.PLAYERS, 1f, 1f);
            Net.learnFx(p);
        });
        return f;
    }

    /** The wrap takes the color of the breath the first time a form is learned. */
    private static void dyeKatanas(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (NichirinKatana.is(s)) s.set(Reg.BLADE.get(), new BladeSpec(BladeSpec.WATER_BLUE, NichirinKatana.spec(s).quality()));
        }
    }

    static void title(ServerPlayer p, String title, String sub, int color) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(sub).withStyle(ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(title).withColor(color)));
    }

    private Path() {}
}
