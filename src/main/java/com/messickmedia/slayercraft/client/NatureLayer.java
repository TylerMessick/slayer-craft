package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.core.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.HashMap;
import java.util.Map;

/** A pillar's mark, or a demon's skin, eyes, horns and claws, over whatever a player looks like. */
final class NatureLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends net.minecraft.client.model.EntityModel<E>> extends PatchedLayer<E, T, M, RenderLayer<E, M>> {
    private static final Map<String, RenderType> INK = new HashMap<>(), LIGHT = new HashMap<>();

    private static RenderType ink(String n) { return INK.computeIfAbsent(n, k -> RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath(SlayerCraft.ID, "textures/entity/" + k + ".png"))); }
    private static RenderType light(String n) { return LIGHT.computeIfAbsent(n, k -> RenderType.eyes(ResourceLocation.fromNamespaceAndPath(SlayerCraft.ID, "textures/entity/" + k + "_glow.png"))); }

    /** Which picture he wears, or null. */
    static String look(LivingEntity e) {
        if (e.isInvisible() || !(ClientState.WORN.get(e.getId()) instanceof Net.Worn w)) return null;
        if (w.demon()) return com.messickmedia.slayercraft.client.fx.BodyFx.early(e) ? null : w.nature() == 2 ? "turned_thorn" : w.nature() == 3 ? "turned_shadow" : "turned_dark";
        return w.marked() && !w.style().art() ? "mark_" + w.style().id() : null;
    }

    /** A sleeping mark is ink with a little light in it; a waking one beats. */
    static float glow(LivingEntity e, float pt) {
        Net.Worn w = ClientState.WORN.get(e.getId());
        if (w == null) return 0;
        float t = e.tickCount + pt;
        return w.demon() ? .85f : w.awake() ? .82f + .18f * Mth.sin(t * .28f) : .16f + .05f * Mth.sin(t * .06f);
    }

    /** Everything drawn on the skin, with the mesh and pose given. */
    static void paint(PoseStack ps, MultiBufferSource b, HumanoidMesh mesh, yesman.epicfight.api.model.Armature arm, OpenMatrix4f[] poses, LivingEntity e, int light, float pt) {
        String n = look(e);
        if (n == null) return;
        mesh.draw(ps, b, ink(n), light, 1, 1, 1, 1, OverlayTexture.NO_OVERLAY, arm, poses);
        float g = glow(e, pt);
        mesh.draw(ps, b, light(n), 0xF000F0, g, g, g, 1, OverlayTexture.NO_OVERLAY, arm, poses);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void addTo(PatchedLivingEntityRenderer<?, ?, ?, ?, ?> r) {
        ((PatchedLivingEntityRenderer) r).addPatchedLayerAlways(Vanilla.class, new CarryLayer.Skip());
        ((PatchedLivingEntityRenderer) r).addCustomLayer(new NatureLayer());
    }

    @Override
    protected void renderLayer(T patch, E e, RenderLayer<E, M> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
        String n = look(e);
        if (n == null || e.isSpectator()) return;
        boolean slim = e instanceof AbstractClientPlayer p && p.getSkin().model() == PlayerSkin.Model.SLIM;
        paint(ps, b, (slim ? Meshes.ALEX : Meshes.BIPED).get(), patch.getArmature(), poses, e, light, pt);
        if (!n.startsWith("turned")) return;
        var vc = b.getBuffer(RenderType.entityCutoutNoCull(Parts.GRAIN));
        for (var part : Parts.body(n).entrySet()) {
            Joint j = patch.getArmature().searchJointByName(part.getKey());
            if (j == null) continue;
            ps.pushPose();
            MathUtils.mulStack(ps, poses[j.getId()]);
            Parts.draw(ps.last(), vc, part.getValue(), light, OverlayTexture.NO_OVERLAY, 1);
            ps.popPose();
        }
    }

    /** For the vanilla model, when Epic Fight's is switched off. */
    static final class Vanilla extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Vanilla(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, AbstractClientPlayer e, float a, float c, float pt, float d, float f, float g) {
            String n = look(e);
            if (n == null) return;
            getParentModel().renderToBuffer(ps, b.getBuffer(ink(n)), light, OverlayTexture.NO_OVERLAY);
            int k = (int) (255 * glow(e, pt));
            getParentModel().renderToBuffer(ps, b.getBuffer(light(n)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | k << 16 | k << 8 | k);
        }
    }
}
