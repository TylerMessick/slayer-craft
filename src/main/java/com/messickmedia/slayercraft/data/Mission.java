package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.entity.DemonKind;

/** What a crow can send its slayer to do. */
public enum Mission {
    /** A pack of demons somewhere out in the night. */
    HUNT(null),
    /** The Lower Moons, one after the other. Offered once every form of any one breathing is known. */
    LOWER_SIX(DemonKind.LOWER_SIX), LOWER_FIVE(DemonKind.LOWER_FIVE), LOWER_FOUR(DemonKind.LOWER_FOUR), LOWER_THREE(DemonKind.LOWER_THREE), LOWER_TWO(DemonKind.LOWER_TWO), LOWER_ONE(DemonKind.LOWER_ONE),
    /** The Upper Moons: only a pillar is sent. */
    UPPER_SIX(DemonKind.UPPER_SIX), UPPER_FIVE(DemonKind.UPPER_FIVE), UPPER_FOUR(DemonKind.UPPER_FOUR), UPPER_THREE(DemonKind.UPPER_THREE), UPPER_TWO(DemonKind.UPPER_TWO), UPPER_ONE(DemonKind.UPPER_ONE);

    /** Which of the Twelve, or null. */
    public final DemonKind moon;

    Mission(DemonKind moon) { this.moon = moon; }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public static Mission of(DemonKind k) {
        for (Mission m : values()) if (m.moon == k) return m;
        return HUNT;
    }

    public static Mission of(String id) {
        for (Mission m : values()) if (m.id().equals(id)) return m;
        return null;
    }
}
