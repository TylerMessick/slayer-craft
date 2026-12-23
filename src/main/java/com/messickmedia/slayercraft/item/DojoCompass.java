package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.world.Teachers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

/** Points to the nearest dojo that teaches one breathing. It finds it by itself the first time it is held; use it to look again from where you are. */
public class DojoCompass extends Item {
    public final Style style;

    public DojoCompass(Style style, Properties p) {
        super(p);
        this.style = style;
    }

    /** Where it points, or null. */
    public static GlobalPos target(ItemStack s) { return s.get(Reg.DOJO.get()); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("item.slayercraft.dojo_compass.looking", style.title()), true);
            find(sp, true);
        }
        return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }

    private static int away(Player p, BlockPos at) { return (int) Math.sqrt(p.distanceToSqr(at.getX() + .5, p.getY(), at.getZ() + .5)); }

    /** Every compass of this kind he carries turns to it. */
    private void find(ServerPlayer p, boolean tell) {
        p.getCooldowns().addCooldown(this, 60);
        Teachers.find(p, style, at -> {
            if (at == null) p.getCooldowns().addCooldown(this, 600);                  // nothing in reach: not asked again for a while
            else for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(this)) p.getInventory().getItem(i).set(Reg.DOJO.get(), GlobalPos.of(Level.OVERWORLD, at));
            if (tell) p.displayClientMessage(at == null ? Component.translatable("item.slayercraft.dojo_compass.none", style.title()) : Component.translatable("item.slayercraft.dojo_compass.away", style.title().withColor(style.light), away(p, at)), true);
        });
    }

    @Override
    public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean held) {
        if (!(e instanceof ServerPlayer p) || !held && p.getOffhandItem() != s || p.tickCount % 40 != 0 || l.dimension() != Level.OVERWORLD) return;
        if (target(s) == null) {
            if (!p.getCooldowns().isOnCooldown(this)) find(p, false);
            return;
        }
        // close by it points at the teacher himself
        if (away(p, target(s).pos()) < 110) l.getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(96, 40, 96), t -> t.style() == style && !t.away()).stream().min(Comparator.comparingDouble(p::distanceToSqr))
                .ifPresent(t -> { if (!t.blockPosition().closerThan(target(s).pos(), 3)) s.set(Reg.DOJO.get(), GlobalPos.of(l.dimension(), t.blockPosition())); });
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean moved) { return moved || !ItemStack.isSameItem(a, b); }

    @Override
    public Component getName(ItemStack s) { return Component.translatable(getDescriptionId()).withColor(style.light); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.slayercraft.dojo_compass.leads", style.title().withColor(style.light)).withStyle(ChatFormatting.GRAY));
        GlobalPos at = target(s);
        out.add((at == null ? Component.translatable("item.slayercraft.dojo_compass.hold") : Component.translatable("item.slayercraft.dojo_compass.at", at.pos().getX(), at.pos().getZ())).withStyle(ChatFormatting.DARK_GRAY));
    }
}
