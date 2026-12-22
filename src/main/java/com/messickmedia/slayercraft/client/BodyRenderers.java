package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.anim.DemonPatch;
import com.messickmedia.slayercraft.anim.TeacherPatch;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.WaterTeacher;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.joml.Vector4f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PHumanoidRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The demon and the teacher: a pixel skin, a glow map, and baked 3D parts on their joints. */
final class BodyRenderers {
    private static ResourceLocation tex(String n) { return SlayerCraft.id("textures/entity/" + n + ".png"); }

    /** Fades with the ash once a demon is finished. */
    static float fade(Mob e, float pt) { return e.deathTime <= 0 ? 1f : Math.max(0f, 1f - Math.max(0, e.deathTime + pt - 14) / 30f); }

    // ---------------------------------------------------------------- vanilla fallback renderers (also hold the textures)
    abstract static class Base<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
        final String name;

        Base(EntityRendererProvider.Context c, String name) {
            super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
            this.name = name;
            addLayer(new Glow<>(this, name));
            addLayer(new VanillaParts<>(this, name));
        }

        @Override public ResourceLocation getTextureLocation(T e) { return tex(name); }
    }

    static final class Demon extends Base<StrayDemon> {
        Demon(EntityRendererProvider.Context c) { super(c, "demon"); }

        @Override
        protected RenderType getRenderType(StrayDemon e, boolean visible, boolean ghost, boolean glowing) {
            return e.deathTime > 0 && visible ? RenderType.entityTranslucent(tex(name)) : super.getRenderType(e, visible, ghost, glowing);
        }

        @Override protected float getFlipDegrees(StrayDemon e) { return 0; }
    }

    static final class Teacher extends Base<WaterTeacher> {
        Teacher(EntityRendererProvider.Context c) {
            super(c, "teacher");
            addLayer(new CarryLayer.Vanilla<>(this));
        }
    }

    static final class Glow<T extends Mob> extends RenderLayer<T, PlayerModel<T>> {
        final RenderType type;

        Glow(RenderLayerParent<T, PlayerModel<T>> r, String name) {
            super(r);
            type = RenderType.eyes(tex(name + "_glow"));
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, T e, float a, float c, float d, float f, float g, float h) {
            if (e.deathTime < 12) getParentModel().renderToBuffer(ps, b.getBuffer(type), 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }

    /** Used only when Epic Fight's model is switched off. */
    static final class VanillaParts<T extends Mob> extends RenderLayer<T, PlayerModel<T>> {
        final String name;

        VanillaParts(RenderLayerParent<T, PlayerModel<T>> r, String name) {
            super(r);
            this.name = name;
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, T e, float a, float c, float d, float f, float g, float h) {
            var vc = b.getBuffer(RenderType.entityCutoutNoCull(Parts.GRAIN));
            PlayerModel<T> m = getParentModel();
            Parts.body(name).forEach((joint, quads) -> {
                ModelPart part = switch (joint) {
                    case "Head" -> m.head;
                    case "Hand_R" -> m.rightArm;
                    case "Hand_L" -> m.leftArm;
                    default -> m.body;
                };
                ps.pushPose();
                part.translateAndRotate(ps);
                boolean hand = joint.startsWith("Hand");
                if (hand) ps.translate(joint.endsWith("R") ? -1 / 16f : 1 / 16f, 0.26f, 0);
                else ps.scale(-1, -1, 1);
                if (joint.equals("Chest")) ps.translate(0, -0.386f, 0);
                if (joint.equals("Torso")) ps.translate(0, -0.686f, 0);
                Parts.draw(ps.last(), vc, quads, light, OverlayTexture.NO_OVERLAY, 1);
                ps.popPose();
            });
        }
    }

    // ---------------------------------------------------------------- Epic Fight renderers
    private static final class EfGlow<E extends Mob, T extends LivingEntityPatch<E>> extends PatchedLayer<E, T, PlayerModel<E>, Glow<E>> {
        final RenderType type;

        EfGlow(String name) { type = RenderType.eyes(tex(name + "_glow")); }

        @Override
        protected void renderLayer(T patch, E e, Glow<E> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
            if (e.deathTime < 12) Meshes.BIPED.get().draw(ps, b, type, 0xF000F0, 1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
        }
    }

    private static final class EfParts<E extends Mob, T extends LivingEntityPatch<E>> extends PatchedLayer<E, T, PlayerModel<E>, VanillaParts<E>> {
        final String name;

        EfParts(String name) { this.name = name; }

        @Override
        protected void renderLayer(T patch, E e, VanillaParts<E> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
            float a = fade(e, pt);
            var vc = b.getBuffer(a < 1 ? RenderType.entityTranslucent(Parts.GRAIN) : RenderType.entityCutoutNoCull(Parts.GRAIN));
            boolean headless = e instanceof StrayDemon d && d.severed();
            int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 6 && e.isAlive()));
            for (var part : Parts.body(name).entrySet()) {
                if (headless && part.getKey().equals("Head")) continue;
                Joint j = patch.getArmature().searchJointByName(part.getKey());
                if (j == null) continue;
                ps.pushPose();
                MathUtils.mulStack(ps, poses[j.getId()]);
                Parts.draw(ps.last(), vc, part.getValue(), light, overlay, a);
                ps.popPose();
            }
        }
    }

    static final class PatchedDemon extends PHumanoidRenderer<StrayDemon, DemonPatch, PlayerModel<StrayDemon>, Demon, HumanoidMesh> {
        PatchedDemon(EntityRendererProvider.Context c, EntityType<?> t) {
            super(Meshes.BIPED, c, t);
            addPatchedLayerAlways(Glow.class, new EfGlow<>("demon"));
            addPatchedLayerAlways(VanillaParts.class, new EfParts<>("demon"));
        }

        /** A short flash when cut; none on a body that is already ash. */
        @Override
        protected int getOverlayCoord(StrayDemon e, DemonPatch p, float pt) { return OverlayTexture.pack(0, OverlayTexture.v(e.hurtTime > 6 && e.isAlive())); }

        @Override
        public void setJointTransforms(DemonPatch p, Armature arm, Pose pose, float pt) {
            super.setJointTransforms(p, arm, pose, pt);
            if (p.getOriginal().severed()) pose.orElseEmpty("Head").frontResult(JointTransform.scale(new Vec3f(0.001f, 0.001f, 0.001f)), OpenMatrix4f::mul);
        }

        @Override
        public void render(StrayDemon e, DemonPatch p, Demon r, MultiBufferSource b, PoseStack ps, int light, float pt) {
            if (e.deathTime == 1) p.getEntityDecorations().addColorModifier(FADE, (Vector4f v, float partial) -> v.w *= fade(e, partial));
            super.render(e, p, r, b, ps, light, pt);
        }
    }

    private static final yesman.epicfight.api.event.IdentifierProvider FADE = yesman.epicfight.api.event.IdentifierProvider.constant(SlayerCraft.id("ash"));

    static final class PatchedTeacher extends PHumanoidRenderer<WaterTeacher, TeacherPatch, PlayerModel<WaterTeacher>, Teacher, HumanoidMesh> {
        PatchedTeacher(EntityRendererProvider.Context c, EntityType<?> t) {
            super(Meshes.BIPED, c, t);
            addPatchedLayerAlways(Glow.class, new EfGlow<>("teacher"));
            addPatchedLayerAlways(VanillaParts.class, new EfParts<>("teacher"));
            addPatchedLayerAlways(CarryLayer.Vanilla.class, new CarryLayer.Skip<>());
            addCustomLayer(new CarryLayer<>());
        }
    }

    private BodyRenderers() {}
}
