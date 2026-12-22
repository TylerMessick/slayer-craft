package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Crow;
import com.messickmedia.slayercraft.client.Input;
import com.messickmedia.slayercraft.client.Marks;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.entity.LowerSix;
import com.messickmedia.slayercraft.entity.SixFight;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.add;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.camera;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.check;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.clearDemons;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cmd;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cost;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.later;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.log;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.look;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.press;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.server;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.shot;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.until;

/** CI only: the crow, its missions, the marks on the minimap, and Lower Six from the first sight of him to the last. */
final class CrowScene {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double X = -90.5, Z = -90.5;

    private static void lookAt(Vec3 t) {
        if (t == null) return;
        Vec3 v = t.subtract(MC.player.getEyePosition());
        look((float) Math.toDegrees(Math.atan2(-v.x, v.z)), (float) -Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
    }

    private static LowerSix boss() { return MC.level.getEntitiesOfClass(LowerSix.class, MC.player.getBoundingBox().inflate(60)).stream().filter(LowerSix::isAlive).findFirst().orElse(null); }

    private static void key(KeyMapping k) { KeyMapping.click(k.getKey()); }

    static void crow() {
        add(30, () -> {
            clearDemons();
            MC.options.hideGui = false;
            camera(CameraType.FIRST_PERSON);
            cmd("gamemode survival @s", "effect clear @s", "time set 6000", "tp @s " + X + " -60 " + Z + " 180 4", "slayer reset", "clear @s");
            look(180, 4);
        });
        later("no crow before you are a slayer", () -> Crow.mine() == null);
        add(4, () -> cmd("item replace entity @s hotbar.0 with slayercraft:nichirin_katana", "slayer style water", "slayer forms 3"));
        add(70, () -> { MC.player.getInventory().selected = 4; });
        until(() -> Crow.mine() != null && Crow.mine().distanceTo(MC.player.position()) < 7, 80, "the crow has come");
        add(1, () -> lookAt(Crow.mine()));
        add(3, () -> shot("b1_crow_flies"));
        add(30, () -> { look(180, 4); MC.options.keyUp.setDown(true); });
        add(4, () -> shot("b2_crow_walking"));
        add(20, () -> MC.player.setSprinting(true));
        add(4, () -> shot("b2_crow_running"));
        add(2, () -> { MC.options.keyUp.setDown(false); MC.player.setSprinting(false); });
        later("it keeps up", () -> Crow.mine().distanceTo(MC.player.position()) < 9);
        until(Crow::sitting, 260, "it lands when you stand still");
        add(10, () -> lookAt(Crow.mine()));
        add(3, () -> shot("b3_crow_sits"));
        add(10, () -> camera(CameraType.THIRD_PERSON_FRONT));
        until(() -> Crow.sitting() && Crow.mine().y > MC.player.getY() + 1.3, 260, "it sits on your shoulder");
        add(10, () -> look(20, 4));
        add(3, () -> shot("b4_crow_shoulder"));
        add(6, () -> { camera(CameraType.FIRST_PERSON); look(180, 4); });
        add(30, () -> key(Input.CROW));
        add(3, () -> shot("b5_crow_talks"));
        later("the crow's screen is open", () -> MC.screen instanceof com.messickmedia.slayercraft.client.CrowScreen);
        add(10, () -> { Input.send(Net.MISSION, Mission.LOWER_SIX.ordinal()); MC.setScreen(null); });
        later("Lower Six is sealed until a breathing is mastered", () -> ClientState.data.mission == null);
        add(20, () -> cmd("slayer forms 5"));
        add(40, () -> key(Input.CROW));
        add(3, () -> shot("b6_crow_talks_six"));
        add(2, () -> press(0));
        until(() -> ClientState.data.mission == Mission.HUNT, 100, "a hunt is given");
        add(45, () -> log("SMOKE the hunt is " + (int) Math.sqrt(ClientState.data.missionAt.distToCenterSqr(MC.player.position())) + " blocks off, " + ClientState.data.missionLeft + " demons"));
        add(2, () -> { String m = Marks.shown(); log("SMOKE minimap: " + m); check(m.contains("mission"), "the hunt is marked on Xaero's minimap"); });
        add(3, () -> { Vec3 v = Vec3.atCenterOf(ClientState.data.missionAt); lookAt(new Vec3(v.x, MC.player.getEyeY(), v.z)); });
        add(30, () -> MC.options.keyUp.setDown(true));
        add(3, () -> shot("b7_crow_leads"));
        add(5, () -> { MC.options.keyUp.setDown(false); cmd("effect give @s minecraft:resistance infinite 4 true", "tp @s " + (ClientState.data.missionAt.getX() + 11) + " -60 " + ClientState.data.missionAt.getZ() + " 90 6"); look(90, 6); });
        until(() -> ClientState.data.missionStep == 1, 60, "it waits for night");
        add(4, () -> shot("b8_wait_for_night"));
        add(50, () -> { for (KeyMapping k : MC.options.keyMappings) if (k.getName().contains("xaero_open_map")) key(k); });
        add(3, () -> shot("b8_large_map"));
        add(6, () -> { check(Marks.onBigMap().contains("Night Hunt"), "the hunt is on Xaero's large map"); MC.setScreen(null); });
        add(2, () -> cmd("time set 14000", "effect give @s minecraft:night_vision infinite 0 true"));
        until(() -> hunted().size() == ClientState.data.missionLeft && ClientState.data.missionStep == 2, 100, "the demons come");
        add(6, () -> shot("b9_hunt"));
        // one is lost: it is owed, and comes back
        add(5, () -> server(p -> demons(p).getFirst().discard()));
        until(() -> hunted().size() < ClientState.data.missionLeft, 40, "one is gone without a fight");
        until(() -> hunted().size() == ClientState.data.missionLeft, 220, "and is put back");
        for (int i = 0; i < 3; i++) add(12, () -> server(p -> { var all = demons(p); if (!all.isEmpty()) Duel.neckCut(p, all.getFirst(), false); }));
        until(() -> ClientState.data.mission == null && ClientState.data.hunts == 1, 60, "the hunt is over");
        add(75, () -> {});
        add(2, () -> shot("b10_hunt_done"));
        until(() -> MC.player.getInventory().items.stream().anyMatch(s -> s.is(Reg.SCARLET_INGOT.get())), 60, "the crow pays");
        later("the mark is gone from the minimap", () -> !Marks.shown().contains("mission"));
        add(2, () -> check(MC.getSingleplayerServer() != null, "still in the world"));
    }

    private static List<StrayDemon> hunted() { return MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(70), StrayDemon::isAlive); }

