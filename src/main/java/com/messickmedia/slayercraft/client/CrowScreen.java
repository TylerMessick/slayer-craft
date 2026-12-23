package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.data.Rank;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** What the crow has to say: the mission under way, or the ones it could send you on. The crow itself hangs in the air above the panel. */
public final class CrowScreen extends Screen {
    private static final int W = 320, H = 148, GOLD = 0xFFE3C27C, RED = 0xFFE0564C, TEXT = 0xFFE9EEF5, DIM = 0xFF8FA0B6;
    private int top, age;

    public CrowScreen() { super(Component.translatable("crow.slayercraft.name")); }

    @Override
    protected void init() {
        Crow.called = true;
        SlayerData d = ClientState.data;
        int x = (width - W) / 2;
        top = height - H - 8;
        if (d.mission != null) addRenderableWidget(new Choice(x + 12, top + H - 26, 110, Component.translatable("crow.slayercraft.drop"), false, () -> send(-1)));
        else if (d.breathes()) {
            addRenderableWidget(new Choice(x + W - 92, top + 58, 80, Component.translatable("crow.slayercraft.take"), true, () -> send(Mission.HUNT.ordinal())));
            boolean fit = d.fit(d.nextMoon());
            Choice six = new Choice(x + W - 92, top + 92, 80, Component.translatable(fit ? "crow.slayercraft.take" : "crow.slayercraft.sealed"), fit, () -> send(Mission.of(d.nextMoon()).ordinal()));
            six.active = fit;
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
        rank(g, d, x + 14, top + 8);
        String line = d.demon() ? "king." + (d.mission != null ? d.mission.moon != null ? "seat" : "prey" : !d.breathes() ? "early" : d.fit(d.nextMoon()) ? "ready" : "again") : d.mission != null ? d.mission.moon != null && d.mission != Mission.LOWER_SIX ? "busy.moon" : "busy." + d.mission.id() : !d.breathes() ? "early" : d.mastered() && d.moons == 0 ? "ready_six" : d.hunts == 0 ? "first" : "again";
        String said = Component.translatable("crow.slayercraft.line." + line).getString();
        List<FormattedCharSequence> rows = font.split(FormattedText.of(said.substring(0, Math.min(said.length(), (int) ((age + pt) * 2.6f)))), W - 28);
        if (d.mission != null || !d.breathes()) {
            for (int i = 0; i < rows.size() && i < 4; i++) g.drawString(font, rows.get(i), x + 14, top + 41 + i * 11, TEXT, false);
            if (d.mission != null) {
                g.drawString(font, Component.translatable("mission.slayercraft." + (d.demon() && d.mission == Mission.HUNT ? "prey" : d.mission.id())), x + 14, top + 90, d.mission.moon != null ? RED : GOLD, false);
                g.drawString(font, Hud.missionLine(d), x + 14, top + 102, DIM, false);
            }
        } else {
            if (!rows.isEmpty()) g.drawString(font, rows.getFirst(), x + 14, top + 41, TEXT, false);
            card(g, x + 14, top + 56, Mission.HUNT, GOLD, d.demon() ? Component.translatable("crow.slayercraft.prey", Math.min(6, 3 + d.blood / 40)) : Component.translatable("crow.slayercraft.hunt", Math.min(7, 3 + d.hunts / 2)));
boolean fit = d.fit(d.nextMoon());
            card(g, x + 14, top + 90, Mission.of(d.nextMoon()), fit ? RED : 0xFF6E5560, Component.translatable(d.demon() ? fit ? "crow.slayercraft.seat" : "crow.slayercraft.seat.sealed" : !d.mastered() ? "crow.slayercraft.six.sealed" : !fit ? "crow.slayercraft.upper.sealed" : "crow.slayercraft." + (d.nextMoon().moon() == 1 ? "six" : d.nextMoon().id())));
        }
        super.render(g, mx, my, pt);
    }

    /** Who he is by now: rank, merit toward the next one, and how deep his breathing goes. */
    private void rank(GuiGraphics g, SlayerData d, int x, int y) {
        if (d.demon()) {
            var b = d.standing();
            var up = com.messickmedia.slayercraft.data.Blood.byId(b.ordinal() + 1);
            int c = 0xFF000000 | b.color(), to = x + W - 28;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(font, "\u9B3C", 0, 0, c, false);
            g.pose().popPose();
            g.drawString(font, b.title(), x + 24, y, c, false);
            Component need = b == up ? Component.translatable("rank.slayercraft.top") : up.seat() ? Component.translatable("objective.slayercraft.seat", up.title()) : Component.translatable("objective.slayercraft.blood", d.blood, up.blood, up.title());
            g.drawString(font, need, to - font.width(need), y, DIM, false);
            bar(g, x + 24, y + 10, to - x - 24, b.seat() ? Integer.bitCount(d.seats) / 12f : up.seat() ? 1 : Mth.clamp((d.blood - b.blood) / (float) (up.blood - b.blood), 0, 1), c);
            return;
        }
        Rank r = d.rank(), next = r.next();
        int color = 0xFF000000 | r.color(), right = x + W - 28, left = x + 24;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, r.sign, 0, 0, color, false);
        g.pose().popPose();
        g.drawString(font, r.title(), left, y, color, false);
        // merit alone does not make a pillar
        Component need = next == null ? Component.translatable("rank.slayercraft.top") : next == Rank.HASHIRA && d.merit >= next.merit ? Component.translatable("rank.slayercraft.gate") : Component.translatable("rank.slayercraft.next", d.merit, next.merit, next.title());
        g.drawString(font, need, right - font.width(need), y, DIM, false);
        float k = next == null ? 1 : Mth.clamp((d.merit - r.merit) / (float) (next.merit - r.merit), 0, 1);
        bar(g, left, y + 10, right - left, k, color);
        int n = d.focus();
        g.pose().pushPose();
        g.pose().translate(left, y + 17, 0);
        g.pose().scale(.75f, .75f, 1);
        g.drawString(font, Component.translatable("focus.slayercraft.level", n), 0, 0, 0xFF000000 | d.style.light, false);
        g.pose().popPose();
        bar(g, left + 118, y + 18, right - left - 118, d.focusing(), 0xFF000000 | d.style.wrap);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float k, int color) {
        g.fill(x, y, x + w, y + 4, 0xFF1A2438);
        g.fill(x, y, x + Math.round(w * k), y + 4, color);
        g.fill(x, y, x + Math.round(w * k), y + 1, 0x50FFFFFF);
    }

    private void card(GuiGraphics g, int x, int y, Mission m, int color, Component what) {
        g.fill(x, y, x + 2, y + 27, color);
        g.drawString(font, Component.translatable("mission.slayercraft." + (ClientState.data.demon() && m == Mission.HUNT ? "prey" : m.id())), x + 8, y + 2, color, false);
        List<FormattedCharSequence> rows = font.split(what, (int) ((W - 132) / .75f));
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 13, 0);
        g.pose().scale(.75f, .75f, 1);
        for (int i = 0; i < rows.size() && i < 2; i++) g.drawString(font, rows.get(i), 0, i * 10, DIM, false);
        g.pose().popPose();
    }
}
