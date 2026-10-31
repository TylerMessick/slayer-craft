package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Damage types are data-driven: see data/slayercraft/damage_type. */
public final class ModDamage {
    public static final ResourceKey<DamageType> NICHIRIN = ResourceKey.create(Registries.DAMAGE_TYPE, SlayerCraft.id("nichirin"));
    public static final ResourceKey<DamageType> SUNLIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, SlayerCraft.id("sunlight"));

    public static DamageSource source(Level level, ResourceKey<DamageType> key, Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), attacker, attacker);
    }

    public static DamageSource sunlight(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SUNLIGHT));
    }

    private ModDamage() {}
}
