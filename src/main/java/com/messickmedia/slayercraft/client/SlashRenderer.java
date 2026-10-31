package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.entity.SlashProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/** Flying crescent slash: a glowing 3D crescent sheet with a white-hot core, facing its direction of travel. */
public class SlashRenderer extends EntityRenderer<SlashProjectile> {
    private static final int N = 18;

    public SlashRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SlashProjectile e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        Vec3 v = e.getDeltaMovement();
        if (v.lengthSqr() < 1.0E-6) return;
        Vec3 fwd = v.normalize();
        Vec3 side = fwd.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        side = side.normalize();
        float s = e.size();
        int base = e.frost() ? 0xBFE9FF : e.colorOverride() >= 0 ? e.colorOverride() : FxClient.COLORS[e.style().ordinal()][0];
        int core = e.frost() ? 0xFFFFFF : e.colorOverride() >= 0 ? 0xFFD0D0 : FxClient.COLORS[e.style().ordinal()][1];
        float[] cb = FxClient.rgb(base), cc = FxClient.rgb(core);
        float flick = 0.85f + 0.15f * Mth.sin((e.tickCount + pt) * 1.7f);

        VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
        PoseStack.Pose pose = ps.last();
        for (int layer = 0; layer < 2; layer++) {
            float wScale = layer == 0 ? 1f : 0.35f;
            float[] col = layer == 0 ? cb : cc;
            float alpha = (layer == 0 ? 0.75f : 0.95f) * flick;
            for (int i = 0; i < N - 1; i++) {
                Vec3[] a = edge(i, fwd, side, s, wScale), b = edge(i + 1, fwd, side, s, wScale);
                float ta = taper(i), tb = taper(i + 1);
                put(vc, pose, a[0], col, alpha * ta);
                put(vc, pose, a[1], col, alpha * ta * 0.5f);
                put(vc, pose, b[1], col, alpha * tb * 0.5f);
                put(vc, pose, b[0], col, alpha * tb);
            }
        }
    }

    private static float taper(int i) {
        float t = (float) i / (N - 1) * 2 - 1;
        return (float) Math.pow(Math.max(0, 1 - t * t), 0.5);
    }

    /** Inner (leading, thick) and outer point of the crescent at sample i, relative to the entity. */
    private static Vec3[] edge(int i, Vec3 fwd, Vec3 side, float s, float wScale) {
        double t = (double) i / (N - 1) * 2 - 1;
        double bow = (1 - t * t) * 0.6 * s - 0.3 * s;
        double w = 0.32 * s * Math.pow(Math.max(0, 1 - t * t), 0.7) * wScale;
        Vec3 p = side.scale(t * s).add(fwd.scale(bow)).add(0, Math.abs(t) * 0.12 * s, 0);
        return new Vec3[]{p.add(fwd.scale(w * 0.3)), p.add(fwd.scale(-w))};
    }

    private static void put(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float[] c, float a) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(c[0], c[1], c[2], Mth.clamp(a, 0, 1));
    }

    @Override
    public ResourceLocation getTextureLocation(SlashProjectile e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
