package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The only blade that can cut a demon's neck. */
public class NichirinKatana extends SwordItem {
    public static final Tier SCARLET = new Tier() {
        @Override public int getUses() { return 1400; }
        @Override public float getSpeed() { return 7f; }
        @Override public float getAttackDamageBonus() { return 2.5f; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Reg.SCARLET_INGOT.get()); }
    };

    public NichirinKatana(Item.Properties p) {
        super(SCARLET, p.attributes(SwordItem.createAttributes(SCARLET, 3, -2.2f)));
    }

    public static BladeSpec spec(ItemStack s) {
        return s.getOrDefault(Reg.BLADE.get(), BladeSpec.DEFAULT);
    }

    public static ItemStack make(int wrap, int quality) {
        ItemStack s = new ItemStack(Reg.KATANA.get());
        s.set(Reg.BLADE.get(), new BladeSpec(wrap, quality));
        return s;
    }

    public static boolean is(ItemStack s) {
        return s.getItem() instanceof NichirinKatana;
    }

    public static boolean holding(LivingEntity e) {
        return is(e.getMainHandItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        BladeSpec s = spec(stack);
        String grade = s.quality() >= 95 ? "flawless" : s.quality() >= 75 ? "fine" : s.quality() >= 45 ? "sound" : "rough";
        out.add(Component.translatable("item.slayercraft.nichirin_katana.forged", Component.translatable("item.slayercraft.grade." + grade),
                String.format("%.1f", (s.bonus() - 1) * 100)).withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.slayercraft.nichirin_katana.neck").withStyle(ChatFormatting.DARK_GRAY));
    }
}
