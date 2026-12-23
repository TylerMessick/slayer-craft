package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The other half of every lesson: not on demons, but on oneself. need() says how often it has to be finished before the teacher shows the form. */
public enum Drill {
    NONE, MEDITATE, GOURD, BOULDER;

    /** Beats in one sitting: breaths, held gusts, and depth of the cut. */
    public int beats(int gourds) { return this == MEDITATE ? 5 : this == GOURD ? 4 + 2 * size(gourds) : 8; }

    /** Which gourd it is by now: 0 small, 1 large, 2 larger than he is. */
    public static int size(int gourds) { return gourds < 2 ? 0 : gourds < 5 ? 1 : 2; }

    public record Ask(Drill drill, int need) {}

    private static final Ask FREE = new Ask(NONE, 0);

    /** Each breathing trains in its own order: Water sits first, Flame goes straight at the stone, and nobody asks an Insect slayer to cut one. */
    public static Ask of(Form f) {
        if (f == null || f.index == 0 || f.style.art()) return FREE;
        String plan = switch (f.style) {
            case WATER -> "M1 G2 B1 M2";
            case MIST -> "M1 G1 M2 B1 G2 M3";
            case FLAME -> "B1 G2 M1 G2 B2";
            case THUNDER -> "G1 M1 B1 G2 B2";
            case INSECT -> "M1 G2 M2";
            default -> "G1 M1 G2 B2";
        };
        String s = plan.split(" ")[f.index - 1];
        return new Ask(s.charAt(0) == 'M' ? MEDITATE : s.charAt(0) == 'G' ? GOURD : BOULDER, s.charAt(1) - '0');
    }

    public static Drill byId(int i) { return values()[Math.max(0, Math.min(values().length - 1, i))]; }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public MutableComponent text() { return Component.translatable("drill.slayercraft." + id()); }
}
