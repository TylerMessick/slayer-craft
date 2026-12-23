package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Parts;
import com.messickmedia.slayercraft.client.SixArms;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** Lower Six's Blood Demon Art: the ground cracks and glows, then a hand of hardened blood comes up through it and closes. Also the arms he loses. */
final class Hands {
    private static final int HOLD = 13, GONE = 22;
    private static final int[] BLOOD = {0x3A0810, 0x6E1020, 0xB01C2C, 0xE0404A};

    private record Hand(Vec3 at, double born, int delay, float r, float yaw, float lean, boolean small, boolean shade) {}

    private static final class Limb {
        double x, y, z, vx, vy, vz;
        float yaw, roll, spin;
        int age;
    }

    private static final ArrayList<Hand> HANDS = new ArrayList<>();
    private static final ArrayList<Limb> LIMBS = new ArrayList<>();

    static void rise(Vec3 at, int delay, float r) { rise(at, delay, r, false); }

    static void rise(Vec3 at, int delay, float r, boolean shade) {
        float yaw = (float) (Math.random() * 360);
        HANDS.add(new Hand(at, WaterFx.time, delay, r, yaw, (float) WaterFx.g(5), false, shade));
        if (HANDS.size() < 24) for (int i = 0; i < 2; i++) {
            double a = Math.toRadians(yaw + 70 + i * 150);
            double x = at.x + Math.cos(a) * r * .62, z = at.z + Math.sin(a) * r * .62;
            float y = WaterFx.ground(x, at.y, z);
            if (Math.abs(y - at.y) < .6) HANDS.add(new Hand(new Vec3(x, y, z), WaterFx.time, delay + 1 + i, r * .5f, (float) (Math.random() * 360), (float) WaterFx.g(9) + 12, true, shade));
        }
    }

    static void sever(Vec3 at, float yaw) {
        for (int s = -1; s <= 1; s += 2) {
            Limb l = new Limb();
            double a = Math.toRadians(yaw);
            l.x = at.x + Math.cos(a) * s * .6; l.y = at.y + .3; l.z = at.z + Math.sin(a) * s * .6;
            l.vx = Math.cos(a) * s * .13; l.vy = .26; l.vz = Math.sin(a) * s * .13;
            l.yaw = -yaw + s * 90; l.spin = 17 * s;
            LIMBS.add(l);
        }
        WaterFx.burst(at, 26, .14, BLOOD, .08f, .018f, 20, false);
    }

    static boolean any() { return !HANDS.isEmpty() || !LIMBS.isEmpty(); }

    static void clear() {
        HANDS.clear();
        LIMBS.clear();
    }

    static void tick() {
        double now = WaterFx.time;
        HANDS.removeIf(h -> now - h.born > h.delay + GONE);
        Vec3 me = Minecraft.getInstance().player == null ? Vec3.ZERO : Minecraft.getInstance().player.position();
        for (Hand h : HANDS) {
            int t = (int) (now - h.born) - h.delay;
            if (t < 0 && !h.small && (int) now % 2 == 0) WaterFx.cube(h.at.x + WaterFx.g(h.r * .35), h.at.y + .05, h.at.z + WaterFx.g(h.r * .35), 0, .05 + Math.random() * .05, 0, .05f, 1, .006f, 12, WaterFx.pick(h.shade ? SHADE : BLOOD), true);
            if (t == 0) {
                WaterFx.burst(h.at.add(0, .1, 0), h.small ? 4 : 12, .15, h.shade ? SHADE : BLOOD, .085f, .024f, 16, false);
                if (!h.small && me.distanceToSqr(h.at) < 36) ClientState.shake(.22f);
            }
        }
        for (int i = LIMBS.size() - 1; i >= 0; i--) {
            Limb l = LIMBS.get(i);
            l.vy -= .045;
            l.x += l.vx; l.z += l.vz;
            float floor = WaterFx.ground(l.x, l.y, l.z) + .13f;
            if (l.y + l.vy < floor && l.vy < 0) { l.y = floor; l.vy = -l.vy * .25; l.vx *= .6; l.vz *= .6; l.spin *= .4f; }
            else l.y += l.vy;
            l.roll += l.spin;
            if (l.age > 12) for (int k = 0; k < 3; k++) WaterFx.cube(l.x + WaterFx.g(.2), l.y + WaterFx.g(.12), l.z + WaterFx.g(.2), WaterFx.g(.01), .03, WaterFx.g(.01), .06f, 1, -.001f, 24, k == 0 ? WaterFx.pick(WaterFx.EMBERS) : WaterFx.pick(WaterFx.ASH), k == 0);
            if (++l.age > 38) LIMBS.remove(i);
        }
    }

