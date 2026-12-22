package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.block.ForgeBlock;
import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** The work in progress on the anvil: ingots, white-hot steel growing under the hammer, the quench, the finished blade. */
final class ForgeRenderer implements BlockEntityRenderer<ForgeBlockEntity> {
    private final ItemRenderer items;
    private ItemStack ingot, hot, blade;

    ForgeRenderer(BlockEntityRendererProvider.Context c) { items = c.getItemRenderer(); }

    @Override
    public void render(ForgeBlockEntity f, float pt, PoseStack ps, MultiBufferSource b, int light, int overlay) {
        if (ingot == null) {
            ingot = new ItemStack(Reg.SCARLET_INGOT.get());
            hot = new ItemStack(Reg.HOT_BLADE.get());
            blade = NichirinKatana.make(BladeSpec.UNDYED, 0);
        }
        float age = f.age(pt);
        ps.pushPose();
        ps.translate(.5, .955, .5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.getBlockState().getValue(ForgeBlock.FACING).toYRot()));
        switch (f.step()) {
            case INGOTS -> { for (int i = 0; i < f.ingots(); i++) ingot(ps, b, i, light); }
            case HEAT -> {
                float k = Mth.clamp(age / ForgeBlockEntity.HEAT_TICKS, 0, 1);
                int glow = LightTexture.pack(Math.max(LightTexture.block(light), (int) (k * 15)), LightTexture.sky(light));
                for (int i = 0; i < 3; i++) ingot(ps, b, i, glow);
            }
            case HAMMER -> {
                float grow = (f.blows() + Mth.clamp(age / 4, 0, 1) - 1 + 1) / (float) ForgeBlockEntity.BLOWS;
                lying(ps, hot, b, LightTexture.FULL_BRIGHT, .30f + .52f * Math.min(1, grow), 1.9f - .9f * Math.min(1, grow));
                hammer(ps, b, light, f.blows() == 0 ? 99 : age);
            }
            case QUENCH -> lying(ps, age < 14 ? hot : blade, b, age < 14 ? LightTexture.FULL_BRIGHT : light, .82f, 1);
            case WRAP -> {
                ps.translate(0, .05 + Mth.sin(age * .08f) * .012, 0);
                lying(ps, blade, b, light, .82f, 1);
            }
        }
        ps.popPose();
    }

    private void ingot(PoseStack ps, MultiBufferSource b, int i, int light) {
        ps.pushPose();
        ps.translate((i - 1) * .17, .02, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90));
        ps.scale(.32f, .32f, .5f);
        items.renderStatic(ingot, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, b, null, 0);
        ps.popPose();
    }

    private void lying(PoseStack ps, ItemStack s, MultiBufferSource b, int light, float len, float fat) {
        ps.pushPose();
        ps.translate(0, .025, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(-90));
        ps.mulPose(Axis.YP.rotationDegrees(90));
        ps.scale(.85f * fat, len, .85f * fat);
        ps.translate(0, -.38, 0);
        items.renderStatic(s, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, b, null, 0);
        ps.popPose();
    }

    /** The hammer stays raised and comes down with each blow. */
    private void hammer(PoseStack ps, MultiBufferSource b, int light, float age) {
        float up = age < 2 ? 0 : Mth.clamp((age - 2) / 7, 0, 1);
        up = up * up * (3 - 2 * up);
        ps.pushPose();
        ps.translate(.62, .10, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(-(8 + 52 * up)));
        var vc = b.getBuffer(RenderType.entityCutoutNoCull(Parts.GRAIN));
        box(ps, vc, -.62f, .0f, -.022f, .06f, .044f, .022f, 0x7A5632, light);
        box(ps, vc, -.70f, -.075f, -.06f, -.56f, .12f, .06f, 0x4A4E5A, light);
        box(ps, vc, -.705f, -.085f, -.065f, -.555f, -.055f, .065f, 0x8A90A0, light);
        ps.popPose();
    }

    private static void box(PoseStack ps, com.mojang.blaze3d.vertex.VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int light) {
        var p = ps.last();
        float[][] f = {{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0}, {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0}, {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1}, {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0}, {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0}};
        for (float[] q : f) for (int k = 0; k < 4; k++)
            vc.addVertex(p, q[k * 3], q[k * 3 + 1], q[k * 3 + 2]).setColor(0xFF000000 | rgb).setUv(k == 1 || k == 2 ? .4f : 0, k > 1 ? .4f : 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, q[12], q[13], q[14]);
    }

    @Override public AABB getRenderBoundingBox(ForgeBlockEntity f) { return new AABB(f.getBlockPos()).inflate(1); }
}
