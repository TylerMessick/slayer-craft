package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.FirstPerson;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayList;

/**
 * Water that follows the real blade. While a form plays, the katana's position is read off the animated skeleton four times a tick
 * (whatever the frame rate) into a ring of samples; the renderer sweeps a lens-shaped body of water through them.
 */
public final class Trails {
    private static final int PER_TICK = 4, CAP = 256, STRIDE = 7;
    private static final ArrayList<Trail> LIVE = new ArrayList<>();
    private static final Vec3 GUARD = new Vec3(0, 0, -0.28), TIP = new Vec3(0, 0.10, -1.30);

    private static final class Trail {
        final LivingEntity owner;
        final Form form;
        final int from, to, step;
        final float life, wide, thick;
        /** How far the cut sinks as it ages; mist climbs instead. */
        final double rise;
        /** ax ay az bx by bz time */
        final double[] s = new double[CAP * STRIDE];
        int head, count, age;
        /** Drawn round the player's own first-person view. */
        boolean mine;
        final int dark;

        Trail(LivingEntity owner, Form form, int step) {
            this.step = step;
            dark = Dusk.of(owner, form.style);
            if (dark >= 0) WaterFx.darkAt = WaterFx.time;
            this.owner = owner;
            this.form = form;
            int[] w = switch (form) {
                case SURFACE_SLASH -> new int[]{4, 11};
                case WATER_WHEEL -> new int[]{5, 17};
                case FLOWING_DANCE -> new int[]{3, 35};
                case STRIKING_TIDE -> new int[]{4, 23};
                case BLESSED_RAIN -> new int[]{11, 21};
                case LOW_CLOUDS -> new int[]{4, 10};
                case EIGHT_LAYERS -> new int[]{3, 24};
                case SCATTERING_SPLASH -> new int[]{4, 19};
                case SHIFTING_FLOW -> new int[]{4, 13};
                case SEA_OF_CLOUDS -> new int[]{4, 33};
                case LUNAR_MIST -> new int[]{7, 23};
                case OBSCURING_CLOUDS -> new int[]{12, 41};
                case UNKNOWING_FIRE -> new int[]{6, 12};
                case RISING_SUN -> new int[]{6, 12};
                case BLAZING_UNIVERSE -> new int[]{9, 15};
                case BLOOMING_FLAME -> new int[]{5, 29};
                case FLAME_TIGER -> new int[]{9, 29};
                case RENGOKU -> new int[]{19, 32};
                case THUNDERCLAP -> step > 0 ? new int[]{3, 8} : new int[]{9, 14};
                case RICE_SPIRIT -> new int[]{7, 16};
                case THUNDER_SWARM -> new int[]{4, 33};
                case DISTANT_THUNDER -> new int[]{10, 14};
                case HEAT_LIGHTNING -> new int[]{7, 12};
                case CAPRICE -> new int[]{10, 21};
                case TRUE_FLUTTER -> new int[]{6, 11};
                case COMPOUND_EYE -> new int[]{7, 18};
                case ZIGZAG -> new int[]{4, 31};
                case RUMBLE_AND_FLASH -> new int[]{15, 36};
                case WINDING_SLASH -> new int[]{4, 17};
                case VENOM_FANGS -> new int[]{8, 14};
                case COIL_CHOKE -> new int[]{5, 33};
                case TWIN_HEADED -> new int[]{8, 18};
                case SLITHERING -> new int[]{4, 43};
                default -> new int[]{0, -1};                      // a demon art has no blade in it
            };
            from = w[0];
            to = w[1];
            life = form.style == Style.THUNDER ? 6 : form.style == Style.INSECT ? 5 : form.style == Style.SERPENT ? 7 : switch (form) { case FLOWING_DANCE -> 15; case BLESSED_RAIN -> 16; case STRIKING_TIDE -> 9; case EIGHT_LAYERS -> 8; case SEA_OF_CLOUDS -> 15; case OBSCURING_CLOUDS, SCATTERING_SPLASH, RENGOKU -> 14; case FLAME_TIGER -> 9; case BLOOMING_FLAME -> 13; default -> 11; };
            rise = form.style == Style.SERPENT || form.style == Style.THUNDER || form.style == Style.INSECT ? 0 : form.style == Style.MIST ? -0.10 : form.style == Style.FLAME ? -0.40 : 0.28;
            wide = form.style == Style.SERPENT ? 1.3f : form.style == Style.INSECT ? 1.06f : form.style == Style.THUNDER ? 1.22f : form.style == Style.FLAME ? form == Form.FLAME_TIGER ? 1.5f : form == Form.RENGOKU ? 1.95f : 1.7f : form == Form.STRIKING_TIDE || form == Form.OBSCURING_CLOUDS ? 1.65f : form == Form.EIGHT_LAYERS ? 1.25f : form == Form.BLESSED_RAIN ? 1.2f : 1.42f;
            thick = form.style == Style.SERPENT ? 0.045f : form.style == Style.INSECT ? 0.025f : form.style == Style.THUNDER ? 0.05f : form == Form.BLESSED_RAIN ? 0.05f : form == Form.STRIKING_TIDE ? 0.17f : 0.11f;
        }

