package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.world.Squads;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Everyone on the server: whom to travel with, and, at a dojo, whom to cross blades with. */
public final class SquadScreen extends Screen {
    private static final int W = 300, ROW = 24, SHOWN = 7;
    private int top, shape;
    private final List<PlayerInfo> all = new ArrayList<>();
    private int scroll;

    public SquadScreen() { super(Component.translatable("squad.slayercraft.title")); }

    private int asks() { return (Band.invite != null ? 1 : 0) + (Band.duel != null ? 1 : 0); }

    /** Changes when the buttons have to. */
    private int state() { return java.util.Objects.hash(Band.MATES.keySet(), Band.invite, Band.duel, Band.foe, Band.dojo, minecraft.getConnection().getOnlinePlayers().size(), scroll); }

    @Override
    protected void init() {
        all.clear();
        for (PlayerInfo i : minecraft.getConnection().getOnlinePlayers()) if (!i.getProfile().getId().equals(minecraft.player.getUUID())) all.add(i);
        // the squad first
        all.sort(java.util.Comparator.comparing((PlayerInfo i) -> !Band.MATES.containsKey(i.getProfile().getId())).thenComparing(i -> i.getProfile().getName().toLowerCase(java.util.Locale.ROOT)));
        scroll = Math.max(0, Math.min(scroll, all.size() - SHOWN));
        shape = state();
        int rows = Math.max(1, Math.min(SHOWN, all.size())), x = (width - W) / 2;
        top = Math.max(10, (height - (rows + asks()) * ROW - 78) / 2);
        int y = top + 30;
        if (Band.duel != null) { answer(x, y, Squads.DUEL, Band.duel, Squads.NO_DUEL); y += ROW; }
        if (Band.invite != null) { answer(x, y, Squads.JOIN, Band.invite, Squads.REFUSE); y += ROW; }
        for (int i = 0; i < Math.min(SHOWN, all.size()); i++, y += ROW) {
            UUID id = all.get(i + scroll).getProfile().getId();
            if (Band.dojo && Band.foe == null) addRenderableWidget(new Choice(x + W - 66, y, 56, Component.translatable("squad.slayercraft.duel"), false, () -> send(Squads.DUEL, id)));
            if (!Band.MATES.containsKey(id)) addRenderableWidget(new Choice(x + W - 126, y, 56, Component.translatable("squad.slayercraft.invite"), true, () -> send(Squads.INVITE, id)));
        }
        y = bottom() - 26;
        if (!Band.MATES.isEmpty()) addRenderableWidget(new Choice(x + 10, y, 100, Component.translatable("squad.slayercraft.leave"), false, () -> send(Squads.LEAVE, Util.NIL_UUID)));
        addRenderableWidget(new Choice(x + W - 90, y, 80, Component.translatable("squad.slayercraft.close"), false, this::onClose));
    }

    private int bottom() { return top + 64 + (Math.max(1, Math.min(SHOWN, all.size())) + asks()) * ROW; }

    private void answer(int x, int y, int yes, UUID who, int no) {
        addRenderableWidget(new Choice(x + W - 126, y, 56, Component.translatable("squad.slayercraft.yes"), true, () -> { send(yes, who); if (yes == Squads.DUEL) onClose(); }));
        addRenderableWidget(new Choice(x + W - 66, y, 56, Component.translatable("squad.slayercraft.no"), false, () -> send(no, who)));
    }

    public static void send(int what, UUID who) { PacketDistributor.sendToServer(new Net.Social(what, who)); }

    @Override
    public void tick() {
        if (shape != state()) rebuildWidgets();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(dy), all.size() - SHOWN));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int x = (width - W) / 2, y = top + 30;
        Hud.frame(g, x, top, W, bottom() - top, 0xFF2A4468);
        g.drawString(font, title, x + 10, top + 10, 0xFFEAF4FC, false);
        Component where = Component.translatable(Band.foe != null ? "squad.slayercraft.dueling" : Band.dojo ? "squad.slayercraft.at_dojo" : "squad.slayercraft.no_dojo");
        g.drawString(font, where, x + W - 10 - font.width(where), top + 10, Band.dojo ? 0xFFE3C27C : 0xFF6C7A90, false);
        if (Band.duel != null) { ask(g, x, y, "squad.slayercraft.ask.duel", Band.duel, 0xFFB3364A); y += ROW; }
        if (Band.invite != null) { ask(g, x, y, "squad.slayercraft.ask.squad", Band.invite, 0xFF3F8FD8); y += ROW; }
        if (all.isEmpty()) g.drawString(font, Component.translatable("squad.slayercraft.alone"), x + 10, y + 6, 0xFF8FA0B6, false);
        for (int i = 0; i < Math.min(SHOWN, all.size()); i++, y += ROW) {
            PlayerInfo p = all.get(i + scroll);
            Band.Mate m = Band.MATES.get(p.getProfile().getId());
            if (m != null) g.fill(x + 4, y, x + 6, y + 20, 0xFF000000 | (m.style >= 0 ? Style.byId(m.style).light : 0xD8E2EC));
            PlayerFaceRenderer.draw(g, p.getSkin(), x + 10, y + 2, 16);
            g.drawString(font, m != null ? Band.title(m) : Component.literal(p.getProfile().getName()), x + 32, m != null ? y + 1 : y + 6, 0xFFF2F8FD, false);
            if (m != null) {
                boolean same = m.here && m.dim.equals(minecraft.level.dimension().location().toString());
                Component c = !m.here ? Component.translatable("squad.slayercraft.offline") : same ? Component.translatable("objective.slayercraft.distance", (int) m.at.distanceTo(minecraft.player.position())) : Component.translatable("squad.slayercraft.elsewhere");
                g.drawString(font, c, x + 32, y + 11, 0xFF8FA0B6, false);
            }
        }
        super.render(g, mx, my, pt);
    }

    private void ask(GuiGraphics g, int x, int y, String key, UUID who, int color) {
        g.fill(x + 4, y, x + 6, y + 20, color);
        g.drawString(font, Component.translatable(key, Band.name(who)), x + 12, y + 6, 0xFFF2F8FD, false);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Input.SQUAD.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
