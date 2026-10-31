package com.messickmedia.slayercraft;

import com.messickmedia.slayercraft.event.ServerEvents;
import com.messickmedia.slayercraft.net.Net;
import com.messickmedia.slayercraft.registry.*;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(SlayerCraft.MODID)
public class SlayerCraft {
    public static final String MODID = "slayercraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public SlayerCraft(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModTabs.TABS.register(modBus);

        modBus.addListener(ModEntities::attributes);
        modBus.addListener(ModEntities::spawnPlacements);
        modBus.addListener(Net::register);

        ServerEvents.register(NeoForge.EVENT_BUS);
    }
}
