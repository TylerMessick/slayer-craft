package com.messickmedia.slayercraft.block;

import com.messickmedia.slayercraft.combat.Training;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Drill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A place to sit and do nothing, which is harder than it sounds. */
public class MatBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(2, 1, 2, 14, 3, 14));

    public MatBlock(Properties p) { super(p); }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP); }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos q) { return d == Direction.DOWN && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && Reg.data(p).drill == Drill.NONE) {
            for (Player o : l.players()) if (o != p && Reg.data(o).drill == Drill.MEDITATE && o.blockPosition().equals(pos)) return InteractionResult.CONSUME;
            if (!l.getBlockState(pos.above()).getCollisionShape(l, pos.above()).isEmpty()) return InteractionResult.CONSUME;
            if (Reg.data(p).slayer()) {
                p.connection.teleport(pos.getX() + .5, pos.getY() + 3 / 16.0, pos.getZ() + .5, p.getYRot(), 4);
                p.setOnGround(true);
            }
            Training.start(p, Drill.MEDITATE, null);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
