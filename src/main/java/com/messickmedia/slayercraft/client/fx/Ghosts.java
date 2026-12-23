package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayList;

/** Figures of mist, or of light: the body as it stood a moment ago, left behind by the fast Mist and Thunder forms. */
final class Ghosts {
    private static final RenderType BODY = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/mist_body.png"), false);

    private static final RenderType LIGHT = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/thunder_body.png"), false);

    private static final RenderType BODY_DARK = Dusk.type("mist_body"), LIGHT_DARK = Dusk.type("thunder_body");

    private record Ghost(Vec3 at, OpenMatrix4f model, OpenMatrix4f[] poses, Armature armature, double start, int life, float alpha, LivingEntity owner, boolean light, int dark) {}

    private static final ArrayList<Ghost> GHOSTS = new ArrayList<>();

    static void leave(LivingEntity e, int life, float alpha) { leave(e, life, alpha, false); }

    static void leave(LivingEntity e, int life, float alpha, boolean light) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(e, LivingEntityPatch.class);
        if (patch == null || GHOSTS.size() > 24) return;
        OpenMatrix4f[] now = patch.getArmature().getPoseAsTransformMatrix(patch.getAnimator().getPose(1f), false), keep = new OpenMatrix4f[now.length];
        for (int i = 0; i < now.length; i++) keep[i] = new OpenMatrix4f(now[i]);
        GHOSTS.add(new Ghost(e.position(), new OpenMatrix4f(patch.getModelMatrix(1f)), keep, patch.getArmature(), WaterFx.time, life, alpha, e, light, Dusk.making));
    }

    static void tick() { GHOSTS.removeIf(g -> WaterFx.time > g.start + g.life); }

    static void clear() { GHOSTS.clear(); }

    static boolean any() { return !GHOSTS.isEmpty(); }

    static void render(MultiBufferSource.BufferSource buf, Vec3 cam, float pt, float bright) {
        if (GHOSTS.isEmpty()) return;
        boolean first = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        PoseStack ps = new PoseStack();
        for (Ghost g : GHOSTS) {
            float t = (float) (WaterFx.time - 1 + pt - g.start) / g.life;
            if (t < 0 || t > 1) continue;
            double d = g.at.distanceTo(cam);
            // a figure shows only once its owner has moved on, and never fills the eye
            boolean own = g.owner == Minecraft.getInstance().player;
            float a = g.alpha * (1 - t) * Mth.clamp((float) (g.owner.getPosition(pt).distanceTo(g.at) - .55) / .9f, 0, 1) * Mth.clamp((float) (d - (own && first ? 1.9 : .8)), 0, 1);
            if (a < .02f) continue;
            ps.pushPose();
            ps.translate(g.at.x - cam.x, g.at.y - cam.y + (g.light ? 0 : t * .06), g.at.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180));
            MathUtils.mulStack(ps, g.model);
            Meshes.BIPED.get().draw(ps, buf, g.dark >= 0 ? g.light ? LIGHT_DARK : BODY_DARK : g.light ? LIGHT : BODY, 0xF000F0, bright, bright, bright, a, OverlayTexture.NO_OVERLAY, g.armature, g.poses);
            ps.popPose();
        }
        buf.endBatch(BODY);
        buf.endBatch(LIGHT);
        buf.endBatch(BODY_DARK);
        buf.endBatch(LIGHT_DARK);
    }

    private Ghosts() {}
}
