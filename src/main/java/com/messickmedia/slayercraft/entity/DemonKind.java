package com.messickmedia.slayercraft.entity;

import net.minecraft.util.RandomSource;

/** The shapes a demon can take. All are the same kind of thing with the same weakness; they differ in body and in how they hunt. */
public enum DemonKind {
    /** health, damage, speed, size, how much of each blow its stance takes, chance weight, clips */
    STRAY("demon", 64, 5f, 0.27, 1.0, 1.0f, 40, "demon_idle", "demon_walk", "demon_run"),
    BRUTE("demon_brute", 92, 7f, 0.235, 1.18, 0.62f, 16, "brute_idle", "brute_walk", "demon_run"),
    STALKER("demon_stalker", 50, 4.5f, 0.315, 1.08, 1.25f, 24, "stalker_idle", "stalker_walk", "stalker_run"),
    HOWLER("demon_howler", 58, 5f, 0.27, 1.04, 1.0f, 20, "howler_idle", "howler_walk", "demon_run"),
    /** Rokuhara. Never met by chance: weight 0. Its own class (LowerSix) does the fighting. */
    LOWER_SIX("lower_six", 240, 7f, 0.29, 1.45, 0.40f, 0, "six_idle", "six_walk", "six_run");

    /** Texture and body-part name. */
    public final String look;
    public final int health, weight;
    public final float damage, shaken;
    public final double speed, size;
    public final String idle, walk, run;

    DemonKind(String look, int health, float damage, double speed, double size, float shaken, int weight, String idle, String walk, String run) {
        this.look = look;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.size = size;
        this.shaken = shaken;
        this.weight = weight;
        this.idle = idle;
        this.walk = walk;
        this.run = run;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public static DemonKind of(int i) { return values()[Math.floorMod(i, values().length)]; }

    public static DemonKind of(String id) {
        for (DemonKind k : values()) if (k.id().equals(id)) return k;
        return STRAY;
    }

    public static DemonKind roll(RandomSource r) {
        int n = 0;
        for (DemonKind k : values()) n += k.weight;
        n = r.nextInt(n);
        for (DemonKind k : values()) if ((n -= k.weight) < 0) return k;
        return STRAY;
    }
}
