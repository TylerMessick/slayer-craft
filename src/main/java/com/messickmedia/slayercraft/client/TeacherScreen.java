package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** The teacher speaks at the bottom of the screen; he stays in view behind the words, so his demonstration can be watched. */
final class TeacherScreen extends Screen {
    private static final int W = 320;
    private final LivingEntity teacher;
    private final String line;
    private final Style style;
    private int age;
    private int top;
    private boolean asking;

    TeacherScreen(LivingEntity teacher, String line) {
        super(teacher == null ? Component.empty() : teacher.getName());
        this.teacher = teacher;
        this.line = line;
        this.style = teacher instanceof BreathTeacher t ? t.style() : Style.WATER;
    }

    @Override
    protected void init() {
        SlayerData d = ClientState.data;
        int x = (width - W) / 2, y = height - 34;
        Form lesson = d.lesson(style);
        boolean ready = d.lessonDone(style);
        top = height - 118 - (ready ? d.style != style && d.forms() > 0 ? 14 : 0 : 18);
        int known = d.forms(style);
        if (ready) {
            // someone who breathes another way keeps doing so, unless he says otherwise
            boolean other = d.style != style && d.forms() > 0;
            addRenderableWidget(new Choice(x + 12, y, 212, other ? Component.translatable("teacher.slayercraft.learn_keep", d.style.title()) : Component.translatable("teacher.slayercraft.learn", lesson.title()), true, () -> act(Net.LEARN, other ? 0 : 1)));
            if (other) addRenderableWidget(new Choice(x + 12, y - 23, 212, Component.translatable("teacher.slayercraft.learn_switch", style.title()), false, () -> act(Net.LEARN, 1)));
        } else if (known > 0) {
            // every known form can be watched again
            for (int i = 0; i < known; i++) {
                Form form = style.form(i);
                addRenderableWidget(new Choice(x + 10 + i * 31, y - 8, 30, Component.empty(), false, () -> act(Net.SHOW, form.ordinal())) {
                    @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
                        Hud.frame(g, getX(), getY(), 30, 28, isHoveredOrFocused() ? 0xFFD9F0FF : 0xFF2A4468);
                        Hud.icon(g, form, true, getX() + 3, getY() + 2);
                        if (isHoveredOrFocused()) g.renderTooltip(font, List.of(Component.translatable("teacher.slayercraft.show", form.title()).getVisualOrderText()), mx, my);
                    }
                });
            }
        }
        addRenderableWidget(new Choice(x + W - 90, y, 80, Component.translatable("teacher.slayercraft.leave"), false, this::onClose));
        if (known == 0) return;
        int left = x, row = top - 24;
        boolean mine = teacher instanceof BreathTeacher t && minecraft.player.getUUID().equals(t.leader()), taken = teacher instanceof BreathTeacher t && t.leader() != null && !mine;
        if (mine) {
            addRenderableWidget(new Choice(left, row, 62, Component.translatable("teacher.slayercraft.stay"), false, () -> act(Net.TRAVEL, BreathTeacher.STAY)));
            addRenderableWidget(new Choice(left + 65, row, 62, Component.translatable("teacher.slayercraft.home"), false, () -> act(Net.TRAVEL, BreathTeacher.HOME)));
            left += 130;
        } else if (!taken) {
            addRenderableWidget(new Choice(left, row, 98, Component.translatable("teacher.slayercraft.come"), false, () -> act(Net.TRAVEL, BreathTeacher.COME)));
            left += 101;
        }
        if (d.style != style) addRenderableWidget(new Choice(left, row, 104, Component.translatable("teacher.slayercraft.switch"), false, () -> minecraft.setScreen(new SwitchScreen(style))));
        // he teaches one breathing only, but he knows who teaches the others
        java.util.List<Style> rest = java.util.Arrays.stream(Style.breathings()).filter(s -> s != style && d.forms(s) == 0).toList();
        if (rest.isEmpty()) return;
        addRenderableWidget(new Choice(x + W - 82, row, 82, Component.translatable("teacher.slayercraft.others"), false, () -> { asking = !asking; rebuildWidgets(); }));
        if (asking) for (int n = 0; n < rest.size(); n++) {
            Style s = rest.get(n);
            addRenderableWidget(new Choice(x + W - 104 - n % 3 * 108, row - 23 - n / 3 * 23, 104, Component.translatable("teacher.slayercraft.ask", s.title()), false, () -> act(Net.ASK, s.ordinal())));
        }
    }

    private void act(int action, int arg) {
        Input.send(action, arg);
        onClose();
    }

    @Override public void tick() { age++; if (teacher == null || teacher.isRemoved() || minecraft.player.distanceToSqr(teacher) > 80) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int x = (width - W) / 2;
        Hud.frame(g, x, top, W, height - 8 - top, 0xFF2A4468);
        g.fill(x + 1, top + 1, x + 4, height - 9, 0xFF000000 | style.wrap);
        g.drawString(font, title, x + 14, top + 9, 0xFF000000 | style.light, false);
        SlayerData d = ClientState.data;
        Component said = Component.translatable("teacher.slayercraft." + line, minecraft.player.getDisplayName());
        List<FormattedCharSequence> rows = font.split(typed(said, (int) ((age + pt) * 2.4f)), W - 28);
        for (int i = 0; i < rows.size() && i < 4; i++) g.drawString(font, rows.get(i), x + 14, top + 23 + i * 11, 0xFFE9EEF5, false);
        Form f = d.lesson(style);
        if (f != null && !d.lessonDone(style)) {
            var ask = com.messickmedia.slayercraft.data.Drill.of(f);
            int y = top + 66;
            if (f.need > 0) {
                g.drawString(font, Component.translatable("objective.slayercraft.count", f.taskText(), d.progress(style), f.need), x + 14, y, d.progress(style) >= f.need ? 0xFF6E8A62 : 0xFFE3C27C, false);
                y += 11;
            }
            if (ask.need() > 0) g.drawString(font, Component.translatable("objective.slayercraft.count", ask.drill().text(), d.trained(style), ask.need()), x + 14, y, d.trained(style) >= ask.need() ? 0xFF6E8A62 : 0xFFE3C27C, false);
        }
        super.render(g, mx, my, pt);
    }

    private FormattedText typed(Component c, int n) {
        String s = c.getString();
        return FormattedText.of(s.substring(0, Math.min(s.length(), n)));
    }
}
