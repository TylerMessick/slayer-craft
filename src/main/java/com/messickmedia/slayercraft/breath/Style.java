package com.messickmedia.slayercraft.breath;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Arrays;

/** A way of breathing. Each has its own teacher, forms and color; a slayer keeps what he learned of every style and uses one at a time. */
public enum Style {
    WATER(0x2F6FD0, 0x8CC8F5, "teacher"),
    MIST(0x9CC4C4, 0xCFE6E6, "teacher_mist"),
    FLAME(0xD8481E, 0xFFB866, "teacher_flame"),
    THUNDER(0xE2AE22, 0xFFE27A, "teacher_thunder"),
    INSECT(0x8A5FC8, 0xDDBEFA, "teacher_insect"),
    SERPENT(0x4E8A5C, 0xC6E4A8, "teacher_serpent"),
    // no breathing at all: what the blood itself can do
    THORN(0xA81E3A, 0xFF9AA8, ""),
    SHADOW(0x4A3678, 0xC4B0F0, "");

    private static final Style[] BREATHINGS = Arrays.copyOf(values(), 6);
    /** Those that can be taught. */
    public static Style[] breathings() { return BREATHINGS; }
    /** A Blood Demon Art. */
    public boolean art() { return teacher.isEmpty(); }

    /** Color of the handle wrap, color of titles, and the teacher's skin and parts. */
    public final int wrap, light;
    public final String teacher;
    private Form[] forms;

    Style(int wrap, int light, String teacher) {
        this.wrap = wrap;
        this.light = light;
        this.teacher = teacher;
    }

    public Form[] forms() {
        if (forms == null) forms = Arrays.stream(Form.values()).filter(f -> f.style == this).toArray(Form[]::new);
        return forms;
    }

    public int count() { return forms().length; }

    /** The form at this place, kept within the style. */
    public Form form(int i) { return forms()[Math.max(0, Math.min(count() - 1, i))]; }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public MutableComponent title() { return Component.translatable("style.slayercraft." + id()); }

    public static Style byId(int i) { return values()[Math.floorMod(i, values().length)]; }

    public static Style of(String id) {
        for (Style s : values()) if (s.id().equals(id)) return s;
        return WATER;
    }
}
