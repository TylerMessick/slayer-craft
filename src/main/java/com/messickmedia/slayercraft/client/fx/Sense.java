package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A slayer's sense. The finished picture loses its color and most of its light, once a frame, in one pass; then only what matters is drawn over it in red:
 * the aura of every demon, walls or no walls, and a trail along the ground to each of the nearest. Nothing at all runs while it is off.
 */
public final class Sense {
    static final double FAR = 72;
    private static final int TRAILS = 6, RED = 0xFF1E2C;

    private static ShaderInstance shader;
    private static RenderTarget copy;
    private static boolean on, ready;
    private static float amount, was;
    private static final Matrix4f VIEW = new Matrix4f(), LENS = new Matrix4f();
    private static Vec3 cam = Vec3.ZERO;

    /** The way over the ground to one demon: heights a block apart, looked up again now and then. */
    private static final class Way { double x, z, dx, dz, len; float[] y; int at; }

    private static final Map<Integer, Way> WAYS = new HashMap<>();

    public static void shaders(RegisterShadersEvent e) throws java.io.IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(), SlayerCraft.id("sense"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
    }

    public static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post e) -> tick());
        bus.addListener((RenderLevelStageEvent e) -> {
            if (amount <= 0 && was <= 0 || e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
            VIEW.set(e.getModelViewMatrix());
            LENS.set(e.getProjectionMatrix());
            cam = e.getCamera().getPosition();
            ready = true;
        });
        bus.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> {
            if (!ready) return;
            ready = false;
            draw(e.getPartialTick().getGameTimeDeltaPartialTick(false));
        });
    }

    public static boolean on() { return on; }

    static float amount() { return amount; }

    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !on && !ClientState.data.slayer()) return;
        on = !on;
        mc.level.playLocalSound(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), Reg.BREATH.get(), SoundSource.PLAYERS, .7f, on ? .62f : 1.25f, false);
    }

    public static void clear() {
        on = ready = false;
        amount = was = 0;
        WAYS.clear();
        if (copy != null) {
            copy.destroyBuffers();
            copy = null;
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.player.isAlive()) on = false;
        was = amount;
        amount = Mth.clamp(amount + (on ? .14f : -.2f), 0, 1);
        if (amount <= 0) {
            if (!WAYS.isEmpty()) WAYS.clear();
            return;
        }
        if (mc.level == null || mc.player == null) return;
        // the nearest few, each way looked over four times a second and not all in the same tick
        // a demon smells the corps, not his own kind
        List<net.minecraft.world.entity.LivingEntity> near = new ArrayList<>(ClientState.data.demon() ? WaterFx.CORPS : WaterFx.DEMONS);
        near.removeIf(d -> d.isRemoved() || d instanceof StrayDemon s && s.severed() || d.deathTime > 0);
        near.sort(Comparator.comparingDouble(d -> d.distanceToSqr(mc.player)));
        if (near.size() > TRAILS) near = near.subList(0, TRAILS);
        java.util.HashSet<Integer> keep = new java.util.HashSet<>();
        for (net.minecraft.world.entity.LivingEntity d : near) {
            keep.add(d.getId());
            Way w = WAYS.get(d.getId());
            if (w == null || ClientState.tick - w.at >= 5) WAYS.put(d.getId(), way(mc.player.position(), d.position()));
        }
        WAYS.keySet().retainAll(keep);
    }

    private static Way way(Vec3 from, Vec3 to) {
        Way w = new Way();
        Vec3 v = to.subtract(from);
        w.x = from.x; w.z = from.z;
        w.len = Math.max(.01, v.horizontalDistance());
        w.dx = v.x / w.len; w.dz = v.z / w.len;
        w.at = ClientState.tick;
        int n = Mth.clamp((int) w.len + 2, 2, (int) FAR + 2);
        w.y = new float[n];
        double y = from.y;
        for (int i = 0; i < n; i++) {
            double r = Math.min(w.len, i), straight = Mth.lerp(r / w.len, from.y, to.y), g = WaterFx.ground(w.x + w.dx * r, y + .6, w.z + w.dz * r);
            // over hills it keeps to the ground; into caves and up towers it goes through
            y = Math.abs(g - y) < 1.6 && Math.abs(g - straight) < 7 ? g : y + Mth.clamp(straight - y, -1.2, 1.2);
            w.y[i] = (float) y;
        }
        w.y[n - 1] = (float) to.y;
        return w;
    }

    // ---------------------------------------------------------------- one frame
    private static void draw(float pt) {
        float a = Mth.lerp(pt, was, amount);
        if (a <= .001f || shader == null) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        ShaderInstance before = RenderSystem.getShader();
        shader.safeGetUniform("Amount").set(a);
        redraw(main, shader);

        // back into the world for a moment: same eye, same lens, nothing in the way
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(LENS, VertexSorting.DISTANCE_TO_ORIGIN);
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(VIEW);
        RenderSystem.applyModelViewMatrix();
        float fogFrom = RenderSystem.getShaderFogStart(), fogTo = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1e6f);
        RenderSystem.setShaderFogEnd(2e6f);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        if (!WAYS.isEmpty()) {
            VertexConsumer vc = buf.getBuffer(WaterFx.GRAIN);
            for (Way w : WAYS.values()) trail(vc, w, a, pt);
            buf.endBatch(WaterFx.GRAIN);
        }
        RenderSystem.clear(256, Minecraft.ON_OSX);
        Aura.sensed(buf.getBuffer(Aura.TYPE), cam, pt, a);
        buf.endBatch(Aura.TYPE);
        RenderSystem.setShaderFogStart(fogFrom);
        RenderSystem.setShaderFogEnd(fogTo);
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (before != null) RenderSystem.setShader(() -> before);
    }

    /** The finished picture, drawn over itself through a shader. */
    static void redraw(RenderTarget main, ShaderInstance through) {
        if (copy == null || copy.width != main.width || copy.height != main.height) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
            copy.setFilterMode(GL30.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        main.bindWrite(false);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> through);
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(-1, -1, 0).setUv(0, 0);
        b.addVertex(1, -1, 0).setUv(1, 0);
        b.addVertex(1, 1, 0).setUv(1, 1);
        b.addVertex(-1, 1, 0).setUv(0, 1);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** A line of red that runs along the ground, away from him and toward it, brightest in pulses. */
    private static void trail(VertexConsumer vc, Way w, float a, float pt) {
        double time = ClientState.tick + pt;
        int n = (int) (w.len * 2);
        float r = (RED >> 16) / 255f, g = (RED >> 8 & 255) / 255f, b = (RED & 255) / 255f;
        float px = 0, py = 0, pz = 0, pa = 0;
        for (int i = 2; i <= n; i++) {
            double d = Math.min(w.len, i * .5);
            int k = Math.min(w.y.length - 2, (int) d);
            double sway = Math.sin(d * .55 - time * .06) * .22 * Math.min(1, Math.min(d, w.len - d) * .4);
            float x = (float) (w.x + w.dx * d - w.dz * sway - cam.x), y = (float) (Mth.lerp(Mth.clamp(d - k, 0, 1), w.y[k], w.y[k + 1]) + .07 - cam.y), z = (float) (w.z + w.dz * d + w.dx * sway - cam.z);
            float run = Mth.frac((float) (d * .11 - time * .035)), pulse = .34f + .66f * run * run * run, al = a * pulse * (float) (Mth.clamp((d - .8) / 1.6, 0, 1) * Mth.clamp((FAR - d) / 20, .25, 1));
            if (i > 2) {
                strip(vc, px, py, pz, x, y, z, w, .30f, r * .8f, g, b, pa * .42f, al * .42f);
                strip(vc, px, py + .01f, pz, x, y + .01f, z, w, .055f, 1, .30f + .3f * pulse, .30f + .25f * pulse, pa, al);
            }
            px = x; py = y; pz = z; pa = al;
        }
    }

    /** Solid along the middle, gone at the edges. */
    private static void strip(VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, Way w, float half, float r, float g, float b, float a0, float a1) {
        float sx = (float) -w.dz * half, sz = (float) w.dx * half;
        for (int s = -1; s <= 1; s += 2) {
            WaterFx.vertex(vc, ax, ay, az, r, g, b, Math.min(1, a0), 0, 0);
            WaterFx.vertex(vc, bx, by, bz, r, g, b, Math.min(1, a1), 1, 0);
            WaterFx.vertex(vc, bx + sx * s, by, bz + sz * s, r, g, b, 0, 1, 1);
            WaterFx.vertex(vc, ax + sx * s, ay, az + sz * s, r, g, b, 0, 0, 1);
        }
    }

    private Sense() {}
}
