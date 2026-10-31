package com.messickmedia.slayercraft.data;

/** The Twelve Moons plus the Ender Demon. Index order matches SlayerData.defeated bits and ModEntities.MOONS. */
public final class Moons {
    public static final int ENDER = 12;

    public static final String[] TITLE = {
            "Lower Moon Six", "Lower Moon Five", "Lower Moon Four", "Lower Moon Three", "Lower Moon Two", "Lower Moon One",
            "Upper Moon Six", "Upper Moon Five", "Upper Moon Four", "Upper Moon Three", "Upper Moon Two", "Upper Moon One",
            "The Progenitor"};

    public static final String[] NAME = {
            "the Grave Husk", "the Silk Widow", "the Tide Wretch", "the Hollow Archer", "the Blood Fuse", "the Dream Wraith",
            "the Gilded Reaver", "the Vessel Witch", "the Choir Ravager", "the Iron Pugilist", "the Frost Lotus",
            "the Crescent Revenant", "the Ender Demon"};

    /** Slayer rank needed before the crow will send you after this demon. */
    public static final int[] MISSION_RANK = {2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 10, 10, 10};

    public static final int[] XP = {250, 310, 370, 430, 490, 550, 1200, 1450, 1700, 1950, 2200, 2600, 5000};

    public static boolean isUpper(int i) {
        return i >= 6 && i < 12;
    }

    public static String full(int i) {
        return TITLE[i] + ", " + NAME[i];
    }

    private Moons() {}
}
