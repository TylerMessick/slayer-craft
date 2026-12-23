package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Parts;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;

/**
 * Everything drawn in the world: small cubes (drops, foam, sparks, ash), rings that hug the ground, travelling waves and cut lines.
 * All of it goes through two draw calls. Cubes live in fixed arrays of 600; the oldest gives way to the newest.
 */
public final class WaterFx {
    public static final RenderType WATER = RenderType.entityTranslucentEmissive(SlayerCraft.id("textures/fx/water.png"), false);
    private static final RenderType WATER_DARK = Dusk.type("water");
    static final RenderType GRAIN = RenderType.entityTranslucentEmissive(Parts.GRAIN, false);
    private static final RandomSource R = RandomSource.create();
    /** Effect clock in ticks. */
    static double time;

    // ---------------------------------------------------------------- cubes
    static final int MAX = 600;
    private static final int F = 12;       // x y z  vx vy vz  size stretch  gravity  life max  drag
    private static final float[] C = new float[MAX * F];
    private static final double[] BASE = new double[3];
    private static final int[] RGB = new int[MAX];
    private static final boolean[] GLOW = new boolean[MAX];
    private static int next, alive;

    static final int[] BLUES = {0x12407F, 0x1E68CE, 0x5CB2F0, 0xB2E0FA, 0xF6FCFF}, SPARKS = {0xFFF6D8, 0xFFD070, 0xFF9A3C, 0xCFE9FF}, ASH = {0x3A3440, 0x55495A, 0x241F2A, 0x7A5B52},
            EMBERS = {0xFFB04A, 0xE2562C, 0x8A2A22}, SHARDS = {0xB3243E, 0x6E1530, 0xE86A6A, 0x3B1A2E};

    static void cube(double x, double y, double z, double vx, double vy, double vz, float size, float stretch, float gravity, int life, int rgb, boolean glow) {
        if (alive == 0) { BASE[0] = x; BASE[1] = y; BASE[2] = z; }                       // floats stay small far from the origin
        int i = next * F;
        C[i] = (float) (x - BASE[0]); C[i + 1] = (float) (y - BASE[1]); C[i + 2] = (float) (z - BASE[2]);
        C[i + 3] = (float) vx; C[i + 4] = (float) vy; C[i + 5] = (float) vz;
        C[i + 6] = size; C[i + 7] = stretch; C[i + 8] = gravity; C[i + 9] = life; C[i + 10] = life; C[i + 11] = 0.94f;
        RGB[next] = Dusk.tint(rgb);
        GLOW[next] = glow;
        next = (next + 1) % MAX;
        alive = Math.max(alive, 1);
    }

    static double g(double s) { return R.nextGaussian() * s; }

    static int pick(int[] p) { return p[R.nextInt(p.length)]; }

    static void drop(double x, double y, double z, double vx, double vy, double vz, boolean foam) {
        cube(x + g(.04), y + g(.04), z + g(.04), vx + g(.03), vy + g(.03), vz + g(.03), 0.035f + R.nextFloat() * 0.055f, 1, 0.022f, 12 + R.nextInt(12), foam ? BLUES[3 + R.nextInt(2)] : BLUES[1 + R.nextInt(2)], false);
    }

    static void burst(Vec3 at, int n, double speed, int[] colors, float size, float gravity, int life, boolean glow) {
        for (int i = 0; i < n; i++) cube(at.x + g(.12), at.y + g(.12), at.z + g(.12), g(speed), Math.abs(g(speed)) + speed * .3, g(speed), size * (.6f + R.nextFloat() * .8f), 1, gravity, life / 2 + R.nextInt(life), pick(colors), glow);
    }

    // ---------------------------------------------------------------- rings on the ground
    private record Ring(double x, double z, float[] y, float from, float to, float height, int start, int life, int rgb, boolean foam, int dark) {}

    private static final ArrayList<Ring> RINGS = new ArrayList<>();

