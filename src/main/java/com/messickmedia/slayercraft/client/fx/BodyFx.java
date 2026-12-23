package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What comes off a body: the light of a mark that has woken, the blood that makes a demon, the rot a dark breathing leaves in a wound. */
public final class BodyFx {
    private static final int[] BLOOD = {0x2A0410, 0x7A0A22, 0xC8203A, 0xFF6A70}, ROSE = {0x5E0A20, 0xA81434, 0xE8304E, 0xFF9AA8}, DUSK = {0x0C0818, 0x2A1C50, 0x6A50B0, 0xC4B0F0};

    private static int[] hue(Net.Worn w) { return w.nature() == 2 ? ROSE : w.nature() == 3 ? DUSK : BLOOD; }

    static void tick(Minecraft mc) {
        if (mc.player == null) return;
        for (Player p : mc.level.players()) {
            if (p.isInvisible() || p.isSpectator() || p.distanceToSqr(mc.player) > 40 * 40 || !(ClientState.WORN.get(p.getId()) instanceof Net.Worn w)) continue;
            boolean own = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (w.awake() && !own) {
                // it burns down the sword arm and off the shoulder
                Vec3 side = Vec3.directionFromRotation(0, p.yBodyRot + 90);
                Style s = w.style();
                for (int i = 0; i < 2; i++) {
                    double up = .75 + Math.random() * .75, out = .30 + Math.random() * .14;
                    WaterFx.cube(p.getX() + side.x * out + WaterFx.g(.05), p.getY() + up, p.getZ() + side.z * out + WaterFx.g(.05), p.getDeltaMovement().x * .4 + WaterFx.g(.006), .024 + Math.random() * .026, p.getDeltaMovement().z * .4 + WaterFx.g(.006), .022f + (float) Math.random() * .022f, 1.5f, -.0009f, 16 + (int) (Math.random() * 10), i == 0 ? s.light : s.wrap, true);
                }
                if (p.tickCount % 5 == 0) { Vec3 f = Vec3.directionFromRotation(0, p.yHeadRot); WaterFx.cube(p.getX() + f.x * .28 - side.x * .1, p.getEyeY() + .05, p.getZ() + f.z * .28 - side.z * .1, 0, .03, 0, .02f, 1.4f, -.0008f, 14, s.light, true); }
            } else if (w.demon() && !own && p.tickCount % 6 == 0) {
                int[] c = hue(w);
                WaterFx.cube(p.getRandomX(.6), p.getY() + .2 + Math.random() * 1.3, p.getRandomZ(.6), WaterFx.g(.004), .016, WaterFx.g(.004), .035f, 1.3f, -.0004f, 26, c[(int) (Math.random() * 3)], false);
            }
        }
    }

    /** Called when what is known about somebody changes. */
    public static void changed(Net.Worn was, Net.Worn now) {
        if (was == null || was.awake() || !now.awake() || !(Minecraft.getInstance().level.getEntity(now.entity()) instanceof Player p)) return;
        wake(p, now.style(), false);
    }

    /** The mark wakes. first: the day it comes. */
    static void wake(LivingEntity p, Style s, boolean first) {
        boolean me = p == Minecraft.getInstance().player;
        WaterFx.ring(p.getX(), p.getY(), p.getZ(), .3f, first ? 6f : 2.8f, first ? .3f : .12f, first ? 22 : 12, s.wrap, false);
        WaterFx.ring(p.getX(), p.getY(), p.getZ(), .2f, first ? 3.6f : 1.6f, .1f, first ? 18 : 9, s.light, false);
        int n = first ? 90 : 22;
        for (int i = 0; i < n; i++) { double a = i * .7, r = .45 + Math.random() * .3; WaterFx.cube(p.getX() + Math.cos(a) * r, p.getY() + .1 + i * 1.9 / n, p.getZ() + Math.sin(a) * r, -Math.sin(a) * .04, .05 + Math.random() * .05, Math.cos(a) * .04, .035f, 1.8f, -.0008f, 18 + i % 14, i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? s.light : s.wrap, true); }
        p.level().playLocalSound(p.getX(), p.getEyeY(), p.getZ(), Reg.MARK_WAKES.get(), SoundSource.PLAYERS, first ? 1.2f : .6f, first ? .9f : 1.1f, false);
        if (me) ClientState.shake(first ? .8f : .25f);
    }

    static void mark(LivingEntity e) { if (e != null && ClientState.WORN.get(e.getId()) instanceof Net.Worn w) wake(e, w.style(), true); }

    /** 0 it takes him, 1 he is stronger, 2 he has chosen. */
    static void turn(LivingEntity e, int what) {
        if (e == null) return;
        boolean me = e == Minecraft.getInstance().player;
        int[] c = ClientState.WORN.get(e.getId()) instanceof Net.Worn w ? hue(w) : BLOOD;
        if (what == 0) {
            TURNS.add(new Turn(e));
            if (me) ClientState.turnAt = ClientState.tick;
            return;
        }
        int n = what == 1 ? 60 : 130;
        for (int i = 0; i < n; i++) { double a = i * .41, r = .4 + (i % 7) * .14; WaterFx.cube(e.getX() + Math.cos(a) * r, e.getY() + i * 2.2 / n, e.getZ() + Math.sin(a) * r, Math.cos(a) * .05 - Math.sin(a) * .06, .04 + Math.random() * .05, Math.sin(a) * .05 + Math.cos(a) * .06, .07f, 1.2f, .0005f, 24 + i % 16, c[i % 4], i % 4 == 3); }
        WaterFx.ring(e.getX(), e.getY(), e.getZ(), .4f, what == 1 ? 3.6f : 7f, .35f, 18, c[2], false);
        WaterFx.ring(e.getX(), e.getY(), e.getZ(), .2f, what == 1 ? 2f : 4f, .12f, 14, c[3], false);
        if (me) ClientState.shake(what == 1 ? .4f : .9f);
    }

