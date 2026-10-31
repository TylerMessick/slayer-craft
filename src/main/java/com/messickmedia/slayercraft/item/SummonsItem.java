package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.demon.EnderDemon;
import com.messickmedia.slayercraft.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Calls the Ender Demon. Needs every Upper Moon slain, the Overworld, and night. */
public class SummonsItem extends Item {
    public SummonsItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);
        SlayerData d = ModAttachments.get(player);
        boolean allUpper = (d.defeated & 0xFC0) == 0xFC0;
        if (!allUpper && !player.isCreative()) {
            player.displayClientMessage(Component.literal("The Ender Demon will not answer while an Upper Moon still lives.").withStyle(ChatFormatting.DARK_RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level.dimension() != Level.OVERWORLD || !EnderDemon.isNight(sl)) {
            player.displayClientMessage(Component.literal("It only answers beneath the open night sky of the Overworld.").withStyle(ChatFormatting.DARK_RED), true);
            return InteractionResultHolder.fail(stack);
        }
        EnderDemon.summon(sl, player);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Use at night once all six Upper Moons have fallen.").withStyle(ChatFormatting.DARK_RED));
        lines.add(Component.literal("Survive until dawn.").withStyle(ChatFormatting.GRAY));
    }
}
