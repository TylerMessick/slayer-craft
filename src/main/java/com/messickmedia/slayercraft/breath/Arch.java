package com.messickmedia.slayercraft.breath;

/** How a form moves and where it cuts. Parameters a/b mean different things per archetype. */
public enum Arch {
    /** Wide arc in front. a = radius, b = arc degrees. */
    SWEEP,
    /** Dash forward, cutting everything passed. a = distance, b = 1 for an instant flash-step, 0 for a lunge. */
    DASH,
    /** Flash-step from target to target. a = number of steps, b = search range. */
    CHAIN,
    /** 360-degree cut around you. a = radius, b = how many times it repeats. */
    SPIN,
    /** Rapid slashes in front. a = hits, b = radius. */
    MULTI,
    /** Narrow piercing line. a = reach. */
    THRUST,
    /** Upward cut that launches enemies. a = radius. */
    RISING,
    /** Leap and crash down. a = impact radius. */
    SLAM,
    /** Flying crescent slashes. a = how many, b = speed (0 = default). */
    WAVE,
    /** Storm of cuts on everything around you. a = radius, b = cuts. */
    STORM,
    /** Stance that answers the next attacks. a = duration in ticks, b = how many counters. */
    COUNTER,
    /** Technique without a cut. a = which one (see FormEngine.aura). */
    AURA
}
