package com.messickmedia.slayercraft;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.combat.CombatEvents;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.world.WorldEvents;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(SlayerCraft.ID)
public final class SlayerCraft {
    public static final String ID = "slayercraft";
    public static final Logger LOG = LogUtils.getLogger();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public SlayerCraft(IEventBus modBus) {
        Reg.init(modBus);
        Net.init(modBus);
        SlayerClips.init(modBus);
        Ef.init(modBus);
        CombatEvents.init(NeoForge.EVENT_BUS);
        WorldEvents.init(NeoForge.EVENT_BUS);
    }
}
