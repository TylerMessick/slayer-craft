package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;

/** Quiet by default: breath and form while the katana is out, the next step on the path, and the demon's stance. */
final class Hud {
    private static final int INK = 0xE60A1220, EDGE = 0xFF2A4468, DIM = 0xFF8FA0B6;
    /** Breath bar and its light, for each style. */
    private static final int[] BREATHS = {0xFF4FA6EC, 0xFF86B4B6, 0xFFE8641C, 0xFFEFB424, 0xFF9A68DC, 0xFF5FAE6E, 0xFFC02444, 0xFF7458C0}, PALES = {0xFFBFE4FA, 0xFFE8F6F5, 0xFFFFD27A, 0xFFFFF2B8, 0xFFEBD2FF, 0xFFDDF5BE, 0xFFFFB0BA, 0xFFD6C8FF};
    /** The same for those who breathe as demons. */
    private static final int[] DARKS = {0xFF9A1830, 0xFF6A5E80, 0xFF8A28D0, 0xFFE02430, 0xFF6AA820, 0xFFA89474}, GLEAMS = {0xFFFF8A7A, 0xFFD8CCE8, 0xFFE8B4FF, 0xFFFFA890, 0xFFDCFF90, 0xFFFFF4DC};
    private static int BREATH = BREATHS[0], PALE = PALES[0];
    private static final ResourceLocation[] ICONS = new ResourceLocation[Form.values().length];
    private static final ResourceLocation LOCK = SlayerCraft.id("textures/gui/form_locked.png");
    private static float shownBreath = 100, stance;

    static {
        for (Form f : Form.values()) ICONS[f.ordinal()] = SlayerCraft.id("textures/gui/" + f.clip + ".png");
    }

