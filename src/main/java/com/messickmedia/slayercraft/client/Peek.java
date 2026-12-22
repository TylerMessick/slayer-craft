package com.messickmedia.slayercraft.client;

import net.minecraft.client.Minecraft;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Lets the test scene look at drawing state. */
public final class Peek {
    public static float[] sheathMiss() { return Sheath.miss(); }

    public static boolean resheathing() { return Sheath.resheathing(EpicFightCapabilities.getEntityPatch(Minecraft.getInstance().player, LivingEntityPatch.class)); }

    private Peek() {}
}
