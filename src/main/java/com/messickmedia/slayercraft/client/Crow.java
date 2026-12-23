package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * A slayer's crow. It is not an entity at all: every client flies it for itself beside each slayer it can see. So nothing can hit it, nothing can kill it,
 * it never lags behind the server, and it costs the server nothing.
 */
public final class Crow {
    private static final Map<Integer, Crow> CROWS = new HashMap<>();
    private static final RandomSource R = RandomSource.create();
    private static ClientLevel world;
    /** The mission screen is open: ours comes and hangs in front of us. */
    static boolean called;

    private enum Mode { FLY, SHOULDER, GROUND }

    private Mode mode = Mode.FLY;
    private Vec3 pos, was, vel = Vec3.ZERO, spot;
    private float yaw, yawWas, roll, rollWas, pitch, pitchWas, beat, beatWas, open, openWas, turn, turnWas, turnTo;
    private int still, look, speak, moving, seen;

    public static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post e) -> { if (!Minecraft.getInstance().isPaused()) tickAll(); });
        bus.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !CROWS.isEmpty()) renderAll(e); });
    }

    static void clear() {
        CROWS.clear();
        called = false;
    }

    /** For the test client: where ours is, or null. */
    public static Vec3 mine() {
        Crow c = Minecraft.getInstance().player == null ? null : CROWS.get(Minecraft.getInstance().player.getId());
        return c == null ? null : c.pos;
    }

    public static int count() { return CROWS.size(); }

    public static boolean sitting() {
        Crow c = Minecraft.getInstance().player == null ? null : CROWS.get(Minecraft.getInstance().player.getId());
        return c != null && c.mode != Mode.FLY;
    }

    private static void tickAll() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            CROWS.clear();
        }
        if (mc.level == null || mc.player == null) return;
        int now = ClientState.tick;
        for (AbstractClientPlayer p : mc.level.players()) {
            Net.Worn w = ClientState.WORN.get(p.getId());
            if (w == null || !w.crow() || p.isSpectator() || p.isInvisible() || p.distanceToSqr(mc.player) > 48 * 48) continue;
            Crow c = CROWS.computeIfAbsent(p.getId(), i -> new Crow());
            c.seen = now;
            c.tick(p, p == mc.player, mc);
        }
        CROWS.values().removeIf(c -> now - c.seen > 2 || now < c.seen);
    }

    // ---------------------------------------------------------------- one crow, one tick
    private void tick(AbstractClientPlayer p, boolean mine, Minecraft mc) {
        ClientLevel l = mc.level;
        if (pos == null || pos.distanceToSqr(p.position()) > 60 * 60) {                       // out of the sky, from behind
            Vec3 b = Vec3.directionFromRotation(0, p.getYRot()).scale(-9);
            pos = was = p.position().add(b.x, 9, b.z);
            vel = Vec3.ZERO;
            mode = Mode.FLY;
        }
        was = pos; yawWas = yaw; rollWas = roll; pitchWas = pitch; beatWas = beat; openWas = open; turnWas = turn;
        Vec3 step = p.position().subtract(p.xo, p.yo, p.zo);
        double pace = step.horizontalDistance();
        moving = pace > .03 || !p.onGround() ? Math.min(20, moving + 1) : Math.max(0, moving - 3);
        still = moving == 0 ? still + 1 : 0;
        boolean first = mine && mc.options.getCameraType().isFirstPerson(), fight = mine ? ClientState.foe != null && ClientState.foe.isAlive() : p.swinging, come = mine && called;
        boolean landing = false;
        if (mode == Mode.FLY) {
            if (!come && !fight && still > 45) landing = land(p, first, l);
        } else if (come || fight || moving > 6 || mode == Mode.SHOULDER && first || mode == Mode.GROUND && !first && still > 60 && !p.isCrouching() || mode == Mode.GROUND && (pos.distanceToSqr(p.position()) > 49 || !solid(l, spot))) takeOff(l);
        switch (mode) {
            case FLY -> { if (landing) bearing(vel, l); else fly(p, mine, fight, come, step, l); }
            case SHOULDER -> {
                pos = shoulder(p, p.yBodyRot);
                was = shoulder(p, p.yBodyRotO).subtract(step);
                yaw = p.yBodyRot;
                yawWas = p.yBodyRotO;
                roll = pitch = 0;
                idle(l);
            }
            case GROUND -> {
                pos = spot;
                vel = Vec3.ZERO;
                roll = pitch = 0;
                idle(l);
                if (R.nextInt(160) == 0) yaw += R.nextInt(120) - 60;
            }
        }
        if (speak > 0) speak--;
        open = Mth.lerp(.55f, open, speak > 0 && speak % 7 > 2 ? 1 : 0);
        turn = Mth.lerp(.45f, turn, turnTo);
    }

    private void fly(AbstractClientPlayer p, boolean mine, boolean fight, boolean come, Vec3 step, ClientLevel l) {
        Vec3 eye = p.getEyePosition(), f = Vec3.directionFromRotation(0, p.getYRot()), s = new Vec3(-f.z, 0, f.x);
        double time = (ClientState.tick + p.getId() * 37) * .05;
        Vec3 want;
        SlayerData d = ClientState.data;
        if (come) want = eye.add(f.scale(1.75)).add(s.scale(-.62)).add(0, .46 + Math.sin(time * 1.6) * .05, 0);
        else if (fight) want = p.position().add(Math.cos(time * 1.3) * 4.2, 5.4, Math.sin(time * 1.3) * 4.2);                  // well above it
        else if (mine && d.mission != null && d.missionStep == 0) {                                                             // it shows the way
            Vec3 to = new Vec3(d.missionAt.getX() + .5 - p.getX(), 0, d.missionAt.getZ() + .5 - p.getZ()).normalize();
            want = eye.add(to.scale(4.2)).add(0, .75 + Math.sin(time) * .25, 0);
        } else want = eye.add(f.scale(2.7)).add(s.scale(-1.75 + Math.sin(time * .7) * .5)).add(0, .55 + Math.sin(time) * .22, 0);
        // never through a wall: it keeps to the near side
        HitResult hit = l.clip(new ClipContext(eye, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.MISS) want = hit.getLocation().add(eye.subtract(hit.getLocation()).normalize().scale(.45));
        Vec3 gap = want.subtract(pos);
        double far = gap.length(), top = Math.max(.42, step.length() * 1.5 + .25) + Math.max(0, far - 5) * .12;
        Vec3 ask = gap.scale(.22);
        if (ask.length() > top) ask = ask.normalize().scale(top);
        vel = vel.lerp(ask.add(step.scale(far < 6 ? .55 : .2)), .24);
        pos = pos.add(vel);
        bearing(come ? eye.subtract(pos) : vel.horizontalDistance() > .09 ? vel : f, l);
        if (R.nextInt(1300) == 0) caw(l, .35f);
    }

    /** How it holds itself for the way it is going. */
    private void bearing(Vec3 heading, ClientLevel l) {
        float to = (float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90, by = Mth.clamp(Mth.wrapDegrees(to - yaw) * .24f, -15, 15);
        yaw += by;
        roll = Mth.lerp(.25f, roll, Mth.clamp(-by * 4.2f, -48, 48));
        pitch = Mth.lerp(.2f, pitch, Mth.clamp((float) (-vel.y * 95), -42, 38));
        // hard strokes when it climbs or hangs in the air; long glides when it is going well or falling
        float work = (float) Mth.clamp(.62 + vel.y * 2.6 - Math.max(0, vel.horizontalDistance() - .28) * 1.1, .10, 1.05);
        float before = beat;
        beat += work;
        turnTo = 0;
        if (work > .3f && (int) (before / Mth.TWO_PI) != (int) (beat / Mth.TWO_PI) && R.nextInt(3) == 0) sound(l, Reg.CROW_WINGS.get(), .10f, 1);
    }

    /** True while it is coming down to a place it has chosen. */
    private boolean land(AbstractClientPlayer p, boolean first, ClientLevel l) {
        if (!first && !p.isCrouching() && !p.isPassenger() && !p.isFallFlying() && !p.isVisuallySwimming()) {
            Vec3 s = shoulder(p, p.yBodyRot);
            if (pos.distanceToSqr(s) < .16) {
                mode = Mode.SHOULDER;
                settle(l);
            } else glideTo(s);
            return true;
        }
        if (spot == null || spot.distanceToSqr(p.position()) > 20 || still % 60 == 46) {      // somewhere in view, on something solid
            spot = null;
            for (int i = 0; i < 5 && spot == null; i++) {
                double a = Math.toRadians(p.getYRot() - 34 + i * 17 * (i % 2 == 0 ? 1 : -1)), r = 2.5 + (i % 3) * .35;
                spot = perch(l, p.getX() - Math.sin(a) * r, p.getY(), p.getZ() + Math.cos(a) * r, p.getEyePosition());
            }
            if (spot == null) return false;
        }
        if (pos.distanceToSqr(spot) < .12) {
            mode = Mode.GROUND;
            settle(l);
        } else glideTo(spot);
        return true;
    }

    /** The last stretch before landing: it overrides where it was flying to. */
    private void glideTo(Vec3 to) {
        Vec3 gap = to.subtract(pos);
        double n = gap.length();
        vel = vel.lerp(gap.scale(Math.min(1, .30 / Math.max(.001, n))).add(0, n > 1 ? .04 : 0, 0), .5);
        pos = pos.add(vel.scale(.8));
    }

    private void settle(ClientLevel l) {
        sound(l, Reg.CROW_WINGS.get(), .16f, .85f);
        look = 20;
        vel = Vec3.ZERO;
    }

    private void takeOff(ClientLevel l) {
        mode = Mode.FLY;
        spot = null;
        still = 0;
        vel = new Vec3(0, .22, 0);
        sound(l, Reg.CROW_WINGS.get(), .22f, 1.05f);
    }

    /** It looks at one thing, then another. */
    private void idle(ClientLevel l) {
        if (--look <= 0) {
            look = 14 + R.nextInt(46);
            turnTo = (R.nextFloat() * 2 - 1) * 1.1f;
        }
        if (R.nextInt(900) == 0) caw(l, .4f);
    }

    static void speak(float volume) {
        Minecraft mc = Minecraft.getInstance();
        Crow c = mc.player == null ? null : CROWS.get(mc.player.getId());
        if (c != null) c.caw(mc.level, volume);
    }

    private void caw(ClientLevel l, float volume) {
        speak = 20;
        sound(l, Reg.CROW_CAW.get(), volume, .95f + R.nextFloat() * .12f);
    }

    private void sound(ClientLevel l, net.minecraft.sounds.SoundEvent s, float volume, float tone) { l.playLocalSound(pos.x, pos.y, pos.z, s, SoundSource.NEUTRAL, volume, tone, false); }

    private static Vec3 shoulder(AbstractClientPlayer p, float body) {
        double a = Math.toRadians(body);
        return p.position().add(-Math.cos(a) * .36 + Math.sin(a) * .02, 1.50, -Math.sin(a) * .36 - Math.cos(a) * .02);
    }

    private static boolean solid(ClientLevel l, Vec3 s) {
        BlockPos b = BlockPos.containing(s.x, s.y - .06, s.z);
        return !l.getBlockState(b).getCollisionShape(l, b).isEmpty();
    }

    private static Vec3 perch(ClientLevel l, double x, double y, double z, Vec3 eye) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 1; k >= -2; k--) {
            p.set(x, Math.floor(y) + k, z);
            VoxelShape s = l.getBlockState(p).getCollisionShape(l, p);
            if (s.isEmpty()) continue;
            Vec3 at = new Vec3(x, p.getY() + s.max(net.minecraft.core.Direction.Axis.Y), z);
            BlockPos over = BlockPos.containing(at.add(0, .1, 0));
            if (!l.getBlockState(over).getCollisionShape(l, over).isEmpty() || !l.getFluidState(over).isEmpty()) return null;
            return l.clip(new ClipContext(eye, at.add(0, .3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS ? at : null;
        }
        return null;
    }

    // ---------------------------------------------------------------- drawing
    private static void renderAll(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != world) return;
        Vec3 cam = e.getCamera().getPosition();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(Parts.GRAIN);
        VertexConsumer vc = buf.getBuffer(type);
        PoseStack ps = new PoseStack();
        for (Map.Entry<Integer, Crow> c : CROWS.entrySet()) {
            Crow k = c.getValue();
            if (k.pos == null) continue;
            Vec3 at = k.was.lerp(k.pos, pt), to = at.subtract(cam);
            if (to.lengthSqr() < .2 || !e.getFrustum().isVisible(new net.minecraft.world.phys.AABB(at, at).inflate(.7))) continue;
            boolean mine = mc.player != null && c.getKey() == mc.player.getId();
            king = ClientState.WORN.get((int) c.getKey()) instanceof com.messickmedia.slayercraft.core.Net.Worn w && w.demon();
            ps.pushPose();
            ps.translate(to.x, to.y, to.z);
            k.draw(ps, vc, LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + .2, at.z)), pt, mine && letter());
            ps.popPose();
        }
        buf.endBatch(type);
    }

    /** It has something for us that we have not taken yet. */
    static boolean letter() {
        SlayerData d = ClientState.data;
        if (d.demon()) return d.mission == null && (d.fit(d.nextMoon()) && d.standing() != com.messickmedia.slayercraft.data.Blood.UPPER_ONE || d.blood < 12);
        return d.mission == null && (d.mastered() && d.moons != (1 << com.messickmedia.slayercraft.entity.DemonKind.moons().length) - 1 || d.breathes() && d.hunts == 0);
    }

    private void draw(PoseStack ps, VertexConsumer vc, int light, float pt, boolean letter) {
        boolean fly = mode == Mode.FLY;
        float ph = Mth.lerp(pt, beatWas, beat), f = Mth.sin(ph), g = Mth.sin(ph - 1), glide = fly ? Mth.clamp((.45f - (beat - beatWas)) * 3, 0, 1) : 0, t = ClientState.tick + pt;
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, yawWas, yaw)));
        ps.scale(1.35f, 1.35f, 1.35f);
        ps.translate(0, fly ? -f * .03f * (1 - glide) : .118f, 0);
        if (fly) {
            ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(pt, pitchWas, pitch) - 6));
            ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, rollWas, roll)));
        } else ps.mulPose(Axis.XP.rotationDegrees(17));
        part(ps, vc, "Body", light);
        ps.pushPose();
        ps.translate(0, .085f, -.165f);
        ps.mulPose(Axis.YP.rotation(Mth.lerp(pt, turnWas, turn)));
        ps.mulPose(Axis.XP.rotation((fly ? .10f + Mth.lerp(pt, pitchWas, pitch) * .008f : -.30f + .05f * Mth.sin(t * .1f)) + .25f * Mth.lerp(pt, openWas, open)));
        part(ps, vc, "Head", light);
        ps.translate(0, -.004f, -.050f);
        ps.mulPose(Axis.XP.rotation(-.5f * Mth.lerp(pt, openWas, open)));
        part(ps, vc, "Jaw", light);
        ps.popPose();
        ps.pushPose();
        ps.translate(0, .018f, .13f);
        ps.mulPose(Axis.XP.rotation(fly ? .10f - .02f * Mth.lerp(pt, pitchWas, pitch) * .5f : -.05f + (speak > 0 ? .2f * open : 0)));
        part(ps, vc, "Tail", light);
        ps.popPose();
        for (int s = 1; s >= -1; s -= 2) {
            ps.pushPose();
            if (fly) {
                ps.translate(s * .055f, .035f, -.02f);
                if (s < 0) ps.mulPose(Axis.YP.rotationDegrees(180));                     // the other side is the same wing turned about, its feathers swung back below
                float up = Mth.lerp(glide, f * .78f + .12f, .10f + .03f * Mth.sin(t * .2f));
                ps.mulPose(Axis.ZP.rotation(up));
                if (s < 0) ps.scale(1, 1, -1);
                part(ps, vc, "Inner", light);
                ps.translate(.17f, 0, 0);
                ps.mulPose(Axis.ZP.rotation(Mth.lerp(glide, g * .58f - .10f, .04f)));
                ps.mulPose(Axis.YP.rotation(Mth.lerp(glide, -.12f - .22f * Math.max(0, -g), -.10f)));
                part(ps, vc, "Outer", light);
            } else {
                ps.translate(s * .066f, .012f, 0);
                part(ps, vc, "Folded", light);
            }
            ps.popPose();
            ps.pushPose();
            ps.translate(s * .030f, -.055f, .03f);
            ps.mulPose(Axis.XP.rotation(fly ? 1.25f : -.30f));
            part(ps, vc, "Leg", light);
            if (s > 0 && letter) part(ps, vc, "Letter", light);
            ps.popPose();
        }
    }

    /** The one being drawn belongs to a demon: it is the king's, and has his eyes. */
    private static boolean king;

    private static void part(PoseStack ps, VertexConsumer vc, String joint, int light) { Parts.drawPart(king ? "crow_king" : "crow", joint, ps.last(), vc, light); }

    private Crow() {}
}
