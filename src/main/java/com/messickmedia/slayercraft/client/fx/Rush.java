package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * How it looks to run as a slayer: the edges of the picture stretch back and stream past while the middle stays still and sharp, so there is always something to aim at.
 * It follows real speed, not the key: it comes with the run, hits hard on a dash, and is gone against a wall. Minecraft's own Distortion Effects setting turns it down or off.
 */
public final class Rush {
    private static ShaderInstance shader;
    private static float amount, was;
    private static boolean ready;

    public static void shaders(RegisterShadersEvent e) throws java.io.IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(), SlayerCraft.id("rush"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
    }

    public static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post e) -> { if (!Minecraft.getInstance().isPaused()) tick(); });
        bus.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) ready = true; });
        bus.addListener(EventPriority.HIGHEST, (RenderGuiEvent.Pre e) -> {
            boolean world = ready;
            ready = false;
            if (world) draw(e.getPartialTick().getGameTimeDeltaPartialTick(false));
        });
        bus.addListener((ComputeFovModifierEvent e) -> { if (amount > 0) e.setNewFovModifier(e.getNewFovModifier() * (1 + .07f * amount * Minecraft.getInstance().options.fovEffectScale().get().floatValue())); });
    }

    /** 0 to 1. */
    public static float amount() { return amount; }

    public static void clear() {
        amount = was = 0;
        ready = false;
    }

    private static double pace(AbstractClientPlayer p) { return Math.sqrt((p.getX() - p.xo) * (p.getX() - p.xo) + (p.getZ() - p.zo) * (p.getZ() - p.zo)); }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        was = amount;
        if (p == null || mc.level == null) { clear(); return; }
        double v = pace(p);
        boolean own = ClientState.data.slayer() && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying && !p.isSpectator() && v < 6;      // faster than that was a teleport
        // an ordinary sprint is .28 blocks a tick, a slayer's full run .35
        float want = !own ? 0 : p.isSprinting() ? Mth.clamp((float) (v - .24) / .11f, 0, 1) * .85f : ClientState.busy() > 0 ? Mth.clamp((float) (v - .5) / .6f, 0, 1) : 0;
        amount = want > amount ? Math.min(want, amount + (v > .6 ? .5f : .07f)) : Math.max(want, amount - .11f);
        // what his feet throw up, in the color of the ground
        for (AbstractClientPlayer o : mc.level.players()) {
            if (!o.isSprinting() || !o.onGround() || o.isInvisible() || o.tickCount % 2 != 0 || pace(o) < .30 || o.distanceToSqr(p) > 40 * 40) continue;
            if (!(ClientState.WORN.get(o.getId()) instanceof Net.Worn w) || w.rank() < 0) continue;
            BlockState on = mc.level.getBlockState(o.getOnPos());
            int c = on.getMapColor(mc.level, o.getOnPos()).col;
            if (on.isAir() || c == 0) continue;
            double bx = o.xo - o.getX(), bz = o.zo - o.getZ();
            for (int i = 0; i < 2; i++) WaterFx.cube(o.getX() + bx + WaterFx.g(.14), o.getY() + .06, o.getZ() + bz + WaterFx.g(.14), bx * .25 + WaterFx.g(.02), .07 + Math.random() * .05, bz * .25 + WaterFx.g(.02), .045f + (float) Math.random() * .03f, 1, .016f, 11, c, false);
        }
    }

    private static void draw(float pt) {
        Minecraft mc = Minecraft.getInstance();
        float a = Mth.lerp(pt, was, amount) * mc.options.screenEffectScale().get().floatValue();
        if (a <= .01f || shader == null) return;
        // the sense draws its marks at their true places, so the picture under them must not be bent much
        a *= 1 - .7f * Sense.amount();
        if (!mc.options.getCameraType().isFirstPerson()) a *= .8f;
        var main = mc.getMainRenderTarget();
        ShaderInstance before = RenderSystem.getShader();
        shader.safeGetUniform("Amount").set(a);
        shader.safeGetUniform("Time").set((ClientState.tick % 24000 + pt) / 20f);
        shader.safeGetUniform("Aspect").set(main.width / (float) main.height);
        Sense.redraw(main, shader);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (before != null) RenderSystem.setShader(() -> before);
    }

    private Rush() {}
}
