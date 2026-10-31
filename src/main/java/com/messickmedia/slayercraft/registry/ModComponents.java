package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.item.BladeSpec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SlayerCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BladeSpec>> BLADE =
            COMPONENTS.register("blade", () -> DataComponentType.<BladeSpec>builder()
                    .persistent(BladeSpec.CODEC)
                    .networkSynchronized(BladeSpec.STREAM_CODEC)
                    .build());

    private ModComponents() {}
}
