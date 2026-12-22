package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** What the crow has to say: the mission under way, or the ones it could send you on. The crow itself hangs in the air above the panel. */
public final class CrowScreen extends Screen {
    private static final int W = 320, H = 132, GOLD = 0xFFE3C27C, RED = 0xFFE0564C, TEXT = 0xFFE9EEF5, DIM = 0xFF8FA0B6;
    private int top, age;

    CrowScreen() { super(Component.translatable("crow.slayercraft.name")); }

    @Override
    protected void init() {
        Crow.called = true;
        SlayerData d = ClientState.data;
        int x = (width - W) / 2;
        top = height - H - 8;
        if (d.mission != null) addRenderableWidget(new Choice(x + 12, top + H - 26, 110, Component.translatable("crow.slayercraft.drop"), false, () -> send(-1)));
        else if (d.breathes()) {
            addRenderableWidget(new Choice(x + W - 92, top + 42, 80, Component.translatable("crow.slayercraft.take"), true, () -> send(Mission.HUNT.ordinal())));
            Choice six = new Choice(x + W - 92, top + 76, 80, Component.translatable(d.mastered() ? "crow.slayercraft.take" : "crow.slayercraft.sealed"), d.mastered(), () -> send(Mission.LOWER_SIX.ordinal()));
            six.active = d.mastered();
            addRenderableWidget(six);
        }
        addRenderableWidget(new Choice(x + W - 92, top + H - 26, 80, Component.translatable("teacher.slayercraft.leave"), false, this::onClose));
        if (age == 0) Crow.speak(.7f);
    }

    private void send(int mission) {
        Input.send(Net.MISSION, mission);
        onClose();
    }

    @Override public void tick() { age++; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void removed() { Crow.called = false; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Input.CROW.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        SlayerData d = ClientState.data;
        int x = (width - W) / 2;
        Hud.frame(g, x, top, W, H, 0xFF2A4468);
        g.fill(x + 1, top + 1, x + 4, top + H - 1, 0xFF3A3F55);
        g.drawString(font, title, x + 14, top + 9, 0xFFC4CCDC, false);
        String line = d.mission != null ? "busy." + d.mission.id() : !d.breathes() ? "early" : d.mastered() && d.lowerSix == 0 ? "ready_six" : d.hunts == 0 ? "first" : "again";
        String said = Component.translatable("crow.slayercraft.line." + line).getString();
        List<FormattedCharSequence> rows = font.split(FormattedText.of(said.substring(0, Math.min(said.length(), (int) ((age + pt) * 2.6f)))), W - 28);
        if (d.mission != null || !d.breathes()) {
            for (int i = 0; i < rows.size() && i < 4; i++) g.drawString(font, rows.get(i), x + 14, top + 24 + i * 11, TEXT, false);
            if (d.mission != null) {
                g.drawString(font, Component.translatable("mission.slayercraft." + d.mission.id()), x + 14, top + 74, d.mission == Mission.LOWER_SIX ? RED : GOLD, false);
                g.drawString(font, Hud.missionLine(d), x + 14, top + 86, DIM, false);
            }
        } else {
            if (!rows.isEmpty()) g.drawString(font, rows.getFirst(), x + 14, top + 24, TEXT, false);
            card(g, x + 14, top + 40, Mission.HUNT, GOLD, Component.translatable("crow.slayercraft.hunt", Math.min(7, 3 + d.hunts / 2)));
            card(g, x + 14, top + 74, Mission.LOWER_SIX, d.mastered() ? RED : 0xFF6E5560, d.mastered() ? Component.translatable("crow.slayercraft.six") : Component.translatable("crow.slayercraft.six.sealed"));
        }
        super.render(g, mx, my, pt);
    }

    private void card(GuiGraphics g, int x, int y, Mission m, int color, Component what) {
        g.fill(x, y, x + 2, y + 27, color);
        g.drawString(font, Component.translatable("mission.slayercraft." + m.id()), x + 8, y + 2, color, false);
        List<FormattedCharSequence> rows = font.split(what, (int) ((W - 132) / .75f));
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 13, 0);
        g.pose().scale(.75f, .75f, 1);
        for (int i = 0; i < rows.size() && i < 2; i++) g.drawString(font, rows.get(i), 0, i * 10, DIM, false);
        g.pose().popPose();
    }
}
