package com.messickmedia.slayercraft.data;

/** What a crow can send its slayer to do. */
public enum Mission {
    /** A pack of demons somewhere out in the night. */
    HUNT,
    /** Lower Six. Offered once every form of any one breathing is known. */
    LOWER_SIX;

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public static Mission of(String id) {
        for (Mission m : values()) if (m.id().equals(id)) return m;
        return null;
    }
}
