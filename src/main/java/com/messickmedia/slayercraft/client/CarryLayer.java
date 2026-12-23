package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.utils.math.MathUtils;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.HashMap;
import java.util.Map;

/** The scabbard on the hip or back, with the katana in it whenever it is not in the hand. */
final class CarryLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>> extends PatchedLayer<E, T, M, RenderLayer<E, M>> {
    private static final Map<Integer, ItemStack[]> STACKS = new HashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void addTo(PatchedLivingEntityRenderer<?, ?, ?, ?, ?> r) {
        ((PatchedLivingEntityRenderer) r).addPatchedLayerAlways(Vanilla.class, new Skip());
        ((PatchedLivingEntityRenderer) r).addCustomLayer(new CarryLayer());
    }

    private record Look(int wrap, boolean back, boolean drawn) {}

    private static Look look(LivingEntity e) {
        if (e.isInvisible() || e.isSleeping()) return null;
        boolean drawn = NichirinKatana.holding(e);
        if (e instanceof BreathTeacher t) return new Look(t.style().wrap, false, drawn);
        if (e instanceof com.messickmedia.slayercraft.entity.Swordsman s) return new Look(s.style().wrap, false, drawn);
        Net.Worn w = ClientState.WORN.get(e.getId());
        if (w == null || w.wrap() == -1) return null;
        // wings or a chest pack own the back: the scabbard moves to the hip
        boolean back = w.back() && !e.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        return new Look(w.wrap(), back, drawn);
    }

    /** The empty scabbard alone, for the hands in first person. */
    static void scabbard(PoseStack ps, MultiBufferSource b, int light, int wrap) { draw(ps, b, light, new Look(wrap, false, true)); }

    private static void draw(PoseStack ps, MultiBufferSource b, int light, Look k) {
        ItemStack[] s = STACKS.computeIfAbsent(k.wrap, wrap -> {
            ItemStack saya = new ItemStack(Reg.SAYA.get());
            saya.set(Reg.BLADE.get(), new BladeSpec(wrap, 0));
            return new ItemStack[]{saya, NichirinKatana.make(wrap, 0)};
        });
        var ir = Minecraft.getInstance().getItemRenderer();
        ir.renderStatic(s[0], ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, b, null, 0);
        if (!k.drawn) ir.renderStatic(s[1], ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, b, null, 0);
    }

    @Override
    protected void renderLayer(T patch, E e, RenderLayer<E, M> v, PoseStack ps, MultiBufferSource b, int light, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {
        Look k = look(e);
        if (k == null) return;
        Parts.Mount m = Parts.carry(k.back);
        Joint j = m == null ? null : patch.getArmature().searchJointByName(m.joint());
        if (j == null) return;
        ps.pushPose();
        PoseStack hip = new PoseStack();
        MathUtils.mulStack(hip, poses[j.getId()]);
        hip.mulPose(m.at());
        Matrix4f at = hip.last().pose();
        float grip = k.drawn ? Sheath.grip(patch, pt) : 0;
        if (grip > 0) at = Sheath.blend(at, Sheath.hand(patch, e.getMainHandItem(), poses), grip);
        if (k.drawn) Sheath.drawn(patch, e.getMainHandItem(), poses, at);
        ps.mulPose(at);
        draw(ps, b, light, k);
        ps.popPose();
    }

    /** Stands in for the vanilla layer on Epic Fight's model, so the scabbard is not drawn twice. */
    static final class Skip<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>> extends PatchedLayer<E, T, M, RenderLayer<E, M>> {
        @Override
        protected void renderLayer(T p, E e, RenderLayer<E, M> v, PoseStack ps, MultiBufferSource b, int l, OpenMatrix4f[] poses, float bob, float y, float x, float pt) {}
    }

    /** For the vanilla model, when Epic Fight's is switched off. */
    static final class Vanilla<E extends LivingEntity, M extends HumanoidModel<E>> extends RenderLayer<E, M> {
        Vanilla(RenderLayerParent<E, M> r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, E e, float a, float c, float pt, float d, float f, float g) {
            Look k = look(e);
            if (k == null) return;
            Parts.Mount m = Parts.carry(k.back);
            if (m == null) return;
            ps.pushPose();
            getParentModel().body.translateAndRotate(ps);
            ps.scale(-1, -1, 1);
            ps.translate(0, m.joint().equals("Chest") ? -0.386f : -0.686f, 0);
            ps.mulPose(m.at());
            draw(ps, b, light, k);
            ps.popPose();
        }
    }
}
