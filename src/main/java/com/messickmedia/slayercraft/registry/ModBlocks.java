package com.messickmedia.slayercraft.registry;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.block.ForgeBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SlayerCraft.MODID);

    public static final DeferredBlock<Block> SCARLET_ORE = BLOCKS.register("scarlet_ore",
            () -> new DropExperienceBlock(UniformInt.of(1, 3), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final DeferredBlock<Block> DEEPSLATE_SCARLET_ORE = BLOCKS.register("deepslate_scarlet_ore",
            () -> new DropExperienceBlock(UniformInt.of(1, 3), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final DeferredBlock<ForgeBlock> FORGE = BLOCKS.register("swordsmith_forge",
            () -> new ForgeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL).noOcclusion()));

    private ModBlocks() {}
}
