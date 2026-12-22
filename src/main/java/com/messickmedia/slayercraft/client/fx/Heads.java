package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.client.Parts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** A demon's head after the cut: it falls, and is ash before it stops rolling. No blood. */
final class Heads {
    private static final int LIFE = 34;

    private static final class Head {
        double x, y, z, vx, vy, vz;
        float yaw, roll, spin;
        int age;
        String look;
    }

    private static final ArrayList<Head> HEADS = new ArrayList<>();
    private static ModelPart model;

    static void drop(Vec3 at, double vx, double vy, double vz, float yaw, String look) {
        Head h = new Head();
        h.look = look;
        h.x = at.x; h.y = at.y; h.z = at.z; h.vx = vx; h.vy = vy; h.vz = vz; h.yaw = yaw; h.spin = 11;
        HEADS.add(h);
    }

    static void clear() { HEADS.clear(); }

    static boolean any() { return !HEADS.isEmpty(); }

    static void tick() {
        for (int i = HEADS.size() - 1; i >= 0; i--) {
            Head h = HEADS.get(i);
            h.vy -= .045;
            h.x += h.vx; h.z += h.vz;
            float floor = WaterFx.ground(h.x, h.y, h.z) + .24f;
            if (h.y + h.vy < floor && h.vy < 0) { h.y = floor; h.vy = -h.vy * .3; h.vx *= .6; h.vz *= .6; h.spin *= .5f; }
            else h.y += h.vy;
            h.roll += h.spin;
            if (h.age > 10) for (int k = 0; k < 3; k++) WaterFx.cube(h.x + WaterFx.g(.16), h.y + WaterFx.g(.16), h.z + WaterFx.g(.16), WaterFx.g(.01), .03 + WaterFx.g(.01), WaterFx.g(.01), .06f, 1, -.001f, 26,
                    k == 0 ? WaterFx.pick(WaterFx.EMBERS) : WaterFx.pick(WaterFx.ASH), k == 0);
            if (++h.age > LIFE) HEADS.remove(i);
        }
    }

    static void render(MultiBufferSource.BufferSource buf, Vec3 cam, float pt, ClientLevel l) {
        if (HEADS.isEmpty()) return;
        if (model == null) model = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER).getChild("head");
        PoseStack ps = new PoseStack();
        for (Head h : HEADS) {
            RenderType skin = RenderType.entityTranslucent(SlayerCraft.id("textures/entity/" + h.look + ".png"));
            float a = h.age < 14 ? 1 : Math.max(0, 1 - (h.age + pt - 14) / (LIFE - 14));
            int light = LevelRenderer.getLightColor(l, BlockPos.containing(h.x, h.y + .2, h.z));
            ps.pushPose();
            ps.translate(h.x - h.vx * (1 - pt) - cam.x, h.y - h.vy * (1 - pt) - cam.y, h.z - h.vz * (1 - pt) - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180 - h.yaw));
            ps.mulPose(Axis.XP.rotationDegrees(h.roll - h.spin * (1 - pt)));
            ps.translate(0, -.25, 0);
            ps.pushPose();
            ps.scale(-1, -1, 1);
            model.setRotation(0, 0, 0);
            model.setPos(0, 0, 0);
            model.render(ps, buf.getBuffer(skin), light, OverlayTexture.NO_OVERLAY, (int) (a * 255) << 24 | 0xFFFFFF);
            ps.popPose();
            Parts.drawHead(h.look, ps.last(), buf.getBuffer(RenderType.entityTranslucent(Parts.GRAIN)), light, a);
            ps.popPose();
            buf.endBatch(skin);
        }
        buf.endBatch(RenderType.entityTranslucent(Parts.GRAIN));
    }

    private Heads() {}
}
