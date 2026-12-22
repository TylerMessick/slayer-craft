package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
        };
    }

    static void render(VertexConsumer vc, ClientLevel l, Vec3 cam, float pt) {
        if (!ClientState.data.slayer()) return;
        for (Entity e : l.entitiesForRendering()) {
            if (!(e instanceof StrayDemon d) || d.severed() || d.deathTime > 0 || d.isInvisible()) continue;
            Vec3 at = d.getPosition(pt).subtract(cam);
            double far = at.length();
            if (far > FAR) continue;
            draw(vc, d, at, (float) far, pt);
        }
    }

    private static void draw(VertexConsumer vc, StrayDemon d, Vec3 at, float far, float pt) {
        float time = d.tickCount + pt, seed = d.getId() * 1.7f, size = d.getScale() * (d.kind() == DemonKind.BRUTE ? 1.2f : 1);
        float force = d.raged() ? 1.55f : 1;
        if (d.isAggressive()) force += .18f;
        if (d.broken()) force *= .45f;
        force *= Mth.clamp((float) (FAR - far) / 12f, 0, 1) * (.92f + .08f * Mth.sin(time * .13f + seed));
        int c = d.glint() ? RED : color(d.kind());
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        double flat = Math.sqrt(at.x * at.x + at.z * at.z) + 1e-4;
        float sx = (float) (at.z / flat), sz = (float) (-at.x / flat), bx = (float) (at.x / flat), bz = (float) (at.z / flat);   // across the view, and away from it
        // a soft edge of light behind the whole body
        float w = .78f * size * (.94f + .06f * force), h = 2.35f * size;
        quad(vc, (float) at.x + bx * .42f, (float) at.y - .12f, (float) at.z + bz * .42f, sx * w, sz * w, 0, h, r, g, b, .30f * Math.min(1.4f, force), .5f, 1f);
        // wisps climbing off it
        float speed = d.raged() || d.glint() ? .036f : .021f;
        for (int i = 0; i < WISPS; i++) {
            float p = Mth.frac(time * speed + i * .618f + seed), a = i * 2.4f + seed + time * .006f, rad = (.36f + .10f * Mth.sin(i * 5.1f)) * size * (1 - p * .25f);
            float x = (float) at.x + Mth.cos(a) * rad + Mth.sin(time * .11f + i) * .05f, z = (float) at.z + Mth.sin(a) * rad, y = (float) at.y + p * 1.65f * size;
            float ww = (.13f + .05f * Mth.sin(i * 3.3f)) * size * (1.1f - p * .4f), hh = (.50f + .22f * Mth.sin(i * 1.9f)) * size * Math.min(1.35f, force);
            float al = Mth.sin(p * Mth.PI) * .42f * Math.min(1.5f, force), u = (i & 3) * .125f;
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
