package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Rank;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** The squad as this client knows it: who is in it, and a mark on the screen for each of them, through walls and at any distance. */
public final class Band {
    public static final class Mate {
        public String name;
        public boolean here;
        public String dim = "";
        public Vec3 at = Vec3.ZERO, was = Vec3.ZERO;
        public float hp;
        public int rank, style, heard;
    }

    public static final Map<UUID, Mate> MATES = new LinkedHashMap<>();
    public static UUID invite, duel, foe;
    public static boolean dojo;
    private static final Matrix4f VIEW = new Matrix4f(), LENS = new Matrix4f();
    private static Vec3 cam = Vec3.ZERO;
    /** For the test client: how many marks the last frame drew. */
    public static int drawn;

    static void init(IEventBus bus) {
        bus.addListener((RenderLevelStageEvent e) -> {
            if (MATES.isEmpty() && foe == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
            VIEW.set(e.getModelViewMatrix());
            LENS.set(e.getProjectionMatrix());
            cam = e.getCamera().getPosition();
        });
    }

    static void clear() {
        MATES.clear();
        invite = duel = foe = null;
        dojo = false;
    }

    static void hear(CompoundTag t) {
        Map<UUID, Mate> old = new LinkedHashMap<>(MATES);
        MATES.clear();
        for (Tag g : t.getList("mates", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) g;
            UUID id = c.getUUID("id");
            Mate m = old.getOrDefault(id, new Mate());
            m.name = c.getString("name");
            boolean new_ = !m.here || !m.dim.equals(c.getString("dim"));
            m.here = c.contains("x");
            m.dim = c.getString("dim");
            Vec3 at = new Vec3(c.getFloat("x"), c.getFloat("y"), c.getFloat("z"));
            m.was = new_ || at.distanceToSqr(m.at) > 1000 ? at : m.at;
            m.at = at;
            m.hp = c.getFloat("hp");
            m.rank = c.getInt("rank");
            m.style = c.getInt("style");
            m.heard = ClientState.tick;
            MATES.put(id, m);
        }
        invite = t.hasUUID("invite") ? t.getUUID("invite") : null;
        duel = t.hasUUID("duel") ? t.getUUID("duel") : null;
        foe = t.hasUUID("foe") ? t.getUUID("foe") : null;
        dojo = t.getBoolean("dojo");
    }

    static String name(UUID id) {
        PlayerInfo i = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(id);
        return i != null ? i.getProfile().getName() : MATES.containsKey(id) ? MATES.get(id).name : "?";
    }

    // ---------------------------------------------------------------- on the screen
    static void render(GuiGraphics g, Minecraft mc, float pt) {
        drawn = 0;
        ask(g, mc);
        String here = mc.level.dimension().location().toString();
        for (var e : MATES.entrySet()) {
            Mate m = e.getValue();
            if (!m.here || !m.dim.equals(here)) continue;
            Player p = mc.level.getPlayerByUUID(e.getKey());
            Vec3 at = p != null ? p.getPosition(pt) : m.was.lerp(m.at, Mth.clamp((ClientState.tick + pt - m.heard) / 10f, 0, 1));
            mark(g, mc, m, at.add(0, p != null ? p.getBbHeight() + .62 : 2.4, 0), p != null && !p.isInvisible() && p.distanceTo(mc.player) < 40 && mc.player.hasLineOfSight(p));
            drawn++;
        }
    }

    private static void mark(GuiGraphics g, Minecraft mc, Mate m, Vec3 at, boolean near) {
        Vector4f v = new Vector4f((float) (at.x - cam.x), (float) (at.y - cam.y), (float) (at.z - cam.z), 1);
        VIEW.transform(v);
        LENS.transform(v);
        int w = g.guiWidth(), h = g.guiHeight();
        float nx = v.w == 0 ? 0 : v.x / Math.abs(v.w), ny = v.w == 0 ? 0 : v.y / Math.abs(v.w);
        boolean out = v.w <= 0 || Math.abs(nx) > .94f || Math.abs(ny) > .88f;
        float ang = 0;
        if (out) {
            // at the edge, on the side he is on
            float l = Math.max(Math.abs(nx) / .94f, Math.abs(ny) / .84f);
            if (l < 1e-4f) { nx = 0; ny = -1; l = 1 / .84f; }
            nx /= l;
            ny /= l;
            ang = (float) Math.toDegrees(Math.atan2(-ny * h, nx * w));
        }
        float x = (nx * .5f + .5f) * w, y = (.5f - ny * .5f) * h;
        int color = 0xFF000000 | (m.style >= 0 ? Style.byId(m.style).light : 0xD8E2EC);
        double far = at.distanceTo(cam);
        PoseStack s = g.pose();
        s.pushPose();
        s.translate(x, y, 0);
        if (out) {
            s.pushPose();
            s.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(ang + 90));
            for (int i = 0; i < 6; i++) g.fill(-i, -8 + i, i + 1, -7 + i, color);
            s.popPose();
            // the words go inward from the edge
            s.translate(nx > .8f ? -30 : nx < -.8f ? 30 : 0, ny > .7f ? 12 : ny < -.7f ? -22 : 2, 0);
        }
        s.scale(.8f, .8f, 1);
        if (!near || out) {
            // his name already hangs over him when he is close and in sight
            Component n = Component.literal(m.name);
            int half = mc.font.width(n) / 2;
            g.fill(-half - 3, -2, half + 3, 9, 0x90060C16);
            g.drawString(mc.font, n, -half, 0, color, false);
            String d = (int) far + "m";
            g.drawString(mc.font, d, -mc.font.width(d) / 2, 15, 0xFFB9C6D6, true);
        }
        g.fill(-16, 10, 16, 13, 0xC0060C16);
        g.fill(-15, 11, -15 + Math.round(30 * Mth.clamp(m.hp, 0, 1)), 12, m.hp > .5f ? 0xFF7ED08A : m.hp > .25f ? 0xFFE3C27C : 0xFFE0564C);
        s.popPose();
    }

    /** Someone is waiting for an answer. */
    private static void ask(GuiGraphics g, Minecraft mc) {
        if (mc.screen instanceof SquadScreen || invite == null && duel == null) return;
        KeyMapping k = Input.SQUAD;
        Component c = Component.translatable(duel != null ? "hud.slayercraft.duel_asked" : "hud.slayercraft.squad_asked", name(duel != null ? duel : invite), k.getTranslatedKeyMessage());
        int w = mc.font.width(c) + 16, x = (g.guiWidth() - w) / 2, y = 44;
        Hud.frame(g, x, y, w, 18, duel != null ? 0xFFB3364A : 0xFF3F8FD8);
        g.drawString(mc.font, c, x + 8, y + 5, 0xFFF2F8FD, false);
    }

    static Component title(Mate m) { return m.rank < 0 ? Component.literal(m.name) : m.rank >= 100 ? com.messickmedia.slayercraft.data.Blood.byId(m.rank - 100).title().withColor(com.messickmedia.slayercraft.data.Blood.byId(m.rank - 100).color()).append(Component.literal("  " + m.name).withColor(0xFFFFFF)) : Rank.byId(m.rank).title().withColor(Rank.byId(m.rank).color()).append(Component.literal("  " + m.name).withColor(0xFFFFFF)); }

    private Band() {}
}
