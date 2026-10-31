package com.messickmedia.slayercraft.entity.demon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shared demon rules: regenerates unless wounded by a Nichirin blade, cannot die except to a Nichirin blade
 * or sunlight, burns in the sun. Implemented by vanilla mobs turned demon; DemonLogic does the work.
 */
public interface Demon {
    DemonState demonState();

    /** -1 for a stray demon, 0-11 for the Twelve Moons (Lower Six first), 12 for the Ender Demon. */
    int moonIndex();

    /** First server tick after spawning or loading: equip weapons and so on. */
    default void onFirstTick(ServerLevel level) {}

    /** Called every tick while the demon has a living target. Use demonState().ready(...) for cooldowns. */
    default void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {}

    default boolean allowDeath(DamageSource source) {
        return DemonLogic.isSlaying(source);
    }

    /** Return true to replace the default sunlight burn. */
    default boolean onSunlight(ServerLevel level) {
        return false;
    }
}