    /** The warning on the ground: a stain that spreads, and cracks that brighten until it opens. */
    static void cracks(VertexConsumer vc, Vec3 cam, float pt) {
        for (Hand h : HANDS) {
            if (h.small || !WaterFx.seen(h.at.x, h.at.y, h.at.z, h.r, 2)) continue;
            float t = (float) (WaterFx.time - h.born - 1 + pt), w = Mth.clamp(t / h.delay, 0, 1), out = 1 - Mth.clamp((t - h.delay - HOLD) / 8f, 0, 1);
            float x = (float) (h.at.x - cam.x), y = (float) (h.at.y - cam.y) + .02f, z = (float) (h.at.z - cam.z), r = h.r * 1.12f * (1 - (1 - w) * (1 - w));
            int n = 9;
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(h.yaw) + i * Math.PI * 2 / n, b = a + Math.PI * 2 / n, m = (a + b) / 2;
                float ax = (float) Math.cos(a) * r, az = (float) Math.sin(a) * r, bx = (float) Math.cos(b) * r, bz = (float) Math.sin(b) * r, mx = (float) Math.cos(m) * r * 1.02f, mz = (float) Math.sin(m) * r * 1.02f;
                WaterFx.quad(vc, x, y, z, x + ax, y, z + az, x + mx, y, z + mz, x + bx, y, z + bz, h.shade ? .05f : .16f, h.shade ? .03f : .02f, h.shade ? .12f : .05f, .62f * out);
                float k = r * (.72f + .3f * Mth.sin(i * 2.4f)), s = .045f + .03f * w, px = (float) -Math.sin(a) * s, pz = (float) Math.cos(a) * s, ex = (float) Math.cos(a + .16 * Math.sin(i * 5)) * k, ez = (float) Math.sin(a + .16 * Math.sin(i * 5)) * k;
                float hot = .35f + .65f * w * (.85f + .15f * Mth.sin(t * 1.4f));
                WaterFx.quad(vc, x, y + .012f, z, x + ex * .5f + px, y + .012f, z + ez * .5f + pz, x + ex, y + .012f, z + ez, x + ex * .5f - px, y + .012f, z + ez * .5f - pz, h.shade ? .55f * hot : hot, h.shade ? .42f * hot : .16f * hot, h.shade ? hot : .16f * hot, out);
            }
        }
    }

    static void render(MultiBufferSource.BufferSource buf, Vec3 cam, float pt, ClientLevel l) {
        if (HANDS.isEmpty() && LIMBS.isEmpty()) return;
        RenderType type = RenderType.entityCutoutNoCull(Parts.GRAIN);
        PoseStack ps = new PoseStack();
        VertexConsumer vc = buf.getBuffer(type);
        for (Hand h : HANDS) {
            float t = (float) (WaterFx.time - h.born - 1 + pt) - h.delay;
            if (t <= 0 || t > GONE || !WaterFx.seen(h.at.x, h.at.y, h.at.z, h.r, 4)) continue;
            float up = t < 2.5f ? 1.10f * (1 - (1 - t / 2.5f) * (1 - t / 2.5f)) : t < 5 ? Mth.lerp((t - 2.5f) / 2.5f, 1.10f, 1f) : t < HOLD ? 1 : 1 - (t - HOLD) * (t - HOLD) / ((GONE - HOLD) * (GONE - HOLD));
            float grip = Mth.clamp((t - 3.2f) / 2.6f, 0, 1), curl = .06f + grip * grip * (3 - 2 * grip) * 1.0f, s = 2.5f * h.r;
            int light = LevelRenderer.getLightColor(l, BlockPos.containing(h.at.x, h.at.y + .4, h.at.z));
            dim = h.shade;
            ps.pushPose();
            ps.translate(h.at.x - cam.x, h.at.y - cam.y, h.at.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(h.yaw));
            ps.mulPose(Axis.XP.rotationDegrees(h.lean));
            ps.scale(s, s, s);
            ps.translate(0, -.78f * (1 - up) + .02f, 0);
            draw(ps, vc, "Fore", light);
            ps.translate(0, .38f, 0);
            ps.mulPose(Axis.XP.rotation(-.18f - curl * .25f));
            draw(ps, vc, "Palm", light);
            for (int i = 0; i < 5; i++) {
                boolean thumb = i == 4;
                float x = thumb ? .078f : -.054f + i * .036f;
                ps.pushPose();
                ps.translate(x, thumb ? .03f : .118f, 0);
                ps.mulPose(Axis.ZP.rotation(thumb ? -.80f * (1 - .5f * curl) : -x * 4 * (1 - curl)));
                ps.mulPose(Axis.XP.rotation(-curl * (thumb ? .6f : 1)));
                draw(ps, vc, "Finger", light);
                ps.translate(0, .085f, 0);
                ps.mulPose(Axis.XP.rotation(-curl * (thumb ? .7f : 1.15f)));
                draw(ps, vc, "Tip", light);
                ps.popPose();
            }
            ps.popPose();
        }
        buf.endBatch(type);
        for (Limb m : LIMBS) {
            float a = m.age < 14 ? 1 : Math.max(0, 1 - (m.age + pt - 14) / 24f);
            ps.pushPose();
            ps.translate(m.x - m.vx * (1 - pt) - cam.x, m.y - m.vy * (1 - pt) - cam.y, m.z - m.vz * (1 - pt) - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(m.yaw));
            ps.mulPose(Axis.XP.rotationDegrees(90 + m.roll - m.spin * (1 - pt)));
            ps.scale(1.36f, 1.36f, 1.36f);
            ps.translate(0, -.3f, 0);
            SixArms.loose(ps, buf, LevelRenderer.getLightColor(l, BlockPos.containing(m.x, m.y + .2, m.z)), a);
            ps.popPose();
        }
        if (!LIMBS.isEmpty()) buf.endBatch();
    }

    private static boolean dim;
    private static final int[] SHADE = {0x0C0818, 0x2A1C50, 0x6A50B0, 0xC4B0F0};

    private static void draw(PoseStack ps, VertexConsumer vc, String part, int light) { Parts.drawPart(dim ? "shade_hand" : "blood_hand", part, ps.last(), vc, light); }

    private Hands() {}
}