    static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        float pt = dt.getGameTimeDeltaPartialTick(false), frame = Math.min(1, dt.getGameTimeDeltaTicks());
        SlayerData d = ClientState.data;
        boolean dark = d.dark() && !d.style.art();
        BREATH = (dark ? DARKS : BREATHS)[d.style.ordinal()];
        PALE = (dark ? GLEAMS : PALES)[d.style.ordinal()];
        boolean blade = Input.ready(mc.player);
        stance = Mth.lerp(Math.min(1, frame * .6f), stance, Input.stance() ? 1 : 0);
        shownBreath = Mth.lerp(Math.min(1, frame * .35f), shownBreath, d.breath);
        if (blade && Drills.kind == com.messickmedia.slayercraft.data.Drill.NONE && d.forms() > 0 && !(mc.screen instanceof TeacherScreen) && (stance < .35f || g.guiWidth() / 2 - 91 >= 150)) breath(g, mc, d, pt);
        if (stance > .02f) strip(g, mc, d);
        g.pose().pushPose();
        g.pose().translate(0, Marks.top - 10, 0);
        mission(g, mc, d, objective(g, mc, d));
        g.pose().popPose();
        foe(g, mc);
        asleep(g, mc, pt);
        Band.render(g, mc, pt);
        Drills.render(g, mc, pt, BREATH, PALE);
        clash(g, mc, pt);
        forge(g, mc, pt);
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int border) {
        g.fill(x, y, x + w, y + h, INK);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    static void icon(GuiGraphics g, Form f, boolean known, int x, int y) {
        // the dark side of a breathing has the same picture with the light gone out of it
        boolean dark = known && ClientState.data.dark() && !f.style.art();
        if (dark) { int c = DARKS[f.style.ordinal()]; g.setColor(.35f + .65f * (c >> 16 & 255) / 255f, .30f + .5f * (c >> 8 & 255) / 255f, .30f + .5f * (c & 255) / 255f, 1); }
        g.blit(known ? ICONS[f.ordinal()] : LOCK, x, y, 0, 0, 24, 24, 24, 24);
        if (dark) g.setColor(1, 1, 1, 1);
    }

    private static void small(GuiGraphics g, Font f, Component c, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(.75f, .75f, 1);
        g.drawString(f, c, 0, 0, color, true);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- bottom left: chosen form and breath
    private static void breath(GuiGraphics g, Minecraft mc, SlayerData d, float pt) {
        // clear of the hotbar: beside it when there is room, above its height when there is not
        int x = 10, y = g.guiHeight() - 42;
        if (g.guiWidth() / 2 - 91 < 150) {
            // a slayer of rank has more hearts than one row holds
            int rows = Mth.ceil((mc.player.getMaxHealth() + mc.player.getAbsorptionAmount()) / 20f), high = 39 + 10 + (rows - 1) * Math.max(10 - (rows - 2), 3) + (mc.player.getArmorValue() > 0 ? 10 : 0);
            y = g.guiHeight() - Math.max(88, high + 40);
        }
        Form f = d.chosen();
        int since = ClientState.tick - ClientState.refusedAt;
        boolean no = since < 12 && since / 3 % 2 == 0;
        frame(g, x, y, 30, 30, no ? 0xFFD0485A : EDGE);
        icon(g, f, true, x + 3, y + 3);
        int busy = ClientState.busy();
        if (busy > 0 && ClientState.form != null) {
            int h = (int) (28 * Math.min(1, (busy - pt) / (ClientState.form.lock(ClientState.step) - 4f)));
            g.fill(x + 1, y + 29 - h, x + 29, y + 29, 0x90060C16);
        }
        small(g, mc.font, f.title(d.dark()), x + 35, y + 3, 0xFFEAF4FC);
        int w = 96, by = y + 13;
        g.fill(x + 34, by, x + 36 + w, by + 9, INK);
        int fill = Math.round(w * shownBreath / d.maxBreath());
        g.fill(x + 35, by + 1, x + 35 + fill, by + 8, BREATH);
        g.fill(x + 35, by + 1, x + 35 + fill, by + 2, PALE);
        // a small swell runs along the surface
        for (int i = 0; i < fill; i += 1) if (Math.sin(i * .35 + (ClientState.tick + pt) * .18) > .72) g.fill(x + 35 + i, by + 2, x + 36 + i, by + 3, PALE);
        // Total Concentration: a mark for each level, and a line of light over the bar that lengthens as the breath settles into a fight
        if (d.flow > .02f) {
            int run = Math.round(w * d.flow), glow = d.flow >= 1 && (ClientState.tick / 4) % 2 == 0 ? 0xFFFFFFFF : PALE;
            g.fill(x + 35, by - 1, x + 35 + run, by, glow);
            g.fill(x + 35, by + 9, x + 35 + run, by + 10, glow);
        }
        for (int i = 0; i < 5; i++) {
            int px = x + 38 + w + i * 5;
            g.fill(px, by + 2, px + 4, by + 7, INK);
            g.fill(px + 1, by + 3, px + 3, by + 6, i < d.focus() ? BREATH : 0xFF2C3850);
            if (i < d.focus()) g.fill(px + 1, by + 3, px + 3, by + 4, PALE);
        }
        int spend = f.cost(ClientState.chains() ? 1 : 0), cost = x + 35 + Math.round(w * spend / d.maxBreath());
        g.fill(cost, by + 1, cost + 1, by + 8, d.breath >= spend ? 0xFFEAF6FF : 0xFFE05A68);
        Component hint = since < 30 && ClientState.refusedWhy == Forms.NO_BREATH ? Component.translatable("hud.slayercraft.no_breath")
                : ClientState.chains() && f == Form.THUNDERCLAP ? Component.translatable("hud.slayercraft.chain", key(Input.CAST), ClientState.step + 2, d.chainMost())
                : d.style == Style.MIST && mist(mc) ? Component.translatable("hud.slayercraft.hidden")
                : Component.translatable("hud.slayercraft.keys", key(Input.CAST), key(Input.STANCE));
        small(g, mc.font, hint, x + 35, y + 25, since < 30 && ClientState.refusedWhy == Forms.NO_BREATH ? 0xFFF08A94 : DIM);
    }

    private static boolean mist(Minecraft mc) { return com.messickmedia.slayercraft.client.fx.MistFx.covers(mc.player); }

    private static Component key(KeyMapping k) { return k.getTranslatedKeyMessage(); }

    // ---------------------------------------------------------------- held: every form of the breathing in use
    private static void strip(GuiGraphics g, Minecraft mc, SlayerData d) {
        int cell = 34, w = cell * d.style.count(), x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 104 + (int) ((1 - stance) * 14);
        if (stance < .35f) return;
        for (Form f : d.style.forms()) {
            int cx = x + f.index * cell;
            boolean known = d.knows(f), sel = known && d.chosen() == f;
            frame(g, cx + 2, y - (sel ? 3 : 0), 30, 30, sel ? 0xFFD9F0FF : EDGE);
            icon(g, f, known, cx + 5, y + 3 - (sel ? 3 : 0));
            g.drawCenteredString(mc.font, String.valueOf(f.index + 1), cx + 17, y + 31, known ? 0xFFEAF4FC : 0xFF5C6A80);
        }
        Form s = d.chosen();
        Component name = s.ordinalName().append(": ").append(s.title(d.dark()));
        g.drawCenteredString(mc.font, name, g.guiWidth() / 2, y - 16, 0xFFEAF4FC);
        Style next = d.next();
        if (next != null) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.other", key(Input.STYLE)), g.guiWidth() / 2, y + 42, DIM);
    }

    // ---------------------------------------------------------------- top left: the next step
    /** Returns where the next line may start. */
    private static int objective(GuiGraphics g, Minecraft mc, SlayerData d) {
        if (d.demon() && !mc.getDebugOverlay().showDebugScreen()) return standing(g, mc, d);
        if (d.stage == Stage.MASTER && d.goal == null || mc.getDebugOverlay().showDebugScreen()) return 10;
        Component head, line;
        String k = "objective.slayercraft." + d.stage.name().toLowerCase(java.util.Locale.ROOT);
        head = Component.translatable(k);
        if (d.goal == null && d.stage == Stage.LEARN && d.lesson() != null) {
            Form f = d.lesson();
            head = f.ordinalName();
            line = d.lessonDone(d.style) ? Component.translatable("objective.slayercraft.return") : Component.translatable("objective.slayercraft.count", f.taskText(), d.progress(), f.need);
            // what is still to be done: against demons, and on himself
            var ask = com.messickmedia.slayercraft.data.Drill.of(f);
            if (!d.lessonDone(d.style)) {
                Component self = ask.need() > 0 && d.trained(d.style) < ask.need() ? Component.translatable("objective.slayercraft.count", ask.drill().text(), d.trained(d.style), ask.need()) : null;
                if (d.progress() >= f.need) line = self;
                else if (self != null) line = line.copy().append("\n").append(self);
            }
        } else if (d.goal != null) {
            if (d.stage != Stage.SEEK) head = Component.translatable("objective.slayercraft.other", d.goalStyle.title());
            double dx = d.goal.getX() + .5 - mc.player.getX(), dz = d.goal.getZ() + .5 - mc.player.getZ();
            line = Component.translatable("objective.slayercraft.distance", (int) Math.sqrt(dx * dx + dz * dz));
            arrow(g, 17, 24, (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90 - mc.player.getYRot());
            g.drawString(mc.font, head, 30, 10, 0xFFEAF4FC, true);
            g.drawString(mc.font, line, 30, 21, DIM, true);
            return 38;
        } else line = Component.translatable(k + ".hint");
        var rows = mc.font.split(line, Math.min(210, g.guiWidth() / 2 - 98));
        g.fill(8, 10, 10, 20 + rows.size() * 10, BREATH);
        g.drawString(mc.font, head, 15, 10, 0xFFEAF4FC, true);
        for (int i = 0; i < rows.size(); i++) g.drawString(mc.font, rows.get(i), 15, 21 + i * 10, DIM, true);
        return 28 + rows.size() * 10;
    }

    /** For a demon: what he is called, and what the next step up costs. */
    private static int standing(GuiGraphics g, Minecraft mc, SlayerData d) {
        if (d.mission != null) return 10;                              // the errand takes the place
        var b = d.standing();
        if (b == com.messickmedia.slayercraft.data.Blood.UPPER_ONE || d.nature == SlayerData.UNCHOSEN) return 10;
        var next = com.messickmedia.slayercraft.data.Blood.byId(b.ordinal() + 1);
        g.fill(8, 10, 10, 30, 0xFFC8203A);
        g.drawString(mc.font, b.title(), 15, 10, 0xFF000000 | b.color(), true);
        g.drawString(mc.font, next.seat() ? Component.translatable("objective.slayercraft.seat", next.title()) : Component.translatable("objective.slayercraft.blood", d.blood, next.blood, next.title()), 15, 21, DIM, true);
        return 38;
    }

    /** The crow's errand, and before the first one, how to ask for it. */
    private static void mission(GuiGraphics g, Minecraft mc, SlayerData d, int y) {
        if (mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof CrowScreen) return;
        if (d.mission == null) {
            if (!d.slayer() || !Crow.letter()) return;
            g.fill(8, y, 10, y + 9, 0xFF6C7690);
            g.drawString(mc.font, Component.translatable("hud.slayercraft.crow", key(Input.CROW)), 15, y, 0xFFC4CCDC, true);
            return;
        }
        int color = d.mission.moon != null ? 0xFFE0564C : 0xFFE3C27C;
        if (d.missionStep == 0) arrow(g, 17, y + 14, (float) (Mth.atan2(d.missionAt.getZ() + .5 - mc.player.getZ(), d.missionAt.getX() + .5 - mc.player.getX()) * Mth.RAD_TO_DEG) - 90 - mc.player.getYRot(), color, 0xFFFFF1DC);
        else g.fill(16, y, 18, y + 20, color);
        g.drawString(mc.font, Component.translatable("mission.slayercraft." + (d.demon() && d.mission == com.messickmedia.slayercraft.data.Mission.HUNT ? "prey" : d.mission.id())), 30, y, color, true);
        g.drawString(mc.font, missionLine(d), 30, y + 11, DIM, true);
    }

    static Component missionLine(SlayerData d) {
        var p = Minecraft.getInstance().player;
        if (p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return Component.translatable("mission.slayercraft.elsewhere");
        double dx = d.missionAt.getX() + .5 - p.getX(), dz = d.missionAt.getZ() + .5 - p.getZ();
        return d.missionStep == 0 ? Component.translatable("objective.slayercraft.distance", (int) Math.sqrt(dx * dx + dz * dz)) : d.missionStep == 1 ? Component.translatable("mission.slayercraft.night")
                : d.mission == com.messickmedia.slayercraft.data.Mission.HUNT ? Component.translatable(d.demon() ? "mission.slayercraft.prey_left" : "mission.slayercraft.left", d.missionLeft) : Component.translatable("mission.slayercraft.lower_six.fight", d.mission.moon.necks());
    }

    private static void arrow(GuiGraphics g, int x, int y, float deg) { arrow(g, x, y, deg, BREATH, PALE); }

    private static void arrow(GuiGraphics g, int x, int y, float deg, int body, int tip) {
        g.pose().pushPose();
        g.pose().translate(x, y - 4, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(deg));
        for (int i = 0; i < 8; i++) g.fill(-(i + 1) / 2 - (i > 5 ? 0 : 0), -7 + i, (i + 1) / 2 + 1, -6 + i, i < 2 ? tip : body);
        g.fill(-1, 1, 2, 7, body);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- top middle: the demon's stance
    private static void foe(GuiGraphics g, Minecraft mc) {
        StrayDemon f = ClientState.foe;
        if (ClientState.data.demon() && man(g, mc)) return;
        boolean six = f instanceof com.messickmedia.slayercraft.entity.Moon;
        if (f == null || f.distanceToSqr(mc.player) > (six ? 44 * 44 : 26 * 26)) return;
        int cx = g.guiWidth() / 2, y = 16, w = six ? Math.min(230, g.guiWidth() / 2) : 150;
        g.drawCenteredString(mc.font, f.getDisplayName(), cx, y - 1, 0xFFE8DCE4);
        float hp = f.isAlive() ? f.getHealth() / f.getMaxHealth() : 0, post = f.posture() / 100f;
        g.fill(cx - w / 2 - 1, y + 10, cx + w / 2 + 1, y + 13, INK);
        g.fill(cx - w / 2, y + 11, cx - w / 2 + (int) (w * hp), y + 12, 0xFFB3364A);
        // one mark for every time its neck must be reached
        if (f instanceof com.messickmedia.slayercraft.entity.Moon s) for (int i = 0; i < f.kind().necks(); i++) {
            int px = cx - 6 * f.kind().necks() + 4 + i * 12;
            boolean left = f.isAlive() && !f.severed() && i < s.lives();
            g.fill(px, y + 23, px + 5, y + 28, INK);
            g.fill(px + 1, y + 24, px + 4, y + 27, left ? 0xFFE0564C : 0xFF3A2A34);
        }
        // stance fills from the middle outward and glows as it nears breaking
        g.fill(cx - w / 2 - 1, y + 15, cx + w / 2 + 1, y + 21, INK);
        int half = (int) (w / 2f * post), c = f.broken() ? (ClientState.tick / 2 % 2 == 0 ? 0xFFFFF2D8 : 0xFFFFB454) : post > .75f ? 0xFFFFB454 : 0xFFD9A24A;
        g.fill(cx - half, y + 16, cx + half, y + 20, c);
        g.fill(cx, y + 15, cx + 1, y + 21, 0xFFEFE6D2);
        // how much poison is in it: once the marks to the notch are full, its last heart is enough
        if (f.venom() > 0 && f.isAlive()) {
            int vx = six ? cx + 26 : cx - com.messickmedia.slayercraft.entity.StrayDemon.FULL * 3, vy = y + 23;
            for (int i = 0; i < com.messickmedia.slayercraft.entity.StrayDemon.FULL; i++) {
                g.fill(vx + i * 6, vy, vx + i * 6 + 5, vy + 5, INK);
                g.fill(vx + i * 6 + 1, vy + 1, vx + i * 6 + 4, vy + 4, i >= f.venom() ? 0xFF33264A : f.venom() >= com.messickmedia.slayercraft.entity.StrayDemon.DEADLY ? 0xFFC38CFF : 0xFF8658B8);
            }
            int notch = vx + com.messickmedia.slayercraft.entity.StrayDemon.DEADLY * 6 - 1;
            g.fill(notch, vy - 1, notch + 1, vy + 6, 0xFFF4E6FF);
            y += six ? 0 : 7;
        }
        if (f.broken() && f.isAlive()) g.drawCenteredString(mc.font, Component.translatable(stings() ? "hud.slayercraft.sting" : "hud.slayercraft.cut"), cx, y + (six ? 32 : 26), 0xFFFFE9C4);
        else if (f.bound() && f.isAlive()) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.bound"), cx, y + (six ? 32 : 26), 0xFFC6E4A8);
        else if (f.glint()) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.dodge"), cx, y + (six ? 32 : 26), 0xFFFF6470);
    }

    /** The swordsman a demon is fighting: his health, and his guard. */
    private static boolean man(GuiGraphics g, Minecraft mc) {
        if (ClientState.tick % 5 == 0 || rival != null && !rival.isAlive()) {
            if (mc.crosshairPickEntity instanceof com.messickmedia.slayercraft.entity.Swordsman s) { rival = s; rivalAt = ClientState.tick; }
            else {
                com.messickmedia.slayercraft.entity.Swordsman best = null;
                for (var s : mc.level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.Swordsman.class, mc.player.getBoundingBox().inflate(7, 3, 7))) if (s.isAlive() && NichirinKatana.holding(s) && (best == null || s.distanceToSqr(mc.player) < best.distanceToSqr(mc.player))) best = s;
                if (best != null && (rival == null || !rival.isAlive() || ClientState.tick - rivalAt > 30)) { rival = best; rivalAt = ClientState.tick; }
            }
        }
        if (rival == null || rival.isRemoved() || rival.distanceToSqr(mc.player) > 20 * 20 || ClientState.tick - rivalAt > 120) return false;
        int cx = g.guiWidth() / 2, y = 16, w = 150;
        g.drawCenteredString(mc.font, rival.getDisplayName(), cx, y - 1, 0xFFE8E4DC);
        g.fill(cx - w / 2 - 1, y + 10, cx + w / 2 + 1, y + 13, INK);
        g.fill(cx - w / 2, y + 11, cx - w / 2 + (int) (w * Mth.clamp(rival.getHealth() / rival.getMaxHealth(), 0, 1)), y + 12, 0xFFB3364A);
        g.fill(cx - w / 2 - 1, y + 15, cx + w / 2 + 1, y + 21, INK);
        int half = (int) (w / 2f * rival.stance());
        g.fill(cx - half, y + 16, cx + half, y + 20, rival.stance() > .75f ? 0xFFFFB454 : 0xFFD9A24A);
        g.fill(cx, y + 15, cx + 1, y + 21, 0xFFEFE6D2);
        return true;
    }

    private static com.messickmedia.slayercraft.entity.Swordsman rival;
    private static int rivalAt;

    /** Heavy lids: the world closes from above and below, and opens a little with every pull against it. */
    private static void asleep(GuiGraphics g, Minecraft mc, float pt) {
        lids = Mth.lerp(Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * .16f), lids, ClientState.asleep > ClientState.tick && !ClientState.drowning ? .80f + .12f * Mth.sin((ClientState.tick + pt) * .13f) : 0);
        if (ClientState.asleep > ClientState.tick && ClientState.drowning) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x5A1C6E8E);
            g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.drowning", mc.options.keyAttack.getTranslatedKeyMessage()), g.guiWidth() / 2, g.guiHeight() / 2 + 22, 0xFFD6F4FF);
        }
        if (lids < .01f) return;
        int w = g.guiWidth(), h = g.guiHeight(), n = 24;
        for (int i = 0; i < n; i++) {
            float k = (i + .5f) / n * 2 - 1;
            int down = (int) (h * .5f * lids * (.72f + .28f * k * k) + h * .02f), x0 = w * i / n, x1 = w * (i + 1) / n;
            g.fillGradient(x0, 0, x1, down, 0xFA0A0818, 0xF0141030);
            g.fillGradient(x0, down, x1, down + 26, 0xF0141030, 0x00141030);
            g.fillGradient(x0, h - down - 26, x1, h - down, 0x00141030, 0xF0141030);
            g.fillGradient(x0, h - down, x1, h, 0xF0141030, 0xFA0A0818);
        }
        if (ClientState.asleep > ClientState.tick && !ClientState.drowning) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.asleep", mc.options.keyAttack.getTranslatedKeyMessage()), w / 2, h / 2 + 22, 0xFFDCD0FF);
    }

    private static float lids;

    private static boolean stings() { return ClientState.data.style == Style.INSECT; }

    // ---------------------------------------------------------------- under the crosshair: clash follow-up
    private static void clash(GuiGraphics g, Minecraft mc, float pt) {
        float t = ClientState.tick - ClientState.clashAt + pt;
        int cx = g.guiWidth() / 2, y = g.guiHeight() / 2 + 18;
        if (ClientState.clashLen == 0) {
            if (t < 14) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.clash_won"), cx, y, 0xFFFFE9C4);
            return;
        }
        if (t > ClientState.clashLen + 2) return;
        float left = Mth.clamp(1 - t / (ClientState.clashLen + 2), 0, 1);
        int w = (int) (46 * left);
        g.fill(cx - 48, y + 11, cx + 48, y + 15, INK);
        g.fill(cx - w, y + 12, cx + w, y + 14, ClientState.clashPressed ? 0xFF7FD18A : 0xFFFFD070);
        g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.clash", mc.options.keyAttack.getTranslatedKeyMessage()), cx, y, 0xFFFFE9C4);
    }

    // ---------------------------------------------------------------- looking at a forge
    private static void forge(GuiGraphics g, Minecraft mc, float pt) {
        if (!(mc.hitResult instanceof BlockHitResult h) || !(mc.level.getBlockEntity(h.getBlockPos()) instanceof ForgeBlockEntity f)) return;
        int cx = g.guiWidth() / 2, y = g.guiHeight() / 2 + 20, w = 140;
        Component c = switch (f.step()) {
            case INGOTS -> Component.translatable("hud.slayercraft.forge.ingots", f.ingots(), ForgeBlockEntity.INGOTS);
            case HEAT -> Component.translatable("hud.slayercraft.forge.heat");
            case HAMMER -> Component.translatable("hud.slayercraft.forge.hammer", f.blows() + 1, ForgeBlockEntity.BLOWS, mc.options.keyUse.getTranslatedKeyMessage());
            case QUENCH -> Component.translatable("hud.slayercraft.forge.quench");
            case WRAP -> Component.translatable("hud.slayercraft.forge.wrap");
        };
        g.drawCenteredString(mc.font, c, cx, y, 0xFFF6E6D0);
        if (f.step() == ForgeBlockEntity.Step.HAMMER) {
            int x = cx - w / 2, b = y + 12;
            frame(g, x - 2, b - 1, w + 4, 10, 0xFF5A4636);
            float z = f.zone();
            g.fill(x + (int) ((z - ForgeBlockEntity.GOOD) * w), b, x + (int) ((z + ForgeBlockEntity.GOOD) * w), b + 8, 0xFF8A4A22);
            g.fill(x + Math.round((z - ForgeBlockEntity.PERFECT) * w), b, x + Math.round((z + ForgeBlockEntity.PERFECT) * w) + 1, b + 8, 0xFFFFC766);
            int m = x + (int) (f.marker(f.age(pt)) * w);
            g.fill(m - 1, b - 3, m + 2, b + 11, 0xFFFFFFFF);
            float age = f.age(pt);
            if (f.blows() > 0 && age < 16) g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.forge.grade" + f.lastGrade()), cx, b + 14 - (int) (age * .3f), f.lastGrade() == 2 ? 0xFFFFD98A : f.lastGrade() == 1 ? 0xFFE2C9A8 : 0xFF9A8F88);
        }
    }

    private Hud() {}
}
