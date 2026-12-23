package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.TurnScreen;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.combat.Kin;
import com.messickmedia.slayercraft.combat.Ranks;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Blood;
import com.messickmedia.slayercraft.data.Rank;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.Moon;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.Swordsman;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.add;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.camera;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.check;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cmd;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cost;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.later;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.log;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.look;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.server;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.shot;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.until;

/** CI only: the mark, the corps, the king's blood and everything a demon can do. "dark" plays the six dark breathings, "blood" the rest. */
final class BloodScene {
    private static final Minecraft MC = Minecraft.getInstance();
    private static float hp;

    static void scene() {
        add(80, () -> {
            MC.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule keepInventory true", "time set 13400", "weather clear", "difficulty normal", "tp @s 0.5 -60 0.5 0 5", "kill @e[type=!player]");
        });
        add(10, () -> server(p -> {
            p.getInventory().setItem(0, NichirinKatana.make(BladeSpec.WATER_BLUE, 100));
            var d = Reg.data(p);
            d.stage = Stage.LEARN;
            for (Style s : Style.breathings()) d.forms(s, s.count());
            d.use(Style.WATER);
            d.merit = 900;
            d.moons = 1;
            d.lowerSix = 1;
            d.rank = Rank.HASHIRA.ordinal() - 1;
            d.dirty = true;
            com.messickmedia.slayercraft.anim.Ef.grantSkills(p);
            com.messickmedia.slayercraft.anim.Ef.battleStance(p);
        }));
        add(10, () -> cmd("effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:regeneration infinite 4 true"));
        if ("dark".equals(System.getProperty("slayercraft.scene"))) dark();
        else {
            mark();
            corps();
            turn();
            kin();
            arts();
            sun();
            patrol();
            seat();
            vial();
        }
        add(20, () -> { log("SMOKE OK"); MC.stop(); });
    }