    private static final class Turn { final LivingEntity e; int t; Turn(LivingEntity e) { this.e = e; } }

    private static final java.util.ArrayList<Turn> TURNS = new java.util.ArrayList<>();

    /** The blood is in him, and has not broken out yet. */
    public static boolean early(LivingEntity e) {
        for (int i = 0; i < TURNS.size(); i++) if (TURNS.get(i).e == e && TURNS.get(i).t < 43) return true;
        return false;
    }

    static void turning() {
        for (int i = TURNS.size() - 1; i >= 0; i--) {
            Turn u = TURNS.get(i);
            LivingEntity e = u.e;
            int t = ++u.t;
            if (e.isRemoved() || t > 72) { TURNS.remove(i); continue; }
            boolean me = e == Minecraft.getInstance().player;
            if (t < 42) {
                // it runs to him over the ground from all sides, faster and faster
                for (int k = 0; k < 3 + t / 6; k++) { double a = Math.random() * 6.28, r = 3.8 - t * .04; WaterFx.cube(e.getX() + Math.cos(a) * r, e.getY() + .08, e.getZ() + Math.sin(a) * r, -Math.cos(a) * (.13 + t * .003), .004, -Math.sin(a) * (.13 + t * .003), .06f, .7f, .0002f, 20, BLOOD[k % 3], false); }
                if (t % 11 == 1) { WaterFx.ring(e.getX(), e.getY(), e.getZ(), 3.2f, .5f, .10f, 10, 0x9A1028, false); if (me) ClientState.shake(.2f + t * .008f); }
            }
            if (t == 43) {
                WaterFx.burst(e.position().add(0, 1.1, 0), 90, .34, BLOOD, .10f, .018f, 32, false);
                WaterFx.ring(e.getX(), e.getY(), e.getZ(), .4f, 7.5f, .6f, 20, 0xC8203A, false);
                WaterFx.ring(e.getX(), e.getY(), e.getZ(), .3f, 4.4f, .2f, 14, 0x16040A, false);
                for (int k = 0; k < 7; k++) { double a = k * .9; WaterFx.line(e.position().add(0, 1.1, 0), new Vec3(Math.cos(a), .5 + k % 3 * .4, Math.sin(a)).normalize(), 2.6f, .08f, 10, k % 2 == 0 ? 0xFF6A70 : 0x3A0612); }
                if (me) ClientState.shake(1);
            }
            if (t > 43 && t < 66) for (int k = 0; k < 4; k++) { double a = t * .5 + k * 1.57, r = .7; WaterFx.cube(e.getX() + Math.cos(a) * r, e.getY() + (t - 43) * .09, e.getZ() + Math.sin(a) * r, -Math.sin(a) * .07, .06, Math.cos(a) * .07, .06f, 1.3f, 0, 18, BLOOD[k], k == 3); }
        }
    }

    static void clear() { TURNS.clear(); }

    /** Out of the dead man and into whoever killed him. */
    static void feed(LivingEntity e, Vec3 from) {
        if (e == null) return;
        Vec3 to = e.position().add(0, 1.1, 0).subtract(from);
        for (int i = 0; i < 34; i++) { double s = .06 + Math.random() * .05; WaterFx.cube(from.x + WaterFx.g(.3), from.y + WaterFx.g(.4), from.z + WaterFx.g(.3), to.x * s + WaterFx.g(.03), to.y * s + .03 + WaterFx.g(.02), to.z * s + WaterFx.g(.03), .05f, 1.2f, .0006f, 18 + i % 8, BLOOD[i % 4], i % 4 == 3); }
    }

    static void rot(LivingEntity e, Vec3 at, int style, boolean jumps) {
        if (e == null) return;
        Style s = Style.byId(style);
        Dusk.in(style < 6 ? style : -1, () -> {
            for (int i = 0; i < (jumps ? 26 : 5); i++) WaterFx.cube(e.getRandomX(.6), e.getY() + Math.random() * e.getBbHeight(), e.getRandomZ(.6), WaterFx.g(.01), .025 + Math.random() * .03, WaterFx.g(.01), .045f, 1.2f, -.0005f, 16, i % 3 == 0 ? s.light : s.wrap, true);
            if (s == Style.FLAME) for (int i = 0; i < 4; i++) FlameFx.lick(e.getRandomX(.55), e.getY() + Math.random() * e.getBbHeight() * .8, e.getRandomZ(.55), 0, .03, 0, .42f, 13);
            if (jumps) WaterFx.ring(e.getX(), e.getY(), e.getZ(), .3f, 2.2f, .1f, 10, s.light, false);
        });
        WaterFx.darkAt = WaterFx.time;
    }

    /** Ribs of bone close round it. */
    static void hold(LivingEntity e, int ticks) {
        if (e == null) return;
        Dusk.in(Style.SERPENT.ordinal(), () -> {
            WaterFx.ring(e.getX(), e.getY(), e.getZ(), 2.4f, .6f, .2f, 9, 0xE8E0C0, false);
            for (int k = 0; k < 5; k++) for (int i = 0; i < 14; i++) { double a = i * Math.PI / 7 + k * .3; WaterFx.cube(e.getX() + Math.cos(a) * .72, e.getY() + .25 + k * .34, e.getZ() + Math.sin(a) * .72, 0, 0, 0, .065f, .7f, 0, ticks - i % 4, i % 2 == 0 ? 0xF6F0D8 : 0x9A8A70, false); }
        });
    }

    private BodyFx() {}
}
