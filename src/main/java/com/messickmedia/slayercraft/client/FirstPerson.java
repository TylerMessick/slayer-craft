package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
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
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

import java.util.HashMap;
import java.util.Map;

/**
 * The katana as its owner sees it. Epic Fight shows the third-person body from the eye, where a sword held at the hip is out of
 * sight; here the arms play clips made for this view (fp_* in tools/anim/clips.py). For Epic Fight's own cuts the clip that travels the
 * same way is chosen and stretched over the attack, so the blade crosses the view when the hit lands. Every change of motion is a short blend from whatever was on screen.
 */
public final class FirstPerson {
    private enum Mode { IDLE, WALK, RUN, GUARD, DRAW, SHEATH, SHEATHE, SWING, FORM, CUT, POISED, STONE, GOURD, ROLL }

    private static final String[] LEFT = {"Shoulder_L", "Arm_L", "Elbow_L", "Hand_L", "Tool_L"};
    private static Mode mode = Mode.IDLE;
    private static String clip = "fp_idle";
    private static int age, fade, drawn, slot = -1;
    /** What was on screen when the motion changed. */
    private static Pose from;
    /** Where the current Epic Fight attack is, in ticks of the fp_cut clips: last tick and now. */
    private static float cutWas, cutNow;
    /** The scabbard was in the left hand in the motion being left. */
    private static boolean sayaWas;
    private static final Map<String, String> CUTS = new HashMap<>();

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
        return mc.player != null && mc.options.getCameraType().isFirstPerson() && (NichirinKatana.holding(mc.player) || gourd(mc.player) || bare(mc.player)) && !mc.player.isSpectator() && !mc.player.isScoping() && !mc.player.isUsingItem() && patch() != null;
    }

    /** Using an art with nothing in his hand. */
    private static boolean bare(LocalPlayer p) { return p.getMainHandItem().isEmpty() && ClientState.form != null && ClientState.form.style.art() && ClientState.tick - ClientState.formAt < ticks("fp_" + ClientState.form.clip); }

    private static boolean gourd(LocalPlayer p) { return p.getMainHandItem().is(com.messickmedia.slayercraft.core.Reg.GOURD.get()); }

    // ---------------------------------------------------------------- which motion
    private static void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        LocalPlayerPatch patch = patch();
        if (p == null || patch == null || !NichirinKatana.holding(p) && !gourd(p) && !bare(p)) {
            slot = -1;
            mode = Mode.IDLE;
            from = null;
            return;
        }
        age++;
        if (gourd(p)) {
            String c = Drills.kind == com.messickmedia.slayercraft.data.Drill.GOURD ? "fp_gourd_blow" : "fp_gourd_hold";
            if (mode != Mode.GOURD || !c.equals(clip)) {
                from = mode == Mode.GOURD ? pose(patch, 1) : null;
                mode = Mode.GOURD;
                clip = c;
                age = drawn = 0;
                fade = 6;
            }
            slot = -1;
            drawn++;
            return;
        }
        if (slot != p.getInventory().selected && !bare(p)) {
            slot = p.getInventory().selected;
            from = null;
            mode = Mode.DRAW;
            clip = "fp_draw";
            age = 0;
            return;
        }
        Mode m;
        String c, cut;
        float was = cutNow;
        int t = ClientState.tick - ClientState.formAt;
        Form f = ClientState.form;
        double speed = p.getDeltaMovement().horizontalDistance();
        if (Drills.kind == com.messickmedia.slayercraft.data.Drill.BOULDER || Drills.cutAt >= 0) {
            m = Drills.cutAt >= 0 ? Mode.STONE : Mode.POISED;
            c = Drills.cutAt < 0 ? "fp_boulder_ready" : Drills.cutLast ? "fp_boulder_split" : "fp_boulder_cut";
        } else if (f != null && t < ticks("fp_" + f.clip(ClientState.step))) {
            m = Mode.FORM;
            c = "fp_" + f.clip(ClientState.step);
        } else if (com.messickmedia.slayercraft.client.fx.RollFx.rolling()) {
            m = Mode.ROLL;
            c = "fp_roll";
        } else if (patch.isEpicFightMode() && (cut = cut(patch)) != null) {
            m = Mode.CUT;
            c = cut;
        } else if (patch.isEpicFightMode() && patch.getClientAnimator().currentCompositeMotion() == LivingMotions.BLOCK) {
            m = Mode.GUARD;
            c = "fp_guard";
        } else if (patch.isEpicFightMode() && Sheath.resheathing(patch)) {
            m = Mode.SHEATHE;
            c = "fp_sheathe";
        } else if (patch.isEpicFightMode() && Sheath.ready(patch)) {
            m = Mode.SHEATH;
            c = "fp_sheath";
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
            float to = cutNow;
            cutNow = was;
            from = pose(patch, 1);
            sayaWas = saya();
            was = cutNow = to;
            int len = m == Mode.FORM || m == Mode.CUT || m == Mode.SWING || m == Mode.SHEATHE || m == Mode.ROLL ? 2 : m == Mode.GUARD ? 3 : 6;
            mode = m;
            clip = c;
            age = m == Mode.FORM ? t : 0;
            fade = len;
            drawn = 0;
        }
        cutWas = was;
        drawn++;
        if (mode == Mode.CUT) keepReach(p);
    }

    /** The clip for the attack Epic Fight is playing ("fp_cut_left#animation#phase"), or null. Also moves cutNow. */
    private static String cut(LocalPlayerPatch patch) {
        var player = patch.getClientAnimator().baseLayer.animationPlayer;
        var real = player.getRealAnimation();
        var name = real == null ? null : real.registryName();
        if (name == null || !(real.get() instanceof AttackAnimation a) || name.getNamespace().equals("slayercraft")) return null;
        // on the way into an attack it may be told to start later: a draw from the scabbard skips putting the blade away
        float t = !player.getAnimation().get().isLinkAnimation() ? player.getElapsedTime() : name.getPath().contains("battojutsu") && Sheath.ready(patch) ? 0.65f : 0;
        AttackAnimation.Phase p = a.getPhaseByTime(t);
        float end = Math.min(p.end, a.getTotalTime()), rest = Math.min(p.recovery, end);
        if (t > rest && !patch.getEntityState().inaction()) return null;
        // the clips strike from tick 6 to 9
        cutNow = t < p.preDelay ? span(t, p.start, p.preDelay, p == a.phases[0] ? 0 : 3, 6) : t < p.contact ? span(t, p.preDelay, p.contact, 6, 9) : t < rest ? span(t, p.contact, rest, 9, 13) : span(t, rest, end, 13, 16);
        String key = name + "#" + a.getPhaseOrderByTime(t);
        return CUTS.computeIfAbsent(key, k -> Sheath.isSheath(name.getPath()) ? "fp_iai" : way(patch, a, p)) + "#" + key;
    }

    /** Epic Fight steps forward with every cut, far enough to end up inside a demon. A cut stops at sword's length instead. */
    static void keepReach(LocalPlayer p) {
        for (StrayDemon d : p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(1.2, 0.5, 1.2))) {
            Vec3 away = p.position().subtract(d.position()).multiply(1, 0, 1);
            double dist = away.length(), want = 1.55 * d.getScale();
            if (!d.isAlive() || dist >= want || dist < 1.0e-3) continue;
            p.move(MoverType.SELF, away.scale(Math.min(0.5, want - dist) / dist));
        }
    }

    private static float span(float t, float a, float b, float x, float y) { return b <= a ? y : Mth.lerp(Mth.clamp((t - a) / (b - a), 0, 1), x, y); }

    /** Which way the blade goes in this phase, read from the animation itself. */
    private static String way(LocalPlayerPatch patch, AttackAnimation a, AttackAnimation.Phase p) {
        Joint tool = patch.getArmature().searchJointByName("Tool_R");
        Vec3[] v = new Vec3[4];
        for (int i = 0; i < 2; i++) {
            OpenMatrix4f m = patch.getArmature().getBoundTransformFor(a.getPoseByTime(patch, i == 0 ? p.preDelay : p.contact, 1f), tool);
            v[i * 2] = OpenMatrix4f.transform(m, new Vec3(0, 0, -0.28));
            v[i * 2 + 1] = OpenMatrix4f.transform(m, new Vec3(0, 0.1, -1.3));
        }
        if (v[1].subtract(v[0]).normalize().dot(v[3].subtract(v[2]).normalize()) > 0.95) return "fp_cut_thrust";
        double dx = v[3].x - v[1].x, dy = v[3].y - v[1].y;
        return Math.abs(dx) > Math.abs(dy) * 0.8 ? dx < 0 ? "fp_cut_left" : "fp_cut_right" : dy < 0 ? "fp_cut_down" : "fp_cut_up";
    }

    /** Is the scabbard in the left hand? */
    private static boolean saya() { return mode == Mode.SHEATH || mode == Mode.SHEATHE || mode == Mode.CUT && clip.startsWith("fp_iai") || mode == Mode.FORM && clip.startsWith("fp_thunder_1"); }

    /** For the test scene: what is on screen. */
    public static String now() { return clip; }

    private static int ticks(String c) { return SlayerClips.get(c) == null ? 0 : Math.round(SlayerClips.get(c).get().getTotalTime() * 20); }

    // ---------------------------------------------------------------- the pose at this instant
    private static float ease(float pt) {
        if (from == null) return 1;
        float k = Mth.clamp((drawn - 1 + pt) / Math.max(1, fade), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static Pose pose(LocalPlayerPatch patch, float pt) {
        Pose now;
        String name = mode == Mode.CUT ? clip.substring(0, clip.indexOf('#')) : clip;
        if (SlayerClips.get(name) == null) now = patch.getClientAnimator().getPose(pt);
        else {
            var a = SlayerClips.get(name).get();
            float len = a.getTotalTime(), t = mode == Mode.CUT ? Mth.lerp(pt, cutWas, cutNow) / 20f : Math.max(0, (age - 1 + pt) / 20f);
            boolean loop = mode == Mode.IDLE || mode == Mode.WALK || mode == Mode.RUN || mode == Mode.GUARD || mode == Mode.SHEATH || mode == Mode.POISED || mode == Mode.GOURD;
            now = a.getPoseByTime(patch, loop ? t % len : Math.min(t, len), 1f);
        }
        float k = ease(pt);
        Pose out = k >= 1 ? now : Pose.interpolatePose(from, now, k);
        // a torch or shield keeps the left hand for itself
        if (!patch.getOriginal().getOffhandItem().isEmpty() && !saya()) {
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
        float pt = e.getPartialTick();
        OpenMatrix4f[] poses = patch.getArmature().getPoseAsTransformMatrix(pose(patch, pt), false);
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(0, -EYE, 0);
        if (!p.isInvisible()) {
            HumanoidMesh mesh = (PlayerSkin.Model.WIDE == p.getSkin().model() ? Meshes.BIPED : Meshes.ALEX).get();
            mesh.initialize();
            for (SkinnedMesh.SkinnedMeshPart part : mesh.getAllParts()) part.setHidden(true);
            mesh.leftArm.setHidden(false);
            mesh.rightArm.setHidden(false);
            mesh.leftSleeve.setHidden(false);
            mesh.rightSleeve.setHidden(false);
            mesh.draw(ps, e.getMultiBufferSource(), RenderType.entityCutoutNoCull(p.getSkin().texture()), e.getPackedLight(), 1, 1, 1, 1, OverlayTexture.NO_OVERLAY, patch.getArmature(), poses);
            NatureLayer.paint(ps, e.getMultiBufferSource(), mesh, patch.getArmature(), poses, p, e.getPackedLight(), pt);
            mesh.initialize();
        }
        var items = RenderEngine.getInstance();
        if (!p.getMainHandItem().isEmpty()) items.getItemRenderer(p.getMainHandItem()).renderItemInHand(p.getMainHandItem(), patch, InteractionHand.MAIN_HAND, poses, e.getMultiBufferSource(), ps, e.getPackedLight(), pt);
        // coming from another motion the left hand first has to get there, and leaving it drops out of view at once
        if (saya() && (sayaWas || from == null || ease(pt) > 0.97f)) {
            Pose home = SlayerClips.get("fp_sheath").get().getPoseByTime(patch, 0, 1f);
            ps.pushPose();
            var at = Sheath.hand(patch, p.getMainHandItem(), poses, Sheath.between(patch.getArmature(), home));
            Sheath.drawn(patch, p.getMainHandItem(), poses, at);
            ps.mulPose(at);
            CarryLayer.scabbard(ps, e.getMultiBufferSource(), e.getPackedLight(), NichirinKatana.spec(p.getMainHandItem()).wrap());
            ps.popPose();
        } else if (!p.getOffhandItem().isEmpty()) items.getItemRenderer(p.getOffhandItem()).renderItemInHand(p.getOffhandItem(), patch, InteractionHand.OFF_HAND, poses, e.getMultiBufferSource(), ps, e.getPackedLight(), pt);
        ps.popPose();
    }

    /** Guard and tip of the blade in the world, exactly where the player sees them. Hands are drawn with a fixed 70 degree view, so the spread is matched to the world's. */
    public static void blade(float pt, Vec3 guard, Vec3 tip, Vec3[] out) {
        LocalPlayerPatch patch = patch();
        LocalPlayer p = patch.getOriginal();
        Joint tool = patch.getArmature().searchJointByName("Tool_R");
        OpenMatrix4f m = patch.getArmature().getBoundTransformFor(pose(patch, pt), tool);
        float d = Mth.DEG_TO_RAD, wide = (float) (Math.tan(Minecraft.getInstance().options.fov().get() * p.getFieldOfViewModifier() * d / 2) / Math.tan(35 * d));
        Quaternionf view = new Quaternionf().rotationYXZ((180 - p.getViewYRot(pt)) * d, -p.getViewXRot(pt) * d, 0);
        Vec3 eye = p.getEyePosition(pt);
        for (int i = 0; i < 2; i++) {
            Vec3 v = OpenMatrix4f.transform(m, i == 0 ? guard : tip);
            Vector3f c = new Vector3f((float) v.x * wide, ((float) v.y - EYE) * wide, (float) v.z).rotate(view);
            out[i] = eye.add(c.x, c.y, c.z);
        }
    }

    private FirstPerson() {}
}