    // ---------------------------------------------------------------- the mark
    private static void mark() {
        add(4, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(0, 4); });
        until(() -> ClientState.data.rank() == Rank.HASHIRA, 120, "he is a Hashira");
        for (int i = 0; i < 4; i++) { int j = i; add(5, () -> shot("s1_comes_" + (char) ('a' + j))); }
        later("and has the mark", () -> ClientState.WORN.get(MC.player.getId()) instanceof Net.Worn w && w.marked());
        add(230, () -> cmd("title @s clear"));
        later("asleep while nothing happens", () -> !ClientState.WORN.get(MC.player.getId()).awake());
        float[] edge = new float[2];
        add(2, () -> server(p -> edge[0] = Reg.data(p).edge()));
        for (Style s : Style.breathings()) {
            add(4, () -> server(p -> { SlayerData d = Reg.data(p); d.use(s); d.dirty = true; }));
            add(8, () -> { look(0, 4); });
            if (s == Style.WATER || s == Style.FLAME) add(2, () -> shot("s2_sleeps_" + s.id()));
        }
        for (Style s : Style.breathings()) {
            add(2, () -> server(p -> { SlayerData d = Reg.data(p); d.use(s); d.dirty = true; d.lastCombat = p.level().getGameTime(); }));
            add(30, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(0, 4); });
            add(2, () -> shot("s3_wakes_" + s.id()));
            if (s == Style.THUNDER) {
                add(8, () -> camera(CameraType.THIRD_PERSON_BACK));
                add(2, () -> shot("s3_wakes_back"));
                add(8, () -> camera(CameraType.FIRST_PERSON));
                add(2, () -> shot("s3_wakes_eye"));
            }
        }
        later("awake in a fight", () -> ClientState.WORN.get(MC.player.getId()).awake());
        add(2, () -> server(p -> { edge[1] = Reg.data(p).edge(); check(edge[1] > edge[0] * 1.2, "and he hits harder: " + edge[0] + " then " + edge[1]); }));
        add(4, () -> server(p -> Reg.data(p).use(Style.WATER)));
    }

    // ---------------------------------------------------------------- the corps
    private static void corps() {
        add(10, () -> {
            clear();
            camera(CameraType.FIRST_PERSON);
            cmd("tp @s 0.5 -60 0.5 0 6");
            MC.options.hideGui = true;
            for (int i = 0; i < 12; i++) cmd(String.format(Locale.ROOT, "summon slayercraft:swordsman %.1f -60 %.1f {Style:\"%s\",Tier:%db,Name:%db,NoAI:1b,Rotation:[180f,0f]}", (i % 6 - 2.5) * 1.35 + .5, i < 6 ? 5.0 : 7.2, Style.breathings()[i % 6].id(), i % 6 == 5 ? 2 : i / 6, i / 6 + i % 6 * 2));
        });
        add(30, () -> {});
        add(2, () -> shot("s4_corps"));
        add(4, () -> { MC.options.hideGui = false; clear(); });
        add(4, () -> cmd("summon slayercraft:swordsman 0.5 -60 3.0 {Style:\"flame\",Tier:0b,Name:2b}", "summon slayercraft:swordsman 2.5 -60 4.0 {Style:\"water\",Tier:1b,Name:5b}", "summon slayercraft:swordsman -1.5 -60 4.0 {Style:\"thunder\",Tier:2b,Name:8b}"));
        add(20, () -> server(p -> {
            List<Swordsman> all = men(p);
            check(all.size() == 3, "three of them");
            for (Swordsman s : all) for (int i = 0; i < 3; i++) { s.invulnerableTime = 0; s.hurt(p.damageSources().playerAttack(p), 30); Duel.formHit(p, s, Form.byId(0), 30, 30, 0); }
        }));
        add(4, () -> shot("s4_hit"));
        add(40, () -> server(p -> {
            for (Swordsman s : men(p)) check(s.getHealth() == s.getMaxHealth() && s.getTarget() == null, s.tier() + " takes no harm from a slayer and does not turn on him");
        }));
        add(4, () -> cmd("summon slayercraft:stray_demon 0.5 -60 9.5"));
        until(() -> men().stream().anyMatch(NichirinKatana::holding), 100, "they draw on a demon");
        for (int i = 0; i < 5; i++) { int j = i; add(8, () -> shot("s4_fight_" + (char) ('a' + j))); }
        until(() -> SmokeDriver.demon() == null || SmokeDriver.demon().deathTime > 0 || SmokeDriver.demon().severed(), 500, "and kill it without his help");
        add(40, () -> {});
    }

    // ---------------------------------------------------------------- the king's blood
    private static void turn() {
        add(10, () -> { clear(); camera(CameraType.THIRD_PERSON_FRONT); cmd("tp @s 0.5 -60 0.5 0 6", "title @s clear"); look(0, 6); });
        add(4, () -> server(p -> p.getInventory().setItem(3, new ItemStack(Reg.KINGS_BLOOD.get()))));
        add(8, () -> MC.player.getInventory().selected = 3);
        add(4, () -> shot("s5_vial"));
        add(4, () -> MC.options.keyUse.setDown(true));
        until(() -> ClientState.data.nature == SlayerData.UNCHOSEN, 140, "he drinks it, and it takes hold");
        add(1, () -> MC.options.keyUse.setDown(false));
        for (int i = 0; i < 9; i++) { int j = i; add(6, () -> shot("s5_turn_" + (char) ('a' + j))); }
        until(() -> MC.screen instanceof TurnScreen, 80, "it asks what he wants to be");
        add(26, () -> {});
        add(2, () -> shot("s5_choose"));
        add(3, () -> ((TurnScreen) MC.screen).take(SlayerData.DARK));
        add(3, () -> shot("s5_choose_sure"));
        add(3, () -> ((TurnScreen) MC.screen).take(SlayerData.DARK));
        until(() -> ClientState.data.nature == SlayerData.DARK, 40, "a demon with dark Water");
        add(6, () -> { MC.player.getInventory().selected = 0; look(0, 6); });
        add(3, () -> shot("s5_chosen"));
        add(40, () -> cmd("title @s clear"));
        add(4, () -> shot("s5_body_dark"));
        add(4, () -> server(p -> check(p.getMaxHealth() >= 78, "he has " + p.getMaxHealth() + " health")));
        add(4, () -> server(p -> check(!Reg.data(p).marked(), "and no mark any more")));
        for (int n = 2; n < 4; n++) {
            int k = n;
            add(4, () -> server(p -> Kin.become(p, k, null)));
            add(20, () -> look(0, 6));
            add(3, () -> shot("s5_body_" + (k == 2 ? "thorn" : "shadow")));
            add(10, () -> { camera(CameraType.THIRD_PERSON_BACK); });
            add(3, () -> shot("s5_back_" + (k == 2 ? "thorn" : "shadow")));
            add(4, () -> camera(CameraType.THIRD_PERSON_FRONT));
        }
        add(4, () -> server(p -> Kin.become(p, SlayerData.DARK, Style.WATER)));
        add(10, () -> MC.setScreen(new com.messickmedia.slayercraft.client.CrowScreen()));
        add(30, () -> {});
        add(2, () -> shot("s5_crow"));
        add(4, () -> MC.setScreen(null));
    }

    // ---------------------------------------------------------------- who fights him now
    private static void kin() {
        add(10, () -> { clear(); camera(CameraType.THIRD_PERSON_BACK); cmd("effect clear @s minecraft:resistance", "effect clear @s minecraft:regeneration", "tp @s 0.5 -60 0.5 0 10"); look(0, 10); });
        add(4, () -> { for (int i = 0; i < 4; i++) cmd("summon slayercraft:stray_demon " + (i * 1.5 - 1.7) + " -60 4.5"); });
        add(70, () -> server(p -> { for (StrayDemon d : demons(p)) check(d.getTarget() == null, "a demon lets him be"); hp = p.getHealth(); for (StrayDemon d : demons(p)) d.hurt(p.damageSources().playerAttack(p), 1); }));
        add(2, () -> shot("s6_kin"));
        add(80, () -> server(p -> { for (StrayDemon d : demons(p)) check(d.getTarget() != p, "even after he hit it"); check(p.getHealth() >= p.getMaxHealth() - .1f, "and he is not hurt"); }));
        add(10, () -> { clear(); cmd("summon slayercraft:swordsman 0.5 -60 8.0 {Style:\"flame\",Tier:1b,Name:3b}", "summon slayercraft:swordsman 3.5 -60 8.0 {Style:\"serpent\",Tier:0b,Name:4b}"); });
        until(() -> men().stream().anyMatch(NichirinKatana::holding), 100, "a slayer draws on him");
        float[] low = {999};
        for (int i = 0; i < 24; i++) { int j = i; add(8, () -> server(p -> low[0] = Math.min(low[0], p.getHealth() / p.getMaxHealth()))); if (i % 4 == 1) add(1, () -> shot("s6_slayer_" + j / 4)); add(1, () -> server(p -> { if (p.getHealth() < p.getMaxHealth() * .3) { log("SMOKE worn down after " + j * 10 + " ticks of standing still"); p.setHealth(p.getMaxHealth()); } })); }
        add(1, () -> check(low[0] < .97, "and cuts him: down to " + low[0]));
        add(1, () -> check(low[0] > .10, "without it being over at once"));
        // he kills one, and takes what it knew
        add(4, () -> server(p -> { SlayerData d = Reg.data(p); d.forms(Style.FLAME, 0); d.taken[Style.FLAME.ordinal()] = 0; d.dirty = true; hp = d.blood; for (Swordsman s : men(p)) { s.invulnerableTime = 0; s.setHealth(1); s.hurt(p.damageSources().playerAttack(p), 60); s.invulnerableTime = 0; if (s.isAlive()) s.hurt(Reg.damage(p.level(), Reg.ROT, p), 200); } }));
        add(6, () -> shot("s6_feed"));
        add(20, () -> server(p -> { SlayerData d = Reg.data(p); check(d.blood > hp, "their blood is his: " + d.blood); check(d.forms(Style.FLAME) == 1, "and so is the first form of Flame"); d.forms(Style.FLAME, Style.FLAME.count()); }));
        add(40, () -> cmd("title @s clear"));
    }

    // ---------------------------------------------------------------- forms
    private static float before;

    private static void targets(String... at) {
        for (int i = 0; i < at.length; i++) cmd("summon slayercraft:swordsman " + at[i] + " {Style:\"" + Style.breathings()[(i * 2 + 1) % 6].id() + "\",Tier:2b,Name:" + (i + 3) + "b,NoAI:1b,Rotation:[180f,0f]}");
    }

    private static void play(Style s, Form f, String name, CameraType cam, int[] at) {
        add(28, () -> { clear(); camera(cam); cmd("title @s clear", "tp @s 0.5 -60 0.5 0 " + (cam == CameraType.FIRST_PERSON ? 6 : 16), "effect give @s minecraft:resistance infinite 4 true"); look(0, cam == CameraType.FIRST_PERSON ? 6 : 16); });
        add(16, () -> targets("0.5 -60 4.2", "2.4 -60 5.6", "-1.6 -60 5.2"));
        add(2, () -> server(p -> { SlayerData d = Reg.data(p); d.use(s); d.breath = d.maxBreath(); d.busyUntil = 0; d.dirty = true; for (Swordsman w : men(p)) w.stagger(120); before = (float) men(p).stream().mapToDouble(LivingEntity::getHealth).sum(); check(Forms.cast(p, f) == Forms.OK, name + " is let loose"); }));
        for (int i = 0; i < at.length; i++) { int j = i; add(i == 0 ? at[0] : at[i] - at[i - 1] - 1, () -> {}); add(1, () -> shot(name + "_" + (char) ('a' + j))); }
        int last = Math.max(4, f.length + 14 - at[at.length - 1]);
        add(last, () -> {});
        add(2, () -> server(p -> { float now = (float) men(p).stream().mapToDouble(LivingEntity::getHealth).sum(); log(String.format(Locale.ROOT, "SMOKE %s took %.0f", name, before - now)); if (!harmless(f)) check(now < before - 1, name + " cuts"); }));
    }

    /** Forms that turn blows or hide him: they need not hurt anyone. */
    private static boolean harmless(Form f) { return f == Form.UNDERSTEP || f == Form.BLESSED_RAIN; }

    private static void dark() {
        add(4, () -> server(p -> { Kin.become(p, SlayerData.DARK, Style.WATER); Reg.data(p).blood = 40; Kin.check(p); }));
        for (Style s : Style.breathings()) {
            for (Form f : s.forms()) {
                int n = Math.max(12, f.length);
                play(s, f, "t_" + s.id() + "_" + (f.index + 1), CameraType.THIRD_PERSON_BACK, new int[]{Math.max(4, n / 5), Math.max(8, n * 2 / 5), Math.max(12, n * 3 / 5), Math.max(17, n * 4 / 5 + 2)});
            }
            play(s, s.form(0), "t_" + s.id() + "_eye", CameraType.FIRST_PERSON, new int[]{5, 10});
            cost("dark " + s.id());
        }
        // what each of them leaves behind
        add(30, () -> { clear(); cmd("title @s clear"); });
        add(4, () -> server(p -> { check(p.getMaxHealth() > 60, "he has a demon's health"); p.removeAllEffects(); p.setHealth(20); Reg.data(p).lastHurt = p.level().getGameTime() + 400; Reg.data(p).use(Style.WATER); hp = 20; }));
        add(12, () -> { cmd("tp @s 0.5 -60 0.5 0 10"); targets("0.5 -60 3.2", "2.0 -60 3.6"); });
        add(2, () -> server(p -> { SlayerData d = Reg.data(p); d.breath = d.maxBreath(); d.busyUntil = 0; Forms.cast(p, Form.byId(0)); }));
        add(30, () -> server(p -> check(p.getHealth() > hp + 1, "his cuts feed him: " + p.getHealth())));
    }

    private static void arts() {
        for (int n = SlayerData.THORN; n <= SlayerData.SHADOW; n++) {
            int k = n;
            Style s = n == SlayerData.THORN ? Style.THORN : Style.SHADOW;
            add(4, () -> server(p -> { Reg.data(p).blood = 65; Kin.become(p, k, null); p.getInventory().selected = 5; Kin.check(p); check(Reg.data(p).forms(s) == 4, "all four of " + s.id() + " at 65 blood"); }));
            add(8, () -> MC.player.getInventory().selected = 5);
            add(170, () -> cmd("title @s clear"));
            int[][] at = s == Style.THORN ? new int[][]{{6, 8, 11, 15}, {6, 9, 13, 18, 26}, {4, 10, 16, 20, 24, 30}, {10, 16, 22, 30, 46, 70, 96}} : new int[][]{{4, 8, 12, 17}, {5, 9, 14, 20, 26}, {6, 10, 15, 21, 28, 33}, {8, 14, 22, 34, 56, 84}};
            for (Form f : s.forms()) play(s, f, "u_" + s.id() + "_" + (f.index + 1), CameraType.THIRD_PERSON_BACK, at[f.index]);
            for (Form f : s.forms()) play(s, f, "u_" + s.id() + "_" + (f.index + 1) + "_eye", CameraType.FIRST_PERSON, new int[]{at[f.index][1], at[f.index][3]});
            cost(s.id());
        }
        add(10, () -> { clear(); MC.player.getInventory().selected = 0; cmd("title @s clear"); });
    }

    // ---------------------------------------------------------------- the sun
    private static void sun() {
        add(10, () -> { camera(CameraType.THIRD_PERSON_BACK); cmd("effect clear @s", "time set 1000", "tp @s 0.5 -60 0.5 0 10"); });
        add(4, () -> server(p -> { p.setHealth(p.getMaxHealth()); hp = p.getMaxHealth(); }));
        add(56, () -> {});
        add(1, () -> shot("s7_sun"));
        add(2, () -> server(p -> check(p.getHealth() < hp * .95, "the sun burns him: " + p.getHealth() + " of " + hp)));
        add(4, () -> cmd("fill -2 -56 -2 3 -56 3 minecraft:oak_planks"));
        add(20, () -> server(p -> hp = p.getHealth()));
        add(40, () -> server(p -> check(p.getHealth() > hp, "not under a roof")));
        add(6, () -> server(p -> { SlayerData d = Reg.data(p); d.seats = 0xFFF; d.blood = 130; d.dirty = true; Kin.check(p); check(d.standing() == Blood.UPPER_ONE, "twelve seats make him Upper One"); }));
        add(4, () -> cmd("fill -2 -56 -2 3 -56 3 minecraft:air"));
        add(10, () -> server(p -> { p.setHealth(p.getMaxHealth() - 5); hp = p.getHealth(); }));
        add(70, () -> server(p -> check(p.getHealth() >= hp, "and then the sun cannot touch him")));
        add(6, () -> server(p -> { SlayerData d = Reg.data(p); d.seats = 0; d.blood = 65; d.bloodRank = 0; d.dirty = true; }));
        add(110, () -> cmd("time set 13400", "title @s clear", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:resistance infinite 4 true"));
    }

    // ---------------------------------------------------------------- work for a demon
    private static void patrol() {
        add(6, () -> server(p -> Kin.become(p, SlayerData.DARK, Style.WATER)));
        add(6, () -> cmd("slayer mission hunt"));
        until(() -> ClientState.data.mission != null, 100, "the crow knows of a patrol");
        add(20, () -> cmd("tp @s " + ClientState.data.missionAt.getX() + " -60 " + ClientState.data.missionAt.getZ()));
        until(() -> men().size() >= 3, 300, "and there they are");
        add(20, () -> camera(CameraType.THIRD_PERSON_BACK));
        for (int i = 0; i < 4; i++) { int j = i; add(10, () -> shot("s8_patrol_" + (char) ('a' + j))); }
        add(2, () -> server(p -> hp = Reg.data(p).blood));
        for (int i = 0; i < 6; i++) add(12, () -> server(p -> { for (Swordsman s : men(p)) { s.invulnerableTime = 0; s.hurt(Reg.damage(p.level(), Reg.ROT, p), 2000); } }));
        until(() -> ClientState.data.mission == null, 260, "the patrol is dead and the hunt is over");
        add(10, () -> server(p -> check(Reg.data(p).blood >= hp + 10, "it paid in blood: " + hp + " to " + Reg.data(p).blood)));
        add(60, () -> shot("s8_done"));
    }

    private static void seat() {
        add(20, () -> server(p -> { SlayerData d = Reg.data(p); d.blood = 125; d.dirty = true; Kin.check(p); check(d.standing() == Blood.CHOSEN, "Chosen of the King"); check(d.nextMoon() == DemonKind.LOWER_SIX, "the first seat is Lower Six"); }));
        add(110, () -> {});
        add(6, () -> cmd("title @s clear", "slayer mission moon"));
        until(() -> ClientState.data.mission != null, 100, "he goes for a seat");
        add(20, () -> cmd("tp @s " + ClientState.data.missionAt.getX() + " -60 " + ClientState.data.missionAt.getZ()));
        until(() -> moon() != null, 300, "Lower Six is there");
        until(() -> moon() != null && moon().isAggressive(), 200, "and fights him for it");
        add(30, () -> shot("s9_seat"));
        neck();
        until(() -> (ClientState.data.seats & 1) != 0, 260, "the seat is his");
        add(20, () -> server(p -> check(Reg.data(p).standing() == Blood.LOWER_SIX, "and so is the name")));
        add(80, () -> shot("s9_taken"));
        add(4, () -> {});
    }

    private static void neck() {
        for (int i = 0; i < 9; i++) {
            add(4, () -> server(p -> { Moon m = one(p); if (m != null && !m.severed()) m.breakStance(p, StrayDemon.BROKEN); }));
            add(3, () -> server(p -> { Moon m = one(p); if (m != null && !m.severed()) Duel.neckCut(p, m, false); }));
            add(44, () -> {});
        }
    }

    private static void vial() {
        add(10, () -> { clear(); cmd("title @s clear", "slayer human", "tp @s 0.5 -60 0.5 0 5"); });
        later("human again", () -> !ClientState.data.demon());
        add(10, () -> cmd("summon slayercraft:upper_six 0.5 -60 6.5"));
        add(30, () -> server(p -> { p.getInventory().setItem(3, ItemStack.EMPTY); p.getInventory().clearContent(); p.getInventory().setItem(0, NichirinKatana.make(BladeSpec.WATER_BLUE, 100)); }));
        neck();
        add(120, () -> shot("s9_vial"));
        add(10, () -> server(p -> check(p.getInventory().contains(new ItemStack(Reg.KINGS_BLOOD.get())) || !p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12), e -> e.getItem().is(Reg.KINGS_BLOOD.get())).isEmpty(), "an Upper Moon leaves the king's blood")));
    }

    // ---------------------------------------------------------------- who is about
    private static void clear() {
        server(p -> {
            List<Entity> all = new ArrayList<>();
            p.serverLevel().getAllEntities().forEach(all::add);
            for (Entity e : all) if (e instanceof StrayDemon || e instanceof Swordsman || e instanceof ItemEntity) e.discard();
        });
    }

    private static List<Swordsman> men(ServerPlayer p) { return p.level().getEntitiesOfClass(Swordsman.class, p.getBoundingBox().inflate(48), Swordsman::isAlive); }
    private static List<Swordsman> men() { return MC.level.getEntitiesOfClass(Swordsman.class, MC.player.getBoundingBox().inflate(48), Swordsman::isAlive); }
    private static List<StrayDemon> demons(ServerPlayer p) { return p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(48), StrayDemon::isAlive); }
    private static Moon one(ServerPlayer p) { return p.level().getEntitiesOfClass(Moon.class, p.getBoundingBox().inflate(48), Moon::isAlive).stream().findFirst().orElse(null); }
    private static Moon moon() { return MC.level.getEntitiesOfClass(Moon.class, MC.player.getBoundingBox().inflate(48), Moon::isAlive).stream().findFirst().orElse(null); }

    private BloodScene() {}
}