    private static List<StrayDemon> demons(net.minecraft.server.level.ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(80), d -> d.isAlive() && d.hunter != null); }

    static void six() {
        // posed: every move from the side
        add(25, () -> {
            clearDemons();
            MC.options.hideGui = true;
            cmd("time set 13200", "effect give @s minecraft:night_vision infinite 0 true", "tp @s " + X + " -60 " + Z + " 180 2", "summon slayercraft:lower_six " + X + " -60 " + (Z - 6) + " {Rotation:[20f,0f],NoAI:1b}");
            look(180, 2);
        });
        later("the crow is out of the way or in the picture, and he is here", () -> boss() != null && boss().pairs() == 2);
        add(10, () -> shot("d1_six_front"));
        add(2, () -> { look(180, -6); cmd("tp @s " + X + " -60 " + (Z - 2.6) + " 180 -14"); });
        add(8, () -> look(180, -14));
        add(3, () -> shot("d1_six_near"));
        add(2, () -> { cmd("tp @s " + (X + 4.6) + " -60 " + (Z - 10) + " 40 0"); });
        add(8, () -> look(49, 0));
        add(3, () -> shot("d1_six_back"));
        add(8, () -> { cmd("tp @s " + (X + 3.2) + " -60 " + (Z - 1.6) + " 143 0"); });
        int[][] at = {{8, 11, 17, 23, 30, 34}, {12, 17, 20}, {12, 17, 26}, {6, 12}, {11, 16, 20}, {8, 14}};
        for (SixFight.Move m : SixFight.Move.values()) {
            add(26, () -> look(143, 0));
            add(0, () -> server(p -> six(p).show(m)));
            int before = 0;
            for (int t : at[m.ordinal()]) {
                int n = t;
                add(Math.max(0, n - before - 1), () -> {});
                add(0, () -> shot("d2_" + m.name().toLowerCase() + "_" + (n < 10 ? "0" : "") + n));
                before = n;
            }
            if (m == SixFight.Move.PALMS) for (int i = 0; i < 4; i++) { int k = i; add(3, () -> shot("d2_palms_hands" + k)); }
            add(30, () -> {});
        }
        // the real thing
        add(20, () -> { clearDemons(); MC.options.hideGui = false; cmd("time set 6000", "tp @s " + X + " -60 " + Z + " 180 2", "slayer forms 5"); });
        add(20, () -> Input.send(Net.MISSION, Mission.LOWER_SIX.ordinal()));
        until(() -> ClientState.data.mission == Mission.LOWER_SIX, 100, "sent for Lower Six");
        add(30, () -> {});
        add(1, () -> check(Marks.shown().contains("mission"), "he is marked on the minimap"));
        add(2, () -> shot("d3_six_marked"));
        add(50, () -> { for (KeyMapping k : MC.options.keyMappings) if (k.getName().contains("xaero_open_map")) key(k); });
        add(3, () -> shot("d3_large_map"));
        add(1, () -> { log("SMOKE large map: " + MC.screen + ": " + Marks.onBigMap()); check(Marks.onBigMap().contains("Lower Six"), "he is marked on Xaero's large map"); MC.setScreen(null); });
        add(10, () -> cmd("time set 14000", "effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 2 true", "effect give @s minecraft:regeneration infinite 4 true", "tp @s " + (ClientState.data.missionAt.getX() + 14) + " -60 " + ClientState.data.missionAt.getZ() + " 90 2"));
        until(() -> boss() != null, 100, "he is there");
        add(12, () -> { MC.player.getInventory().selected = 0; lookAt(boss().getEyePosition()); });
        add(2, () -> shot("d4_six_meets_you"));
        add(5, () -> camera(CameraType.THIRD_PERSON_BACK));
        for (int i = 0; i < 26; i++) {
            int k = i;
            add(17, () -> { if (boss() != null) lookAt(boss().position().add(0, 1.2, 0)); });
            add(0, () -> { if (boss() != null) lookAt(boss().position().add(0, 1.2, 0)); });
            add(1, () -> shot("d5_fight_" + (k < 10 ? "0" : "") + k));
        }
        cost("fighting Lower Six");
        later("he fights, and he is seen", () -> boss() != null && ClientState.foe instanceof LowerSix);
        for (int cut = 0; cut < 3; cut++) {
            int c = cut;
            add(3, () -> server(p -> six(p).breakStance(p, 60)));
            add(16, () -> { if (boss() != null) lookAt(boss().position().add(0, 1.2, 0)); });
            add(1, () -> shot("d6_broken_" + c));
            add(1, () -> server(p -> Duel.neckCut(p, six(p), false)));
            add(5, () -> { if (boss() != null) lookAt(boss().position().add(0, 1.2, 0)); });
            add(1, () -> shot("d6_cut_" + c + "a"));
            add(12, () -> {});
            add(1, () -> shot("d6_cut_" + c + "b"));
            if (cut < 2) {
                later("cut " + (c + 1) + " takes a pair of arms", () -> boss() != null && boss().pairs() == 1 - c && !boss().broken());
                for (int i = 0; i < 9; i++) {
                    int k = i;
                    add(15, () -> { if (boss() != null) lookAt(boss().position().add(0, 1.2, 0)); });
                    add(1, () -> shot("d7_phase" + (c + 2) + "_" + k));
                }
            }
        }
        until(() -> boss() == null, 80, "the third takes his head");
        until(() -> ClientState.data.lowerSix == 1 && ClientState.data.mission == null && ClientState.data.maxBreath() >= 120, 40, "Lower Six has fallen, and breath is deeper");
        add(45, () -> {});
        add(2, () -> shot("d8_six_fallen"));
        // he does not wait for the sun, and is there again the next night
        add(5, () -> { camera(CameraType.FIRST_PERSON); cmd("slayer mission lower_six"); });
        until(() -> boss() != null, 100, "back again");
        add(5, () -> cmd("time set 1000"));
        until(() -> boss() == null && ClientState.data.missionStep == 1, 80, "he leaves before the sun, and the mission stands");
        add(5, () -> cmd("time set 14000"));
        until(() -> boss() != null, 120, "he returns at night");
        add(2, () -> Input.send(Net.MISSION, -1));
        until(() -> boss() == null && ClientState.data.mission == null, 60, "given up: he is gone");
        add(5, () -> { cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "title @s clear"); clearDemons(); });
    }

    /** Everything grey, demons red: by day, by night, from outside, with one of them behind a wall and one a long way off. */
    static void sense() {
        String still = "NoAI:1b,Invulnerable:1b}";
        add(30, () -> {
            clearDemons();
            MC.options.hideGui = false;
            camera(CameraType.FIRST_PERSON);
            cmd("effect clear @s", "time set 6000", "tp @s " + X + " -60 " + Z + " 180 6", "fill " + (int) (X + 2) + " -60 " + (int) (Z - 9) + " " + (int) (X + 7) + " -57 " + (int) (Z - 9) + " minecraft:stone_bricks");
            look(180, 6);
        });
        add(10, () -> cmd("summon slayercraft:stray_demon " + (X - 3) + " -60 " + (Z - 9) + " {" + still, "summon slayercraft:stray_demon " + (X + 4.5) + " -60 " + (Z - 13) + " {Kind:\"brute\"," + still, "summon slayercraft:stray_demon " + (X - 14) + " -60 " + (Z - 44) + " {Kind:\"stalker\"," + still));
        cost("before the sense");
        add(20, () -> key(Input.SENSE));
        add(14, () -> check(com.messickmedia.slayercraft.client.fx.Sense.on(), "the sense opens"));
        add(3, () -> shot("e1_sense_day"));
        add(4, () -> cmd("time set 14500"));
        add(20, () -> {});
        add(3, () -> shot("e2_sense_night"));
        add(6, () -> { camera(CameraType.THIRD_PERSON_BACK); look(180, 14); });
        add(3, () -> shot("e3_sense_outside"));
        add(4, () -> { MC.options.hideGui = true; });
        add(3, () -> shot("e4_sense_no_hud"));
        add(4, () -> { MC.options.hideGui = false; key(Input.CROW); });
        add(14, () -> {});
        add(3, () -> shot("e5_sense_screen"));
        add(4, () -> { MC.setScreen(null); camera(CameraType.FIRST_PERSON); look(180, 6); });
        cost("sense");
        add(10, () -> key(Input.SENSE));
        add(12, () -> check(!com.messickmedia.slayercraft.client.fx.Sense.on(), "and closes"));
        add(3, () -> shot("e6_sense_off"));
        add(4, () -> { cmd("effect give @s minecraft:night_vision infinite 0 true", "time set 14000"); clearDemons(); });
    }

    private static LowerSix six(net.minecraft.server.level.ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(LowerSix.class, p.getBoundingBox().inflate(80), LowerSix::isAlive).getFirst(); }
}
