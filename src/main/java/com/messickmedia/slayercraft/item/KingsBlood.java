package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.combat.Kin;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** What the Upper Moons were given, and carry. Drink it and you are one of them. */
public final class KingsBlood extends Item {
    public KingsBlood(Properties p) { super(p); }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 60; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { return ItemUtils.startUsingInstantly(l, p, h); }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
        if (e instanceof ServerPlayer p) {
            Kin.drink(p);
            s.consume(1, p);
        }
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        for (int i = 0; i < 3; i++) out.add(Component.translatable("item.slayercraft.kings_blood.tip" + i).withStyle(i == 2 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }
}
