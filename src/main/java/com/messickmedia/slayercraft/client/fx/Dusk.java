package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a breathing looks like once a demon breathes it. Every effect is made and drawn by the same code as before; only its colors go through here,
 * by brightness, onto the palette of that breathing's dark side. The pictures in textures/fx have their dark twins from tools/art/dark.py, with the same palettes.
 */
public final class Dusk {
    /** For each breathing, color at brightness 0, .3, .55, .8 and 1. Fire and lightning are turned inside out: the hottest part is the blackest. */
    private static final int[][] STOPS = {
            {0x07040A, 0x260A1E, 0x5E0E26, 0xC42236, 0xFF9C86},          // water: black tide, foam like blood
            {0x0B0A10, 0x272430, 0x4C4560, 0x857896, 0xD6C8EA},          // mist: grave ash
            {0x240630, 0x7A1ABC, 0xD678FF, 0x5C1486, 0x08030C},          // flame: black fire, violet at the edge
            {0x1C0206, 0x860A18, 0xFF2C32, 0xFF8064, 0x090206},          // thunder: black lightning, red round it
            {0x070B06, 0x18300E, 0x437A16, 0x98DA2C, 0xECFFB8},          // insect: rot
            {0x1C0A0C, 0x5E1C20, 0xA08E78, 0xD6CAB0, 0xFFF8E8}};         // serpent: bone
    private static final float[] AT = {0, .3f, .55f, .8f, 1};

    /** The palette new cubes, rings and lines are made in, and the one being drawn in; -1 for the plain colors. */
    static int making = -1, drawing = -1;

    /** The dark side of this breathing if he breathes it as a demon, or -1. */
    static int of(LivingEntity e, Style s) { return e != null && s.ordinal() < STOPS.length && ClientState.WORN.get(e.getId()) instanceof Net.Worn w && w.dark() ? s.ordinal() : -1; }

    static int tint(int rgb) { return making < 0 ? rgb : shade(making, rgb); }

    static int shade(int style, int rgb) {
        float l = (.30f * (rgb >> 16 & 255) + .59f * (rgb >> 8 & 255) + .11f * (rgb & 255)) / 255f;
        int[] c = STOPS[style];
        int i = 0;
        while (i < 3 && l > AT[i + 1]) i++;
        float k = Mth.clamp((l - AT[i]) / (AT[i + 1] - AT[i]), 0, 1);
        return mix(c[i] >> 16, c[i + 1] >> 16, k) << 16 | mix(c[i] >> 8, c[i + 1] >> 8, k) << 8 | mix(c[i], c[i + 1], k);
    }

    private static int mix(int a, int b, float k) { return Math.round(Mth.lerp(k, a & 255, b & 255)); }

    static void in(int palette, Runnable r) {
        int was = making;
        making = palette;
        try { r.run(); } finally { making = was; }
    }

    static RenderType type(String name) { return RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/dark/" + name + ".png"), false); }

    private Dusk() {}
}
