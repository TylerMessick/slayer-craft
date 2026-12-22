package com.messickmedia.slayercraft.block;

import com.messickmedia.slayercraft.core.Reg;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small hearth with an anvil on a stump. Everything happens in the world: no menu. */
public class ForgeBlock extends BaseEntityBlock {
    public static final MapCodec<ForgeBlock> CODEC = simpleCodec(ForgeBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(1, 8, 4, 16, 15.2, 12));

    public ForgeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<ForgeBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new ForgeBlockEntity(p, s); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return createTickerHelper(t, Reg.FORGE_ENTITY.get(), ForgeBlockEntity::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(l.getBlockEntity(pos) instanceof ForgeBlockEntity f)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return f.use(p, stack) ? ItemInteractionResult.sidedSuccess(l.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        return l.getBlockEntity(pos) instanceof ForgeBlockEntity f && f.use(p, ItemStack.EMPTY) ? InteractionResult.sidedSuccess(l.isClientSide) : InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos pos, BlockState now, boolean moved) {
        if (!s.is(now.getBlock()) && l.getBlockEntity(pos) instanceof ForgeBlockEntity f) f.drop();
        super.onRemove(s, l, pos, now, moved);
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        boolean front = r.nextBoolean();
        double x = p.getX() + .16 + r.nextDouble() * .68, z = p.getZ() + (front ? .16 + r.nextDouble() * .1 : .74 + r.nextDouble() * .1);
        if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.SMALL_FLAME, x, p.getY() + 0.5, z, 0, 0.004, 0);
        if (r.nextInt(5) == 0) l.addParticle(ParticleTypes.SMOKE, x, p.getY() + 0.6, z, 0, 0.02, 0);
        if (r.nextInt(24) == 0) l.playLocalSound(x, p.getY() + .5, z, net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 0.9f, false);
    }
}
