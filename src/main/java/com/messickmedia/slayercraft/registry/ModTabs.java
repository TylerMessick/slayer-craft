package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SlayerCraft.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.slayercraft"))
            .icon(() -> NichirinBladeItem.make(new BladeSpec(Style.WATER.ordinal(), 0, 0)))
            .displayItems((params, out) -> {
                out.accept(ModItems.FORGE.get());
                out.accept(ModItems.SCARLET_ORE.get());
                out.accept(ModItems.DEEPSLATE_SCARLET_ORE.get());
                out.accept(ModItems.RAW_SCARLET_IRON.get());
                out.accept(ModItems.SCARLET_INGOT.get());
                for (Style s : Style.values()) out.accept(NichirinBladeItem.make(new BladeSpec(s.ordinal(), s.ordinal() % 4, s.ordinal() % 8)));
                out.accept(ModItems.LOWER_MOON_EYE.get());
                out.accept(ModItems.UPPER_MOON_EYE.get());
                out.accept(ModItems.MOON_FRAGMENT.get());
                out.accept(ModItems.SUMMONS.get());
                out.accept(ModItems.PROGENITOR_HEART.get());
                ModItems.EGGS.forEach(e -> out.accept(e.get()));
            }).build());

    private ModTabs() {}
}
