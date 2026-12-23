package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.entity.DemonKind;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** How high a demon stands. The first five are bought with the blood of slayers; the twelve seats above them have to be taken from whoever sits there. */
public enum Blood {
    FLEDGLING(0), PROWLER(12), DEVOURER(35), BLOODBOUND(70), CHOSEN(120),
    LOWER_SIX(-1), LOWER_FIVE(-1), LOWER_FOUR(-1), LOWER_THREE(-1), LOWER_TWO(-1), LOWER_ONE(-1),
    UPPER_SIX(-1), UPPER_FIVE(-1), UPPER_FOUR(-1), UPPER_THREE(-1), UPPER_TWO(-1), UPPER_ONE(-1);

    /** Blood it takes, or -1 for a seat. */
    public final int blood;

    Blood(int blood) { this.blood = blood; }

    public boolean seat() { return blood < 0; }

    public static Blood of(SlayerData d) {
        Blood b = FLEDGLING;
        for (Blood k : values()) if (!k.seat() && d.blood >= k.blood) b = k;
        int seats = 0;
        while (seats < DemonKind.moons().length && (d.seats >> seats & 1) != 0) seats++;
        return seats == 0 ? b : values()[CHOSEN.ordinal() + seats];
    }

    public static Blood byId(int i) { return values()[Math.max(0, Math.min(values().length - 1, i))]; }

    /** Hearts on top of ten: a new demon has what a pillar had, and it does not stop there. */
    public int hearts() { return 30 + Math.round(ordinal() * .625f); }
    public float edge() { return 3.6f + ordinal() * .2f; }

    public int color() { return seat() ? ordinal() >= UPPER_SIX.ordinal() ? 0xFF4454 : 0xD8506A : 0xB08494; }

    public MutableComponent title() { return Component.translatable("blood.slayercraft." + name().toLowerCase(java.util.Locale.ROOT)); }
}
