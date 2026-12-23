package com.messickmedia.slayercraft.client.fx;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Turns one-shot effect events into cubes, rings and lines. */
public final class FxHandler {

    public static void handle(Net.Fx f, LivingEntity e) {
        Vec3 at = new Vec3(f.x(), f.y(), f.z());
        boolean near = Minecraft.getInstance().player != null && Minecraft.getInstance().player.distanceToSqr(at) < 100;
        if (e instanceof StrayDemon d && f.kind() != Net.FX_BURN && f.kind() != Net.FX_ASH) ClientState.watch(d);
        switch (f.kind()) {
            case Net.FX_HIT -> {
                // above a thousand: from a demon's breathing
                boolean dark = f.power() >= 1000;
                int hit = (int) f.power() % 1000;
                com.messickmedia.slayercraft.breath.Style st = Form.byId(hit).style;
                if (st.art()) {
                    boolean thorn = st == com.messickmedia.slayercraft.breath.Style.THORN;
                    WaterFx.burst(at, 13, .15, thorn ? new int[]{0xE8304E, 0xA81434, 0xFF9AA8} : new int[]{0x2A1C50, 0x6A50B0, 0xC4B0F0}, .06f, .016f, 15, true);
                    if (near) ClientState.shake(.1f);
                } else Dusk.in(dark && st.ordinal() < 6 ? st.ordinal() : -1, () -> hit(at, e, hit));
            }
            case Net.FX_CLASH -> {
                int c = (int) f.power();
                for (int i = 0; i < 16 + c * 6; i++) {
                    double s = .16 + c * .025;
                    WaterFx.cube(at.x, at.y, at.z, WaterFx.g(s), WaterFx.g(s) + .06, WaterFx.g(s), .022f + (float) Math.random() * .03f, 1, .02f, 9 + i % 9, WaterFx.pick(WaterFx.SPARKS), true);
                }
                Vec3 look = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).normalize(), across = look.cross(new Vec3(0, 1, 0)).normalize(), up = across.cross(look).normalize();
                WaterFx.line(at, across.add(up.scale(.35)).normalize(), .9f + c * .12f, .09f, 5, 0xFFF4D0);
                WaterFx.line(at, up.subtract(across.scale(.35)).normalize(), .6f + c * .1f, .06f, 4, 0xFFE0A0);
                if (near) ClientState.shake(.3f);
            }
            case Net.FX_FORGE -> {
                int n = 10 + (int) f.power() * 14;
                for (int i = 0; i < n; i++) {
                    double a = Math.random() * 6.28, s = .05 + Math.random() * .13;
                    WaterFx.cube(at.x + WaterFx.g(.12), at.y, at.z + WaterFx.g(.03), Math.cos(a) * s, .05 + Math.random() * .13, Math.sin(a) * s, .012f + (float) Math.random() * .016f, 1, .018f, 9 + i % 12, WaterFx.pick(WaterFx.SPARKS), true);
                }
                if (near) ClientState.shake(.12f + f.power() * .06f);
            }
            case Net.FX_LOST -> {
                for (int i = 0; i < 9; i++) {
                    double a = i * .7;
                    MistFx.puff(at.x + Math.cos(a) * .22, at.y + i * .035, at.z + Math.sin(a) * .22, -Math.sin(a) * .03, .012, Math.cos(a) * .03, .24f, 26);
                }
            }
            case Net.FX_AMBUSH -> {
                Vec3 look = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).normalize(), across = look.cross(new Vec3(0, 1, 0)).normalize();
                WaterFx.line(at, across.add(0, .8, 0).normalize(), 1.5f, .10f, 7, 0xFFFFFF);
                WaterFx.line(at, across.add(0, -.8, 0).normalize(), 1.1f, .07f, 6, 0xCFF2EE);
                MistFx.gust(at.x, at.y - .4, at.z, .2, .14, 10, .5f, 16);
                if (near) ClientState.shake(.2f);
            }
            case Net.FX_SLAM -> {
                WaterFx.ring(at.x, at.y, at.z, .5f, 3.4f, .34f, 12, 0x8C7A68, false);
                WaterFx.ring(at.x, at.y, at.z, .2f, 2.4f, .16f, 9, 0xC9B69A, false);
                WaterFx.burst(at.add(0, .1, 0), 34, .20, new int[]{0x5B5148, 0x7D7062, 0x9A8A76, 0x3E3832}, .10f, .030f, 18, false);
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.distanceToSqr(at) < 200) ClientState.shake(.65f);
            }
            case Net.FX_TRICK -> {
                Tricks.start(e, at, (int) f.power());
                if (near && f.power() == 1) ClientState.shake(.5f);
            }
            case Net.FX_ASLEEP -> {
                ClientState.drowning = f.power() < 0;
                ClientState.asleep = f.power() != 0 ? ClientState.tick + (int) Math.abs(f.power()) : 0;
                if (f.power() != 0) ClientState.asleepAt = ClientState.tick;
            }
            case Net.FX_ROLL -> RollFx.start(e, f.power());
            case Net.FX_SLIP -> RollFx.slip(e, at);
            case Net.FX_TRAIN -> train(at, e, f.power());
            case Net.FX_BIND -> SerpentFx.bind(e, (int) f.power());
            case Net.FX_WILT -> InsectFx.wilt(at, f.power());
            case Net.FX_LEAP -> Dusk.in(f.power() == 2 ? 3 : -1, () -> ThunderFx.leap(at, e));
            case Net.FX_TURN -> BodyFx.turn(e, (int) f.power());
            case Net.FX_FEED -> BodyFx.feed(e, at);
            case Net.FX_ROT -> BodyFx.rot(e, at, (int) f.power() % 100, f.power() >= 100);
            case Net.FX_HOLD -> BodyFx.hold(e, (int) f.power());
            case Net.FX_MARK -> BodyFx.mark(e);
            case Net.FX_BOLT -> {
                Dusk.in(Dusk.of(e, com.messickmedia.slayercraft.breath.Style.THUNDER), () -> ThunderFx.strike(e, at, (int) f.power()));
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.distanceToSqr(at) < 200) ClientState.shake(.26f);
            }
            case Net.FX_HAND -> Hands.rise(at, (int) f.power(), (f.power() - (int) f.power()) / .4f);
            case Net.FX_ARMS -> {
                Hands.sever(at, e == null ? 0 : e.yBodyRot);
                Vec3 look = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).normalize(), across = look.cross(new Vec3(0, 1, 0)).normalize();
                WaterFx.line(at, across.add(0, .25, 0).normalize(), 2.6f, .12f, 8, 0xFFFFFF);
                if (near) ClientState.shake(.6f);
            }
            case Net.FX_RISE -> {
                WaterFx.ring(at.x, at.y, at.z, .2f, 1.8f * f.power(), .14f, 14, 0x3A2A44, false);
                WaterFx.burst(at.add(0, .3, 0), 18, .12, WaterFx.ASH, .09f, .004f, 24, false);
            }
            case Net.FX_HOWL -> {
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20;
                    WaterFx.cube(at.x + Math.cos(a) * .4, at.y, at.z + Math.sin(a) * .4, Math.cos(a) * .24, .02, Math.sin(a) * .24, .05f, 1, 0f, 13, WaterFx.pick(WaterFx.SHARDS), true);
                }
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.distanceToSqr(at) < 400) ClientState.shake(.35f);
            }
            case Net.FX_BREAK -> {
                WaterFx.burst(at, 30, .19, WaterFx.SHARDS, .07f, .025f, 20, true);
                WaterFx.ring(at.x, at.y - 1.2, at.z, .3f, 2.6f, .12f, 12, 0xC23A52, false);
                if (near) ClientState.shake(.4f);
            }
            case Net.FX_NECK -> {
                boolean mercy = f.power() > 50;
                double a = mercy ? f.power() - 100 : f.power();
                Vec3 away = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-away.z, .10, away.x).normalize();
                WaterFx.line(at, side, mercy ? 3.0f : 2.2f, mercy ? .06f : .10f, mercy ? 11 : 8, 0xFFFFFF);
                WaterFx.burst(at, 14, .08, mercy ? WaterFx.BLUES : WaterFx.EMBERS, .06f, .004f, 22, !mercy);
                if (mercy) for (int i = 0; i < 26; i++) {
                    double b = Math.random() * 6.28, r = Math.random() * 1.6;
                    WaterFx.cube(at.x + Math.cos(b) * r, at.y + 1.6 + Math.random() * 1.2, at.z + Math.sin(b) * r, 0, -.2, 0, .022f, 6, .002f, 20, WaterFx.BLUES[3 + i % 2], false);
                }
                Heads.drop(at.add(0, .05, 0), away.x * .07 + side.x * .05, mercy ? .10 : .24, away.z * .07 + side.z * .05, e == null ? 0 : e.yBodyRot, e instanceof StrayDemon d ? d.kind().look : "demon");
                if (near) ClientState.shake(mercy ? .2f : .55f);
            }
            case Net.FX_ASH -> ASH.add(new Ash(at, (int) f.power()));
            case Net.FX_BURN -> {
                for (int i = 0; i < 9; i++) WaterFx.cube(at.x + WaterFx.g(.25), at.y + WaterFx.g(.45), at.z + WaterFx.g(.25), WaterFx.g(.01), .05 + Math.random() * .04, WaterFx.g(.01), .07f, 1, -.001f, 22,
                        WaterFx.pick(i % 2 == 0 ? WaterFx.EMBERS : WaterFx.ASH), i % 2 == 0);
            }
            case Net.FX_LEARN -> {
                int[] hue = switch (com.messickmedia.slayercraft.breath.Style.byId((int) f.power())) { case SERPENT -> SerpentFx.GREENS; case INSECT -> InsectFx.VIOLETS; case MIST -> new int[]{0x7FA6A8, 0x9CC4C4, 0xCFE6E6, 0xF4FBFA, 0xF4FBFA}; case THUNDER -> new int[]{0xBA7C18, 0xF0BA28, 0xFFE26A, 0xFFF6C4, 0xFFFFFA}; case THORN -> new int[]{0x5E0A20, 0xA81434, 0xE8304E, 0xFF9AA8, 0xFFFFFF}; case SHADOW -> new int[]{0x0C0818, 0x2A1C50, 0x6A50B0, 0xC4B0F0, 0xFFFFFF}; case FLAME -> new int[]{0xB01E16, 0xE44C16, 0xFA8E22, 0xFFCA54, 0xFFF0B8}; default -> WaterFx.BLUES; };
                for (int i = 0; i < 110; i++) {
                    double a = i * .34, r = 1.5 - i * .009, v = .10;
                    WaterFx.cube(at.x + Math.cos(a) * r, at.y + i * .021, at.z + Math.sin(a) * r, -Math.sin(a) * v, .035, Math.cos(a) * v, .055f + i % 3 * .02f, 1, -.0012f, 20 + i / 4, hue[1 + i % 4], false);
                }
                WaterFx.ring(at.x, at.y, at.z, .3f, 4f, .10f, 22, hue[2], true);
            }
            default -> { }
        }
    }

    private static void hit(Vec3 at, LivingEntity e, int hit) {
                boolean soft = hit == Form.BLESSED_RAIN.ordinal();
                if (Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.MIST) {
                    for (int i = 0; i < 5; i++) MistFx.puff(at.x + WaterFx.g(.15), at.y + WaterFx.g(.2), at.z + WaterFx.g(.15), WaterFx.g(.05), .02, WaterFx.g(.05), .34f, 15);
                    WaterFx.burst(at, 5, .12, new int[]{0xE8F6F5, 0xB6D2D2}, .045f, .012f, 12, false);
                } else if (Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.FLAME) {
                    for (int i = 0; i < 5; i++) FlameFx.lick(at.x + WaterFx.g(.16), at.y - .2 + WaterFx.g(.2), at.z + WaterFx.g(.16), WaterFx.g(.05), .05, WaterFx.g(.05), .55f, 13);
                    WaterFx.burst(at, 12, .16, FlameFx.EMBER, .05f, .010f, 16, true);
                } else if (Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.THUNDER) {
                    ThunderFx.hit(at);
                } else if (Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.INSECT) {
                    InsectFx.hit(at, e);
                } else if (Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.SERPENT) {
                    SerpentFx.hit(at);
                } else
                    WaterFx.burst(at, soft ? 7 : 13, soft ? .07 : .15, WaterFx.BLUES, .075f, .022f, 15, false);
                Vec3 look = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).normalize();
                Vec3 across = look.cross(new Vec3(0, 1, 0)).normalize(), up = across.cross(look).normalize();
                double a = Math.random() * Math.PI;
                WaterFx.line(at.add(look.scale(.4)), across.scale(Math.cos(a)).add(up.scale(Math.sin(a))), 1.0f, .07f, 5, Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.FLAME ? 0xFFF2C8 : Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.THUNDER ? 0xFFF6C0 : Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.INSECT ? 0xF0D8FF : Form.byId(hit).style == com.messickmedia.slayercraft.breath.Style.SERPENT ? 0xEAFFD0 : 0xF2FAFF);
                }

    private static final int[] STONES = {0x5B5960, 0x7A7880, 0x98949A, 0x46444C}, RIND = {0xC98A3E, 0xE0AC62, 0xA86C2C, 0xF0E2C0};

    /** What training leaves in the air. */
    private static void train(Vec3 at, LivingEntity e, float what) {
        boolean me = e == Minecraft.getInstance().player;
        if (what < 1) {
            int c = e != null && ClientState.WORN.get(e.getId()) instanceof Net.Worn w && w.wrap() >= 0 ? w.wrap() : 0x9CC4E8;
            WaterFx.ring(at.x, at.y, at.z, .4f, 3.2f, .05f, 30, c, false);
            WaterFx.ring(at.x, at.y, at.z, .2f, 1.8f, .03f, 38, 0xE8F2F6, false);
            for (int i = 0; i < 16; i++) { double a = i * .39; WaterFx.cube(at.x + Math.cos(a) * .8, at.y + .1 + i % 4 * .12, at.z + Math.sin(a) * .8, -Math.sin(a) * .015, .018, Math.cos(a) * .015, .035f, 1, -.0003f, 34 + i, i % 2 == 0 ? c : 0xF2F8FA, true); }
        } else if (what < 2) {
            float s = .7f + (what - 1) * 5;
            WaterFx.burst(at, (int) (22 + s * 18), .13 + s * .03, RIND, .07f * s, .022f, 20, false);
            for (int i = 0; i < 14; i++) MistFx.puff(at.x + WaterFx.g(.2), at.y + WaterFx.g(.2), at.z + WaterFx.g(.2), WaterFx.g(.07), WaterFx.g(.05), WaterFx.g(.07), .3f * s, 12);
            if (me) ClientState.shake(.25f + s * .12f);
        } else if (what == 2) {
            WaterFx.burst(at, 14, .16, WaterFx.SPARKS, .03f, .02f, 10, true);
            if (me) ClientState.shake(.2f);
        } else if (what == 3) {
            WaterFx.burst(at, 20, .12, STONES, .06f, .026f, 18, false);
            WaterFx.burst(at, 9, .15, WaterFx.SPARKS, .03f, .018f, 10, true);
            WaterFx.line(at, new Vec3(0, 1, 0), 1.3f, .09f, 6, 0xFFFFFF);
            if (me) ClientState.shake(.38f);
        } else {
            for (int k = 0; k < 4; k++) WaterFx.burst(at.add(WaterFx.g(.6), .4 + k * .45, WaterFx.g(.6)), 20, .14, STONES, .10f, .024f, 26, false);
            WaterFx.line(at.add(0, 1.2, 0), new Vec3(0, 1, 0), 2.4f, .16f, 9, 0xFFFFFF);
            WaterFx.ring(at.x, at.y, at.z, .8f, 4.2f, .26f, 18, 0x8C8A92, false);
            for (int i = 0; i < 18; i++) { double a = i * .35; MistFx.puff(at.x + Math.cos(a) * 1.3, at.y + .2, at.z + Math.sin(a) * 1.3, Math.cos(a) * .07, .012, Math.sin(a) * .07, .6f, 26); }
            if (me) ClientState.shake(.8f);
        }
    }

    private static final class Ash {
        final Vec3 at;
        int left;
        Ash(Vec3 at, int left) { this.at = at; this.left = left; }
    }

    private static final java.util.ArrayList<Ash> ASH = new java.util.ArrayList<>();

    static {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> {
            if (Minecraft.getInstance().isPaused()) return;
            ASH.removeIf(a -> --a.left <= 0 || Minecraft.getInstance().level == null);
            for (Ash a : ASH) for (int i = 0; i < 5; i++) {
                boolean ember = i == 0;
                WaterFx.cube(a.at.x + WaterFx.g(.3), a.at.y + .15 + Math.random() * 1.1, a.at.z + WaterFx.g(.3), .012 + WaterFx.g(.008), .025 + Math.random() * .025, WaterFx.g(.01), ember ? .045f : .075f, 1, -.0012f, 30,
                        WaterFx.pick(ember ? WaterFx.EMBERS : WaterFx.ASH), ember);
            }
        });
    }

    private FxHandler() {}
}
