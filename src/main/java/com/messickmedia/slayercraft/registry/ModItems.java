package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.item.SummonsItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SlayerCraft.MODID);

    public static final DeferredItem<Item> RAW_SCARLET_IRON = ITEMS.registerSimpleItem("raw_scarlet_iron");
    public static final DeferredItem<Item> SCARLET_INGOT = ITEMS.registerSimpleItem("scarlet_ingot");
    public static final DeferredItem<NichirinBladeItem> NICHIRIN = ITEMS.register("nichirin_blade",
            () -> new NichirinBladeItem(new Item.Properties()
                    .attributes(SwordItem.createAttributes(NichirinBladeItem.TIER, 3, -2.2f))));
    /** Scabbard model, rendered on the hip; never in the creative tab. */
    public static final DeferredItem<Item> NICHIRIN_SAYA = ITEMS.registerSimpleItem("nichirin_saya", new Item.Properties().stacksTo(1));
    /** Only used by the forge animation. */
    public static final DeferredItem<Item> HOT_BLADE = ITEMS.registerSimpleItem("hot_blade");
    public static final DeferredItem<Item> LOWER_MOON_EYE = ITEMS.registerSimpleItem("lower_moon_eye", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> UPPER_MOON_EYE = ITEMS.registerSimpleItem("upper_moon_eye", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> MOON_FRAGMENT = ITEMS.registerSimpleItem("moon_fragment", new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<SummonsItem> SUMMONS = ITEMS.register("demon_king_summons",
            () -> new SummonsItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> PROGENITOR_HEART = ITEMS.registerSimpleItem("progenitor_heart",
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    public static final DeferredItem<BlockItem> SCARLET_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.SCARLET_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SCARLET_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_SCARLET_ORE);
    public static final DeferredItem<BlockItem> FORGE = ITEMS.registerSimpleBlockItem(ModBlocks.FORGE);

    public static final List<DeferredItem<DeferredSpawnEggItem>> EGGS = new ArrayList<>();

    static {
        egg("kasugai_crow", ModEntities.CROW, 0x18181C, 0x3A3A44);
        egg("stray_demon", ModEntities.STRAY_DEMON, 0x5B6B5E, 0xB3142A);
        egg("grave_husk", ModEntities.GRAVE_HUSK, 0x4F5B66, 0x8A0F1F);
        egg("silk_widow", ModEntities.SILK_WIDOW, 0xE6E1EA, 0xB0102A);
        egg("tide_wretch", ModEntities.TIDE_WRETCH, 0x163C4F, 0x6FE0E8);
        egg("hollow_archer", ModEntities.HOLLOW_ARCHER, 0x2B2B30, 0xC21E3A);
        egg("blood_fuse", ModEntities.BLOOD_FUSE, 0x8E1424, 0x2A0A0E);
        egg("dream_wraith", ModEntities.DREAM_WRAITH, 0x5A2A7A, 0xF0A6E8);
        egg("gilded_reaver", ModEntities.GILDED_REAVER, 0x2A1E12, 0xE3B23C);
        egg("vessel_witch", ModEntities.VESSEL_WITCH, 0x1E4B4F, 0xE0D6C2);
        egg("choir_ravager", ModEntities.CHOIR_RAVAGER, 0x2E2E36, 0xF2C230);
        egg("iron_pugilist", ModEntities.IRON_PUGILIST, 0xB8C7D9, 0x23356E);
        egg("frost_lotus", ModEntities.FROST_LOTUS, 0xBFE9FF, 0x4C7DD6);
        egg("crescent_revenant", ModEntities.CRESCENT_REVENANT, 0x1A1022, 0x8E44FF);
        egg("ender_demon", ModEntities.ENDER_DEMON, 0x0C0A0E, 0xD0102A);
    }

    private static <T extends Mob> void egg(String name, DeferredHolder<EntityType<?>, EntityType<T>> type, int bg, int fg) {
        Supplier<EntityType<T>> s = type;
        EGGS.add(ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(s, bg, fg, new Item.Properties())));
    }

    private ModItems() {}
}
