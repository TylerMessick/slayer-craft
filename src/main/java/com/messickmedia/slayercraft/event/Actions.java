package com.messickmedia.slayercraft.event;

import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.FormEngine;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.net.Net;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.messickmedia.slayercraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Server side of every key press and the forge request. */
public final class Actions {

    public static void handle(ServerPlayer p, int action, int arg) {
        SlayerData d = ModAttachments.get(p);
        switch (action) {
            case Net.Action.UNLEASH -> unleash(p, d);
            case Net.Action.PREV -> cycle(p, d, -1);
            case Net.Action.NEXT -> cycle(p, d, 1);
            case Net.Action.CONCENTRATE -> {
                d.concentrating = !d.concentrating;
                d.markDirty();
                p.displayClientMessage(Component.literal(d.concentrating ? "Total Concentration Breathing" : "You let your breathing settle")
                        .withStyle(d.concentrating ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
            }
            case Net.Action.CROW -> Missions.callCrow(p);
            case Net.Action.SELECT -> {
                Style s = heldStyle(p);
                if (s != null && Progression.formUnlocked(d, s, arg)) {
                    d.selected[s.ordinal()] = arg;
                    d.markDirty();
                    announce(p, s, arg);
                }
            }
            default -> { }
        }
    }

    static Style heldStyle(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        return held.getItem() instanceof NichirinBladeItem ? NichirinBladeItem.spec(held).styleEnum() : null;
    }

    static void announce(ServerPlayer p, Style s, int idx) {
        Form f = s.forms().get(idx);
        p.displayClientMessage(Component.literal(s.label + " Breathing, " + f.fullName())
                .withStyle(st -> st.withColor(TextColor.fromRgb(s.color))), true);
    }

    static void cycle(ServerPlayer p, SlayerData d, int dir) {
        Style s = heldStyle(p);
        if (s == null) return;
        List<Form> forms = s.forms();
        int cur = d.selected[s.ordinal()];
        for (int i = 1; i <= forms.size(); i++) {
            int next = Math.floorMod(cur + dir * i, forms.size());
            if (Progression.formUnlocked(d, s, next)) {
                d.selected[s.ordinal()] = next;
                d.markDirty();
                announce(p, s, next);
                return;
            }
        }
    }

    static void unleash(ServerPlayer p, SlayerData d) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof NichirinBladeItem)) {
            p.displayClientMessage(Component.literal("Breathing forms need a Nichirin blade in hand.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Style s = NichirinBladeItem.spec(held).styleEnum();
        int idx = d.selected[s.ordinal()];
        if (idx >= s.forms().size()) idx = 0;
        String lock = Progression.formLock(d, s, idx);
        if (lock != null) {
            idx = 0;
            d.selected[s.ordinal()] = 0;
            p.displayClientMessage(Component.literal("Locked: " + lock).withStyle(ChatFormatting.RED), true);
            return;
        }
        long now = p.level().getGameTime();
        if (now < d.cooldownUntil) return;
        Form f = s.forms().get(idx);
        if (d.breath < f.cost()) {
            p.displayClientMessage(Component.literal("Out of breath").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        d.breath -= f.cost();
        d.cooldownUntil = now + f.cooldown();
        d.uses[s.ordinal()][idx]++;

        float base = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float mult = 1f + 0.04f * d.rank;
        if (ServerEvents.markActive(p, d)) mult *= 1.3f;
        if (s == Style.WATER && now < d.fluxUntil) mult *= 1f + 0.12f * d.fluxStacks;
        if ("flux".equals(f.special())) {
            d.fluxStacks = Math.min(5, (now < d.fluxUntil ? d.fluxStacks : 0) + 1);
            d.fluxUntil = now + 200;
        }
        FormEngine.cast(p, s, f, base * mult);
        held.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
        Progression.addXp(p, d, 1);
        d.markDirty();

        // Newly unlocked follow-up form?
        if (idx + 1 < s.forms().size() && d.uses[s.ordinal()][idx] == Progression.requiredPrevUses(idx + 1)
                && Progression.formUnlocked(d, s, idx + 1)) {
            p.sendSystemMessage(Component.literal("New form mastered: " + s.label + " Breathing, " + s.forms().get(idx + 1).fullName())
                    .withStyle(st -> st.withColor(TextColor.fromRgb(s.color))));
        }
    }

    // ------------------------------------------------------------------ forging

    public static final int INGOTS = 3;

    public static void forge(ServerPlayer p, BlockPos pos, int styleId, int guard, int wrap) {
        if (p.distanceToSqr(pos.getCenter()) > 36) return;
        if (!(p.level().getBlockEntity(pos) instanceof ForgeBlockEntity be) || be.busy()) return;
        SlayerData d = ModAttachments.get(p);
        Style s = Style.byId(styleId);
        String lock = Progression.styleLock(d, s);
        if (lock != null && !p.isCreative()) {
            p.displayClientMessage(Component.literal(s.title() + ": " + lock).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!p.isCreative()) {
            if (count(p.getInventory(), ModItems.SCARLET_INGOT.get()) < INGOTS || count(p.getInventory(), Items.STRING) < 1) {
                p.displayClientMessage(Component.literal("You need " + INGOTS + " Scarlet Crimson Iron Ingots and 1 String.").withStyle(ChatFormatting.RED), true);
                return;
            }
            take(p.getInventory(), ModItems.SCARLET_INGOT.get(), INGOTS);
            take(p.getInventory(), Items.STRING, 1);
        }
        be.start(new BladeSpec(s.ordinal(), Math.floorMod(guard, 4), Math.floorMod(wrap, 8)), p.getUUID());
    }

    static int count(Inventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) n += st.getCount();
        }
        return n;
    }

    static void take(Inventory inv, Item item, int amount) {
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) {
                int t = Math.min(amount, st.getCount());
                st.shrink(t);
                amount -= t;
            }
        }
        inv.setChanged();
    }

    private Actions() {}
}
