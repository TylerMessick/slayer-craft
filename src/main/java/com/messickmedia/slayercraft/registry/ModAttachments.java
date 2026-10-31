package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SlayerCraft.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SlayerData>> SLAYER =
            ATTACHMENTS.register("slayer", () -> AttachmentType.serializable(() -> new SlayerData()).copyOnDeath().build());

    public static SlayerData get(Player p) {
        return p.getData(SLAYER);
    }

    private ModAttachments() {}
}