        int at(int i) { return Math.floorMod(head - count + i, CAP) * STRIDE; }
    }

    public static void start(LivingEntity e, Form f, int step) {
        Trail t = new Trail(e, f, step);
        LIVE.add(t);
        if (step > 0) return;
        Dusk.in(t.dark, () -> WaterFx.begin(e, f));
    }

    public static void clear() { LIVE.clear(); }

    /** A form of his is still being drawn. */
    static boolean busy(LivingEntity e) {
        for (Trail t : LIVE) if (t.owner == e && t.age <= t.to + 2) return true;
        return false;
    }

    static boolean any(Style s) {
        for (Trail t : LIVE) if (t.form.style == s) return true;
        return false;
    }

    /** After entities have moved: record where the blade was during the tick that just ended. */
    public static void tick() {
        SerpentFx.tick();
        if (Minecraft.getInstance().level == null) {
            LIVE.clear();
            return;
        }
        double now = WaterFx.time;
        for (int n = LIVE.size() - 1; n >= 0; n--) {
            Trail t = LIVE.get(n);
            t.age++;
            Dusk.making = t.dark;
            if (t.form.style == Style.THUNDER) ThunderFx.beat(t.owner, t.form, t.age, t.step);
            else if (t.form.style == Style.INSECT) InsectFx.beat(t.owner, t.form, t.age);
            else if (t.form.style == Style.SERPENT) SerpentFx.beat(t.owner, t.form, t.age);
            else WaterFx.beat(t.owner, t.form, t.age);
            if (t.age >= t.from && t.age <= t.to && t.owner.isAlive()) sample(t, now);
            if (t.age > Math.max(t.to, t.form.style.art() ? t.form.length : 0) + t.life + 2 || t.owner.isRemoved()) LIVE.remove(n);
        }
        Dusk.making = -1;
    }

    private static final Vec3[] SEEN = new Vec3[2];

    private static void put(Trail t, double ax, double ay, double az, double bx, double by, double bz, double when) {
        int i = t.head * STRIDE;
        t.s[i] = ax; t.s[i + 1] = ay; t.s[i + 2] = az;
        t.s[i + 3] = bx; t.s[i + 4] = by; t.s[i + 5] = bz;
        t.s[i + 6] = when;
        t.head = (t.head + 1) % CAP;
        t.count = Math.min(CAP, t.count + 1);
    }

    /** Guard and tip of the katana in his hand at this part of the tick, as it is seen. */
    static boolean blade(LivingEntity e, float pt, Vec3[] out) {
        if (e == Minecraft.getInstance().player && FirstPerson.showing()) {
            FirstPerson.blade(pt, GUARD, TIP, out);
            return true;
        }
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(e, LivingEntityPatch.class);
        Joint tool = patch == null ? null : patch.getArmature().searchJointByName("Tool_R");
        if (tool == null) return false;
        Pose pose = patch.getAnimator().getPose(pt);
        Vec3 p = e.getPosition(pt);
        OpenMatrix4f m = patch.getArmature().getBoundTransformFor(pose, tool);
        m.mulFront(OpenMatrix4f.createTranslation((float) -p.x, (float) p.y, (float) -p.z).mulBack(patch.getModelMatrix(pt)));
        Vec3 a = OpenMatrix4f.transform(m, GUARD), b = OpenMatrix4f.transform(m, TIP);
        out[0] = new Vec3(-a.x, a.y, -a.z);
        out[1] = new Vec3(-b.x, b.y, -b.z);
        return true;
    }

    private static void sample(Trail t, double now) {
        t.mine = t.owner == Minecraft.getInstance().player && FirstPerson.showing();
        for (int k = 1; k <= PER_TICK; k++) {
            float pt = k / (float) PER_TICK;
            if (!blade(t.owner, pt, SEEN)) return;
            put(t, SEEN[0].x, SEEN[0].y, SEEN[0].z, SEEN[1].x, SEEN[1].y, SEEN[1].z, now - 1 + pt);
        }
        // the crest throws off drops and foam
        int i = t.at(t.count - 1), j = t.at(Math.max(0, t.count - 1 - PER_TICK));
        double vx = t.s[i + 3] - t.s[j + 3], vy = t.s[i + 4] - t.s[j + 4], vz = t.s[i + 5] - t.s[j + 5], v = Math.sqrt(vx * vx + vy * vy + vz * vz);
        int drops = t.form == Form.BLESSED_RAIN ? 1 : Math.min(5, (int) (v * 3.2));
        for (int d = 0; d < drops; d++) {
            double f = Math.random();
            if (t.form.style == Style.MIST) {
                if (d % 2 == 0) MistFx.drop(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.16, vy * 0.16, vz * 0.16);
            } else if (t.form.style == Style.FLAME) {
                FlameFx.drop(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.16, vy * 0.16, vz * 0.16, d % 2 != 0);
            } else if (t.form.style == Style.THUNDER) {
                ThunderFx.spark(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.22, vy * 0.22, vz * 0.22);
            } else if (t.form.style == Style.INSECT) {
                if (d == 0) InsectFx.dust(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.1, vy * 0.1, vz * 0.1);
            } else if (t.form.style == Style.SERPENT) {
                if (d % 2 == 0) SerpentFx.scale(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.12, vy * 0.12, vz * 0.12);
            } else WaterFx.drop(t.s[j + 3] + vx * f, t.s[j + 4] + vy * f, t.s[j + 5] + vz * f, vx * 0.16, vy * 0.16 + 0.05, vz * 0.16, d % 3 != 0);
        }
    }

