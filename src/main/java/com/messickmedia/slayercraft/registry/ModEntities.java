package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.entity.KasugaiCrow;
import com.messickmedia.slayercraft.entity.SlashProjectile;
import com.messickmedia.slayercraft.entity.demon.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SlayerCraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SlashProjectile>> SLASH = ENTITIES.register("slash",
            () -> EntityType.Builder.<SlashProjectile>of(SlashProjectile::new, MobCategory.MISC)
                    .sized(1.2f, 0.4f).clientTrackingRange(8).updateInterval(1).noSave().build("slash"));

    public static final DeferredHolder<EntityType<?>, EntityType<KasugaiCrow>> CROW = ENTITIES.register("kasugai_crow",
            () -> EntityType.Builder.of(KasugaiCrow::new, MobCategory.CREATURE).sized(0.5f, 0.9f).eyeHeight(0.54f)
                    .clientTrackingRange(10).build("kasugai_crow"));

    public static final DeferredHolder<EntityType<?>, EntityType<StrayDemon>> STRAY_DEMON = monster("stray_demon", StrayDemon::new, 0.6f, 1.95f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<GraveHusk>> GRAVE_HUSK = monster("grave_husk", GraveHusk::new, 0.6f, 1.95f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<SilkWidow>> SILK_WIDOW = monster("silk_widow", SilkWidow::new, 1.4f, 0.9f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<TideWretch>> TIDE_WRETCH = monster("tide_wretch", TideWretch::new, 0.6f, 1.95f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<HollowArcher>> HOLLOW_ARCHER = monster("hollow_archer", HollowArcher::new, 0.6f, 1.99f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<BloodFuse>> BLOOD_FUSE = monster("blood_fuse", BloodFuse::new, 0.6f, 1.7f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<DreamWraith>> DREAM_WRAITH = monster("dream_wraith", DreamWraith::new, 0.9f, 0.5f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<GildedReaver>> GILDED_REAVER = monster("gilded_reaver", GildedReaver::new, 0.6f, 1.95f, true);
    public static final DeferredHolder<EntityType<?>, EntityType<VesselWitch>> VESSEL_WITCH = monster("vessel_witch", VesselWitch::new, 0.6f, 1.95f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<ChoirRavager>> CHOIR_RAVAGER = monster("choir_ravager", ChoirRavager::new, 1.95f, 2.2f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<IronPugilist>> IRON_PUGILIST = monster("iron_pugilist", IronPugilist::new, 1.4f, 2.7f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostLotus>> FROST_LOTUS = monster("frost_lotus", FrostLotus::new, 0.6f, 1.8f, false);
    public static final DeferredHolder<EntityType<?>, EntityType<CrescentRevenant>> CRESCENT_REVENANT = monster("crescent_revenant", CrescentRevenant::new, 0.7f, 2.4f, true);
    public static final DeferredHolder<EntityType<?>, EntityType<EnderDemon>> ENDER_DEMON = monster("ender_demon", EnderDemon::new, 0.6f, 2.9f, true);

    /** Index order = Moons index order. */
    public static final List<DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>>> MOONS = List.of(
            GRAVE_HUSK, SILK_WIDOW, TIDE_WRETCH, HOLLOW_ARCHER, BLOOD_FUSE, DREAM_WRAITH,
            GILDED_REAVER, VESSEL_WITCH, CHOIR_RAVAGER, IRON_PUGILIST, FROST_LOTUS, CRESCENT_REVENANT, ENDER_DEMON);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> monster(String name, EntityType.EntityFactory<T> f,
                                                                                         float w, float h, boolean fireImmune) {
        return ENTITIES.register(name, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(f, MobCategory.MONSTER).sized(w, h).clientTrackingRange(10);
            if (fireImmune) b = b.fireImmune();
            return b.build(name);
        });
    }

    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(CROW.get(), KasugaiCrow.attributes().build());
        e.put(STRAY_DEMON.get(), StrayDemon.attributes().build());
        e.put(GRAVE_HUSK.get(), GraveHusk.attributes().build());
        e.put(SILK_WIDOW.get(), SilkWidow.attributes().build());
        e.put(TIDE_WRETCH.get(), TideWretch.attributes().build());
        e.put(HOLLOW_ARCHER.get(), HollowArcher.attributes().build());
        e.put(BLOOD_FUSE.get(), BloodFuse.attributes().build());
        e.put(DREAM_WRAITH.get(), DreamWraith.attributes().build());
        e.put(GILDED_REAVER.get(), GildedReaver.attributes().build());
        e.put(VESSEL_WITCH.get(), VesselWitch.attributes().build());
        e.put(CHOIR_RAVAGER.get(), ChoirRavager.attributes().build());
        e.put(IRON_PUGILIST.get(), IronPugilist.attributes().build());
        e.put(FROST_LOTUS.get(), FrostLotus.attributes().build());
        e.put(CRESCENT_REVENANT.get(), CrescentRevenant.attributes().build());
        e.put(ENDER_DEMON.get(), EnderDemon.attributes().build());
    }

    public static void spawnPlacements(RegisterSpawnPlacementsEvent e) {
        e.register(STRAY_DEMON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
