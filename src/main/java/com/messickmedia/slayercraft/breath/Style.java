package com.messickmedia.slayercraft.breath;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.List;

/** Every breathing style. Order is saved to disk, so append only. */
public enum Style {
    WATER("Water", 0x2F7BFF, null, Kind.BASE),
    FLAME("Flame", 0xFF5A1F, null, Kind.BASE),
    THUNDER("Thunder", 0xFFD21F, null, Kind.BASE),
    WIND("Wind", 0x6FE3A0, null, Kind.BASE),
    STONE("Stone", 0x9C8E7E, null, Kind.BASE),
    MIST("Mist", 0xD8E6EE, WIND, Kind.DERIVED),
    SERPENT("Serpent", 0x9B5DE5, WATER, Kind.DERIVED),
    FLOWER("Flower", 0xFF8FC7, WATER, Kind.DERIVED),
    INSECT("Insect", 0xC77DFF, FLOWER, Kind.DERIVED),
    LOVE("Love", 0xFF5FA2, FLAME, Kind.DERIVED),
    SOUND("Sound", 0xE8C547, THUNDER, Kind.DERIVED),
    BEAST("Beast", 0x8D99AE, null, Kind.SELF_TAUGHT),
    SUN("Sun", 0xFF7A00, null, Kind.SUN),
    MOON("Moon", 0x8E44FF, null, Kind.MOON);

    public enum Kind { BASE, DERIVED, SELF_TAUGHT, SUN, MOON }

    public final String label;
    public final int color;
    public final Style parent;
    public final Kind kind;

    Style(String label, int color, Style parent, Kind kind) {
        this.label = label;
        this.color = color;
        this.parent = parent;
        this.kind = kind;
    }

    public static Style byId(int id) {
        Style[] v = values();
        return id >= 0 && id < v.length ? v[id] : WATER;
    }

    public String title() {
        return this == SUN ? "Sun Breathing (Hinokami Kagura)" : label + " Breathing";
    }

    public List<Form> forms() {
        return Forms.of(this);
    }

    public float r() { return ((color >> 16) & 255) / 255f; }
    public float g() { return ((color >> 8) & 255) / 255f; }
    public float b() { return (color & 255) / 255f; }

    /** The vanilla particle that accents this style's slashes. */
    public ParticleOptions accent() {
        return switch (this) {
            case WATER -> ParticleTypes.SPLASH;
            case FLAME, SUN -> ParticleTypes.FLAME;
            case THUNDER -> ParticleTypes.ELECTRIC_SPARK;
            case WIND -> ParticleTypes.CLOUD;
            case STONE -> ParticleTypes.LARGE_SMOKE;
            case MIST -> ParticleTypes.WHITE_ASH;
            case SERPENT -> ParticleTypes.WITCH;
            case FLOWER -> ParticleTypes.CHERRY_LEAVES;
            case INSECT -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case LOVE -> ParticleTypes.HEART;
            case SOUND -> ParticleTypes.NOTE;
            case BEAST -> ParticleTypes.CRIT;
            case MOON -> ParticleTypes.REVERSE_PORTAL;
        };
    }
}
