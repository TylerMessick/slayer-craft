package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.TrainingBoulder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Set down, it is a stone to cut. Sneak and lift it with an empty hand to take it along. */
public class BoulderItem extends Item {
    public BoulderItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getClickedFace() != Direction.UP) return InteractionResult.FAIL;
        if (c.getLevel().isClientSide) return InteractionResult.SUCCESS;
        TrainingBoulder b = Reg.BOULDER.get().create(c.getLevel());
        if (b == null) return InteractionResult.FAIL;
        Vec3 at = Vec3.atBottomCenterOf(c.getClickedPos().above());
        b.moveTo(at.x, at.y, at.z, c.getHorizontalDirection().getOpposite().toYRot(), 0);
        if (!c.getLevel().noCollision(b)) {
            if (c.getPlayer() != null) c.getPlayer().displayClientMessage(Component.translatable("drill.slayercraft.boulder.room").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        c.getLevel().addFreshEntity(b);
        c.getLevel().playSound(null, b.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.2f, .5f);
        c.getItemInHand().consume(1, c.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("item.slayercraft.training_boulder.tip").withStyle(ChatFormatting.GRAY)); }
}
