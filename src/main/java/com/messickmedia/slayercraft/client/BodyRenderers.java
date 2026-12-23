package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.anim.DemonPatch;
import com.messickmedia.slayercraft.anim.TeacherPatch;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.BreathTeacher;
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

    /** Which skin and parts this body wears. */
    static String look(Mob e, String name) { return e instanceof StrayDemon d ? d.kind().look : e instanceof BreathTeacher t ? t.style().teacher : e instanceof com.messickmedia.slayercraft.entity.Swordsman s ? s.look() : name; }

    private static final java.util.Map<String, RenderType> GLOWS = new java.util.HashMap<>();

    private static double far(Mob e) { return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position()); }

    private static RenderType glow(String look) { return GLOWS.computeIfAbsent(look, l -> RenderType.eyes(tex(l + "_glow"))); }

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

        @Override public ResourceLocation getTextureLocation(T e) { return tex(look(e, name)); }
    }

    static final class Demon extends Base<StrayDemon> {
        Demon(EntityRendererProvider.Context c) { super(c, "demon"); }

        @Override
        protected RenderType getRenderType(StrayDemon e, boolean visible, boolean ghost, boolean glowing) {
            return e.deathTime > 0 && visible ? RenderType.entityTranslucent(getTextureLocation(e)) : super.getRenderType(e, visible, ghost, glowing);
        }

        @Override protected float getFlipDegrees(StrayDemon e) { return 0; }
    }

    static final class Teacher extends Base<BreathTeacher> {
        Teacher(EntityRendererProvider.Context c) {
            super(c, "teacher");
            addLayer(new CarryLayer.Vanilla<>(this));
        }
    }

    static final class Corps extends Base<com.messickmedia.slayercraft.entity.Swordsman> {
        Corps(EntityRendererProvider.Context c) {
            super(c, "corps_water");
            addLayer(new CarryLayer.Vanilla<>(this));
        }
    }

    static final class Glow<T extends Mob> extends RenderLayer<T, PlayerModel<T>> {
        final String name;

        Glow(RenderLayerParent<T, PlayerModel<T>> r, String name) {
            super(r);
            this.name = name;
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, T e, float a, float c, float d, float f, float g, float h) {
            if (e.deathTime < 12) getParentModel().renderToBuffer(ps, b.getBuffer(glow(look(e, name))), 0xF000F0, OverlayTexture.NO_OVERLAY);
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
            Parts.body(look(e, name)).forEach((joint, quads) -> {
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
        final String name;

        EfGlow(String name) { this.name = name; }

        @Override
        protected void renderLayer(T patch, E e, Glow<E> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
            if (e.deathTime < 12 && far(e) < 44 * 44) Meshes.BIPED.get().draw(ps, b, glow(look(e, name)), 0xF000F0, 1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
        }
    }

    private static final class EfParts<E extends Mob, T extends LivingEntityPatch<E>> extends PatchedLayer<E, T, PlayerModel<E>, VanillaParts<E>> {
        final String name;

        EfParts(String name) { this.name = name; }

        @Override
        protected void renderLayer(T patch, E e, VanillaParts<E> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
            float a = fade(e, pt);
            var vc = b.getBuffer(a < 1 ? RenderType.entityTranslucent(Parts.GRAIN) : RenderType.entityCutoutNoCull(Parts.GRAIN));
            float least = e instanceof com.messickmedia.slayercraft.entity.Moon ? 0 : Parts.worth(far(e));
            boolean headless = e instanceof StrayDemon d && d.severed() && !d.wilted();
            int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 6 && e.isAlive()));
            for (var part : Parts.body(look(e, name)).entrySet()) {
                if (headless && part.getKey().equals("Head")) continue;
                Joint j = patch.getArmature().searchJointByName(part.getKey());
                if (j == null) continue;
                ps.pushPose();
                MathUtils.mulStack(ps, poses[j.getId()]);
                Parts.draw(ps.last(), vc, part.getValue(), light, overlay, a, least);
                ps.popPose();
            }
            if (e instanceof com.messickmedia.slayercraft.entity.LowerSix six) {
                ps.pushPose();
                MathUtils.mulStack(ps, poses[patch.getArmature().searchJointByName("Chest").getId()]);
                SixArms.draw(six, ps, b, light, overlay, a, pt);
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
            if (p.getOriginal().kind() == DemonKind.BRUTE) {
                shape(pose, "Chest", 1.22f, 1.06f, 1.30f);
                shape(pose, "Head", 0.82f, 0.94f, 0.77f);
            } else if (p.getOriginal().kind() == DemonKind.STALKER) {
                shape(pose, "Chest", 0.86f, 1.08f, 0.84f);
                shape(pose, "Head", 1.06f, 0.87f, 1.08f);
                shape(pose, "Arm_R", 0.88f, 1.22f, 0.88f);
                shape(pose, "Arm_L", 0.88f, 1.22f, 0.88f);
                shape(pose, "Thigh_R", 0.84f, 1f, 0.84f);
                shape(pose, "Thigh_L", 0.84f, 1f, 0.84f);
            }
            switch (p.getOriginal().kind()) {
                case BLOATER -> {
                    shape(pose, "Head", .86f, .88f, .86f);
                    shape(pose, "Arm_R", .84f, .94f, .84f);
                    shape(pose, "Arm_L", .84f, .94f, .84f);
                }
                case BITER -> {
                    shape(pose, "Head", 1.42f, 1.30f, 1.36f);
                    shape(pose, "Chest", .80f, .96f, .90f);
                    for (String j : new String[]{"Arm_R", "Arm_L", "Thigh_R", "Thigh_L"}) shape(pose, j, .8f, 1f, .8f);
                }
                case GNAWER -> {
                    shape(pose, "Chest", .88f, 1f, .92f);
                    for (String j : new String[]{"Arm_R", "Arm_L", "Thigh_R", "Thigh_L"}) shape(pose, j, .84f, 1f, .84f);
                }
                default -> { }
            }
            if (p.getOriginal().severed() && !p.getOriginal().wilted()) pose.orElseEmpty("Head").frontResult(JointTransform.scale(new Vec3f(0.001f, 0.001f, 0.001f)), OpenMatrix4f::mul);
        }

        private static void shape(Pose pose, String joint, float x, float y, float z) { pose.orElseEmpty(joint).frontResult(JointTransform.scale(new Vec3f(x, y, z)), OpenMatrix4f::mul); }

        @Override
        public void render(StrayDemon e, DemonPatch p, Demon r, MultiBufferSource b, PoseStack ps, int light, float pt) {
            if (e.under()) return;
            if (e.deathTime == 1) p.getEntityDecorations().addColorModifier(FADE, (Vector4f v, float partial) -> v.w *= fade(e, partial));
            super.render(e, p, r, b, ps, light, pt);
        }
    }

    private static final yesman.epicfight.api.event.IdentifierProvider FADE = yesman.epicfight.api.event.IdentifierProvider.constant(SlayerCraft.id("ash"));

    static final class PatchedTeacher extends PHumanoidRenderer<BreathTeacher, TeacherPatch, PlayerModel<BreathTeacher>, Teacher, HumanoidMesh> {
        PatchedTeacher(EntityRendererProvider.Context c, EntityType<?> t) {
            super(Meshes.BIPED, c, t);
            addPatchedLayerAlways(Glow.class, new EfGlow<>("teacher"));
            addPatchedLayerAlways(VanillaParts.class, new EfParts<>("teacher"));
            addPatchedLayerAlways(CarryLayer.Vanilla.class, new CarryLayer.Skip<>());
            addCustomLayer(new CarryLayer<>());
        }
    }

    static final class PatchedCorps extends PHumanoidRenderer<com.messickmedia.slayercraft.entity.Swordsman, com.messickmedia.slayercraft.anim.SwordsmanPatch, PlayerModel<com.messickmedia.slayercraft.entity.Swordsman>, Corps, HumanoidMesh> {
        PatchedCorps(EntityRendererProvider.Context c, EntityType<?> t) {
            super(Meshes.BIPED, c, t);
            addPatchedLayerAlways(Glow.class, new Nothing<>());
            addPatchedLayerAlways(VanillaParts.class, new EfParts<>("corps_water"));
            addPatchedLayerAlways(CarryLayer.Vanilla.class, new CarryLayer.Skip<>());
            addCustomLayer(new CarryLayer<>());
        }
    }

    /** Nothing about these people glows. */
    private static final class Nothing<E extends Mob, T extends LivingEntityPatch<E>> extends PatchedLayer<E, T, PlayerModel<E>, Glow<E>> {
        @Override
        protected void renderLayer(T patch, E e, Glow<E> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {}
    }

    private BodyRenderers() {}
}
