package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Changing breathing takes two steps: pick one, then say yes. Each keeps what was learned of it, and this says so. */
public final class SwitchScreen extends Screen {
    private static final int W = 280, ROW = 26;
    private final List<Style> known = new ArrayList<>();
    private Style picked;
    private int top;

    public SwitchScreen(Style ask) {
        super(Component.translatable("switch.slayercraft.title"));
        picked = ask;
        for (Style s : Style.values()) if (ClientState.data.usable(s) && ClientState.data.forms(s) > 0) known.add(s);
    }

    public void pick(Style s) {
        picked = s;
        rebuildWidgets();
    }

    /** What the yes button does. */
    public void yes() {
        if (picked != null) Input.send(Net.STYLE, picked.ordinal());
        onClose();
    }

    @Override
    protected void init() {
        int x = (width - W) / 2;
        top = Math.max(10, (height - known.size() * ROW - 84) / 2);
        for (int i = 0; i < known.size(); i++) {
            Style s = known.get(i);
            if (s == ClientState.data.style) continue;
            addRenderableWidget(new Choice(x + W - 70, top + 29 + i * ROW, 60, Component.translatable(picked == s ? "switch.slayercraft.picked" : "switch.slayercraft.pick"), picked == s, () -> pick(s)));
        }
        int y = top + known.size() * ROW + 56;
        if (picked != null) addRenderableWidget(new Choice(x + 10, y, 150, Component.translatable("switch.slayercraft.yes", picked.title()), true, this::yes));
        addRenderableWidget(new Choice(x + W - 110, y, 100, Component.translatable("switch.slayercraft.no", ClientState.data.style.title()), false, this::onClose));
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        SlayerData d = ClientState.data;
        int x = (width - W) / 2, h = known.size() * ROW + 84;
        Hud.frame(g, x, top, W, h, 0xFF2A4468);
        g.drawString(font, title, x + 10, top + 10, 0xFFEAF4FC, false);
        for (int i = 0; i < known.size(); i++) {
            Style s = known.get(i);
            int y = top + 28 + i * ROW;
            g.fill(x + 4, y, x + 6, y + 22, 0xFF000000 | s.wrap);
            g.drawString(font, d.dark() ? Component.translatable("style.slayercraft.dark." + s.id()) : s.title(), x + 12, y + 2, 0xFF000000 | s.light, false);
            Form f = d.lesson(s);
            Component c = Component.translatable("switch.slayercraft.forms", d.forms(s), s.count());
            if (f != null && f.need > 0) c = c.copy().append("   ").append(Component.translatable("switch.slayercraft.lesson", d.progress(s), f.need));
            g.drawString(font, c, x + 12, y + 12, 0xFF8FA0B6, false);
            if (s == d.style) {
                Component now = Component.translatable("switch.slayercraft.now");
                g.drawString(font, now, x + W - 12 - font.width(now), y + 7, 0xFFE3C27C, false);
            }
        }
        g.drawString(font, Component.translatable(picked == null ? "switch.slayercraft.hint" : "switch.slayercraft.keeps", d.style.title()), x + 10, top + known.size() * ROW + 38, 0xFFC4CCDC, false);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Input.STYLE.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
