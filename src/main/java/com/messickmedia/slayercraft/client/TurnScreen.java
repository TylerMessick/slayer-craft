package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** The king's blood has finished with him, and wants to know: what he already had, gone dark, or something of its own. Three cards; the choice is made once. */
public final class TurnScreen extends Screen {
    private static final int GAP = 8;
    private int picked, age, cw, ch, top;
    private Style own;

    public TurnScreen() { super(Component.translatable("turn.slayercraft.title")); }

    private int left(int i) { return width / 2 - (cw * 3 + GAP * 2) / 2 + i * (cw + GAP); }

    @Override
    protected void init() {
        SlayerData d = ClientState.data;
        own = d.style.art() || d.forms() == 0 ? null : d.style;
        for (Style s : Style.breathings()) if (own == null && d.forms(s) > 0) own = s;
        cw = Math.min(150, (width - 40) / 3);
        ch = Math.min(178, height - 78);
        top = Math.max(34, (height - ch - 30) / 2 + 6);
        for (int i = 0; i < 3; i++) {
            int n = i + 1;
            boolean can = n != SlayerData.DARK || own != null;
            Choice c = new Choice(left(i) + 6, top + ch - 26, cw - 12, Component.translatable(picked == n ? "turn.slayercraft.sure" : can ? "turn.slayercraft.pick" : "turn.slayercraft.cannot"), picked == n, () -> take(n));
            c.active = can;
            addRenderableWidget(c);
        }
    }

    /** Once to pick it up, once more to mean it. */
    public void take(int n) {
        if (n == SlayerData.DARK && own == null) return;
        if (picked == n) {
            Input.send(Net.CHOOSE, n);
            ClientState.turnAt = ClientState.tick;              // until the answer is back
            onClose();
            return;
        }
        picked = n;
        rebuildWidgets();
    }

    @Override public void tick() { age++; if (ClientState.data.nature != SlayerData.UNCHOSEN) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        float k = Mth.clamp((age + pt) / 14f, 0, 1);
        g.fillGradient(0, 0, width, height, (int) (0xD8 * k) << 24 | 0x0A0206, (int) (0xC0 * k) << 24 | 0x3A0412);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.pose().pushPose();
        g.pose().translate(width / 2f, top - 26, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawCenteredString(font, title, 0, 0, 0xFFF0C8CC);
        g.pose().popPose();
        for (int i = 0; i < 3; i++) card(g, i, mx, my, pt);
    }

    private void card(GuiGraphics g, int i, int mx, int my, float pt) {
        int x = left(i), n = i + 1;
        Style s = n == SlayerData.THORN ? Style.THORN : n == SlayerData.SHADOW ? Style.SHADOW : own;
        boolean can = s != null, lit = picked == n || can && mx >= x && mx < x + cw && my >= top && my < top + ch;
        int light = n == SlayerData.DARK ? 0xFFE0344C : 0xFF000000 | s.light;
        int edge = picked == n ? light : lit ? 0xFF8E3A4C : 0xFF3A1A24;
        g.fill(x, top, x + cw, top + 1, edge);
        g.fill(x, top + ch - 1, x + cw, top + ch, edge);
        g.fill(x, top, x + 1, top + ch, edge);
        g.fill(x + cw - 1, top, x + cw, top + ch, edge);
        g.fillGradient(x + 1, top + 1, x + cw - 1, top + ch - 28, 0xB0120409, 0x90200810);
        Component name = n == SlayerData.DARK ? s == null ? Component.translatable("turn.slayercraft.dark") : Component.translatable("style.slayercraft.dark." + s.id()) : Component.translatable("turn.slayercraft." + s.id());
        g.drawString(font, name, x + 8, top + 8, can ? light : 0xFF6E5560, false);
        small(g, Component.translatable(n == SlayerData.DARK ? "turn.slayercraft.dark" : "form.slayercraft.art"), x + 8, top + 19, 0xFFA08890, 1);
        int y = top + 32;
        if (can) {
            int cols = Math.max(4, (cw - 12) / 27);
            for (Form f : s.forms()) {
                int k = f.index;
                if (k >= cols) break;
                g.blit(SlayerCraft.id("textures/gui/" + f.clip + ".png"), x + 8 + k * 27, y, 0, 0, 24, 24, 24, 24);
                if (n == SlayerData.DARK) g.fill(x + 8 + k * 27, y, x + 32 + k * 27, y + 24, 0x70300010);
            }
        }
        y += 31;
        String key = "turn.slayercraft.about." + (n == SlayerData.DARK ? s == null ? "none" : s.id() : s.id());
        small(g, Component.translatable(key), x + 8, y, can ? 0xFFE6D6D8 : 0xFF6E5560, 9);
    }

    private void small(GuiGraphics g, Component c, int x, int y, int color, int most) {
        List<FormattedCharSequence> rows = font.split(c, (int) ((cw - 16) / .75f));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(.75f, .75f, 1);
        for (int i = 0; i < rows.size() && i < most; i++) g.drawString(font, rows.get(i), 0, i * 10, color, false);
        g.pose().popPose();
    }
}
