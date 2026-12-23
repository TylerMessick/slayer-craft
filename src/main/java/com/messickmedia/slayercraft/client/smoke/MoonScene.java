package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Rank;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.Arts;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.Moon;
import com.messickmedia.slayercraft.entity.MoonFight;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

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
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.server;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.shot;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.until;

/** CI only: the Lower Moons, their arts, and what a slayer is worth by the time he meets them. */
final class MoonScene {
    private static final boolean UPPER = "uppers".equals(System.getProperty("slayercraft.scene"));
    private static final Minecraft MC = Minecraft.getInstance();

    static void scene() {
        add(80, () -> {
            MC.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule keepInventory true", "time set 13400", "weather clear", "difficulty normal", "tp @s 0.5 -60 0.5 0 5", "kill @e[type=!player]");
        });
        add(10, () -> server(p -> {
            p.getInventory().setItem(0, NichirinKatana.make(BladeSpec.WATER_BLUE, 100));
            var d = Reg.data(p);
            d.stage = Stage.LEARN;
            d.forms(Style.WATER, Style.WATER.count());
            d.merit = 0;
            d.rank = 0;
            d.dirty = true;
        }));
        add(10, () -> cmd("effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:regeneration infinite 4 true"));
        if (!UPPER) two();
        if (!UPPER) strength();
        for (DemonKind k : DemonKind.moons()) if (k != DemonKind.LOWER_SIX && k.upper() == UPPER) moon(k);
        if (UPPER) { add(20, () -> { log("SMOKE OK"); MC.stop(); }); return; }
        asleep();
        fallen();
        mission();
        add(20, () -> { log("SMOKE OK"); MC.stop(); });
    }

    // ---------------------------------------------------------------- no more than two
    private static void two() {
        add(60, () -> { cmd("tp @s 0.5 -60 0.5 0 5"); for (int i = 0; i < 6; i++) cmd("summon slayercraft:stray_demon " + (6 * Math.cos(i)) + " -60 " + (6 * Math.sin(i))); });
        for (int i = 0; i < 6; i++) add(25, () -> server(p -> {
            List<StrayDemon> all = demons(p);
            long n = all.stream().filter(d -> d.getTarget() == p).count();
            check(n <= 2 && n > 0, all.size() + " about, and " + n + " of them after him");
        }));
        add(2, () -> shot("p0_two_of_six"));
        // one of the great ones comes, and the rest are gone
        add(50, () -> cmd("summon slayercraft:lower_two 0 -60 12"));
        add(2, () -> server(p -> check(demons(p).size() == 1 && demons(p).getFirst() instanceof Moon, "nothing stays near one of the Twelve")));
        add(10, () -> server(p -> check(StrayDemon.moonNear(p.level(), 60, 60, Moon.REALM), "and nothing will come")));
        add(10, SmokeDriver::clearDemons);
    }

    // ---------------------------------------------------------------- what a rank is worth
    private static void strength() {
        add(10, () -> server(p -> check(p.getMaxHealth() == 20 && Reg.data(p).rank().edge() == 1, "ten hearts to begin with")));
        add(30, () -> server(p -> { Reg.data(p).merit = 300; Reg.data(p).dirty = true; }));
        until(() -> ClientState.data.rank() == Rank.KINOTO, 60, "Kinoto");
        add(90, () -> server(p -> check(p.getMaxHealth() == 20 + 2 * Rank.KINOTO.hearts() && p.getMaxHealth() >= 60, "health of a Kinoto: " + p.getMaxHealth())));
        add(4, () -> shot("p1_hearts"));
        for (String k : new String[]{"stray", "brute", "bloater"}) {
            add(16, () -> { clearDemons(); cmd("tp @s 0.5 -60 0.5 0 12"); look(0, 12); cmd("summon slayercraft:stray_demon 0.5 -60 2.5 {Kind:\"" + k + "\",Rotation:[180f,0f],NoAI:1b}"); });
            add(14, SmokeDriver::click);
            add(1, () -> MC.options.keyAttack.setDown(false));
            later("one swing for a " + k, () -> MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().allMatch(d -> d.severed() || !d.isAlive()));
            if (k.equals("brute")) add(1, () -> shot("p1_one_swing"));
        }
        add(20, SmokeDriver::clearDemons);
    }

