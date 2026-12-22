package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.WaterForm;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * The katana as its owner sees it. Epic Fight shows the third-person body from the eye, where a sword held at the hip is out of
 * sight; here the arms play clips made for this view (fp_* in tools/anim/clips.py). Epic Fight's own cuts keep their motion and are
 * lifted into view. Every change of motion is a short blend from whatever was on screen.
 */
public final class FirstPerson {
    private enum Mode { IDLE, WALK, RUN, GUARD, DRAW, SWING, FORM, BODY }

    private static final String[] LEFT = {"Shoulder_L", "Arm_L", "Elbow_L", "Hand_L", "Tool_L"};
    private static Mode mode = Mode.IDLE;
    private static String clip = "fp_idle";
    private static int age, fade, drawn, slot = -1;
    /** What was on screen when the motion changed. */
    private static Pose from;
    private static float fromLift, blend = 1;

    static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post e) -> { if (!Minecraft.getInstance().isPaused()) tick(); });
        bus.addListener(EventPriority.HIGHEST, FirstPerson::hand);
    }

    private static LocalPlayerPatch patch() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null ? null : EpicFightCapabilities.getEntityPatch(p, LocalPlayerPatch.class);
    }

    /** True while this class is drawing the player's own hands. */
    public static boolean showing() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.options.getCameraType().isFirstPerson() && NichirinKatana.holding(mc.player) && !mc.player.isSpectator() && !mc.player.isScoping() && !mc.player.isUsingItem() && patch() != null;
    }

    // ---------------------------------------------------------------- which motion
    private static void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        LocalPlayerPatch patch = patch();
        if (p == null || patch == null || !NichirinKatana.holding(p)) {
            slot = -1;
            mode = Mode.IDLE;
            from = null;
            return;
        }
        age++;
        if (slot != p.getInventory().selected) {
            slot = p.getInventory().selected;
            from = null;
            mode = Mode.DRAW;
            clip = "fp_draw";
            age = 0;
            blend = 1;
            return;
        }
        Mode m;
        String c;
        int t = ClientState.tick - ClientState.formAt;
        WaterForm f = ClientState.form;
        double speed = p.getDeltaMovement().horizontalDistance();
        if (f != null && t < ticks("fp_water_" + (f.ordinal() + 1))) {
            m = Mode.FORM;
            c = "fp_water_" + (f.ordinal() + 1);
        } else if (patch.isEpicFightMode() && acting(patch)) {
            m = Mode.BODY;
            c = "";
        } else if (patch.isEpicFightMode() && patch.getClientAnimator().currentCompositeMotion() == LivingMotions.BLOCK) {
            m = Mode.GUARD;
            c = "fp_guard";
        } else if (mode == Mode.DRAW && age < 10) {
            m = Mode.DRAW;
            c = "fp_draw";
        } else if (!patch.isEpicFightMode() && (p.swinging && p.swingTime <= 1 || mode == Mode.SWING && age < 8)) {
            m = Mode.SWING;
            c = "fp_swing";
        } else if (p.isSprinting() && speed > 0.1) {
            m = Mode.RUN;
            c = "fp_run";
        } else if (p.onGround() && speed > 0.04) {
            m = Mode.WALK;
            c = "fp_walk";
        } else {
            m = Mode.IDLE;
            c = "fp_idle";
        }
        boolean again = m == Mode.FORM && t == 0 && mode == Mode.FORM;
        if (m != mode || !c.equals(clip) || again) {
            from = pose(patch, 1);
            fromLift = lift(1);
            int len = m == Mode.FORM || m == Mode.BODY || m == Mode.SWING ? 2 : m == Mode.GUARD ? 3 : 6;
            mode = m;
            clip = c;
            age = m == Mode.FORM ? t : 0;
            fade = len;
            drawn = 0;
            blend = 0;
        }
        drawn++;
    }

    private static boolean acting(LocalPlayerPatch patch) {
        var playing = patch.getClientAnimator().baseLayer.animationPlayer.getRealAnimation();
        return playing != null && playing.get() != null && playing.get().isMainFrameAnimation() && !playing.get().getRegistryName().getNamespace().equals("slayercraft") && patch.getEntityState().inaction();
    }

    private static int ticks(String c) { return SlayerClips.get(c) == null ? 0 : Math.round(SlayerClips.get(c).get().getTotalTime() * 20); }

    // ---------------------------------------------------------------- the pose at this instant
    private static float ease(float pt) {
        if (from == null) return 1;
        float k = Mth.clamp((drawn - 1 + pt) / Math.max(1, fade), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static float lift(float pt) {
        float own = mode == Mode.BODY ? 1 : 0;
        return Mth.lerp(ease(pt), fromLift, own);
    }

    private static Pose pose(LocalPlayerPatch patch, float pt) {
        Pose now;
        if (mode == Mode.BODY || SlayerClips.get(clip) == null) now = patch.getClientAnimator().getPose(pt);
        else {
            var a = SlayerClips.get(clip).get();
            float len = a.getTotalTime(), t = Math.max(0, (age - 1 + pt) / 20f);
            boolean loop = mode == Mode.IDLE || mode == Mode.WALK || mode == Mode.RUN || mode == Mode.GUARD;
            now = a.getPoseByTime(patch, loop ? t % len : Math.min(t, len), 1f);
        }
        float k = ease(pt);
        Pose out = k >= 1 ? now : Pose.interpolatePose(from, now, k);
        // a torch or shield keeps the left hand for itself
        if (!patch.getOriginal().getOffhandItem().isEmpty() && mode != Mode.BODY) {
            Pose free = SlayerClips.get("fp_free").get().getPoseByTime(patch, 0, 1f);
            for (String j : LEFT) if (free.hasTransform(j)) out.putJointData(j, free.get(j));
        }
        return out;
    }

    // ---------------------------------------------------------------- drawing
    private static final float EYE = 1.67f;

    private static void hand(RenderHandEvent e) {
        if (!showing()) return;
        e.setCanceled(true);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        LocalPlayerPatch patch = patch();
        LocalPlayer p = patch.getOriginal();
        float pt = e.getPartialTick(), up = lift(pt);
        OpenMatrix4f[] poses = patch.getArmature().getPoseAsTransformMatrix(pose(patch, pt), false);
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(0, -EYE + up * 0.26f, -up * 0.16f);
        if (!p.isInvisible()) {
            HumanoidMesh mesh = (PlayerSkin.Model.WIDE == p.getSkin().model() ? Meshes.BIPED : Meshes.ALEX).get();
            mesh.initialize();
            for (SkinnedMesh.SkinnedMeshPart part : mesh.getAllParts()) part.setHidden(true);
            mesh.leftArm.setHidden(false);
            mesh.rightArm.setHidden(false);
            mesh.leftSleeve.setHidden(false);
            mesh.rightSleeve.setHidden(false);
            mesh.draw(ps, e.getMultiBufferSource(), RenderType.entityCutoutNoCull(p.getSkin().texture()), e.getPackedLight(), 1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
            mesh.initialize();
        }
        var items = RenderEngine.getInstance();
        items.getItemRenderer(p.getMainHandItem()).renderItemInHand(p.getMainHandItem(), patch, InteractionHand.MAIN_HAND, poses, e.getMultiBufferSource(), ps, e.getPackedLight(), pt);
        if (!p.getOffhandItem().isEmpty()) items.getItemRenderer(p.getOffhandItem()).renderItemInHand(p.getOffhandItem(), patch, InteractionHand.OFF_HAND, poses, e.getMultiBufferSource(), ps, e.getPackedLight(), pt);
        ps.popPose();
    }

    /** Guard and tip of the blade in the world, exactly where the player sees them. Hands are drawn with a fixed 70 degree view, so the spread is matched to the world's. */
    public static void blade(float pt, Vec3 guard, Vec3 tip, Vec3[] out) {
        LocalPlayerPatch patch = patch();
        LocalPlayer p = patch.getOriginal();
        Joint tool = patch.getArmature().searchJointByName("Tool_R");
        OpenMatrix4f m = patch.getArmature().getBoundTransformFor(pose(patch, pt), tool);
        float up = lift(pt), d = Mth.DEG_TO_RAD, wide = (float) (Math.tan(Minecraft.getInstance().options.fov().get() * p.getFieldOfViewModifier() * d / 2) / Math.tan(35 * d));
        Quaternionf view = new Quaternionf().rotationYXZ((180 - p.getViewYRot(pt)) * d, -p.getViewXRot(pt) * d, 0);
        Vec3 eye = p.getEyePosition(pt);
        for (int i = 0; i < 2; i++) {
            Vec3 v = OpenMatrix4f.transform(m, i == 0 ? guard : tip);
            Vector3f c = new Vector3f((float) v.x * wide, ((float) v.y - EYE + up * 0.26f) * wide, (float) v.z - up * 0.16f).rotate(view);
            out[i] = eye.add(c.x, c.y, c.z);
        }
    }

    private FirstPerson() {}
}
