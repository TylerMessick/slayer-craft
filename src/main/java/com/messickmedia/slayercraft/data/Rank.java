package com.messickmedia.slayercraft.data;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The ten ranks of a demon slayer, and the pillar above them. Earned in merit, and never lost. */
public enum Rank {
    MIZUNOTO(0, "\u7678"), MIZUNOE(8, "\u58EC"), KANOTO(20, "\u8F9B"), KANOE(38, "\u5E9A"), TSUCHINOTO(62, "\u5DF1"), TSUCHINOE(95, "\u620A"),
    HINOTO(140, "\u4E01"), HINOE(200, "\u4E19"), KINOTO(280, "\u4E59"), KINOE(380, "\u7532"), HASHIRA(500, "\u67F1");

    public final int merit;
    /** The one character it is written with. */
    public final String sign;

    Rank(int merit, String sign) {
        this.merit = merit;
        this.sign = sign;
    }

    public Rank next() { return this == HASHIRA ? null : values()[ordinal() + 1]; }

    public MutableComponent title() { return Component.translatable("rank.slayercraft." + name().toLowerCase(java.util.Locale.ROOT)); }

    /** Paper, bronze, silver, gold, and red for the one at the top. */
    public int color() { return new int[]{0xB9B4A8, 0xB9B4A8, 0xC89464, 0xC89464, 0xC89464, 0xBFD0DE, 0xBFD0DE, 0xBFD0DE, 0xF0CC6C, 0xF0CC6C, 0xF06A54}[ordinal()]; }

    /** Hearts on top of the ten everyone has. A pillar has forty in all. */
    private static final int[] HEARTS = {0, 2, 4, 6, 9, 12, 15, 18, 22, 26, 30};
    public int hearts() { return HEARTS[ordinal()]; }

    /** How much harder his cuts land on demons. */
    public float edge() { return EDGE[ordinal()]; }
    private static final float[] EDGE = {1, 1.12f, 1.26f, 1.42f, 1.6f, 1.8f, 2.05f, 2.35f, 2.7f, 3.1f, 3.6f};

    /** How much faster their stance gives way to him. */
    public float press() { return 1 + (edge() - 1) * .45f; }

    /** From here on a common demon is one swing, wherever it lands. */
    public boolean outclasses() { return ordinal() >= KINOTO.ordinal(); }

    /** A pillar has cut down a Lower Moon and knows a whole breathing: merit alone stops one step below. */
    public static Rank of(SlayerData d) {
        if (!d.slayer()) return MIZUNOTO;
        Rank r = MIZUNOTO;
        for (Rank k : values()) if (d.merit >= k.merit && (k != HASHIRA || d.lowerSix > 0 && d.mastered())) r = k;
        return r;
    }

    public static Rank byId(int i) { return values()[Math.max(0, Math.min(values().length - 1, i))]; }
}