    // ---------------------------------------------------------------- each of them
    private static void moon(DemonKind k) {
        String n = k.id().replace("lower_", "").replace("upper_", "u");
        add(10, () -> { clearDemons(); cmd("tp @s 0.5 -60 0.5 0 2"); });
        add(16, () -> { look(0, 2); cmd("summon slayercraft:" + k.id() + " 0.5 -60 4.0 {Rotation:[180f,0f],NoAI:1b}"); });
        add(1, () -> shot("p2_" + n + "_near"));
        add(16, () -> cmd("kill @e[type=slayercraft:" + k.id() + "]", "tp @s 0.5 -60 0.5 0 2"));
        for (MoonFight.Art a : MoonFight.of(k)) {
            add(12, () -> { clearDemons(); cmd("tp @s 0.5 -60 0.5 0 4"); look(0, 4); });
            double far = a == MoonFight.Art.FOLD || a == MoonFight.Art.SLAM ? 3 : a == MoonFight.Art.BACK ? 3 : 9;
            add(8, () -> { cmd("summon slayercraft:" + k.id() + " 0.5 -60 " + (.5 + far) + " {Rotation:[180f,0f]}"); });
            add(1, () -> server(p -> { Moon m = one(p); if (m != null) m.show(a, p); }));
            int[] when = switch (a) { case CAGE -> new int[]{16, 34, 43}; case ROLL -> new int[]{20, 32, 50}; case JUGGLE, SHOWER -> new int[]{14, 26, 36}; case CRADLE -> new int[]{16, 30, 46}; case LIFT -> new int[]{12, 20, 40}; case HERD -> new int[]{14, 28, 38}; case HUSH -> new int[]{18, 30, 38}; case POINT -> new int[]{14, 20, 34}; case STRAIGHT -> new int[]{6, 9, 12}; case FIRST -> new int[]{5, 8, 11}; case STEP -> new int[]{6, 11, 16}; case CATACLYSM -> new int[]{28, 41, 62}; case STATUE -> new int[]{20, 40, 46}; case FOREST -> new int[]{16, 28, 42}; case WOOD, DROWN, TIDE, BREATH -> new int[]{20, 29, 36}; case DISORDER, HALO, SECOND, FLURRY, SCHOOL, GARDEN, NET, REAPER, SICKLES -> new int[]{16, 27, 40}; case CROSS -> new int[]{12, 22, 30}; default -> new int[]{10, 18, 23}; };
            int was = 0;
            for (int i = 0; i < when.length; i++) {
                int j = i;
                add(when[i] - was, () -> {});
                add(0, () -> server(p -> { Moon m = one(p); if (m != null) log(String.format(java.util.Locale.ROOT, "SMOKE where %s %s %d: %.1f ahead, %.1f aside, %.1f up", n, a, j, m.getZ() - p.getZ(), m.getX() - p.getX(), m.getY() - p.getY())); }));
                add(0, () -> { look(0, 4); shot("p3_" + n + "_" + a.name().toLowerCase(java.util.Locale.ROOT) + "_" + (char) ('a' + j)); });
                was = when[i];
            }
            add(24, () -> {});
        }
        cost(n);
        // left to itself, against somebody who only stands there
        add(8, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("tp @s 0.5 -60 0.5 0 8"); });
        add(4, () -> cmd("summon slayercraft:" + k.id() + " 0.5 -60 9.5"));
        java.util.Set<String> used = new java.util.HashSet<>();
        for (int i = 0; i < 50; i++) {
            int j = i;
            add(8, () -> server(p -> { Moon m = one(p); if (m != null && !m.move().isEmpty()) used.add(m.move()); }));
            if (i % 12 == 6) add(1, () -> shot("p4_" + n + "_" + j / 12));
        }
        add(1, () -> check(used.size() >= 2, n + " chose for itself: " + used));
        add(4, () -> camera(CameraType.FIRST_PERSON));
    }

    private static void asleep() {
        add(20, () -> { clearDemons(); cmd("tp @s 0.5 -60 0.5 0 4"); });
        add(12, () -> server(p -> Arts.sleep(p, 100)));
        add(1, () -> shot("p5_asleep"));
        later("asleep", () -> ClientState.asleep > ClientState.tick);
        add(3, () -> server(p -> check(com.messickmedia.slayercraft.breath.Forms.cast(p, com.messickmedia.slayercraft.breath.Form.byId(0)) != 0, "and cannot breathe a form")));
        for (int i = 0; i < 11; i++) { add(2, SmokeDriver::click); add(2, () -> MC.options.keyAttack.setDown(false)); }
        later("he fought it off", () -> ClientState.asleep <= ClientState.tick);
        add(20, () -> {});
    }

    // ---------------------------------------------------------------- three times at the neck
    private static void fallen() {
        add(14, () -> { clearDemons(); cmd("tp @s 0.5 -60 0.5 0 4", "summon slayercraft:lower_five 0.5 -60 3.5"); });
        for (int i = 0; i < 3; i++) {
            int n = i;
            add(4, () -> server(p -> { Moon m = one(p); check(m.lives() == 3 - n, "its neck must be reached " + (3 - n) + " more"); m.breakStance(p, StrayDemon.BROKEN); }));
            add(3, () -> server(p -> Duel.neckCut(p, one(p), false)));
            add(26, () -> shot("p6_neck_" + n));
        }
        add(80, () -> {});
        later("Lower Five has fallen, and it is remembered", () -> (ClientState.data.moons >> 1 & 1) == 1);
        add(2, () -> shot("p6_fallen"));
    }

    private static void mission() {
        add(60, () -> cmd("title @s clear"));
        later("the crow names the weakest he has not beaten", () -> ClientState.data.nextMoon() == DemonKind.LOWER_SIX);
        add(10, () -> server(p -> { Reg.data(p).moons = 1; Reg.data(p).lowerSix = 1; Reg.data(p).dirty = true; }));
        later("and then the next", () -> ClientState.data.nextMoon() == DemonKind.LOWER_FIVE);
        add(20, () -> MC.setScreen(new com.messickmedia.slayercraft.client.CrowScreen()));
        add(30, () -> {});
        add(2, () -> shot("p7_crow"));
        add(4, () -> MC.setScreen(null));
        add(10, () -> cmd("slayer mission moon"));
        until(() -> ClientState.data.mission != null, 100, "he is sent after her");
        add(4, () -> check(ClientState.data.mission.moon == DemonKind.LOWER_FIVE, "Lower Five it is"));
        add(20, () -> cmd("tp @s " + ClientState.data.missionAt.getX() + " -60 " + ClientState.data.missionAt.getZ()));
        until(() -> !MC.level.getEntitiesOfClass(Moon.class, MC.player.getBoundingBox().inflate(40)).isEmpty(), 200, "and there she is");
        add(24, () -> {});
        add(2, () -> shot("p7_meets_you"));
    }

    private static List<StrayDemon> demons(ServerPlayer p) { return p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(60), StrayDemon::isAlive); }
    private static Moon one(ServerPlayer p) { return p.level().getEntitiesOfClass(Moon.class, p.getBoundingBox().inflate(40), Moon::isAlive).stream().findFirst().orElse(null); }

    private MoonScene() {}
}
