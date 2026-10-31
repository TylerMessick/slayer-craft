package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Quaternionf;

/**
 * Katana animations. First person: drawn from the scabbard when you switch to it, a ready stance with a breathing
 * sway, alternating diagonal cuts on attack, and a form-specific animation when you unleash a breathing form.
 * Third person: a two-handed stance (KatanaPose). Keyframes live in KatanaAnims (shared with the 3D viewer).
 */
public final class KatanaClient {
    private static int lastSlot = -1;
    private static boolean lastHeld;
    private static long drawStart = -100;
    private static boolean lastSwinging;
    private static int lastSwingTime;
    private static boolean cutB;
    private static long unleashStart = -100;
    private static KatanaAnims.Anim unleash;

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return hand == InteractionHand.MAIN_HAND ? KatanaPose.KATANA.getValue() : null;
        }

        @Override
        public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                               float partialTick, float equipProcess, float swingProcess) {
            handTransform(ps, player, arm, partialTick, equipProcess, swingProcess);
            return true;
        }
    };

    /** Client tick: notice draws and new swings. */
    public static void tick(LocalPlayer p) {
        boolean held = p.getMainHandItem().getItem() instanceof NichirinBladeItem;
        int slot = p.getInventory().selected;
        long now = p.level().getGameTime();
        if (held && (!lastHeld || slot != lastSlot)) drawStart = now;
        lastHeld = held;
        lastSlot = slot;

        boolean newSwing = p.swinging && (!lastSwinging || p.swingTime < lastSwingTime);
        if (newSwing && held) cutB = !cutB;
        lastSwinging = p.swinging;
        lastSwingTime = p.swingTime;
    }

    /** R pressed: play the unleash animation for the selected form if the server will accept it. */
    public static void onUnleash(LocalPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof NichirinBladeItem)) return;
        SlayerData d = SlayerCraftClient.DATA;
        Style s = NichirinBladeItem.spec(held).styleEnum();
        int idx = Math.min(d.selected[s.ordinal()], s.forms().size() - 1);
        Form f = s.forms().get(idx);
        long now = p.level().getGameTime();
        if (!Progression.formUnlocked(d, s, idx) || d.breath < f.cost() || now < d.cooldownUntil) return;
        if (now - unleashStart < 4) return;
        unleash = KatanaAnims.ANIMS.get(KatanaAnims.ARCH_ANIM.getOrDefault(f.arch().name(), "cut_a"));
        unleashStart = now;
    }

    static void handTransform(PoseStack ps, LocalPlayer player, HumanoidArm arm, float pt, float equipProcess, float swingProcess) {
        long now = player.level().getGameTime();
        float uAge = now - unleashStart + pt;
        float dAge = now - drawStart + pt;
        KatanaAnims.Anim draw = KatanaAnims.ANIMS.get("draw");
        float[] pose;
        if (unleash != null && uAge < unleash.ticks()) {
            pose = KatanaAnims.sample(unleash, uAge / unleash.ticks());
        } else if (swingProcess > 0) {
            pose = KatanaAnims.sample(KatanaAnims.ANIMS.get(cutB ? "cut_b" : "cut_a"), swingProcess);
        } else if (dAge < draw.ticks()) {
            pose = KatanaAnims.sample(draw, dAge / draw.ticks());
        } else {
            pose = KatanaAnims.IDLE.clone();
            pose[1] -= 0.3f * equipProcess;       // dips while the attack recharges or when switching away
        }

        float t = player.tickCount + pt;
        int s = arm == HumanoidArm.RIGHT ? 1 : -1;
        ps.translate(s * pose[0], pose[1] + Mth.sin(t * 0.08f) * 0.01f, pose[2]);
        // slow breathing sway (Total Concentration makes it deeper)
        float depth = SlayerCraftClient.DATA.concentrating ? 2.2f : 1f;
        ps.mulPose(new Quaternionf().rotationXYZ(Mth.sin(t * 0.05f) * 0.02f * depth, 0, s * Mth.sin(t * 0.035f) * 0.015f * depth));
        ps.mulPose(s > 0 ? new Quaternionf(pose[3], pose[4], pose[5], pose[6]) : new Quaternionf(pose[3], -pose[4], -pose[5], pose[6]));
    }

    public static boolean holding() {
        return Minecraft.getInstance().player != null && Minecraft.getInstance().player.getMainHandItem().getItem() instanceof NichirinBladeItem;
    }

    private KatanaClient() {}
}
