package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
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
        top = height - 118;
        Form lesson = d.lesson(style);
        boolean ready = d.lessonDone(style);
        int known = d.forms(style);
        if (ready) {
            addRenderableWidget(new Choice(x + 12, y, 190, Component.translatable("teacher.slayercraft.learn", lesson.title()), true, () -> act(Net.LEARN, 0)));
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
        // he teaches one breathing only, but he knows who teaches the others
        int right = x + W;
        if (known > 0) for (Style s : Style.values()) if (s != style && d.forms(s) == 0) {
            addRenderableWidget(new Choice(right - 104, top - 24, 104, Component.translatable("teacher.slayercraft.ask", s.title()), false, () -> act(Net.ASK, s.ordinal())));
            right -= 108;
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
        Hud.frame(g, x, top, W, 110, 0xFF2A4468);
        g.fill(x + 1, top + 1, x + 4, top + 109, 0xFF000000 | style.wrap);
        g.drawString(font, title, x + 14, top + 9, 0xFF000000 | style.light, false);
        SlayerData d = ClientState.data;
        Component said = Component.translatable("teacher.slayercraft." + line, minecraft.player.getDisplayName());
        List<FormattedCharSequence> rows = font.split(typed(said, (int) ((age + pt) * 2.4f)), W - 28);
        for (int i = 0; i < rows.size() && i < 4; i++) g.drawString(font, rows.get(i), x + 14, top + 23 + i * 11, 0xFFE9EEF5, false);
        Form f = d.lesson(style);
        if (f != null && !d.lessonDone(style)) g.drawString(font, Component.translatable("objective.slayercraft.count", f.taskText(), d.progress(style), f.need), x + 14, top + 66, 0xFFE3C27C, false);
        super.render(g, mx, my, pt);
    }

    private FormattedText typed(Component c, int n) {
        String s = c.getString();
        return FormattedText.of(s.substring(0, Math.min(s.length(), n)));
    }

    private class Choice extends AbstractButton {
        private final Runnable run;
        private final boolean strong;

        Choice(int x, int y, int w, Component c, boolean strong, Runnable run) {
            super(x, y, w, 20, c);
            this.run = run;
            this.strong = strong;
        }

        @Override public void onPress() { run.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean on = isHoveredOrFocused();
            g.fill(getX(), getY(), getX() + width, getY() + height, strong ? (on ? 0xFF3F8FD8 : 0xFF2A6CB0) : on ? 0xFF24364F : 0xFF16233A);
            g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 6, 0xFFF2F8FD);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }
}
