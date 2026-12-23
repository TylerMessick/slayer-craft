package com.messickmedia.slayercraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.entity.LowerSix;
import com.messickmedia.slayercraft.entity.SixFight;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The four back arms of Lower Six. Each is his ordinary arm over again: same boxes, same skin. Epic Fight's skeleton has two arms, so these are
 * posed here, in the space of his chest: hand targets from parts/six_arms.json (tools/anim/six_arms.py), two bones each, eased so they follow through.
 */
public final class SixArms {
    private static final ResourceLocation SKIN = SlayerCraft.id("textures/entity/lower_six.png");

    private record Key(float t, float[] hi, float[] lo) {}
    private record Track(float loop, float lag, List<Key> keys) {}

    private static final Map<String, Track> MOVES = new HashMap<>();
    private static float size, upper, fore;
    private static float[][] roots, poles;
    private static final List<Parts.Quad> UPPER = limb(-.10f, .30f, 0, 6), FORE = limb(-.02f, .345f, 6, 12);

    private static final class State {
        int tick = -1, act, since;
        String clip = "six_idle";
        final float[][] now = new float[4][3], was = new float[4][3];
    }

    private static final Map<LowerSix, State> STATES = new WeakHashMap<>();

    static void load(JsonObject o) {
        MOVES.clear();
        STATES.clear();
        size = o.get("size").getAsFloat();
        upper = o.getAsJsonArray("bones").get(0).getAsFloat();
        fore = o.getAsJsonArray("bones").get(1).getAsFloat();
        roots = new float[][]{vec(o.getAsJsonArray("root_hi")), vec(o.getAsJsonArray("root_lo"))};
        poles = new float[][]{vec(o.getAsJsonArray("pole_hi")), vec(o.getAsJsonArray("pole_lo"))};
        JsonObject moves = o.getAsJsonObject("moves");
        for (String name : moves.keySet()) {
            JsonObject m = moves.getAsJsonObject(name);
            List<Key> keys = new ArrayList<>();
            for (JsonElement k : m.getAsJsonArray("keys")) keys.add(new Key(k.getAsJsonObject().get("t").getAsFloat(), vec(k.getAsJsonObject().getAsJsonArray("hi")), vec(k.getAsJsonObject().getAsJsonArray("lo"))));
            MOVES.put(name, new Track(m.has("loop") ? m.get("loop").getAsFloat() : 0, m.get("lag").getAsFloat(), keys));
        }
    }

