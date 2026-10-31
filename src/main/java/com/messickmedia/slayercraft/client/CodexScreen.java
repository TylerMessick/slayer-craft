package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Moons;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** K: rank, progress, every style and the requirements for each form. Click a form to select it. */
public class CodexScreen extends Screen {
    private Style shown;
    private int listX, listY;
    private static final int ROW = 12;

    public CodexScreen() {
        super(Component.literal("Slayer Codex"));
        ItemStack held = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem();
        shown = held.getItem() instanceof NichirinBladeItem ? NichirinBladeItem.spec(held).styleEnum() : Style.WATER;
    }

    @Override
    protected void init() {
        int left = width / 2 - 200;
        int top = 30;
        Style[] styles = Style.values();
        for (int i = 0; i < styles.length; i++) {
            Style s = styles[i];
            addRenderableWidget(Button.builder(Component.literal(s.label), b -> shown = s)
                    .bounds(left + (i / 7) * 62, top + (i % 7) * 16, 60, 15).build());
        }
        listX = left + 134;
        listY = top + 56;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        SlayerData d = SlayerCraftClient.DATA;
        int x = listX, y = 30;

        g.drawString(font, "Slayer Codex", width / 2 - 200, 14, 0xFFFFFF, true);
        String rank = "Rank: " + Progression.rankName(d.rank);
        g.drawString(font, rank, x, y, 0xE8C547, true);
        int next = Math.min(Progression.HASHIRA, d.rank + 1);
        int lo = Progression.XP_FOR_RANK[d.rank], hi = Progression.XP_FOR_RANK[next];
        float frac = d.rank >= Progression.HASHIRA ? 1f : Math.min(1f, (d.xp - lo) / (float) Math.max(1, hi - lo));
        g.fill(x + 90, y + 2, x + 190, y + 6, 0xC0101018);
        g.fill(x + 90, y + 2, x + 90 + (int) (100 * frac), y + 6, 0xFFE8C547);
        g.drawString(font, d.xp + " XP" + (d.rank < Progression.HASHIRA ? " / " + hi : ""), x + 196, y, 0xA0A0A0, false);

        String tc = d.constant ? "Total Concentration: Constant" : d.rank < Progression.CONSTANT_RANK
                ? "Total Concentration: Constant (reach " + Progression.rankName(Progression.CONSTANT_RANK) + ")"
                : "Total Concentration: " + Math.min(100, d.concentrationTicks * 100 / Progression.CONSTANT_TICKS) + "% to Constant";
        g.drawString(font, tc, x, y + 20, d.constant ? 0x7FE3FF : 0xA0A0A0, false);
        g.drawString(font, d.mark ? "Slayer Mark: awakened" : "Slayer Mark: dormant (Hashira, near death, near a Moon)",
                x, y + 31, d.mark ? 0xFF4050 : 0x808080, false);

        // Moons
        int mx = width / 2 - 200, my0 = 30 + 7 * 16 + 8;
        g.drawString(font, "Moons slain", mx, my0, 0xC0C0C0, false);
        for (int i = 0; i < 13; i++) {
            int cx = mx + (i % 7) * 14, cy = my0 + 11 + (i / 7) * 12;
            boolean dead = d.hasDefeated(i);
            int col = dead ? (i == Moons.ENDER ? 0xFF8E44FF : Moons.isUpper(i) ? 0xFFE04040 : 0xFFE0A040) : 0xFF303036;
            g.fill(cx, cy, cx + 10, cy + 9, col);
            if (mouseX >= cx && mouseX < cx + 10 && mouseY >= cy && mouseY < cy + 9) {
                g.renderTooltip(font, Component.literal(Moons.full(i) + (dead ? " (slain)" : "")), mouseX, mouseY);
            }
        }

        // Forms of the shown style
        Style s = shown;
        int fy = listY;
        String lock = Progression.styleLock(d, s);
        g.drawString(font, s.title(), x, fy - 13, s.color, true);
        if (lock != null) g.drawString(font, "Forge requirement: " + lock, x + font.width(s.title()) + 8, fy - 13, 0xC05050, false);
        List<Form> forms = s.forms();
        for (int i = 0; i < forms.size(); i++) {
            Form f = forms.get(i);
            String why = Progression.formLock(d, s, i);
            boolean sel = d.selected[s.ordinal()] == i;
            int ry = fy + i * ROW;
            int col = why == null ? (sel ? 0xFFFFFF : s.color) : 0x707070;
            g.fill(x - 6, ry + 2, x - 2, ry + 6, why == null ? 0xFF60C060 : 0xFF703030);
            g.drawString(font, (sel ? "> " : "") + f.fullName(), x, ry, col, false);
            if (mouseX >= x - 6 && mouseX < x + 300 && mouseY >= ry - 1 && mouseY < ry + ROW - 1) {
                g.renderTooltip(font, Component.literal(why == null
                        ? "Used " + d.uses(s, i) + "x · " + f.cost() + " breath · click to select"
                        : "Locked: " + why), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int i = (int) ((my - listY + 1) / ROW);
        if (mx >= listX && my >= listY && i >= 0 && i < shown.forms().size()) {
            ItemStack held = Minecraft.getInstance().player.getMainHandItem();
            if (held.getItem() instanceof NichirinBladeItem && NichirinBladeItem.spec(held).styleEnum() == shown) {
                SlayerCraftClient.send(Net.Action.SELECT, i);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
