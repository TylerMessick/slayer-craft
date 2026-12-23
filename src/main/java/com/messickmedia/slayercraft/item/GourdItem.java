package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.combat.Training;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Drill;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Blow into it until it bursts. There is always another, and it is bigger. */
public class GourdItem extends Item {
    public GourdItem(Properties p) { super(p); }

    public static int size(ItemStack s) { return s.getOrDefault(Reg.SIZE.get(), 0); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(s);
        if (player instanceof ServerPlayer p) {
            s.set(Reg.SIZE.get(), Drill.size(Reg.data(p).gourds));
            Training.start(p, Drill.GOURD, null);
        }
        return InteractionResultHolder.consume(s);
    }

    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean moved) { return moved || !ItemStack.isSameItem(a, b); }
    @Override public String getDescriptionId(ItemStack s) { return super.getDescriptionId(s) + (size(s) == 0 ? "" : size(s) == 1 ? ".big" : ".great"); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("item.slayercraft.training_gourd.tip").withStyle(ChatFormatting.GRAY)); }
}
