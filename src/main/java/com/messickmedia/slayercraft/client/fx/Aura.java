package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a slayer senses around a demon: a faint breath of energy, colored by its kind. Low while it waits, high when it strikes or rages,
 * red in the moment before a blow that cannot be guarded. Drawn after mist, so it still shows where one stands in it.
 */
final class Aura {
    static final RenderType TYPE = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/aura.png"), false);
    private static final int WISPS = 13, RED = 0xFF2A38;
    private static final double FAR = 40;

    private static int color(DemonKind k) {
        return switch (k) {
            case STRAY -> 0xA45CFF;
            case BRUTE -> 0xFF6A2E;
            case STALKER -> 0x4FF0C0;
            case HOWLER -> 0xC8E04A;
            case LOWER_SIX -> 0xE8303C;
            case LASHER -> 0x38C8D8;
            case SINKER -> 0x7A4CC8;
            case SPITTER -> 0xF06A9A;
            case GNAWER -> 0xF0E0A8;
            case BLOATER -> 0xE04A6A;
            case BITER -> 0xE8C0A0;
            case LOWER_FIVE -> 0xF04A68;
            case LOWER_FOUR -> 0xF08A3A;
            case LOWER_THREE -> 0xD8463C;
            case LOWER_TWO -> 0xF0B040;
            case LOWER_ONE -> 0xA88CFF;
            case UPPER_SIX -> 0xFF4E96;
            case UPPER_FIVE -> 0x3CC8C0;
            case UPPER_FOUR -> 0xE0B040;
            case UPPER_THREE -> 0x5CC8FF;
            case UPPER_TWO -> 0xC8F0FF;
            case UPPER_ONE -> 0xFFE08A;
        };
    }

    /** The same, for a slayer whose eyes are shut to everything else: all of them red, farther off, and stronger. */
    static void sensed(VertexConsumer vc, Vec3 cam, float pt, float amount) {
        if (com.messickmedia.slayercraft.client.ClientState.data.demon()) {
            for (var s : WaterFx.CORPS) {
                if (s.isRemoved() || s.deathTime > 0) continue;
                Vec3 at = s.getPosition(pt).subtract(cam);
                double far = at.length();
                if (far <= Sense.FAR) draw(vc, s, at, (float) far, pt, RED, Sense.FAR, 1.75f * amount, (float) Math.max(1, far / 26));
            }
            return;
        }
        for (StrayDemon d : WaterFx.DEMONS) {
            if (d.isRemoved() || d.severed() || d.deathTime > 0) continue;
            Vec3 at = d.getPosition(pt).subtract(cam);
            double far = at.length();
            if (far > Sense.FAR) continue;
            // far off it would be a dot: hold it to a size that can be seen
            draw(vc, d, at, (float) far, pt, RED, Sense.FAR, 1.75f * amount, (float) Math.max(1, far / 26));
        }
    }

    static void render(VertexConsumer vc, Vec3 cam, float pt) {
        for (StrayDemon d : WaterFx.DEMONS) {
            if (d.isRemoved() || d.severed() || d.deathTime > 0 || d.isInvisible() || d.under()) continue;
            Vec3 at = d.getPosition(pt).subtract(cam);
            double far = at.length();
            if (far > FAR || !WaterFx.seen(d.getX(), d.getY(), d.getZ(), 1.6, 4)) continue;
            draw(vc, d, at, (float) far, pt, 0, FAR, 1, 1);
        }
    }

    private static void draw(VertexConsumer vc, net.minecraft.world.entity.LivingEntity who, Vec3 at, float far, float pt, int only, double range, float strength, float grow) {
        StrayDemon d = who instanceof StrayDemon q ? q : null;
        float time = who.tickCount + pt, seed = who.getId() * 1.7f, size = grow * who.getScale() * (d != null && d.kind() == DemonKind.BRUTE ? 1.2f : 1);
        float force = d != null && d.raged() ? 1.55f : 1;
        if (d != null && d.isAggressive()) force += .18f;
        if (d != null && d.broken()) force *= .45f;
        force *= strength * Mth.clamp((float) (range - far) / 12f, 0, 1) * (.92f + .08f * Mth.sin(time * .13f + seed));
        int c = only != 0 ? only : d.glint() ? RED : color(d.kind());
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        double flat = Math.sqrt(at.x * at.x + at.z * at.z) + 1e-4;
        float sx = (float) (at.z / flat), sz = (float) (-at.x / flat), bx = (float) (at.x / flat), bz = (float) (at.z / flat);   // across the view, and away from it
        // a soft edge of light behind the whole body
        float w = .78f * size * (.94f + .06f * force), h = 2.35f * size;
        quad(vc, (float) at.x + bx * .42f, (float) at.y - .12f, (float) at.z + bz * .42f, sx * w, sz * w, 0, h, r, g, b, .37f * Math.min(1.4f, force), .5f, 1f);
        // wisps climbing off it
        float speed = d != null && (d.raged() || d.glint()) ? .036f : .021f;
        for (int i = 0; i < WISPS; i++) {
            float p = Mth.frac(time * speed + i * .618f + seed), a = i * 2.4f + seed + time * .006f, rad = (.36f + .10f * Mth.sin(i * 5.1f)) * size * (1 - p * .25f);
            float x = (float) at.x + Mth.cos(a) * rad + Mth.sin(time * .11f + i) * .05f, z = (float) at.z + Mth.sin(a) * rad, y = (float) at.y + p * 1.65f * size;
            float ww = (.13f + .05f * Mth.sin(i * 3.3f)) * size * (1.1f - p * .4f), hh = (.50f + .22f * Mth.sin(i * 1.9f)) * size * Math.min(1.35f, force);
            float al = Mth.sin(p * Mth.PI) * .50f * Math.min(1.5f, force), u = (i & 3) * .125f;
            quad(vc, x, y, z, sx * ww, sz * ww, Mth.sin(time * .09f + i * 2) * .10f, hh, r, g, b, al, u, u + .125f);
        }
    }

    private static void quad(VertexConsumer vc, float x, float y, float z, float sx, float sz, float bend, float h, float r, float g, float b, float a, float u0, float u1) {
        a = Mth.clamp(a, 0, 1);
        if (a < .01f) return;
        float tx = bend * Math.signum(sx + 1e-5f), tz = 0;
        WaterFx.vertex(vc, x - sx, y, z - sz, r, g, b, a, u0, 1);
        WaterFx.vertex(vc, x + sx, y, z + sz, r, g, b, a, u1, 1);
        WaterFx.vertex(vc, x + sx + tx, y + h, z + sz + tz, r, g, b, a, u1, 0);
        WaterFx.vertex(vc, x - sx + tx, y + h, z - sz + tz, r, g, b, a, u0, 0);
    }

    private Aura() {}
}
