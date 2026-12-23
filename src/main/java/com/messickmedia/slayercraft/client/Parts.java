package com.messickmedia.slayercraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.messickmedia.slayercraft.SlayerCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 3D details worn on a body (horns, claws, a straw hat), read from assets/slayercraft/parts and baked once into flat vertex arrays. */
public final class Parts {
    public static final ResourceLocation GRAIN = SlayerCraft.id("textures/fx/grain.png");

    /** quads: per vertex x y z u v, then per face normal; rgb and glow per box. */
    record Quad(float[] v, float nx, float ny, float nz, int rgb, float glow, float area) {}

    /** Where the scabbard hangs: a joint, and a transform in that joint's space. */
    record Mount(String joint, Matrix4f at) {}

    private static final Map<String, Map<String, List<Quad>>> BODIES = new HashMap<>();
    private static final Map<String, Mount> CARRY = new HashMap<>();

    static final ResourceManagerReloadListener LOADER = rm -> {
        BODIES.clear();
        CARRY.clear();
        for (String body : new String[]{"demon", "demon_brute", "demon_stalker", "demon_howler", "demon_lasher", "demon_sinker", "demon_spitter", "demon_gnawer", "demon_bloater", "demon_biter", "lower_six", "lower_five", "lower_four", "lower_three", "lower_two", "lower_one", "upper_six", "upper_five", "upper_four", "upper_three", "upper_two", "upper_one", "blood_hand", "crow", "teacher", "teacher_mist", "teacher_flame", "teacher_thunder", "teacher_insect", "teacher_serpent", "boulder", "gourd", "turned_dark", "turned_thorn", "turned_shadow", "corps_water", "corps_water_2", "corps_mist", "corps_mist_2", "corps_flame", "corps_flame_2", "corps_thunder", "corps_thunder_2", "corps_insect", "corps_insect_2", "corps_serpent", "corps_serpent_2"}) {
            Map<String, List<Quad>> joints = new HashMap<>();
            for (JsonElement e : read(rm, body).getAsJsonArray("parts")) {
                JsonObject part = e.getAsJsonObject();
                List<Quad> out = joints.computeIfAbsent(part.get("joint").getAsString(), k -> new ArrayList<>());
                for (JsonElement b : part.getAsJsonArray("boxes")) box(b.getAsJsonObject(), out);
            }
            BODIES.put(body, joints);
        }
        BODIES.put("crow_king", dyed(BODIES.get("crow"), new int[]{0x0A0206, 0x3A0612, 0x8E1426, 0xF0485A}, .35f));
        BODIES.put("shade_hand", dyed(BODIES.get("blood_hand"), new int[]{0x05030C, 0x1A1034, 0x3C2A74, 0xA88CF0}, 0));
        SixArms.load(read(rm, "six_arms"));
        JsonObject carry = read(rm, "carry").getAsJsonObject("carry");
        for (String k : carry.keySet()) {
            JsonObject c = carry.getAsJsonObject(k);
            CARRY.put(k, new Mount(c.get("joint").getAsString(), transform(c)));
        }
    };

