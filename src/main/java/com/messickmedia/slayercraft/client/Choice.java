package com.messickmedia.slayercraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A plain flat button. */
class Choice extends AbstractButton {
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
        boolean lit = isHoveredOrFocused();
        g.fill(getX(), getY(), getX() + width, getY() + height, strong ? (lit ? 0xFF3F8FD8 : 0xFF2A6CB0) : lit ? 0xFF24364F : 0xFF16233A);
        g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2, getY() + 6, 0xFFF2F8FD);
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
}