    static void ring(double x, double y, double z, float from, float to, float height, int life, int rgb, boolean foam) {
        int n = 28;
        float[] h = new float[n];
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, r = (from + to) * .6;
            h[i] = ground(x + Math.cos(a) * r, y, z + Math.sin(a) * r);
        }
        RINGS.add(new Ring(x, z, h, from, to, height, (int) time, life, Dusk.tint(rgb), foam, Dusk.making));
    }

    /** Height of the floor near y, looking a little up and down; y itself when there is none. */
    static float ground(double x, double y, double z) {
        ClientLevel l = Minecraft.getInstance().level;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 1; k >= -3; k--) {
            p.set(x, Math.floor(y + .1) + k, z);
            VoxelShape s = l.getBlockState(p).getCollisionShape(l, p);
            if (!s.isEmpty()) return (float) (p.getY() + s.max(net.minecraft.core.Direction.Axis.Y));
        }
        return (float) y;
    }

    // ---------------------------------------------------------------- waves (Fourth Form)
    private static final class Wave {
        double x, y, z;
        float dx, dz, speed, half, height;
        int start, life;
        final int dark = Dusk.making;
    }

    private static final ArrayList<Wave> WAVES = new ArrayList<>();
    /** Profile of a breaking wave: forward, up, and v on the water texture (foam at the lip). */
    private static final float[][] CURL = {{-1.35f, .02f, .06f}, {-.80f, .34f, .30f}, {-.35f, .72f, .52f}, {.02f, .96f, .70f}, {.34f, 1.0f, .82f}, {.52f, .84f, .92f}, {.44f, .66f, .985f}};
    private static final float[][] FACE = {{.44f, .66f, .985f}, {.22f, .62f, .60f}, {.10f, .34f, .42f}, {.16f, .02f, .10f}};

    static void wave(LivingEntity e, float half, float height, float speed, int life) {
        Vec3 f = Vec3.directionFromRotation(0, e.getYRot());
        Wave w = new Wave();
        w.x = e.getX() + f.x * 0.9; w.y = e.getY(); w.z = e.getZ() + f.z * 0.9;
        w.dx = (float) f.x; w.dz = (float) f.z; w.half = half; w.height = height; w.speed = speed; w.start = (int) time; w.life = life;
        WAVES.add(w);
    }

    // ---------------------------------------------------------------- cut lines and flashes
    private record Line(Vec3 a, Vec3 b, float width, int start, int life, int rgb) {}

    private static final ArrayList<Line> LINES = new ArrayList<>();

    static void line(Vec3 at, Vec3 dir, float half, float width, int life, int rgb) { LINES.add(new Line(at.subtract(dir.scale(half)), at.add(dir.scale(half)), width, (int) time, life, Dusk.tint(rgb))); }

    // ---------------------------------------------------------------- what each form adds around the blade
    static void begin(LivingEntity e, Form f) {
        if (f.style == Style.MIST) {
            MistFx.begin(e, f);
            return;
        }
        if (f.style == Style.FLAME) {
            FlameFx.begin(e, f);
            return;
        }
        if (f.style == Style.SERPENT) {
            SerpentFx.begin(e, f);
            return;
        }
        if (f.style == Style.INSECT) {
            InsectFx.begin(e, f);
            return;
        }
        if (f.style == Style.THUNDER) {
            ThunderFx.begin(e, f);
            return;
        }
        // a breath drawn in: mist at the mouth
        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(.45)).subtract(0, .12, 0);
        for (int i = 0; i < 7; i++) cube(m.x + g(.05), m.y + g(.03), m.z + g(.05), e.getLookAngle().x * .05 + g(.012), .008 + g(.006), e.getLookAngle().z * .05 + g(.012), .035f + R.nextFloat() * .03f, 1, -.0006f, 18 + R.nextInt(10), BLUES[4], false);
    }

    static void beat(LivingEntity e, Form f, int t) {
        boolean me = e == Minecraft.getInstance().player;
        switch (f) {
            default -> { if (f.style == Style.MIST) MistFx.beat(e, f, t); else FlameFx.beat(e, f, t); }
            case SURFACE_SLASH -> {
                if (t == 6) {
                    ring(e.getX(), e.getY(), e.getZ(), .5f, 4.4f, .10f, 13, BLUES[2], true);
                    if (me) ClientState.shake(.22f);
                }
                if (t == 8) ring(e.getX(), e.getY(), e.getZ(), .3f, 3.2f, .06f, 14, BLUES[3], false);
            }
            case WATER_WHEEL -> {
                if (t == 6) burst(e.position(), 14, .16, BLUES, .07f, .02f, 16, false);
                if (t == 16) {
                    Vec3 a = e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(1.1));
                    ring(a.x, a.y, a.z, .3f, 3.4f, .20f, 14, BLUES[2], true);
                    burst(a, 30, .22, BLUES, .085f, .026f, 20, false);
                    if (me) ClientState.shake(.42f);
                }
            }
            case FLOWING_DANCE -> {
                if (t > 3 && t < 34 && t % 5 == 0) ring(e.getX(), e.getY(), e.getZ(), .2f, 1.7f, .05f, 12, BLUES[2], false);
                if (t == 32 && me) ClientState.shake(.25f);
            }
            case STRIKING_TIDE -> {
                if (t == 6 || t == 13) { wave(e, 1.5f, 1.15f, .42f, 10); if (me) ClientState.shake(.25f); }
                if (t == 21) {
                    wave(e, 2.5f, 2.1f, .55f, 15);
                    ring(e.getX(), e.getY(), e.getZ(), .4f, 4.2f, .16f, 14, BLUES[2], true);
                    burst(e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(1.6)), 26, .24, BLUES, .09f, .026f, 20, false);
                    if (me) ClientState.shake(.6f);
                }
            }
            case BLESSED_RAIN -> {
                if (t >= 8 && t < 44) for (int i = 0; i < 4; i++) {
                    double a = R.nextDouble() * Math.PI * 2, r = Math.sqrt(R.nextDouble()) * 4.2, x = e.getX() + Math.cos(a) * r, z = e.getZ() + Math.sin(a) * r;
                    cube(x, e.getY() + 3.4 + R.nextDouble() * .8, z, 0, -.34, 0, .022f, 7, 0f, 10, BLUES[3 + R.nextInt(2)], false);
                    if (R.nextInt(2) == 0) ring(x, e.getY(), z, .03f, .34f, .02f, 9, BLUES[3], false);
                }
                if (t == 15) ring(e.getX(), e.getY(), e.getZ(), .3f, 5f, .04f, 24, BLUES[3], false);
            }
        }
    }

    // ---------------------------------------------------------------- ticking
    public static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Pre e) -> { if (!Minecraft.getInstance().isPaused()) tick(); });
        bus.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) render(e); });
    }

    public static void clear() {
        java.util.Arrays.fill(C, 0);
        alive = 0;
        RINGS.clear();
        WAVES.clear();
        LINES.clear();
        DEMONS.clear();
        Heads.clear();
        Hands.clear();
        MistFx.clear();
        FlameFx.clear();
        ThunderFx.clear();
        InsectFx.clear();
        SerpentFx.clear();
        Tricks.clear();
        MoonFx.clear();
        BodyFx.clear();
        RollFx.clear();
    }

    public static int cubesAlive() { return alive; }

    private static ClientLevel world;
    /** Demons near enough to matter to effects, gathered once a tick. */
    static final ArrayList<com.messickmedia.slayercraft.entity.StrayDemon> DEMONS = new ArrayList<>();
    /** For a demon: the men who hunt him. */
    static final ArrayList<com.messickmedia.slayercraft.entity.Swordsman> CORPS = new ArrayList<>();

    private static void tick() {
        time++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {                    // another dimension or world: its ground is not the same ground
            world = mc.level;
            clear();
            Trails.clear();
            // read every effect's picture now, not in the middle of the first fight
            if (world != null) for (String t : new String[]{"water", "grain", "flame", "flame_puff", "tiger", "scorch", "mist", "mist_puff", "mist_body", "aura", "thunder", "thunder_body", "insect", "wings", "serpent", "snake"}) mc.getTextureManager().getTexture(SlayerCraft.id("textures/fx/" + t + ".png"));
        }
        DEMONS.clear();
        CORPS.clear();
        if (mc.level == null) return;
        if (mc.player != null && ClientState.data.demon() && Sense.amount() > 0) CORPS.addAll(mc.level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.Swordsman.class, mc.player.getBoundingBox().inflate(Sense.FAR, 48, Sense.FAR), s -> s.isAlive() && !s.isInvisible()));
        BodyFx.tick(mc);
        if (mc.player != null) DEMONS.addAll(mc.level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.StrayDemon.class, mc.player.getBoundingBox().inflate(Sense.amount() > 0 ? Sense.FAR : 44, Sense.amount() > 0 ? 48 : 28, Sense.amount() > 0 ? Sense.FAR : 44)));
        int n = 0;
        for (int i = 0; i < C.length; i += F) {
            if (C[i + 9] <= 0) continue;
            C[i + 9]--;
            C[i] += C[i + 3]; C[i + 1] += C[i + 4]; C[i + 2] += C[i + 5];
            C[i + 4] -= C[i + 8];
            C[i + 3] *= C[i + 11]; C[i + 4] *= .98f; C[i + 5] *= C[i + 11];
            n++;
        }
        alive = n;
        int now = (int) time;
        RINGS.removeIf(r -> now - r.start > r.life);
        LINES.removeIf(l -> now - l.start > l.life);
        for (int i = WAVES.size() - 1; i >= 0; i--) {
            Wave w = WAVES.get(i);
            int age = now - w.start;
            if (age > w.life) { WAVES.remove(i); continue; }
            float v = w.speed * (1 - .6f * age / w.life);
            w.x += w.dx * v; w.z += w.dz * v;
            w.y = Mth.lerp(.5, w.y, ground(w.x, w.y, w.z));
            Dusk.making = w.dark;
            for (int k = 0; k < 3; k++) {
                float s = (R.nextFloat() * 2 - 1) * w.half;
                drop(w.x - w.dz * s + w.dx * .5, w.y + w.height * .85, w.z + w.dx * s + w.dz * .5, w.dx * .16, .07, w.dz * .16, true);
            }
        }
        Dusk.making = -1;
        Heads.tick();
        Hands.tick();
        MistFx.tick();
        FlameFx.tick();
        ThunderFx.tick();
        InsectFx.tick();
        Tricks.tick();
        MoonFx.tick();
        BodyFx.turning();
        RollFx.tick();
        // the longer the fight, the hotter the breath: it shows
        float flow = ClientState.data.flow;
        if (mc.player != null && flow > .3f && time % (int) (30 - flow * 12) < 5 && !mc.player.isInvisible()) {
            Vec3 look = mc.player.getLookAngle(), m = mc.player.getEyePosition().add(look.scale(.42)).subtract(0, .14, 0);
            cube(m.x + g(.03), m.y + g(.02), m.z + g(.03), look.x * .06 + g(.008), .012, look.z * .06 + g(.008), .035f + flow * .03f, 1, -.0008f, 14 + R.nextInt(8), 0xE9F2F6, false);
        }
    }

    // ---------------------------------------------------------------- drawing
    /** Water thins out right in front of the eye, so no form ever covers the view. */
    static float clear(float x, float y, float z) { return Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1.2f) / 1.5f, 0, 1); }

    static void vertex(VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a, float u, float v) {
        vc.addVertex(x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    private static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || l != world) return;
        boolean slayer = ClientState.data.slayer() && !DEMONS.isEmpty(), wet = !WAVES.isEmpty() || Trails.any(Style.WATER), solid = alive > 0 || !RINGS.isEmpty() || !LINES.isEmpty();
        if (!slayer && !wet && !solid && !Heads.any() && !Hands.any() && !MistFx.any() && !Trails.any(Style.MIST) && !FlameFx.any() && !Trails.any(Style.FLAME) && !ThunderFx.any() && !Trails.any(Style.THUNDER) && !InsectFx.any() && !Trails.any(Style.INSECT) && !Tricks.any() && !MoonFx.any() && !SerpentFx.any() && !Trails.any(Style.SERPENT) && !Ghosts.any()) return;       // most of the time
        long began = PROBE ? System.nanoTime() : 0;
        SIGHT = e.getFrustum();
        Vec3 cam = e.getCamera().getPosition();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        // water glows a little in the dark but never outshines the scene
        BlockPos at = BlockPos.containing(cam);
        float sky = l.getBrightness(LightLayer.SKY, at) / 15f * l.getSkyDarken(pt), bright = Mth.clamp(.62f + .38f * Math.max(sky, l.getBrightness(LightLayer.BLOCK, at) / 15f), .62f, 1f);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        if (wet) {
            both(buf, WATER, WATER_DARK, (vc, dark) -> {
                Trails.render(vc, cam, pt, bright, Style.WATER, dark);
                for (Wave w : WAVES) if (w.dark >= 0 == dark) wave(vc, w, cam, pt, bright);
            });
        }
        if (FlameFx.burnt()) {
            both(buf, FlameFx.SCORCH, FlameFx.SCORCH_DARK, (vc, dark) -> FlameFx.ground(vc, cam, pt, dark));
        }
        if (solid) {
        VertexConsumer grain = buf.getBuffer(GRAIN);
        for (Ring r : RINGS) ring(grain, r, cam, pt, bright);
        if (alive > 0) cubes(grain, cam, pt, bright);
        for (Line k : LINES) line(grain, k, cam, pt);
        buf.endBatch(GRAIN);
        }
        if (FlameFx.any() || Trails.any(Style.FLAME)) {
            both(buf, FlameFx.HIDES, FlameFx.HIDES_DARK, (vc, dark) -> FlameFx.tigers(vc, cam, pt, dark));
            both(buf, FlameFx.BODY, FlameFx.BODY_DARK, (vc, dark) -> {
                FlameFx.bodies(vc, cam, pt, dark);
                Trails.render(vc, cam, pt, 1, Style.FLAME, dark);
            });
            both(buf, FlameFx.PUFF, FlameFx.PUFF_DARK, (vc, dark) -> FlameFx.loose(vc, cam, e.getCamera().rotation(), pt, dark));
        }
        Heads.render(buf, cam, pt, l);
        if (Hands.any()) {
            Hands.cracks(buf.getBuffer(GRAIN), cam, pt);
            buf.endBatch(GRAIN);
            Hands.render(buf, cam, pt, l);
        }
        // mist over everything on the ground, then its cuts, then what a slayer senses through it
        Ghosts.render(buf, cam, pt, bright);
        if (MistFx.any() || Trails.any(Style.MIST)) {
            both(buf, MistFx.PUFF, MistFx.PUFF_DARK, (vc, dark) -> MistFx.render(vc, cam, e.getCamera().rotation(), pt, bright, dark));
            both(buf, MistFx.VEIL, MistFx.VEIL_DARK, (vc, dark) -> {
                MistFx.crescents(vc, cam, pt, bright, dark);
                Trails.render(vc, cam, pt, bright, Style.MIST, dark);
            });
        }
        if (ThunderFx.any() || Trails.any(Style.THUNDER)) {
            both(buf, ThunderFx.SHEET, ThunderFx.SHEET_DARK, (vc, dark) -> {
                ThunderFx.cuts(vc, cam, pt, dark);
                Trails.render(vc, cam, pt, 1, Style.THUNDER, dark);
            });
            ThunderFx.bolts(buf.getBuffer(GRAIN), cam, pt);
            buf.endBatch(GRAIN);
        }
        if (InsectFx.any() || Trails.any(Style.INSECT)) {
            InsectFx.legs(buf.getBuffer(GRAIN), cam, pt);
            buf.endBatch(GRAIN);
            both(buf, InsectFx.GAUZE, InsectFx.GAUZE_DARK, (vc, dark) -> Trails.render(vc, cam, pt, bright, Style.INSECT, dark));
            both(buf, InsectFx.WINGS, InsectFx.WINGS_DARK, (vc, dark) -> InsectFx.wings(vc, cam, pt, bright, dark));
        }
        if (Trails.any(Style.SERPENT)) {
            both(buf, SerpentFx.BLADE, SerpentFx.BLADE_DARK, (vc, dark) -> Trails.render(vc, cam, pt, bright, Style.SERPENT, dark));
        }
        if (MoonFx.any()) {
            MoonFx.render(buf.getBuffer(GRAIN), cam, pt, bright);
            buf.endBatch(GRAIN);
        }
        if (Tricks.any()) {
            Tricks.render(buf.getBuffer(GRAIN), cam, pt, bright);
            buf.endBatch(GRAIN);
        }
        if (SerpentFx.any()) SerpentFx.render(buf, cam, pt);
        if (slayer && !ClientState.data.demon() && Sense.amount() < 1) {
            Aura.render(buf.getBuffer(Aura.TYPE), cam, pt);
            buf.endBatch(Aura.TYPE);
        }
        if (PROBE) {
            long took = System.nanoTime() - began;
            spent += took;
            worst = Math.max(worst, took);
            frames++;
        }
    }

    interface Pass { void draw(VertexConsumer vc, boolean dark); }

    /** Everything of one kind in its plain picture; then, if anybody near breathes as a demon, what is his in the dark one. */
    static void both(MultiBufferSource.BufferSource buf, RenderType plain, RenderType dark, Pass p) {
        p.draw(buf.getBuffer(plain), false);
        buf.endBatch(plain);
        if (time - darkAt > 600) return;
        p.draw(buf.getBuffer(dark), true);
        buf.endBatch(dark);
    }

    /** When something dark was last made. */
    static double darkAt = -1000;

    // ---- measured only in the test client
    private static final boolean PROBE = Boolean.getBoolean("slayercraft.smoke");
    private static long spent, worst, frames;

    /** Milliseconds a frame spent on effects since last asked: average, worst, frames that had any. */
    public static double[] cost() {
        double[] c = {frames == 0 ? 0 : spent / 1e6 / frames, worst / 1e6, frames};
        spent = worst = frames = 0;
        return c;
    }

    private static net.minecraft.client.renderer.culling.Frustum SIGHT;

    static boolean seen(double x, double y, double z, double r, double h) { return SIGHT == null || SIGHT.isVisible(new net.minecraft.world.phys.AABB(x - r, y - 1, z - r, x + r, y + h, z + r)); }

    private static void wave(VertexConsumer vc, Wave w, Vec3 cam, float pt, float bright) {
        float t = (float) (time - w.start - 1 + pt) / w.life;
        if (t < 0 || t > 1) return;
        float rise = Mth.sin(Mth.clamp(t * 2.2f, 0, 1) * Mth.HALF_PI) * (t > .6f ? 1 - (t - .6f) / .4f * .75f : 1), a = t > .7f ? 1 - (t - .7f) / .3f : 1, v = w.speed * (1 - .6f * t);
        float ox = (float) (w.x - cam.x) - w.dx * v * (1 - pt), oy = (float) (w.y - cam.y) + .02f, oz = (float) (w.z - cam.z) - w.dz * v * (1 - pt);
        int n = 10;
        for (float[][] prof : new float[][][]{CURL, FACE})
            for (int i = 0; i < n; i++) {
                float s0 = i * 2f / n - 1, s1 = (i + 1) * 2f / n - 1;
                for (int k = 0; k < prof.length - 1; k++) {
                    float sh = bright * (prof == FACE ? .72f : .84f + .16f * k / prof.length);
                    wp(vc, w, prof[k], s0, rise, ox, oy, oz, sh, a);
                    wp(vc, w, prof[k], s1, rise, ox, oy, oz, sh, a);
                    wp(vc, w, prof[k + 1], s1, rise, ox, oy, oz, sh, a);
                    wp(vc, w, prof[k + 1], s0, rise, ox, oy, oz, sh, a);
                }
            }
    }

    private static void wp(VertexConsumer vc, Wave w, float[] p, float s, float rise, float ox, float oy, float oz, float sh, float a) {
        float edge = Mth.sqrt(Math.max(0, 1 - s * s * .86f)), h = p[1] * w.height * rise * edge, f = p[0] * (.6f + .4f * edge) * Math.min(1.4f, w.height), side = s * w.half - .0f;
        float bow = -(s * s) * w.half * .35f;
        float x = ox + w.dx * (f + bow) - w.dz * side, y = oy + h, z = oz + w.dz * (f + bow) + w.dx * side;
        vertex(vc, x, y, z, sh, sh, sh, a * clear(x, y, z), (s * w.half + (float) (time * .02)) * .42f, p[2]);
    }

    private static void ring(VertexConsumer vc, Ring r, Vec3 cam, float pt, float bright) {
        float t = (float) (time - r.start - 1 + pt) / r.life;
        if (t < 0 || t > 1) return;
        float e = 1 - (1 - t) * (1 - t), rad = Mth.lerp(e, r.from, r.to), w = (r.to - r.from) * .085f * (1 - t * .6f), h = r.height * (1 - t), a = 1 - t * t;
        int n = r.y.length;
        boolean hot = (r.rgb >> 16 & 255) > 0xE0 && (r.rgb & 255) < 0x60;           // fire has a yellow lip, water a white one
        float cr = (r.rgb >> 16 & 255) / 255f * bright, cg = (r.rgb >> 8 & 255) / 255f * bright, cb = (r.rgb & 255) / 255f * bright;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float x0 = (float) Math.cos(a0), z0 = (float) Math.sin(a0), x1 = (float) Math.cos(a1), z1 = (float) Math.sin(a1);
            float ox = (float) (r.x - cam.x), oz = (float) (r.z - cam.z), y0 = (float) (r.y[i] - cam.y) + .025f, y1 = (float) (r.y[j] - cam.y) + .025f;
            if (Math.abs(y0 - y1) > .55f) continue;                                         // broken by a step, never a wall
            float in = Math.max(0, rad - w), bump = r.foam && i % 2 != 0 ? h * .55f : h, next = r.foam && j % 2 != 0 ? h * .55f : h;
            // outer slope, then a foam lip
            quad(vc, ox + x0 * in, y0, oz + z0 * in, ox + x1 * in, y1, oz + z1 * in, ox + x1 * rad, y1 + next, oz + z1 * rad, ox + x0 * rad, y0 + bump, oz + z0 * rad, cr, cg, cb, a * .8f);
            float o = rad + w * .5f, f = r.foam ? 1 : .9f;
            quad(vc, ox + x0 * rad, y0 + bump, oz + z0 * rad, ox + x1 * rad, y1 + next, oz + z1 * rad, ox + x1 * o, y1, oz + z1 * o, ox + x0 * o, y0, oz + z0 * o, r.dark >= 0 ? cr * 1.5f : hot ? 1 : .93f * f * bright, r.dark >= 0 ? cg * 1.4f : hot ? .80f : .98f * f * bright, r.dark >= 0 ? cb * 1.4f : hot ? .38f : bright, a);
        }
    }

    static void quad(VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float r, float g, float b, float a) {
        if (Dusk.drawing >= 0) {
            int c = Dusk.shade(Dusk.drawing, (int) (Math.min(1, r) * 255) << 16 | (int) (Math.min(1, g) * 255) << 8 | (int) (Math.min(1, b) * 255));
            r = (c >> 16 & 255) / 255f;
            g = (c >> 8 & 255) / 255f;
            b = (c & 255) / 255f;
        }
        vertex(vc, ax, ay, az, r, g, b, a, 0, 0);
        vertex(vc, bx, by, bz, r, g, b, a, 1, 0);
        vertex(vc, cx, cy, cz, r, g, b, a, 1, 1);
        vertex(vc, dx, dy, dz, r, g, b, a, 0, 1);
    }

    private static void cubes(VertexConsumer vc, Vec3 cam, float pt, float bright) {
        double bx = BASE[0] - cam.x, by = BASE[1] - cam.y, bz = BASE[2] - cam.z;
        float back = 1 - pt;
        for (int n = 0; n < MAX; n++) {
            int i = n * F;
            float life = C[i + 9] - pt;
            if (life <= 0) continue;
            float k = life / C[i + 10], s = C[i + 6] * Math.min(1, k * 2.2f) * .5f, h = s * C[i + 7];
            float x = (float) (bx + C[i] - C[i + 3] * back), y = (float) (by + C[i + 1] - C[i + 4] * back), z = (float) (bz + C[i + 2] - C[i + 5] * back);
            float far = x * x + y * y + z * z;
            if (far > 48 * 48 || far < 1.7f) continue;
            int c = RGB[n];
            float m = GLOW[n] ? 1 : bright, r = (c >> 16 & 255) / 255f * m, g = (c >> 8 & 255) / 255f * m, b = (c & 255) / 255f * m;
            box(vc, x, y, z, s, h, r, g, b, Math.min(1, k * 3));
        }
    }

    /** Six faces with fixed shading, so cubes read as solid. */
    static void box(VertexConsumer vc, float x, float y, float z, float s, float h, float r, float g, float b, float a) {
        float x0 = x - s, x1 = x + s, y0 = y - h, y1 = y + h, z0 = z - s, z1 = z + s;
        quad(vc, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a);
        quad(vc, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r * .55f, g * .55f, b * .6f, a);
        quad(vc, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r * .8f, g * .8f, b * .84f, a);
        quad(vc, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, r * .8f, g * .8f, b * .84f, a);
        quad(vc, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, r * .68f, g * .68f, b * .74f, a);
        quad(vc, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r * .68f, g * .68f, b * .74f, a);
    }

    /** A thin diamond of light, always turned to the eye. */
    private static void line(VertexConsumer vc, Line k, Vec3 cam, float pt) {
        float t = (float) (time - k.start - 1 + pt) / k.life;
        if (t < 0 || t > 1) return;
        Vec3 a = k.a.subtract(cam), b = k.b.subtract(cam), m = a.add(b).scale(.5), side = b.subtract(a).cross(m).normalize().scale(k.width * (1 - t) * (1 - t));
        float r = (k.rgb >> 16 & 255) / 255f, g = (k.rgb >> 8 & 255) / 255f, c = (k.rgb & 255) / 255f, al = 1 - t * .4f;
        quad(vc, (float) a.x, (float) a.y, (float) a.z, (float) (m.x + side.x), (float) (m.y + side.y), (float) (m.z + side.z), (float) b.x, (float) b.y, (float) b.z, (float) (m.x - side.x), (float) (m.y - side.y), (float) (m.z - side.z), r, g, c, al);
    }

    private WaterFx() {}
}
