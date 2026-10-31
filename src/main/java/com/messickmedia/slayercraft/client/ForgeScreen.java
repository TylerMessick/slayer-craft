package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.event.Actions;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Choose the breathing style, guard and wrap, preview the blade, then forge. */
public class ForgeScreen extends Screen {
    private final BlockPos pos;
    private int style, guard, wrap;
    private Button guardBtn, forgeBtn;

    public ForgeScreen(BlockPos pos) {
        super(Component.literal("Swordsmith's Forge"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        int left = width / 2 - 160, top = height / 2 - 90;
        Style[] styles = Style.values();
        for (int i = 0; i < styles.length; i++) {
            final int id = i;
            addRenderableWidget(Button.builder(Component.literal(styles[i].label), b -> style = id)
                    .bounds(left + (i % 2) * 74, top + 14 + (i / 2) * 20, 72, 18).build());
        }
        int rx = width / 2 + 20;
        guardBtn = addRenderableWidget(Button.builder(Component.empty(), b -> guard = (guard + 1) % 4)
                .bounds(rx, top + 104, 140, 18).build());
        forgeBtn = addRenderableWidget(Button.builder(Component.literal("Forge"), b -> {
            PacketDistributor.sendToServer(new Net.Forge(pos, style, guard, wrap));
            onClose();
        }).bounds(rx, top + 156, 140, 20).build());
    }

    @Override
    public void tick() {
        guardBtn.setMessage(Component.literal("Guard: " + BladeSpec.GUARDS[guard]));
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
        forgeBtn.active = creative || Progression.styleLock(SlayerCraftClient.DATA, Style.byId(style)) == null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int left = width / 2 - 160, top = height / 2 - 90;
        g.drawString(font, "Breathing style", left, top, 0xE0E0E0, true);

        Style s = Style.byId(style);
        int rx = width / 2 + 20;
        g.drawString(font, s.title(), rx, top, s.color, true);
        String lock = Progression.styleLock(SlayerCraftClient.DATA, s);
        g.drawString(font, lock == null ? "Available" : lock, rx, top + 11, lock == null ? 0x70C070 : 0xD06060, false);
        g.drawString(font, "Black blade · " + s.label + "-dyed wrap", rx, top + 128, 0x909090, false);

        // 4x preview of the blade exactly as it will look in hand
        g.pose().pushPose();
        g.pose().translate(rx + 38, top + 26, 0);
        g.pose().scale(4f, 4f, 1f);
        g.renderItem(NichirinBladeItem.make(new BladeSpec(style, guard, wrap)), 0, 0);
        g.pose().popPose();

        g.drawString(font, "Costs " + Actions.INGOTS + " Scarlet Crimson Iron Ingots + 1 String", left, top + 166, 0x909090, false);

        for (int i = 0; i < Style.values().length; i++) {
            int bx = left + (i % 2) * 74, by = top + 14 + (i / 2) * 20;
            boolean locked = Progression.styleLock(SlayerCraftClient.DATA, Style.byId(i)) != null;
            g.fill(bx + 2, by + 2, bx + 6, by + 16, 0xFF000000 | Style.byId(i).color);
            if (locked) g.fill(bx + 64, by + 6, bx + 69, by + 11, 0xFF803030);
            if (i == style) g.renderOutline(bx - 1, by - 1, 74, 20, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
