package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import net.neoforged.fml.ModList;

/** Keeps the minimap at arm's length: without it, or with a version that works differently, the arrow on the screen still does the job. */
public final class Marks {
    private static boolean on = ModList.get().isLoaded("xaerominimap");

    /** How far down our lines on the left must start, to stay clear of the minimap. */
    static int top = 10;
    private static final boolean BIG = ModList.get().isLoaded("xaeroworldmap");

    static void tick() {
        if (!on) return;
        try {
            var w = net.minecraft.client.Minecraft.getInstance().getWindow();
            top = Math.max(10, XaeroMarks.under(w.getGuiScaledWidth(), w.getGuiScaledHeight(), w.getGuiScale()));
            if (XaeroMarks.tick() && BIG) XaeroBigMap.changed();
        } catch (LinkageError | RuntimeException e) {
            on = false;
            top = 10;
            SlayerCraft.LOG.warn("Xaero's Minimap is installed but could not be marked", e);
        }
    }

    public static String shown() { return on ? XaeroMarks.shown() : "off"; }

    public static String onBigMap() { return on && BIG ? XaeroBigMap.shown() : "off"; }

    private Marks() {}
}