    private static float[] vec(JsonArray a) { return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()}; }

    /** One half of an arm as the skin has it: a box along +y, its skin running down it. */
    private static List<Parts.Quad> limb(float y0, float y1, int from, int to) {
        float w = .122f, u = 40, v = 16, d = 4;
        List<Parts.Quad> q = new ArrayList<>();
        side(q, new float[][]{{w, y0, w}, {w, y0, -w}, {w, y1, -w}, {w, y1, w}}, 1, 0, 0, u, v + d + from, u + d, v + d + to);
        side(q, new float[][]{{-w, y0, -w}, {-w, y0, w}, {-w, y1, w}, {-w, y1, -w}}, -1, 0, 0, u + d * 2, v + d + from, u + d * 3, v + d + to);
        side(q, new float[][]{{-w, y0, w}, {w, y0, w}, {w, y1, w}, {-w, y1, w}}, 0, 0, 1, u + d, v + d + from, u + d * 2, v + d + to);
        side(q, new float[][]{{w, y0, -w}, {-w, y0, -w}, {-w, y1, -w}, {w, y1, -w}}, 0, 0, -1, u + d * 3, v + d + from, u + d * 4, v + d + to);
        side(q, new float[][]{{-w, y1, -w}, {-w, y1, w}, {w, y1, w}, {w, y1, -w}}, 0, 1, 0, u + d * 2, v, u + d * 3, v + d);
        side(q, new float[][]{{-w, y0, w}, {-w, y0, -w}, {w, y0, -w}, {w, y0, w}}, 0, -1, 0, u + d, v, u + d * 2, v + d);
        return List.copyOf(q);
    }

    private static void side(List<Parts.Quad> out, float[][] c, float nx, float ny, float nz, float u0, float v0, float u1, float v1) {
        float[] v = new float[20];
        for (int i = 0; i < 4; i++) {
            System.arraycopy(c[i], 0, v, i * 5, 3);
            v[i * 5 + 3] = (i == 1 || i == 2 ? u1 - .02f : u0 + .02f) / 64;
            v[i * 5 + 4] = (i > 1 ? v1 - .02f : v0 + .02f) / 64;
        }
        out.add(new Parts.Quad(v, nx, ny, nz, 0xFFFFFF, 0, 1));
    }

    // ---------------------------------------------------------------- where the hands want to be
    private static void step(LowerSix e, State s) {
        boolean fresh = s.tick < 0 || e.tickCount - s.tick > 10;
        s.tick = e.tickCount;
        String clip = s.clip;
        int act = e.act();
        if (act != s.act) {                                                               // a new move: its clock starts now
            s.act = act;
            int m = (act & 15) - 1;
            clip = m == SixFight.RECOIL - 1 ? "demon_recoil" : m >= 0 && m < SixFight.Move.values().length ? SixFight.Move.values()[m].clip : clip;
            s.since = e.tickCount;
        }
        if (e.deathTime > 0) clip = "demon_death";
        else if (e.broken()) clip = "demon_broken";
        else {
            Track t = MOVES.get(clip);
            if (t == null || t.loop > 0 || clip.equals("demon_broken") || e.tickCount - s.since > t.keys.getLast().t) {
                float speed = e.walkAnimation.speed();
                clip = speed < .06f ? "six_idle" : speed < .55f ? "six_walk" : "six_run";
            }
        }
        if (!clip.equals(s.clip)) {
            s.clip = clip;
            s.since = e.tickCount;
        }
        Track t = MOVES.get(clip);
        if (t == null) return;
        float k = fresh ? 1 : t.loop > 0 ? .34f : .72f;
        for (int i = 0; i < 4; i++) {
            float[] want = at(t, e.tickCount - s.since + 1 - (i % 2 == 1 ? t.lag : 0), i < 2);
            for (int a = 0; a < 3; a++) {
                s.was[i][a] = fresh ? want[a] : s.now[i][a];
                s.now[i][a] = Mth.lerp(k, s.was[i][a], want[a]);
            }
        }
    }

    private static float[] at(Track m, float t, boolean hi) {
        List<Key> k = m.keys;
        t = m.loop > 0 ? Mth.positiveModulo(t, m.loop) : Mth.clamp(t, 0, k.getLast().t);
        int i = 0;
        while (i < k.size() - 2 && k.get(i + 1).t < t) i++;
        Key a = k.get(i), b = k.get(i + 1);
        float q = Mth.clamp((t - a.t) / (b.t - a.t), 0, 1), f = q * q * (3 - 2 * q);
        float[] x = hi ? a.hi : a.lo, y = hi ? b.hi : b.lo;
        return new float[]{Mth.lerp(f, x[0], y[0]), Mth.lerp(f, x[1], y[1]), Mth.lerp(f, x[2], y[2])};
    }

    // ---------------------------------------------------------------- drawing: ps stands at the chest joint
    static void draw(LowerSix e, PoseStack ps, MultiBufferSource b, int light, int overlay, float alpha, float pt) {
        int pairs = e.pairs();
        if (pairs <= 0 || roots == null) return;
        State s = STATES.computeIfAbsent(e, x -> new State());
        if (s.tick != e.tickCount) step(e, s);
        VertexConsumer skin = b.getBuffer(alpha < 1 ? RenderType.entityTranslucent(SKIN) : RenderType.entityCutoutNoCull(SKIN));
        Matrix4f[] fores = new Matrix4f[4];
        for (int i = pairs == 2 ? 0 : 2; i < 4; i++) {                                    // the high pair goes first
            Matrix4f[] m = solve(s, i, pt);
            part(ps, m[0], skin, UPPER, light, overlay, alpha);
            part(ps, m[1], skin, FORE, light, overlay, alpha);
            fores[i] = m[1];
        }
        VertexConsumer grain = b.getBuffer(alpha < 1 ? RenderType.entityTranslucent(Parts.GRAIN) : RenderType.entityCutoutNoCull(Parts.GRAIN));
        List<Parts.Quad> stump = Parts.body("lower_six").getOrDefault("Hand_R", List.of());
        for (Matrix4f f : fores) if (f != null) part(ps, f, grain, stump, light, overlay, alpha);
    }

    private static void part(PoseStack ps, Matrix4f m, VertexConsumer vc, List<Parts.Quad> q, int light, int overlay, float alpha) {
        ps.pushPose();
        ps.mulPose(m);
        Parts.draw(ps.last(), vc, q, light, overlay, alpha);
        ps.popPose();
    }

    private static Matrix4f[] solve(State s, int i, float pt) {
        int row = i / 2, side = i % 2 == 0 ? 1 : -1;
        float[] r = roots[row], p = poles[row];
        float hx = Mth.lerp(pt, s.was[i][0], s.now[i][0]) - r[0], hy = Mth.lerp(pt, s.was[i][1], s.now[i][1]) - r[1], hz = Mth.lerp(pt, s.was[i][2], s.now[i][2]) - r[2];
        Vector3f root = new Vector3f(r[0] * side, r[1], r[2]), to = new Vector3f((hx > 0 ? hx * size : hx) * side, hy * size, hz * size);
        float d = Mth.clamp(to.length(), .12f, upper + fore - .01f);
        if (to.lengthSquared() < 1e-6f) to.set(0, 1, 0);
        to.normalize();
        Vector3f bend = new Vector3f(p[0] * side, p[1], p[2]);
        bend.sub(new Vector3f(to).mul(bend.dot(to))).normalize();
        float a = (upper * upper - fore * fore + d * d) / (2 * d), h = Mth.sqrt(Math.max(0, upper * upper - a * a));
        Vector3f elbow = new Vector3f(root).add(new Vector3f(to).mul(a)).add(new Vector3f(bend).mul(h)), hand = new Vector3f(root).add(new Vector3f(to).mul(d));
        return new Matrix4f[]{frame(root, new Vector3f(elbow).sub(root), bend, upper / .30f), frame(elbow, hand.sub(elbow), bend, fore / .36f)};
    }

    private static Matrix4f frame(Vector3f at, Vector3f y, Vector3f bend, float len) {
        y.normalize();
        Vector3f x = new Vector3f(y).cross(bend).normalize(), z = new Vector3f(x).cross(y);
        return new Matrix4f(x.x, x.y, x.z, 0, y.x * len, y.y * len, y.z * len, 0, z.x, z.y, z.z, 0, at.x, at.y, at.z, 1);
    }

    /** One arm on its own, hanging along +y: for the ones that have been cut off. */
    public static void loose(PoseStack ps, MultiBufferSource b, int light, float alpha) {
        int none = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        VertexConsumer skin = b.getBuffer(RenderType.entityTranslucent(SKIN));
        Parts.draw(ps.last(), skin, UPPER, light, none, alpha);
        ps.translate(0, .30f, 0);
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-38));
        Parts.draw(ps.last(), skin, FORE, light, none, alpha);
    }

    private SixArms() {}
}
