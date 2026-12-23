package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.entity.TrainingBoulder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Two halves, a rope, and as much of the crack as has been cut. */
final class BoulderRenderer extends EntityRenderer<TrainingBoulder> {
    private static final RenderType STONE = RenderType.entityCutoutNoCull(Parts.GRAIN);

    BoulderRenderer(EntityRendererProvider.Context c) {
        super(c);
        shadowRadius = 1.3f;
    }

    @Override public ResourceLocation getTextureLocation(TrainingBoulder b) { return Parts.GRAIN; }

    @Override
    public void render(TrainingBoulder b, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer vc = buf.getBuffer(STONE);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-b.getYRot()));
        // it shudders when it is struck
        float hit = b.struck + pt;
        if (hit < 7) ps.translate(Mth.sin(hit * 4) * .02f * (1 - hit / 7), 0, -.03f * (1 - hit / 7));
        float t = b.open < 0 ? 0 : b.open + pt, fall = Mth.clamp((t - 2) / 13f, 0, 1), rock = t > 15 && t < 40 ? Mth.sin((t - 15) * .8f) * 2.2f * (1 - (t - 15) / 25f) : 0;
        fall = fall * fall;
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            if (b.open >= 0) {
                // each half goes over on its outer edge
                ps.translate(s * (.10f + .34f * fall), 0, 0);
                ps.translate(s * .95f, 0, 0);
                ps.mulPose(Axis.ZP.rotationDegrees(-s * (34 * fall + rock)));
                ps.translate(-s * .95f, -.10f * fall, 0);
            }
            draw(b, s < 0 ? "L" : "R", ps, vc, light);
            ps.popPose();
        }
        if (b.open < 0) {
            draw(b, "Rope", ps, vc, light);
            for (int i = 0; i < b.crack(); i++) draw(b, "C" + i, ps, vc, light);
        }
        ps.popPose();
        super.render(b, yaw, pt, ps, buf, light);
    }

    @Override
    public boolean shouldRender(TrainingBoulder b, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return b.distanceToSqr(x, y, z) < 56 * 56 && super.shouldRender(b, f, x, y, z); }

    private static void draw(TrainingBoulder b, String part, PoseStack ps, VertexConsumer vc, int light) { Parts.draw(ps.last(), vc, Parts.body("boulder").getOrDefault(part, java.util.List.of()), light, OverlayTexture.NO_OVERLAY, 1, 0); }
}
