package com.messickmedia.slayercraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.api.client.animation.Layer;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.util.HashMap;
import java.util.Map;

/**
 * The scabbard during Epic Fight's sheathed stance, resheathing and draw attacks. Those animations hold it in the left hand: in all of them the
 * right hand meets one fixed offset from the left whenever the blade is in. The offset is read from the stance once, and the scabbard drawn there.
 */
final class Sheath {
    /** How far the scabbard has moved from the body (0) to the hand (1), per wearer. */
    private static final class Grip {
        float k;
        double at = -1;
        boolean want;
        int tick = Integer.MIN_VALUE;
    }

    private static final Map<Integer, Grip> GRIPS = new HashMap<>();
    private static OpenMatrix4f offset;

    static void clear() {
        GRIPS.clear();
        offset = null;
        ours = null;
    }

    /** True while the animation on screen has the scabbard in the left hand. */
    static boolean inHand(LivingEntityPatch<?> patch) {
        ClientAnimator a = patch.getClientAnimator();
        if (a == null) return false;
        // the stance is laid over the legs on a layer of its own; the attacks take the whole body
        if (named(a.baseLayer)) return true;
        for (Layer l : a.getAllLayers()) if (!(l instanceof Layer.BaseLayer) && !l.isOff() && named(l)) return true;
        return resheathing(patch);
    }

    /** Putting the blade away after standing still for a while; laid over the legs. */
    static boolean resheathing(LivingEntityPatch<?> patch) {
        for (Layer l : patch.getClientAnimator().getAllLayers())
            if (!(l instanceof Layer.BaseLayer) && !l.isOff() && l.animationPlayer.getRealAnimation() == Animations.BIPED_UCHIGATANA_SCRAP) return true;
        return false;
    }

    private static boolean named(Layer l) {
        var a = l.animationPlayer.getRealAnimation();
        // the name is asked of the accessor: the animations themselves throw when they are the second layer of another one (walking), and blends have none
        var id = a == null ? null : a.registryName();
        return id != null && (isSheath(id.getPath()) || draws(id.getPath()));
    }

    /** The First Form of Thunder, which begins with the blade at home. */
    private static boolean draws(String path) { return path.contains("biped/thunder_1"); }

    private static OpenMatrix4f ours;

    static boolean isSheath(String path) { return path.contains("uchigatana_sheath") || path.contains("battojutsu"); }

    /** Epic Fight's own flag: standing ready with the blade in. */
    static boolean ready(PlayerPatch<?> patch) {
        var skill = patch.getSkill(SkillSlots.WEAPON_PASSIVE);
        return skill != null && !skill.isEmpty() && skill.getDataManager().hasData(EpicFightSkillDataKeys.SHEATH) && skill.getDataManager().getDataValue(EpicFightSkillDataKeys.SHEATH);
    }

    static float grip(LivingEntityPatch<?> patch, float pt) {
        var e = patch.getOriginal();
        Grip g = GRIPS.get(e.getId());
        if (g == null) {
            if (GRIPS.size() > 64) GRIPS.clear();
            GRIPS.put(e.getId(), g = new Grip());
        }
        if (g.tick != e.tickCount) {
            g.tick = e.tickCount;
            g.want = inHand(patch);
        }
        boolean want = g.want;
        double now = e.tickCount + pt, d = g.at < 0 ? 0 : Mth.clamp(now - g.at, 0, 5);
        g.at = now;
        g.k = Mth.clamp(g.k + (float) (want ? d / 3 : -d / 6), 0, 1);
        return g.k * g.k * (3 - 2 * g.k);
    }

    /** Right hand seen from the left in this pose. */
    static OpenMatrix4f between(Armature arm, Pose pose) {
        OpenMatrix4f l = new OpenMatrix4f(arm.getBoundTransformFor(pose, arm.searchJointByName("Tool_L"))), r = new OpenMatrix4f(arm.getBoundTransformFor(pose, arm.searchJointByName("Tool_R")));
        return OpenMatrix4f.mul(OpenMatrix4f.invert(l, null), r, null);
    }

    /** Where the scabbard is for a body in this pose, in the same space as the poses. */
    static Matrix4f hand(LivingEntityPatch<?> patch, ItemStack katana, OpenMatrix4f[] poses, OpenMatrix4f between) {
        Armature arm = patch.getArmature();
        int l = arm.searchJointByName("Tool_L").getId(), r = arm.searchJointByName("Tool_R").getId();
        // put the right hand where the blade is home, and ask how the katana itself would be drawn there
        OpenMatrix4f[] home = poses.clone();
        home[r] = OpenMatrix4f.mul(poses[l], between, null);
        return OpenMatrix4f.exportToMojangMatrix(RenderEngine.getInstance().getItemRenderer(katana).getCorrectionMatrix(patch, InteractionHand.MAIN_HAND, home));
    }

    static Matrix4f hand(LivingEntityPatch<?> patch, ItemStack katana, OpenMatrix4f[] poses) {
        var a = patch.getClientAnimator().baseLayer.animationPlayer.getRealAnimation();
        if (a != null && a.registryName() != null && draws(a.registryName().getPath())) {
            if (ours == null) ours = between(patch.getArmature(), com.messickmedia.slayercraft.anim.SlayerClips.get("thunder_1").get().getPoseByTime(patch, 0.35f, 1f));
            return hand(patch, katana, poses, ours);
        }
        if (offset == null) offset = between(patch.getArmature(), Animations.BIPED_HOLD_UCHIGATANA_SHEATHING.get().getPoseByTime(patch, 0, 1f));
        return hand(patch, katana, poses, offset);
    }

    static Matrix4f blend(Matrix4f a, Matrix4f b, float k) {
        if (k <= 0) return a;
        if (k >= 1) return b;
        Vector3f p = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), k);
        Quaternionf q = a.getNormalizedRotation(new Quaternionf()).slerp(b.getNormalizedRotation(new Quaternionf()), k);
        return new Matrix4f().translationRotate(p, q);
    }

    private static final boolean TEST = Boolean.getBoolean("slayercraft.smoke");
    private static final float[] MISS = {9, 180};

    /** For the test scene: how far the blade is from being home in the scabbard, in blocks and degrees, as last drawn for the player. */
    public static float[] miss() { return MISS; }

    static void drawn(LivingEntityPatch<?> patch, ItemStack katana, OpenMatrix4f[] poses, Matrix4f saya) {
        if (patch.getOriginal() != Minecraft.getInstance().player || !TEST) return;
        Matrix4f blade = OpenMatrix4f.exportToMojangMatrix(RenderEngine.getInstance().getItemRenderer(katana).getCorrectionMatrix(patch, InteractionHand.MAIN_HAND, poses));
        MISS[0] = saya.getTranslation(new Vector3f()).distance(blade.getTranslation(new Vector3f()));
        MISS[1] = (float) Math.toDegrees(saya.transformDirection(new Vector3f(0, 1, 0)).normalize().angle(blade.transformDirection(new Vector3f(0, 1, 0)).normalize()));
    }

    private Sheath() {}
}
