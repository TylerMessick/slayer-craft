package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.block.ForgeBlock;
import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.messickmedia.slayercraft.block.ForgeBlockEntity.*;

/**
 * The forging animation on the anvil, using the 3D katana models: glowing ingots, a hammer striking the white-hot
 * blade on its bare tang, the quench, then the finished katana rising and turning while the wrap color comes in.
 */
public class ForgeRenderer implements BlockEntityRenderer<ForgeBlockEntity> {
    /** Katana model center along the blade, in model pixels (see gen_katana.py). */
    private static final float CENTER = 12.9f;
    private static final float SCALE = 0.4f;
    private final ItemRenderer items;

    public ForgeRenderer(BlockEntityRendererProvider.Context ctx) {
        this.items = Minecraft.getInstance().getItemRenderer();
    }

    private void katana(ItemStack stack, PoseStack ps, MultiBufferSource buf, int light, int overlay, ForgeBlockEntity be) {
        ps.pushPose();
        ps.scale(SCALE, SCALE, SCALE);
        ps.translate(0f, -(CENTER - 8f) / 16f, 0f);
        items.renderStatic(stack, ItemDisplayContext.NONE, light, overlay, ps, buf, be.getLevel(), 0);
        ps.popPose();
    }

    @Override
    public void render(ForgeBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        int t = be.progress();
        if (t < 0 || be.getLevel() == null) return;
        float time = t + partialTick;
        Direction facing = be.getBlockState().getValue(ForgeBlock.FACING);

        ps.pushPose();
        ps.translate(0.5, 1.0, 0.5);
        if (facing.getAxis() == Direction.Axis.X) ps.mulPose(Axis.YP.rotationDegrees(90));   // along the anvil's long top

        if (t < HEAT_END) {
            ItemStack ingot = new ItemStack(ModItems.SCARLET_INGOT.get());
            for (int i = 0; i < 3; i++) {
                ps.pushPose();
                ps.translate(0, 0.03 + i * 0.005, -0.2 + i * 0.2);
                ps.mulPose(Axis.XP.rotationDegrees(90));
                ps.scale(0.4f, 0.4f, 0.4f);
                items.renderStatic(ingot, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, overlay, ps, buf, be.getLevel(), i);
                ps.popPose();
            }
        } else if (t < QUENCH_END) {
            boolean hot = t < HAMMER_END + 12;
            ps.pushPose();
            ps.translate(0, 0.03, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90));     // lie flat, blade along the anvil
            katana(hot ? new ItemStack(ModItems.HOT_BLADE.get()) : NichirinBladeItem.make(be.spec()), ps, buf,
                    hot ? LightTexture.FULL_BRIGHT : light, overlay, be);
            ps.popPose();

            if (t < HAMMER_END) {
                float phase = ((time - HEAT_END) % STRIKE_EVERY) / STRIKE_EVERY;
                float lift = phase < 0.8f ? Mth.sin(phase / 0.8f * Mth.HALF_PI) * 55f : 55f * (1f - (phase - 0.8f) / 0.2f);
                ps.pushPose();
                ps.translate(0.55, 0.08, 0.0);
                ps.mulPose(Axis.ZP.rotationDegrees(lift));
                ps.translate(-0.42, 0.12, 0);
                ps.mulPose(Axis.ZP.rotationDegrees(135));
                ps.scale(0.7f, 0.7f, 0.7f);
                items.renderStatic(new ItemStack(Items.MACE), ItemDisplayContext.FIXED, light, overlay, ps, buf, be.getLevel(), 1);
                ps.popPose();
            }
        } else {
            float h = Mth.clamp((time - QUENCH_END) / (DONE - QUENCH_END), 0f, 1f);
            float ease = 1f - (1f - h) * (1f - h);
            ps.pushPose();
            ps.translate(0, 0.05 + ease * 0.6, 0);
            ps.mulPose(Axis.YP.rotationDegrees(ease * 540f));
            ps.mulPose(Axis.XP.rotationDegrees(90f * (1f - ease)));   // from lying flat to standing upright
            katana(NichirinBladeItem.make(be.spec()), ps, buf, LightTexture.FULL_BRIGHT, overlay, be);
            ps.popPose();
        }
        ps.popPose();
    }
}