    private static JsonObject read(net.minecraft.server.packs.resources.ResourceManager rm, String name) {
        try (Reader r = rm.openAsReader(SlayerCraft.id("parts/" + name + ".json"))) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Missing body parts: " + name, e);
        }
    }

    private static float[] vec(JsonArray a) { return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()}; }

    private static Matrix4f transform(JsonObject o) {
        float[] at = vec(o.getAsJsonArray("at")), r = vec(o.getAsJsonArray("rot"));
        float k = (float) Math.PI / 180;
        return new Matrix4f().translate(at[0], at[1], at[2]).rotateZ(r[2] * k).rotateY(r[1] * k).rotateX(r[0] * k);
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}};

    private static void box(JsonObject b, List<Quad> out) {
        float[] f = vec(b.getAsJsonArray("f")), t = vec(b.getAsJsonArray("t"));
        Matrix4f m = transform(b);
        int rgb = Integer.parseInt(b.get("c").getAsString().substring(1), 16);
        float glow = b.has("glow") ? b.get("glow").getAsFloat() : 0;
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) c[i] = m.transformPosition(new Vector3f((i & 1) == 0 ? f[0] : t[0], (i & 2) == 0 ? f[1] : t[1], (i & 4) == 0 ? f[2] : t[2]));
        Vector3f mid = m.transformPosition(new Vector3f((f[0] + t[0]) / 2, (f[1] + t[1]) / 2, (f[2] + t[2]) / 2));
        JsonArray hide = b.getAsJsonArray("hide");
        for (int f_ = 0; f_ < 6; f_++) {
            int[] q = FACES[f_];
            if (hide != null && hide.contains(new com.google.gson.JsonPrimitive(f_))) continue;
            Vector3f a = c[q[0]], d = new Vector3f(c[q[1]]).sub(a), e = new Vector3f(c[q[3]]).sub(a), n = new Vector3f(d).cross(e).normalize();
            boolean flip = new Vector3f(a).add(c[q[2]]).mul(0.5f).sub(mid).dot(n) < 0;
            if (flip) n.negate();
            float w = Math.min(1, d.length()), h = Math.min(1, e.length());
            float[] v = new float[20];
            for (int k = 0; k < 4; k++) {
                int s = flip ? 3 - k : k;
                Vector3f p = c[q[s]];
                v[k * 5] = p.x; v[k * 5 + 1] = p.y; v[k * 5 + 2] = p.z;
                v[k * 5 + 3] = s == 1 || s == 2 ? w : 0;
                v[k * 5 + 4] = s >= 2 ? h : 0;
            }
            out.add(new Quad(v, n.x, n.y, n.z, rgb, glow, d.length() * e.length()));
        }
    }

    /** The same shape in other colors, by brightness. */
    private static Map<String, List<Quad>> dyed(Map<String, List<Quad>> from, int[] to, float glow) {
        Map<String, List<Quad>> out = new HashMap<>();
        from.forEach((k, v) -> out.put(k, v.stream().map(q -> {
            float l = Math.min(.999f, (.3f * (q.rgb >> 16 & 255) + .59f * (q.rgb >> 8 & 255) + .11f * (q.rgb & 255)) / 255f * 1.25f) * 3;
            int i = (int) l, a = to[i], b = to[i + 1], c = 0;
            for (int s = 0; s < 24; s += 8) c |= Math.round((a >> s & 255) * (1 - l + i) + (b >> s & 255) * (l - i)) << s;
            return new Quad(q.v, q.nx, q.ny, q.nz, c, i == 2 ? Math.max(glow, q.glow) : q.glow, q.area);
        }).toList()));
        return out;
    }

    static Map<String, List<Quad>> body(String name) { return BODIES.getOrDefault(name, Map.of()); }

    static Mount carry(boolean back) { return CARRY.get(back ? "back" : "hip"); }

    /** The smallest face worth drawing from this far away: claws and teeth are the most of a demon's faces and the least of its picture. */
    static float worth(double farSqr) { return farSqr < 18 * 18 ? 0 : farSqr < 30 * 30 ? .004f : farSqr < 48 * 48 ? .010f : .022f; }

    static void draw(PoseStack.Pose pose, VertexConsumer vc, List<Quad> quads, int light, int overlay, float alpha) { draw(pose, vc, quads, light, overlay, alpha, 0); }

    static void draw(PoseStack.Pose pose, VertexConsumer vc, List<Quad> quads, int light, int overlay, float alpha, float least) {
        int a = (int) (alpha * 255) << 24;
        for (Quad q : quads) {
            if (q.area < least) continue;
            int l = q.glow > 0 ? LightTexture.pack(Math.max(LightTexture.block(light), 6 + (int) (q.glow * 9)), LightTexture.sky(light)) : light;
            for (int k = 0; k < 4; k++) {
                int i = k * 5;
                vc.addVertex(pose, q.v[i], q.v[i + 1], q.v[i + 2]).setColor(a | q.rgb).setUv(q.v[i + 3], q.v[i + 4]).setOverlay(overlay).setLight(l).setNormal(pose, q.nx, q.ny, q.nz);
            }
        }
    }

    /** One named piece of a body, in its own space. */
    public static void drawPart(String look, String joint, PoseStack.Pose pose, VertexConsumer vc, int light) {
        draw(pose, vc, body(look).getOrDefault(joint, List.of()), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1);
    }

    /** Horns and jaw for a severed demon head, in the head's own space. */
    public static void drawHead(String look, PoseStack.Pose pose, VertexConsumer vc, int light, float alpha) {
        draw(pose, vc, body(look).getOrDefault("Head", List.of()), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, alpha);
    }

    private Parts() {}
}
