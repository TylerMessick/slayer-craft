package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import net.neoforged.fml.ModList;

/** Keeps the minimap at arm's length: without it, or with a version that works differently, the arrow on the screen still does the job. */
public final class Marks {
    private static boolean on = ModList.get().isLoaded("xaerominimap");

    static void tick() {
        if (!on) return;
        try {
            XaeroMarks.tick();
        } catch (LinkageError | RuntimeException e) {
            on = false;
            SlayerCraft.LOG.warn("Xaero's Minimap is installed but could not be marked", e);
        }
    }

    public static String shown() { return on ? XaeroMarks.shown() : "off"; }

    private Marks() {}
}
