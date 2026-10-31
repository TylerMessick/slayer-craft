package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.registry.ModComponents;
import com.messickmedia.slayercraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The only blade that can kill a demon. Its color is the breathing style it was forged for. */
public class NichirinBladeItem extends SwordItem {
    public static final Tier TIER = new Tier() {
        @Override public int getUses() { return 1800; }
        @Override public float getSpeed() { return 8f; }
        @Override public float getAttackDamageBonus() { return 4f; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.SCARLET_INGOT.get()); }
    };

    public NichirinBladeItem(Item.Properties props) {
        super(TIER, props);
    }

    public static BladeSpec spec(ItemStack stack) {
        return stack.getOrDefault(ModComponents.BLADE.get(), BladeSpec.DEFAULT);
    }

    public static ItemStack make(BladeSpec spec) {
        ItemStack s = new ItemStack(ModItems.NICHIRIN.get());
        s.set(ModComponents.BLADE.get(), spec);
        return s;
    }

    @Override
    public Component getName(ItemStack stack) {
        Style style = spec(stack).styleEnum();
        return Component.literal(style.label + " Nichirin Blade").withStyle(s -> s.withColor(TextColor.fromRgb(style.color)));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        BladeSpec spec = spec(stack);
        Style style = spec.styleEnum();
        lines.add(Component.literal(style.title()).withStyle(s -> s.withColor(TextColor.fromRgb(style.color))));
        lines.add(Component.literal("Black blade, " + BladeSpec.GUARDS[Math.floorMod(spec.guard(), 4)].toLowerCase()
                + " guard, " + style.label.toLowerCase() + "-dyed wrap").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("R: unleash form  Z/X: change form  K: Codex").withStyle(ChatFormatting.DARK_GRAY));
    }
}