    // ---------------------------------------------------------------- drawing
    private static boolean own;
    private static final double[] PREV = new double[12], CUR = new double[12];

    static void render(VertexConsumer vc, Vec3 cam, float pt, float bright, Style style, boolean dark) {
        double now = WaterFx.time - 1 + pt;
        for (Trail t : LIVE) {
            if (t.form.style != style || t.dark >= 0 != dark) continue;
            own = t.mine;
            boolean have = false;
            float pu = 0, pa = 0;
            for (int n = 0; n < t.count; n++) {
                int i = t.at(n);
                double when = t.s[i + 6];
                float age = (float) ((now - when) / t.life);
                if (age >= 1) continue;
                if (when > now) break;
                section(t, n, age, cam);
                float fade = 1 - age * age, u = (float) (when * 0.085 + (style == Style.FLAME ? now * 0.045 : 0));
                if (have) {
                    for (int k = 0; k < 4; k++) {
                        int l = (k + 1) & 3;
                        float sh = bright * (k == 0 || k == 3 ? 0.86f : 1f);
                        put(vc, PREV, k, pu, pa, sh);
                        put(vc, CUR, k, u, fade, sh);
                        put(vc, CUR, l, u, fade, sh);
                        put(vc, PREV, l, pu, pa, sh);
                    }
                }
                System.arraycopy(CUR, 0, PREV, 0, 12);
                have = true;
                pu = u;
                pa = fade;
            }
        }
    }

    /** Lens cross-section: inner edge, upper swell, crest, lower swell. It spreads outward and sags as it ages. */
    private static void section(Trail t, int n, float age, Vec3 cam) {
        double[] s = t.s;
        int i = t.at(n), nx = t.at(Math.min(t.count - 1, n + 1)), pv = t.at(Math.max(0, n - 1));
        double wx = s[i + 3] - s[i], wy = s[i + 4] - s[i + 1], wz = s[i + 5] - s[i + 2], len = Math.sqrt(wx * wx + wy * wy + wz * wz) + 1e-6;
        wx /= len; wy /= len; wz /= len;
        double dx = s[nx + 3] - s[pv + 3], dy = s[nx + 4] - s[pv + 4], dz = s[nx + 5] - s[pv + 5];
        double cx = wy * dz - wz * dy, cy = wz * dx - wx * dz, cz = wx * dy - wy * dx, cl = Math.sqrt(cx * cx + cy * cy + cz * cz) + 1e-6;
        double h = t.thick * Math.sin(Math.PI * Math.min(1, age * 1.6 + 0.12)) * (1 - age * age) / cl;
        double in = len * (0.30 + age * 0.35), out = len * t.wide * (1 + age * 0.35), mid = in + (out - in) * 0.62, sag = age * age * t.rise;
        double x = s[i] - cam.x, y = s[i + 1] - cam.y, z = s[i + 2] - cam.z;
        CUR[0] = x + wx * in; CUR[1] = y + wy * in; CUR[2] = z + wz * in;
        CUR[3] = x + wx * mid + cx * h; CUR[4] = y + wy * mid + cy * h - sag * 0.6; CUR[5] = z + wz * mid + cz * h;
        CUR[6] = x + wx * out; CUR[7] = y + wy * out - sag; CUR[8] = z + wz * out;
        CUR[9] = x + wx * mid - cx * h; CUR[10] = y + wy * mid - cy * h - sag * 0.6; CUR[11] = z + wz * mid - cz * h;
    }

    private static final float[] V = {0.03f, 0.62f, 0.97f, 0.62f};

    private static void put(VertexConsumer vc, double[] c, int k, float u, float a, float sh) {
        WaterFx.vertex(vc, (float) c[k * 3], (float) c[k * 3 + 1], (float) c[k * 3 + 2], sh, sh, sh, Mth.clamp(a, 0, 1) * (own ? near((float) c[k * 3], (float) c[k * 3 + 1], (float) c[k * 3 + 2]) : WaterFx.clear((float) c[k * 3], (float) c[k * 3 + 1], (float) c[k * 3 + 2])), u, V[k]);
    }

    /** The player's own water starts at arm's length and is never quite solid, so the enemy stays visible through it. */
    private static float near(float x, float y, float z) { return 0.72f * Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 0.55f) / 0.6f, 0, 1); }

    private Trails() {}
}
