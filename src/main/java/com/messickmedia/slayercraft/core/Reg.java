package com.messickmedia.slayercraft.core;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.block.ForgeBlock;
import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Everything the mod registers, in one place. */
public final class Reg {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SlayerCraft.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SlayerCraft.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SlayerCraft.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SlayerCraft.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SlayerCraft.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SlayerCraft.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, SlayerCraft.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SlayerCraft.ID);

    // ---------------------------------------------------------------- blocks
    public static final DeferredBlock<Block> SCARLET_ORE = BLOCKS.register("scarlet_ore",
            () -> new DropExperienceBlock(UniformInt.of(1, 3), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final DeferredBlock<Block> DEEPSLATE_SCARLET_ORE = BLOCKS.register("deepslate_scarlet_ore",
            () -> new DropExperienceBlock(UniformInt.of(1, 3), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final DeferredBlock<ForgeBlock> FORGE = BLOCKS.register("swordsmith_forge",
            () -> new ForgeBlock(BlockBehaviour.Properties.of().strength(3f, 8f).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 9)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeBlockEntity>> FORGE_ENTITY = BLOCK_ENTITIES.register("swordsmith_forge",
            () -> BlockEntityType.Builder.of(ForgeBlockEntity::new, FORGE.get()).build(null));

    // ---------------------------------------------------------------- blade data
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BladeSpec>> BLADE = COMPONENTS.register("blade",
            () -> DataComponentType.<BladeSpec>builder().persistent(BladeSpec.CODEC).networkSynchronized(BladeSpec.STREAM).build());

    /** Where a dojo compass points. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> DOJO = COMPONENTS.register("dojo",
            () -> DataComponentType.<net.minecraft.core.GlobalPos>builder().persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC).build());

    /** Which gourd: 0 to 2. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SIZE = COMPONENTS.register("size",
            () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** Off unless someone running the world wants it: slayers hurting each other outside a duel. */
    public static net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FRIENDLY_FIRE;

    // ---------------------------------------------------------------- entities
    public static final DeferredHolder<EntityType<?>, EntityType<StrayDemon>> DEMON = ENTITIES.register("stray_demon",
            () -> EntityType.Builder.of(StrayDemon::new, MobCategory.MONSTER).sized(0.7f, 1.95f).eyeHeight(1.65f).clientTrackingRange(8).build("stray_demon"));
    public static final DeferredHolder<EntityType<?>, EntityType<BreathTeacher>> TEACHER = ENTITIES.register("water_teacher",
            () -> EntityType.Builder.of(BreathTeacher::new, MobCategory.MISC).sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).build("water_teacher"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.messickmedia.slayercraft.entity.LowerSix>> LOWER_SIX = ENTITIES.register("lower_six",
            () -> EntityType.Builder.of(com.messickmedia.slayercraft.entity.LowerSix::new, MobCategory.MONSTER).sized(0.75f, 1.95f).eyeHeight(1.65f).clientTrackingRange(10).fireImmune().build("lower_six"));

    /** The corps: slayers who live in the villages. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.messickmedia.slayercraft.entity.Swordsman>> SWORDSMAN = ENTITIES.register("swordsman",
            () -> EntityType.Builder.<com.messickmedia.slayercraft.entity.Swordsman>of(com.messickmedia.slayercraft.entity.Swordsman::new, MobCategory.MISC).sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(8).build("swordsman"));

    /** The Lower Moons above him. */
    private static final java.util.Map<com.messickmedia.slayercraft.entity.DemonKind, DeferredHolder<EntityType<?>, EntityType<com.messickmedia.slayercraft.entity.Moon>>> MOONS = new java.util.EnumMap<>(com.messickmedia.slayercraft.entity.DemonKind.class);
    static {
        for (var k : com.messickmedia.slayercraft.entity.DemonKind.moons()) if (k != com.messickmedia.slayercraft.entity.DemonKind.LOWER_SIX) MOONS.put(k, ENTITIES.register(k.id(),
                () -> EntityType.Builder.<com.messickmedia.slayercraft.entity.Moon>of((t, l) -> new com.messickmedia.slayercraft.entity.Moon(t, l, k), MobCategory.MONSTER).sized(0.75f, 1.95f).eyeHeight(1.65f).clientTrackingRange(10).fireImmune().build(k.id())));
    }
    public static java.util.List<EntityType<com.messickmedia.slayercraft.entity.Moon>> moons() { return MOONS.values().stream().map(DeferredHolder::get).toList(); }
    public static EntityType<? extends com.messickmedia.slayercraft.entity.Moon> moon(com.messickmedia.slayercraft.entity.DemonKind k) { return MOONS.containsKey(k) ? MOONS.get(k).get() : LOWER_SIX.get(); }

    private static final DeferredRegister<yesman.epicfight.skill.Skill> SKILLS = DeferredRegister.create(yesman.epicfight.registry.EpicFightRegistries.Keys.SKILL, SlayerCraft.ID);
    public static final DeferredHolder<yesman.epicfight.skill.Skill, com.messickmedia.slayercraft.anim.SlayerRoll> SLAYER_ROLL = SKILLS.register("slayer_roll", com.messickmedia.slayercraft.anim.SlayerRoll::make);

    // ---------------------------------------------------------------- training
    public static final DeferredHolder<EntityType<?>, EntityType<com.messickmedia.slayercraft.entity.TrainingBoulder>> BOULDER = ENTITIES.register("training_boulder",
            () -> EntityType.Builder.<com.messickmedia.slayercraft.entity.TrainingBoulder>of(com.messickmedia.slayercraft.entity.TrainingBoulder::new, MobCategory.MISC).sized(2.3f, 2.2f).clientTrackingRange(8).updateInterval(10).fireImmune().build("training_boulder"));
    public static final DeferredBlock<com.messickmedia.slayercraft.block.MatBlock> MAT = BLOCKS.register("meditation_mat", () -> new com.messickmedia.slayercraft.block.MatBlock(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE).strength(0.3f).sound(SoundType.WOOL).noOcclusion().ignitedByLava()));
    public static final DeferredItem<BlockItem> MAT_ITEM = ITEMS.registerSimpleBlockItem(MAT);
    public static final DeferredItem<Item> GOURD = ITEMS.register("training_gourd", () -> new com.messickmedia.slayercraft.item.GourdItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> BOULDER_ITEM = ITEMS.register("training_boulder", () -> new com.messickmedia.slayercraft.item.BoulderItem(new Item.Properties().stacksTo(1)));

    // ---------------------------------------------------------------- items
    /** Paper screen for walls and windows: a thin panel that joins its neighbours like glass panes do. */
    public static final DeferredBlock<net.minecraft.world.level.block.IronBarsBlock> SHOJI = BLOCKS.register("shoji", () -> new net.minecraft.world.level.block.IronBarsBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.SAND).strength(0.4f).sound(net.minecraft.world.level.block.SoundType.BAMBOO_WOOD).noOcclusion().ignitedByLava()));
    public static final DeferredBlock<Block> THATCH = BLOCKS.registerSimpleBlock("thatch", net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BROWN).strength(0.5f).sound(net.minecraft.world.level.block.SoundType.GRASS).ignitedByLava());
    public static final DeferredItem<BlockItem> THATCH_ITEM = ITEMS.registerSimpleBlockItem(THATCH);
    public static final DeferredItem<BlockItem> SHOJI_ITEM = ITEMS.registerSimpleBlockItem(SHOJI);
    public static final DeferredItem<Item> RAW_SCARLET_IRON = ITEMS.registerSimpleItem("raw_scarlet_iron");
    public static final DeferredItem<Item> SCARLET_INGOT = ITEMS.registerSimpleItem("scarlet_ingot");
    public static final DeferredItem<NichirinKatana> KATANA = ITEMS.register("nichirin_katana", () -> new NichirinKatana(new Item.Properties()));
    /** One for each breathing. */
    public static final java.util.Map<com.messickmedia.slayercraft.breath.Style, DeferredItem<com.messickmedia.slayercraft.item.DojoCompass>> COMPASSES = new java.util.EnumMap<>(com.messickmedia.slayercraft.breath.Style.class);
    static {
        for (var s : com.messickmedia.slayercraft.breath.Style.breathings()) COMPASSES.put(s, ITEMS.register(s.id() + "_dojo_compass", () -> new com.messickmedia.slayercraft.item.DojoCompass(s, new Item.Properties().stacksTo(1))));
    }
    /** Drawn on the hip or back; never obtainable. */
    public static final DeferredItem<Item> SAYA = ITEMS.registerSimpleItem("nichirin_saya", new Item.Properties().stacksTo(1));
    /** Drawn on the anvil while the blade is forged; never obtainable. */
    public static final DeferredItem<Item> HOT_BLADE = ITEMS.registerSimpleItem("hot_blade", new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> SCARLET_ORE_ITEM = ITEMS.registerSimpleBlockItem(SCARLET_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SCARLET_ORE_ITEM = ITEMS.registerSimpleBlockItem(DEEPSLATE_SCARLET_ORE);
    public static final DeferredItem<BlockItem> FORGE_ITEM = ITEMS.registerSimpleBlockItem(FORGE);
    public static final DeferredItem<Item> DEMON_EGG = ITEMS.register("stray_demon_spawn_egg", () -> new DeferredSpawnEggItem(DEMON, 0x9E96AC, 0x96223A, new Item.Properties()));
    public static final DeferredItem<Item> SIX_EGG = ITEMS.register("lower_six_spawn_egg", () -> new DeferredSpawnEggItem(LOWER_SIX, 0xBCB2BA, 0xB0742C, new Item.Properties()));
    private static final java.util.List<DeferredItem<Item>> MOON_EGGS = new java.util.ArrayList<>();
    static {
        int[] shell = {0x2C1422, 0x22606E, 0x1E2E3A, 0x74465A, 0x24204E, 0x3E1842, 0x5A929A, 0x36402E, 0x8C8278, 0xE6ECF4, 0x141C22}, spots = {0xE8465C, 0xE46C2C, 0xC02A28, 0xE0A83C, 0xC4BCE8, 0xF0789E, 0xE8826A, 0xCEAE60, 0x8EDCFF, 0x5E9CD2, 0xFFE08A};
        for (var e : MOONS.entrySet()) {
            int i = MOON_EGGS.size();
            MOON_EGGS.add(ITEMS.register(e.getKey().id() + "_spawn_egg", () -> new DeferredSpawnEggItem(e.getValue(), shell[i], spots[i], new Item.Properties())));
        }
    }
    public static final DeferredItem<Item> KINGS_BLOOD = ITEMS.register("kings_blood", () -> new com.messickmedia.slayercraft.item.KingsBlood(new Item.Properties().stacksTo(4).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredItem<Item> SWORDSMAN_EGG = ITEMS.register("swordsman_spawn_egg", () -> new DeferredSpawnEggItem(SWORDSMAN, 0x20243A, 0xE8E2D2, new Item.Properties()));
    public static final DeferredItem<Item> TEACHER_EGG = ITEMS.register("water_teacher_spawn_egg", () -> new DeferredSpawnEggItem(TEACHER, 0x223E70, 0xC9A35C, new Item.Properties()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.slayercraft")).icon(() -> NichirinKatana.make(BladeSpec.WATER_BLUE, 100))
            .displayItems((p, out) -> {
                out.accept(NichirinKatana.make(BladeSpec.WATER_BLUE, 100));
                out.accept(NichirinKatana.make(BladeSpec.UNDYED, 100));
                out.accept(FORGE_ITEM.get());
                out.accept(SHOJI_ITEM.get());
                out.accept(THATCH_ITEM.get());
                out.accept(SCARLET_ORE_ITEM.get());
                out.accept(DEEPSLATE_SCARLET_ORE_ITEM.get());
                out.accept(RAW_SCARLET_IRON.get());
                out.accept(SCARLET_INGOT.get());
                out.accept(MAT_ITEM.get());
                out.accept(GOURD.get());
                out.accept(BOULDER_ITEM.get());
                COMPASSES.values().forEach(c -> out.accept(c.get()));
                out.accept(DEMON_EGG.get());
                out.accept(SIX_EGG.get());
                MOON_EGGS.forEach(m -> out.accept(m.get()));
                out.accept(TEACHER_EGG.get());
                out.accept(SWORDSMAN_EGG.get());
                out.accept(KINGS_BLOOD.get());
            }).build());

    // ---------------------------------------------------------------- player data
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SlayerData>> SLAYER = ATTACHMENTS.register("slayer",
            () -> AttachmentType.serializable(SlayerData::new).copyOnDeath().build());

    public static SlayerData data(Player p) {
        return p.getData(SLAYER);
    }

    // ---------------------------------------------------------------- sounds
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_SLASH = sound("water_slash"), WATER_WHEEL = sound("water_wheel"), WATER_FLOW = sound("water_flow"),
            WATER_TIDE = sound("water_tide"), WATER_RAIN = sound("water_rain"), MIST_THRUST = sound("mist_thrust"), MIST_CUT = sound("mist_cut"), MIST_SWIRL = sound("mist_swirl"), MIST_SHIFT = sound("mist_shift"),
            MIST_SEA = sound("mist_sea"), MIST_LUNAR = sound("mist_lunar"), MIST_VEIL = sound("mist_veil"), FLAME_CUT = sound("flame_cut"), FLAME_DASH = sound("flame_dash"), FLAME_RISE = sound("flame_rise"), FLAME_CRASH = sound("flame_crash"), FLAME_BLOOM = sound("flame_bloom"),
            FLAME_TIGER = sound("flame_tiger"), FLAME_GATHER = sound("flame_gather"), FLAME_NINTH = sound("flame_ninth"), BREATH = sound("breath"), CLASH = sound("clash"), PARRY = sound("parry"),
            STANCE_BREAK = sound("stance_break"), NECK_CUT = sound("neck_cut"), DEMON_IDLE = sound("demon_idle"), DEMON_ATTACK = sound("demon_attack"),
            DEMON_HURT = sound("demon_hurt"), DEMON_WARN = sound("demon_warn"), DEMON_DEATH = sound("demon_death"), KATANA_DRAW = sound("katana_draw"),
            KATANA_SHEATHE = sound("katana_sheathe"), FORGE_STRIKE = sound("forge_strike"), FORGE_PERFECT = sound("forge_perfect"),
            FORGE_QUENCH = sound("forge_quench"), LEARN = sound("learn"), CROW_CAW = sound("crow_caw"), CROW_WINGS = sound("crow_wings"), BLOOD_ART = sound("blood_art"), BLOOD_HAND = sound("blood_hand"), SIX_WAIL = sound("six_wail"), THREAD = sound("thread"), THREAD_CUT = sound("thread_cut"), TEMARI = sound("temari"), ARROW = sound("arrow"), DRUM = sound("drum"), CLAW_RIP = sound("claw_rip"), LULLABY = sound("lullaby"), SASH = sound("sash"), ROLL = sound("roll"), FIST = sound("fist"), ICE = sound("ice"), MOON_CUT = sound("moon_cut"), GALE = sound("gale"), WOOD = sound("wood"), BUBBLE = sound("bubble"),
            THUNDER_CHARGE = sound("thunder_charge"), THUNDER_CLAP = sound("thunder_clap"), THUNDER_CUT = sound("thunder_cut"), THUNDER_JUMP = sound("thunder_jump"), THUNDER_FAR = sound("thunder_far"), THUNDER_RISE = sound("thunder_rise"), THUNDER_SKY = sound("thunder_sky"), RANK_UP = sound("rank_up"),
            INSECT_WINGS = sound("insect_wings"), INSECT_STING = sound("insect_sting"), INSECT_LUNGE = sound("insect_lunge"), INSECT_SWARM = sound("insect_swarm"), INSECT_LEGS = sound("insect_legs"), INSECT_WILT = sound("insect_wilt"),
            SERPENT_CUT = sound("serpent_cut"), SERPENT_HISS = sound("serpent_hiss"), SERPENT_DART = sound("serpent_dart"), SERPENT_COIL = sound("serpent_coil"), SERPENT_PULL = sound("serpent_pull"), SERPENT_TWIN = sound("serpent_twin"),
            SQUAD_JOIN = sound("squad_join"), DUEL_DRUM = sound("duel_drum"), DUEL_END = sound("duel_end"),
            TRAIN_IN = sound("train_in"), TRAIN_OUT = sound("train_out"), TRAIN_CALM = sound("train_calm"), GOURD_BLOW = sound("gourd_blow"), GOURD_BURST = sound("gourd_burst"), BOULDER_CUT = sound("boulder_cut"), BOULDER_CLANG = sound("boulder_clang"), BOULDER_SPLIT = sound("boulder_split"),
            BLOOD_TURN = sound("blood_turn"), BRIAR = sound("briar"), ROSE = sound("rose"), SHADE = sound("shade"), NIGHT = sound("night"), MARK_WAKES = sound("mark_wakes"), SWORD_CUT = sound("sword_cut"),
            DEMON_LASH = sound("demon_lash"), DEMON_DIG = sound("demon_dig"), DEMON_ERUPT = sound("demon_erupt"), DEMON_SPIT = sound("demon_spit"), DEMON_SPLAT = sound("demon_splat");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(SlayerCraft.id(name)));
    }

    // ---------------------------------------------------------------- damage
    public static final ResourceKey<DamageType> NICHIRIN = ResourceKey.create(Registries.DAMAGE_TYPE, SlayerCraft.id("nichirin"));
    public static final ResourceKey<DamageType> SUNLIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, SlayerCraft.id("sunlight"));
    /** What a dark breathing leaves in a wound. */
    public static final ResourceKey<DamageType> ROT = ResourceKey.create(Registries.DAMAGE_TYPE, SlayerCraft.id("rot"));

    public static DamageSource damage(Level level, ResourceKey<DamageType> key, Entity by) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), by, by);
    }

    public static void init(IEventBus bus) {
        BLOCKS.register(bus);
        FRIENDLY_FIRE = net.minecraft.world.level.GameRules.register("slayerFriendlyFire", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(false));
        ITEMS.register(bus);
        ENTITIES.register(bus);
        BLOCK_ENTITIES.register(bus);
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
        SOUNDS.register(bus);
        SKILLS.register(bus);
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(DEMON.get(), StrayDemon.attributes().build());
            e.put(LOWER_SIX.get(), StrayDemon.attributes().build());
            for (var m : moons()) e.put(m, StrayDemon.attributes().build());
            e.put(TEACHER.get(), BreathTeacher.attributes().build());
            e.put(SWORDSMAN.get(), com.messickmedia.slayercraft.entity.Swordsman.attributes().build());
        });
        bus.addListener((RegisterSpawnPlacementsEvent e) -> e.register(DEMON.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StrayDemon::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    private Reg() {}
}
