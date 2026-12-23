package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Drills;
import com.messickmedia.slayercraft.client.Input;
import com.messickmedia.slayercraft.client.SquadScreen;
import com.messickmedia.slayercraft.client.SwitchScreen;
import com.messickmedia.slayercraft.combat.Path;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Drill;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.TrainingBoulder;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.teacher;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.total;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.until;

/** CI only: what is new in this version, on its own client, for a slayer who already knows Water. */
final class FreshScene {
    private static final Minecraft MC = Minecraft.getInstance();
    static final int[][] SERPENT_AT = {{5, 8, 11, 14, 16, 19}, {5, 7, 9, 11, 14}, {7, 13, 19, 25, 31, 34}, {8, 10, 12, 15, 18}, {8, 14, 20, 27, 34, 39, 42, 45}};

    static void scene() {
        add(80, () -> {
            MC.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "time set 6000", "weather clear", "difficulty normal", "tp @s 0.5 -60 0.5 0 5", "kill @e[type=!player]", "slayer style water", "slayer forms 3");
        });
        add(10, () -> server(p -> { p.getInventory().setItem(0, NichirinKatana.make(BladeSpec.WATER_BLUE, 100)); Reg.data(p).stage = Stage.LEARN; }));
        add(10, () -> cmd("effect give @s minecraft:night_vision infinite 0 true"));
        switching();
        training();
        serpent();
        demons();
        road();
        sleep();
        add(10, () -> { log("SMOKE OK"); MC.stop(); });
    }

    private static void talk() { add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND)); }

    // ---------------------------------------------------------------- nothing changes his breathing but he himself
    private static void switching() {
        add(20, () -> { look(0, 5); cmd("summon slayercraft:water_teacher 0.5 -60 3.2 {Style:\"serpent\",Rotation:[180f,0f],NoAI:1b}"); });
        add(4, () -> shot("n0_serpent_teacher"));
        add(4, () -> server(p -> { Reg.data(p).practice(Reg.data(p).lesson().task, 3); Reg.data(p).train(Drill.of(Reg.data(p).lesson()).drill()); }));
        int[] had = {0};
        talk();
        add(2, () -> { shot("n0_learn_or_switch"); had[0] = ClientState.data.progress(Style.WATER); });
        later("talking changes nothing", () -> ClientState.data.style == Style.WATER && ClientState.data.forms(Style.WATER) == 3 && had[0] == 3);
        add(12, () -> press(0));
        add(1, () -> SmokeDriver.log("SMOKE demons spawn check " + com.messickmedia.slayercraft.entity.DemonKind.values().length));
        until(() -> ClientState.data.forms(Style.SERPENT) == 1, 160, "learned the first serpent form");
        add(80, () -> cmd("title @s clear"));
        later("and still breathes water, with its lesson where it was", () -> ClientState.data.style == Style.WATER && ClientState.data.progress(Style.WATER) == had[0] && NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.WATER.wrap);
        add(6, () -> Input.cast(Form.WINDING_SLASH));
        add(6, () -> Input.send(Net.SELECT, Form.WINDING_SLASH.ordinal()));
        later("a form of another breathing does not change him", () -> ClientState.data.style == Style.WATER);
        add(4, () -> net.minecraft.client.KeyMapping.click(Input.STYLE.getKey()));
        add(6, () -> {});
        later("the key only asks", () -> MC.screen instanceof SwitchScreen && ClientState.data.style == Style.WATER);
        add(4, () -> { if (MC.screen instanceof SwitchScreen s) s.pick(Style.SERPENT); });
        add(4, () -> shot("n0_switch"));
        later("picking one is not yet yes", () -> ClientState.data.style == Style.WATER);
        add(10, () -> { if (MC.screen instanceof SwitchScreen s) s.yes(); });
        later("yes is yes", () -> ClientState.data.style == Style.SERPENT && NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.SERPENT.wrap && ClientState.data.forms(Style.WATER) == 3 && ClientState.data.progress(Style.WATER) == had[0]);
        talk();
        add(2, () -> shot("n0_lesson_needs_training"));
        later("a gourd to train with", () -> MC.player.getInventory().hasAnyMatching(s -> s.is(Reg.GOURD.get())));
        add(6, () -> MC.setScreen(null));
    }

    // ---------------------------------------------------------------- meditation, the gourd, the boulder
    private static void training() {
        for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            add(20, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT); cmd("tp @s 20.5 -60 0.5 30 6"); look(30, 6); server(p -> { p.getInventory().clearContent(); p.getInventory().setItem(0, NichirinKatana.make(Style.SERPENT.wrap, 100)); p.getInventory().setItem(1, new ItemStack(Reg.GOURD.get())); Reg.data(p).gourds = eye ? 6 : 0; Reg.data(p).lastCombat = -200; }); });
            add(12, () -> MC.player.getInventory().selected = 1);
            add(2, () -> shot(eye ? "n1_fp_gourd_held" : "n1_gourd_held"));
            add(4, () -> MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND));
            until(() -> { if (Drills.kind == Drill.GOURD) Drills.forced = Drills.now(); return Drills.count >= 2; }, 300, "blows into the gourd" + (eye ? ", a giant one" : ""));
            add(2, () -> shot(eye ? "n1_fp_gourd_a" : "n1_gourd_a"));
            int[] g = {0};
            add(0, () -> server(p -> g[0] = Reg.data(p).gourds));
            until(() -> { if (Drills.kind == Drill.GOURD) Drills.forced = Drills.now(); return Drills.kind == Drill.NONE; }, 500, "and it bursts");
            add(1, () -> shot(eye ? "n1_fp_gourd_burst" : "n1_gourd_burst"));
            add(30, () -> Drills.forced = null);
            add(2, () -> server(p -> check(Reg.data(p).gourds == g[0] + 1, "one gourd more: " + Reg.data(p).gourds)));
        }
        later("the lesson's training is counted", () -> ClientState.data.trained(Style.SERPENT) == 1);
        // the stone
        for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            add(20, () -> { clearDemons(); server(p -> p.level().getEntitiesOfClass(TrainingBoulder.class, p.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard)); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); MC.player.getInventory().selected = 0; cmd("tp @s 40.5 -60 0.5 0 5", "summon slayercraft:training_boulder 40.5 -60 3.5"); look(0, 5); });
            add(2, () -> shot(eye ? "n2_fp_boulder" : "n2_boulder"));
            add(12, () -> MC.gameMode.interact(MC.player, rock(), InteractionHand.MAIN_HAND));
            add(16, () -> {});
            add(1, () -> shot(eye ? "n2_fp_poised" : "n2_poised"));
            int[] n = {0};
            until(() -> {
                Drills.forced = Drills.kind == Drill.BOULDER && Drills.now();
                if (Drills.forced) n[0] = 1;
                else if (n[0] > 0 && ++n[0] == 11 && Drills.count == 2) shot(eye ? "n2_fp_cut" : "n2_cut");
                return Drills.count >= 6;
            }, 500, "three clean cuts");
            add(20, () -> Drills.forced = false);
            add(1, () -> shot(eye ? "n2_fp_cracked" : "n2_cracked"));
            until(() -> { Drills.forced = Drills.kind == Drill.BOULDER && Drills.now(); return Drills.kind == Drill.NONE; }, 300, "the last one goes through");
            add(3, () -> { Drills.forced = null; shot(eye ? "n2_fp_split_a" : "n2_split_a"); });
            add(6, () -> shot(eye ? "n2_fp_split_b" : "n2_split_b"));
            add(30, () -> {});
            add(6, () -> shot(eye ? "n2_fp_split_c" : "n2_split_c"));
            later("it lies in two", () -> rock() != null && rock().split());
        }
        // and nothing at all
        add(20, () -> { cmd("setblock 60 -60 0 slayercraft:meditation_mat", "tp @s 60.5 -59.8 -1.5 0 20", "effect give @s minecraft:instant_damage"); camera(CameraType.FIRST_PERSON); look(0, 20); });
        add(4, () -> shot("n3_mat"));
        float[] f = {0};
        add(110, () -> server(p -> f[0] = Reg.data(p).fought));
        add(14, () -> MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(60.5, -59.85, .5), Direction.UP, new BlockPos(60, -60, 0), false)));
        later("sits, and is seen from outside", () -> Drills.kind == Drill.MEDITATE && !MC.options.getCameraType().isFirstPerson());
        add(1, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(20, 12); });
        for (int i = 0; i < 3; i++) { int k = i; int[] left = {50}; until(() -> { Drills.forced = Drills.now(); return --left[0] <= 0; }, 60, "breathing"); add(0, () -> shot("n3_meditate_" + (char) ('a' + k))); }
        until(() -> { Drills.forced = Drills.now(); return Drills.count >= 2; }, 400, "two good breaths");
        add(1, () -> shot("n3_meditate_ring"));
        add(4, () -> server(p -> check(Reg.data(p).fought > f[0] + 150, "his concentration deepens: " + f[0] + " to " + Reg.data(p).fought)));
        until(() -> { Drills.forced = Drills.now(); return Drills.kind == Drill.NONE; }, 700, "five breaths, and he gets up");
        add(20, () -> { Drills.forced = null; camera(CameraType.FIRST_PERSON); });
        add(2, () -> cmd("setblock 60 -60 0 minecraft:air", "effect clear @s", "effect give @s minecraft:night_vision infinite 0 true"));
    }

    private static TrainingBoulder rock() { return MC.level.getEntitiesOfClass(TrainingBoulder.class, MC.player.getBoundingBox().inflate(8)).stream().findFirst().orElse(null); }

    // ---------------------------------------------------------------- the sixth breathing
    private static void serpent() {
        add(24, () -> { clearDemons(); cmd("tp @s 80.5 -60 0.5 0 5"); look(0, 5); });
        add(30, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.2 {Style:\"serpent\",Rotation:[180f,0f],NoAI:1b}"));
        for (Form f : Style.SERPENT.forms()) {
            int n = f.index + 1;
            if (n == 1) continue;
            add(6, () -> cmd("slayer lesson"));
            talk();
            if (n == 5) add(2, () -> shot("n4_talk5"));
            add(12, () -> press(0));
            until(() -> ClientState.data.forms(Style.SERPENT) == n, 160, "learned serpent form " + n);
            add(f.length + 26, () -> cmd("title @s clear"));
        }
        later("serpent is mastered", () -> ClientState.data.style == Style.SERPENT && ClientState.data.stage == Stage.MASTER);
        talk();
        add(2, () -> shot("n4_master"));
        add(6, () -> MC.setScreen(null));
        add(8, () -> { clearDemons(); Input.forceStance = true; });
        add(3, () -> shot("n4_strip"));
        add(10, () -> Input.forceStance = false);
        cost("before");
        SmokeDriver.formsByTeacher(Style.SERPENT, SERPENT_AT);
        for (Form f : Style.SERPENT.forms()) for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            int[] t = SERPENT_AT[f.index];
            add(40, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set " + (eye ? 6000 : 13000), "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 0.5 40 " + (eye ? 5 : 14), "slayer breath"); });
            add(20, () -> { double d = f == Form.SLITHERING ? 1.7 : 1.2;
                cmd("summon slayercraft:stray_demon " + (60.5 - 2.1 * d) + " -60 " + (.5 + 2.5 * d) + " {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon " + (60.5 - 3.6 * d) + " -60 " + (.5 + 3.0 * d) + " {Rotation:[-140f,0f],NoAI:1b}");
                if (f == Form.SLITHERING) cmd("summon slayercraft:stray_demon 55.0 -60 1.5 {Rotation:[-140f,0f],NoAI:1b}");
                look(40, eye ? 5 : 14); });
            float[] hp = {0, 0};
            add(t[0], () -> { hp[0] = total(); Input.cast(f); });
            for (int i = 0; i < t.length; i++) {
                int k = i;
                add(i + 1 < t.length ? t[i + 1] - t[i] - 1 : 0, () -> { shot((eye ? "n6_fp_serpent" : "n5_serpent") + (f.index + 1) + (char) ('a' + k)); if (bound() > 0) hp[1] = 1; });
            }
            add(f.length - t[t.length - 1] + 6, () -> {});
            add(0, () -> { check(total() < hp[0], "serpent form " + (f.index + 1) + (eye ? " from the eye" : "") + " hurt demons: " + hp[0] + " to " + total()); if (f == Form.COIL_CHOKE) check(hp[1] > 0, "and coils one up"); });
            add(0, () -> { double r = MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(12)).stream().mapToDouble(d -> d.position().subtract(MC.player.position()).horizontalDistance()).min().orElse(9); log("SMOKE ends " + String.format(java.util.Locale.ROOT, "%.2f", r) + " from the nearest"); });
        }
        cost("serpent forms");
        // the bind, on a live one, and the small snake on an ordinary cut
        add(40, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("time set 13200", "tp @s 60.5 -60 40.5 0 10", "effect give @s minecraft:resistance infinite 4 true"); look(0, 10); });
        add(20, () -> cmd("summon slayercraft:stray_demon 60.5 -60 43.2 {Rotation:[180f,0f]}"));
        double[] at = {0, 0};
        add(12, () -> server(p -> { StrayDemon d = one(p); at[0] = d.getX(); at[1] = d.getZ(); d.coil(p, 4); check(d.bound(), "four turns hold it"); }));
        add(4, () -> shot("n7_bound"));
        add(6, () -> server(p -> { StrayDemon d = one(p); check(d.bound() && Math.hypot(d.getX() - at[0], d.getZ() - at[1]) < .4 && !d.attacking(), "it cannot move or strike"); }));
        add(40, () -> {});
        add(2, () -> server(p -> check(!one(p).bound(), "and then it is free")));
        add(10, () -> { clearDemons(); cmd("tp @s 60.5 -60 60.5 0 10"); look(0, 10); });
        add(6, SmokeDriver::click);
        for (int i = 0; i < 16; i++) { int k = i; add(1, () -> shot("n7_swing_" + (char) ('a' + k))); }
        add(2, () -> MC.options.keyAttack.setDown(false));
        add(20, () -> {});
    }

    private static StrayDemon one(net.minecraft.server.level.ServerPlayer p) { return p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(24)).getFirst(); }

    private static int bound() { return (int) MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().filter(StrayDemon::bound).count(); }

    // ---------------------------------------------------------------- four more of them
    private static void demons() {
        add(30, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); MC.options.hideGui = true; cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 2 true", "time set 13600", "tp @s 20.5 -60 -30.5 0 6"); look(0, 6); });
        String line = "NoAI:1b,Invulnerable:1b}";
        add(40, () -> cmd("summon slayercraft:stray_demon 23.0 -60 -26.4 {Kind:\"lasher\",Rotation:[155f,0f]," + line, "summon slayercraft:stray_demon 21.3 -60 -26.0 {Kind:\"sinker\",Rotation:[165f,0f]," + line,
                "summon slayercraft:stray_demon 19.7 -60 -26.2 {Kind:\"spitter\",Rotation:[190f,0f]," + line, "summon slayercraft:stray_demon 18.2 -60 -26.8 {Kind:\"gnawer\",Rotation:[205f,0f]," + line,
                "summon slayercraft:stray_demon 24.6 -60 -25.6 {Kind:\"bloater\",Rotation:[150f,0f]," + line, "summon slayercraft:stray_demon 16.8 -60 -26.4 {Kind:\"biter\",Rotation:[210f,0f]," + line));
        add(3, () -> shot("n8_four"));
        add(10, () -> MC.options.hideGui = false);
        SmokeDriver.live("lasher", "LASH", 6, 9, 14, 15, 17, 20);
        SmokeDriver.live("sinker", "DIG", 8, 4, 9, 15);
        until(() -> { StrayDemon d = SmokeDriver.live(); return d != null && d.move().equals("UNDER"); }, 60, "it is under the ground");
        add(14, () -> check(SmokeDriver.live().under() && SmokeDriver.live().isInvulnerableTo(SmokeDriver.live().damageSources().generic()), "where nothing reaches it"));
        add(1, () -> shot("n8_under"));
        until(() -> { StrayDemon d = SmokeDriver.live(); return d != null && d.move().equals("RISE") && !d.under(); }, 160, "it comes up");
        add(4, () -> {});
        add(3, () -> shot("n8_rise_a"));
        add(4, () -> shot("n8_rise_b"));
        SmokeDriver.live("spitter", "SPIT", 7, 13, 18, 26, 36, 60);
        SmokeDriver.live("gnawer", "GNAW", 4, 5, 9, 14);
        SmokeDriver.live("bloater", "BLOAT", 7, 13, 18, 30, 45);
        SmokeDriver.live("biter", "GNAW", 4, 9);
        cost("small demons");
        add(10, () -> server(p -> {
            for (int i = 0; i < 40; i++) {
                StrayDemon d = Reg.DEMON.get().create(p.serverLevel());
                d.setKind(DemonKind.values()[5 + i % 6]);
                d.moveTo(p.position().add(0, 0, 3));
                p.serverLevel().addFreshEntity(d);
                d.breakStance(p, 200);
                com.messickmedia.slayercraft.combat.Duel.neckCut(p, d, false);
                if (d.isAlive()) log("SMOKE FAIL a " + d.kind() + " outlives its neck");
            }
        }));
        add(20, () -> shot("n8_heads"));
        add(60, () -> { clearDemons(); cmd("title @s clear"); });
    }

    // ---------------------------------------------------------------- compasses, and a teacher who comes along
    private static void road() {
        add(20, () -> { cmd("time set 6000", "tp @s 0.5 -60 100.5 0 5", "effect clear @s"); look(0, 5); server(p -> { for (Style s : Style.breathings()) p.getInventory().setItem(1 + s.ordinal(), new ItemStack(Reg.COMPASSES.get(s).get())); }); });
        for (Style s : Style.breathings()) {
            add(6, () -> MC.player.getInventory().selected = 1 + s.ordinal());
            add(75, () -> MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND));
            until(() -> com.messickmedia.slayercraft.item.DojoCompass.target(MC.player.getInventory().getItem(1 + s.ordinal())) != null, 700, "the needle of " + s.id() + " settles");
            if (s.ordinal() % 3 == 0) add(1, () -> shot("n9_compass_" + s.id()));
            add(1, () -> server(p -> {
                var at = com.messickmedia.slayercraft.item.DojoCompass.target(p.getInventory().getItem(1 + s.ordinal()));
                check(at != null && com.messickmedia.slayercraft.world.Teachers.taught(p.serverLevel(), new net.minecraft.world.level.ChunkPos(at.pos())) == s, "the " + s.id() + " compass points to " + (at == null ? "nothing" : at.pos().toShortString()));
            }));
        }
        add(10, () -> { MC.player.getInventory().selected = 0; cmd("summon slayercraft:water_teacher 0.5 -60 103.5 {Style:\"serpent\",Rotation:[180f,0f]}"); });
        talk();
        add(4, () -> shot("n9_travel_buttons"));
        add(10, () -> { Input.send(Net.TRAVEL, BreathTeacher.COME); MC.setScreen(null); });
        later("he comes along", () -> teacher() != null && MC.player.getUUID().equals(teacher().leader()));
        add(20, () -> MC.options.keyUp.setDown(true));
        add(50, () -> MC.player.setSprinting(true));
        add(30, () -> MC.options.keyUp.setDown(false));
        later("he keeps up", () -> teacher() != null && teacher().distanceTo(MC.player) < 14);
        add(20, () -> { cmd("tp @s 0.5 -60 180.5 180 5"); look(180, 5); });
        until(() -> teacher() != null && teacher().distanceTo(MC.player) < 14, 100, "left behind, he catches up");
        add(20, () -> shot("n9_teacher_follows"));
        // far off, where he cannot have walked
        add(20, () -> cmd("tp @s 900.5 -60 0.5 0 5"));
        until(() -> teacher() != null && MC.player.getUUID().equals(teacher().leader()), 400, "even a long way off he turns up again");
        add(40, () -> cmd("tp @s 0.5 -60 180.5 180 5"));
        add(60, () -> {});
        until(() -> teacher() != null && MC.player.getUUID().equals(teacher().leader()), 400, "and again");
        for (int i = 0; i < 3; i++) {
            int j = i;
            add(30 + 7 * i, () -> cmd("tp @s 900.5 -60 " + (j * 300) + ".5 0 5"));
            add(40, () -> {});
            until(() -> teacher() != null && MC.player.getUUID().equals(teacher().leader()), 400, "there, time " + (j + 2));
            add(30 + 7 * i, () -> cmd("tp @s 0.5 -60 180.5 180 5"));
            add(40, () -> {});
            until(() -> teacher() != null && MC.player.getUUID().equals(teacher().leader()), 400, "and back, time " + (j + 2));
        }
        add(60, () -> {});
        later("and there is only one of him", () -> MC.level.getEntitiesOfClass(BreathTeacher.class, MC.player.getBoundingBox().inflate(48), t -> MC.player.getUUID().equals(t.leader())).size() == 1);
        talk();
        add(2, () -> shot("n9_stay_or_home"));
        add(10, () -> { Input.send(Net.TRAVEL, BreathTeacher.STAY); MC.setScreen(null); });
        later("he stays when asked", () -> teacher() != null && teacher().leader() == null);
        add(4, () -> net.minecraft.client.KeyMapping.click(Input.SQUAD.getKey()));
        add(8, () -> {});
        add(2, () -> shot("n9_squad_alone"));
        later("the squad opens", () -> MC.screen instanceof SquadScreen);
        add(4, () -> MC.setScreen(null));
    }

    // ---------------------------------------------------------------- a slayer sleeps by day
    private static void sleep() {
        add(20, () -> { clearDemons(); cmd("gamerule doDaylightCycle true", "time set 3000", "gamemode survival @s", "tp @s 0.5 -60 240.5 0 30", "setblock 0 -60 242 minecraft:red_bed[part=foot,facing=south]", "setblock 0 -60 243 minecraft:red_bed[part=head,facing=south]"); look(0, 30); });
        add(20, () -> MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(.5, -59.5, 242.5), Direction.UP, new BlockPos(0, -60, 242), false)));
        later("lies down in broad daylight", () -> MC.player.isSleeping());
        until(() -> !MC.player.isSleeping(), 300, "and gets up again");
        add(40, () -> {});
        add(2, () -> { long t = MC.level.getDayTime(); check(t >= 13000 && t < 13400, "at nightfall of the same day: " + t); shot("na_nightfall"); });
        add(10, () -> MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(.5, -59.5, 242.5), Direction.UP, new BlockPos(0, -60, 242), false)));
        add(10, () -> {});
        until(() -> !MC.player.isSleeping(), 300, "a night's sleep as well");
        add(40, () -> {});
        add(2, () -> { long t = MC.level.getDayTime(); check(t >= 24000 && t < 24400, "still ends in the morning: " + t); });
    }

    private FreshScene() {}
}
