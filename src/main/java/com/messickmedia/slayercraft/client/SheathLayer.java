package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.registry.ModComponents;
import com.messickmedia.slayercraft.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Scabbard on the left hip, edge up, hilt forward. With the katana drawn the empty scabbard stays;
 * otherwise the sheathed katana shows in it. Other players only show it while they hold the blade.
 */
public class SheathLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public SheathLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static ItemStack findBlade(AbstractClientPlayer p) {
        if (p.getMainHandItem().getItem() instanceof NichirinBladeItem) return p.getMainHandItem();
        if (p.getOffhandItem().getItem() instanceof NichirinBladeItem) return p.getOffhandItem();
        if (p != Minecraft.getInstance().player) return ItemStack.EMPTY;
        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (s.getItem() instanceof NichirinBladeItem) return s;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSleeping()) return;
        ItemStack blade = findBlade(player);
        if (blade.isEmpty()) return;
        boolean drawn = player.getMainHandItem() == blade;

        ItemStack saya = new ItemStack(ModItems.NICHIRIN_SAYA.get());
        saya.set(ModComponents.BLADE.get(), NichirinBladeItem.spec(blade));
        var ir = Minecraft.getInstance().getItemRenderer();

        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.translate(0.3f, 0.62f, -0.12f);           // left hip, a little forward
        ps.mulPose(Axis.XP.rotationDegrees(70f));     // blade runs back and slightly down, hilt forward and up
        ps.scale(0.47f, 0.47f, 0.47f);
        ps.translate(0f, 0.125f, 0f);                 // tsuba at the hip
        ir.renderStatic(saya, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, buf, player.level(), player.getId());
        if (!drawn) ir.renderStatic(blade, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, buf, player.level(), player.getId());
        ps.popPose();
    }
}
