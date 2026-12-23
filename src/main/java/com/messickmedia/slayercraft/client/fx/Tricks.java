package com.messickmedia.slayercraft.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** What the small demons do besides clawing: a tongue, a gob of something in the air and the puddle it leaves, and the ground coming open. */
final class Tricks {
    private static final int[] BILE = {0xE0526A, 0xB0304C, 0xF58CA0, 0x7C2444};
    private static final int FLY = 18, LIE = 76;

    /** what: 2 a tongue, 3 a gob. */
    private record Trick(int what, LivingEntity from, Vec3 start, Vec3 at, double born, float[] spots) {}

    private static final ArrayList<Trick> LIVE = new ArrayList<>();

    static boolean any() { return !LIVE.isEmpty(); }
    static void clear() { LIVE.clear(); }

    static void start(LivingEntity e, Vec3 at, int what) {
        if (what < 2) {
            BlockState s = Minecraft.getInstance().level.getBlockState(BlockPos.containing(at.x, at.y - .4, at.z));
            if (!s.isAir()) for (int i = 0; i < (what == 0 ? 24 : 70); i++) {
                double a = Math.random() * 6.28, r = Math.random() * (what == 0 ? 1.1 : 1.4);
                Minecraft.getInstance().level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x + Math.cos(a) * r, at.y + .1, at.z + Math.sin(a) * r, Math.cos(a) * .1, what == 0 ? .1 : .3 + Math.random() * .3, Math.sin(a) * .1);
            }
            WaterFx.ring(at.x, at.y, at.z, what == 0 ? 1.5f : .4f, what == 0 ? .3f : 2.8f, what == 0 ? .08f : .30f, what == 0 ? 10 : 12, 0x8A6A4C, false);
            if (what == 1) WaterFx.burst(at.add(0, .2, 0), 26, .20, new int[]{0x6E5442, 0x8A6A4C, 0x4C3A30}, .10f, .028f, 20, false);
            return;
        }
        if (e == null) return;
        float[] spots = new float[27];
        for (int i = 0; i < 9; i++) {
            double a = Math.random() * 6.28, r = i == 0 ? 0 : .35 + Math.random() * 1.0;
            spots[i * 3] = (float) (Math.cos(a) * r);
            spots[i * 3 + 1] = (float) (Math.sin(a) * r);
            spots[i * 3 + 2] = i == 0 ? .62f : .16f + (float) Math.random() * .28f;
        }
        LIVE.add(new Trick(what, e, mouth(e, 1), at, WaterFx.time, spots));
    }

    private static Vec3 mouth(LivingEntity e, float pt) { return e.getPosition(pt).add(0, e.getBbHeight() * .60, 0).add(Vec3.directionFromRotation(0, e.yBodyRot).scale(.45 * e.getScale())); }

    static void tick() {
        double now = WaterFx.time;
        LIVE.removeIf(t -> now - t.born > (t.what == 2 ? 9 : FLY + LIE));
        for (Trick t : LIVE) {
            double age = now - t.born;
            if (t.what != 3) continue;
            if (age < FLY) {
                Vec3 p = arc(t, age / FLY);
                WaterFx.cube(p.x, p.y, p.z, WaterFx.g(.01), 0, WaterFx.g(.01), .06f, 1, .010f, 14, WaterFx.pick(BILE), true);
            } else if (age == FLY) {
                WaterFx.burst(t.at.add(0, .15, 0), 26, .16, BILE, .07f, .022f, 18, true);
                WaterFx.ring(t.at.x, t.at.y, t.at.z, .3f, 1.9f, .14f, 10, 0xC83C58, false);
            } else if (age % 6 == 0 && age < FLY + LIE - 14) WaterFx.cube(t.at.x + WaterFx.g(.5), t.at.y + .06, t.at.z + WaterFx.g(.5), 0, .03, 0, .05f, 1, .0012f, 14, BILE[2], true);
        }
    }

    private static Vec3 arc(Trick t, double k) { return t.start.lerp(t.at, k).add(0, Math.sin(Math.PI * k) * (1.2 + t.start.distanceTo(t.at) * .16), 0); }

    static void render(VertexConsumer vc, Vec3 cam, float pt, float bright) {
        for (Trick t : LIVE) {
            float age = (float) (WaterFx.time - 1 + pt - t.born);
            if (age < 0) continue;
            if (t.what == 2) {
                // out in two ticks, a moment at full length, and back
                float out = Mth.clamp(age / 2f, 0, 1) * Mth.clamp((9 - age) / 4f, 0, 1);
                if (out <= 0 || t.from.isRemoved()) continue;
                Vec3 a = mouth(t.from, pt).subtract(cam), d = t.at.subtract(cam).subtract(a).scale(out);
                int n = Math.max(4, (int) (d.length() / .13));
                for (int i = 0; i <= n; i++) {
                    float k = i / (float) n, w = .085f - .035f * k + (i > n - 3 ? .07f : 0), sag = Mth.sin(k * Mth.PI) * (1 - out) * .5f + Mth.sin(k * 9 - age * 2.4f) * .05f * k * (1 - k) * 4, l = bright * (.86f + .14f * (i & 1));
                    WaterFx.box(vc, (float) (a.x + d.x * k), (float) (a.y + d.y * k) - sag, (float) (a.z + d.z * k), w, w * .7f, .86f * l, .36f * l, .44f * l, 1);
                }
            } else if (age < FLY) {
                Vec3 p = arc(t, age / FLY).subtract(cam);
                float w = .17f + Mth.sin(age * 1.7f) * .025f;
                WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, w, .34f - w, .88f, .30f, .42f, 1);
                WaterFx.box(vc, (float) p.x, (float) p.y, (float) p.z, .34f - w, w * .6f, .97f, .52f, .62f, 1);
            } else {
                float lie = age - FLY, open = Mth.clamp(lie / 4f, 0, 1), fade = Mth.clamp((LIE - lie) / 16f, 0, 1);
                for (int i = 0; i < 9; i++) {
                    float w = t.spots[i * 3 + 2] * open * (.6f + .4f * fade), l = i % 3 == 0 ? 1 : i % 3 == 1 ? .82f : .68f;
                    WaterFx.box(vc, (float) (t.at.x - cam.x) + t.spots[i * 3], (float) (t.at.y - cam.y) + .022f + i * .003f, (float) (t.at.z - cam.z) + t.spots[i * 3 + 1], w, .020f, .80f * l, .20f * l, .32f * l, .88f * fade);
                }
            }
        }
    }

    private Tricks() {}
}
