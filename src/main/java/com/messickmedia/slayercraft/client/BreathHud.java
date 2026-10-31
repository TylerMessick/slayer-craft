package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Breath bar and current form, to the right of the hotbar. */
public final class BreathHud {

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        SlayerData d = SlayerCraftClient.DATA;
        ItemStack held = mc.player.getMainHandItem();
        boolean blade = held.getItem() instanceof NichirinBladeItem;
        if (!blade && !d.concentrating) return;

        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        int x = w / 2 + 98, y = h - 24;
        int barW = 92;

        // breath bar
        float frac = Math.max(0, Math.min(1, d.breath / d.maxBreath()));
        g.fill(x - 1, y + 10, x + barW + 1, y + 16, 0xC0101018);
        int fill = (int) (barW * frac);
        g.fill(x, y + 11, x + fill, y + 15, d.concentrating ? 0xFF7FE3FF : 0xFF4FA3E0);
        g.fill(x, y + 11, x + fill, y + 12, 0x60FFFFFF);
        for (int i = 1; i < 10; i++) g.fill(x + barW * i / 10, y + 11, x + barW * i / 10 + 1, y + 15, 0x50101018);

        String tag = d.concentrating ? (d.constant ? "TC: Constant+" : "TC") : (d.constant ? "TC: Constant" : "");
        if (d.mark) tag = tag.isEmpty() ? "Mark" : tag + "  Mark";
        if (!tag.isEmpty()) g.drawString(font, tag, x, y + 18, d.concentrating ? 0x7FE3FF : 0xA0A0A0, true);

        if (blade) {
            Style s = NichirinBladeItem.spec(held).styleEnum();
            int idx = Math.min(d.selected[s.ordinal()], s.forms().size() - 1);
            Form f = s.forms().get(idx);
            boolean locked = !Progression.formUnlocked(d, s, idx);
            long now = mc.level == null ? 0 : mc.level.getGameTime();
            boolean cooling = now < d.cooldownUntil;
            String line = f.name();
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            int color = locked ? 0x808080 : cooling ? (s.color & 0xFEFEFE) >> 1 : s.color;
            g.drawString(font, s.label + " · " + line, 0, 0, color, true);
            g.pose().popPose();
            if (f.cost() > d.breath) g.fill(x + (int) (barW * Math.min(1f, f.cost() / d.maxBreath())), y + 10,
                    x + (int) (barW * Math.min(1f, f.cost() / d.maxBreath())) + 1, y + 16, 0xFFFF5050);
        }
    }

    private BreathHud() {}
}
