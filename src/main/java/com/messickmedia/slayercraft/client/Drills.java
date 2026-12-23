package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.combat.Training;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.Drill;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The rhythm of each kind of training, judged here so that it answers at once at any ping. */
public final class Drills {
    public static Drill kind = Drill.NONE;
    public static int count, most;
    private static int t, since, word = -100, wordKind;
    /** Meditation: how full the lungs are and how much of this breath was right. Gourd: how hard he blows, and for how long it has been enough. */
    private static float air, was;
    private static int right, seen, held, choke;
    private static boolean lit, cut;
    /** Boulder: ticks into the cut that is under way, or -1. */
    static int cutAt = -1;
    static boolean cutLast;
    private static CameraType before;
    /** Driven by the test client instead of the mouse. */
    public static Boolean forced;

    public static final int IN = 60, HOLD = 75, BREATH = 140, CYCLE = 44, MARK = 30;

    static void hear(int entity, Drill k, int n, int of) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entity != mc.player.getId()) return;
        if (k == Drill.BOULDER && n >= 100) {
            cutAt = 0;
            cutLast = n == 101;
            return;
        }
        if (k != kind) {
            if (kind != Drill.NONE && before != null) mc.options.setCameraType(before);
            before = null;
            t = since = 0;
            air = was = .15f;
            right = seen = held = choke = 0;
            word = -100;
            cutAt = -1;
            // sitting still is seen from outside
            if (k == Drill.MEDITATE && mc.options.getCameraType().isFirstPerson()) {
                before = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        }
        kind = k;
        count = n;
        most = of;
    }

    static void clear() {
        kind = Drill.NONE;
        before = null;
        cutAt = -1;
    }

    private static void send(int grade) {
        Input.send(Net.TRAIN, grade);
        if (grade == Training.STOP) return;
        word = t;
        wordKind = grade;
    }

    /** Where the air should be at this moment of a breath. */
    private static float guide(float c) { return c < IN ? ease(c / IN) : c < HOLD ? 1 : 1 - ease((c - HOLD) / (BREATH - HOLD)); }

    private static float ease(float x) { return x * x * (3 - 2 * x); }

    /** The middle of what is asked for with the gourd: it climbs, and it wanders. */
    private static float ask(float t) { return .34f + .34f * Mth.clamp((count + held / 20f) / Math.max(1, most), 0, 1) + .07f * Mth.sin(t * .09f); }

    private static float wide() { return .15f - .02f * (most - 4) / 2f; }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (cutAt >= 0 && ++cutAt > (cutLast ? 44 : 24)) cutAt = -1;
        if (kind == Drill.NONE || mc.player == null) return;
        t++;
        since++;
        boolean use = mc.screen == null && (forced != null ? forced : mc.options.keyUse.isDown()), hit = mc.screen == null && (forced != null ? forced : mc.options.keyAttack.isDown());
        // getting up: any step, a jump, or sneaking
        if (t > 8 && forced == null && mc.screen == null && (mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown() || mc.options.keyJump.isDown() || mc.options.keyShift.isDown())) {
            send(Training.STOP);
            return;
        }
        was = air;
        switch (kind) {
            case MEDITATE -> {
                int c = (t - 1) % BREATH;
                air = Mth.clamp(air + (use ? 1f / IN : -1f / (BREATH - HOLD)), 0, 1);
                if (c > 6 && (c < IN - 4 || c > HOLD + 4 && c < BREATH - 4)) {
                    seen++;
                    if (use == c < IN) right++;
                }
                if (c == BREATH - 1) {
                    send(right >= seen * .74f ? Training.GOOD : Training.MISS);
                    right = seen = 0;
                    air = 0;
                }
            }
            case GOURD -> {
                if (choke > 0) {
                    choke--;
                    air *= .86f;
                    return;
                }
                air = Mth.clamp(air + (use ? .026f : -.030f), 0, 1);
                lit = Math.abs(air - ask(t)) < wide();
                if (lit && ++held >= 20) {
                    held = 0;
                    send(Training.GOOD);
                }
                if (air >= .985f) {
                    choke = 26;
                    held = 0;
                    send(Training.MISS);
                }
            }
            case BOULDER -> {
                if (cutAt >= 0) {
                    since = 0;
                    break;
                }
                if (since > CYCLE) since = 1;
                if (hit && !cut && since > 6) {
                    int off = Math.abs(since - MARK);
                    send(off <= 2 ? Training.PERFECT : off <= 5 ? Training.GOOD : Training.MISS);
                    since = -100;                                                    // until the answer comes, or a moment has gone by
                }
                if (since > -100 && since < -80) since = 0;
            }
            default -> { }
        }
        cut = hit;
    }

    /** For the test client: is this the moment to press? */
    public static boolean now() {
        return switch (kind) {
            case MEDITATE -> (t % BREATH) < IN;
            case GOURD -> air < ask(t);
            case BOULDER -> cutAt < 0 && since == MARK;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- on the screen
    static void render(GuiGraphics g, Minecraft mc, float pt, int color, int pale) {
        if (kind == Drill.NONE) return;
        // beside him, not over him
        int cx = g.guiWidth() / 2 + (kind == Drill.GOURD ? 0 : mc.options.getCameraType().isFirstPerson() ? 0 : 112), cy = g.guiHeight() - (kind == Drill.GOURD ? 84 : 108);
        Component say;
        switch (kind) {
            case MEDITATE -> {
                float c = (t + pt - 1) % BREATH;
                boolean in = c < IN, hold = c >= IN && c < HOLD;
                ring(g, cx, cy, 10 + 24 * guide(c), 44, 1, pale);
                ring(g, cx, cy, 10 + 24 * Mth.lerp(pt, was, air), 36, 2, color);
                say = Component.translatable(in ? "hud.slayercraft.drill.in" : hold ? "hud.slayercraft.drill.hold" : "hud.slayercraft.drill.out", mc.options.keyUse.getTranslatedKeyMessage());
            }
            case GOURD -> {
                int w = 132, x = cx - w / 2, y = cy + 8;
                float a = ask(t + pt), h = wide(), v = Mth.lerp(pt, was, air);
                Hud.frame(g, x - 2, y - 2, w + 4, 14, choke > 0 ? 0xFFD0485A : 0xFF2A4468);
                g.fill(x + (int) ((a - h) * w), y, x + (int) ((a + h) * w), y + 10, lit ? 0xFF5E9E54 : 0xFF3C5A44);
                g.fill(x + (int) (.985f * w), y, x + w, y + 10, 0xFFB3364A);
                int m = x + (int) (v * w);
                g.fill(m - 1, y - 4, m + 2, y + 14, 0xFFFFFFFF);
                g.fill(x, y + 15, x + Math.round(w * Math.min(1, (count + held / 20f) / Math.max(1, most))), y + 17, color);
                say = Component.translatable(choke > 0 ? "hud.slayercraft.drill.choke" : "hud.slayercraft.drill.blow", mc.options.keyUse.getTranslatedKeyMessage());
            }
            default -> {
                if (cutAt < 0 && since > 0) {
                    float k = Mth.clamp((MARK - since - pt + 1) / MARK, 0, 1);
                    ring(g, cx, cy, 12, 36, 2, Math.abs(since - MARK) <= 2 ? 0xFFFFFFFF : pale);
                    if (since <= MARK + 5) ring(g, cx, cy, 12 + 30 * k, 44, 1, color);
                }
                say = Component.translatable("hud.slayercraft.drill.cut", mc.options.keyAttack.getTranslatedKeyMessage());
            }
        }
        g.drawCenteredString(mc.font, say, cx, cy + (kind == Drill.GOURD ? -10 : 42), 0xFFEAF4FC);
        // one mark for each beat still to go
        int n = Math.max(1, most), x = cx - n * 4;
        if (kind != Drill.GOURD) for (int i = 0; i < n; i++) {
            g.fill(x + i * 8, cy + 54, x + i * 8 + 6, cy + 58, 0xE60A1220);
            g.fill(x + i * 8 + 1, cy + 55, x + i * 8 + 5, cy + 57, i < count ? color : 0xFF2C3850);
        }
        if (t - word < 24 && !(kind == Drill.GOURD && wordKind == Training.GOOD))
            g.drawCenteredString(mc.font, Component.translatable("hud.slayercraft.drill.grade" + wordKind), cx, cy - 50 - (t - word) / 4, wordKind == Training.MISS ? 0xFFE08A8A : wordKind == Training.PERFECT ? 0xFFFFE27A : 0xFFBEE8B0);
    }

    /** A circle in small squares, like everything else here. */
    private static void ring(GuiGraphics g, int cx, int cy, float r, int n, int s, int color) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x - s / 2, y - s / 2, x - s / 2 + s + 1, y - s / 2 + s + 1, color);
        }
    }

    private Drills() {}
}
