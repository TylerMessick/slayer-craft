package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.Band;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Input;
import com.messickmedia.slayercraft.client.SquadScreen;
import com.messickmedia.slayercraft.client.fx.MistFx;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.messickmedia.slayercraft.world.Squads;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.AbstractClientPlayer;

import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.add;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.check;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cmd;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.later;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.log;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.look;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.shot;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.until;

/** CI only: two players on a dedicated server. The host gives the orders, watches the guest and takes the pictures; the guest does as he is told. */
final class CoopScene {
    private static final Minecraft MC = Minecraft.getInstance();
    static final String SCENE = System.getProperty("slayercraft.scene", "");
    static final boolean HOST = SCENE.equals("host"), GUEST = SCENE.equals("guest");

    static void connect() { ConnectScreen.startConnecting(new TitleScreen(), MC, ServerAddress.parseString("localhost"), new ServerData("smoke", "localhost", ServerData.Type.OTHER), false, null); }

    private static AbstractClientPlayer other() { return MC.level.players().stream().filter(p -> p != MC.player).findFirst().orElse(null); }

    static void host() {
        until(() -> other() != null, 12000, "two players on a dedicated server");
        add(20, () -> cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "time set 6000", "weather clear", "difficulty normal", "kill @e[type=!player]",
                "clear @a", "item replace entity @a hotbar.0 with slayercraft:nichirin_katana", "effect give @a minecraft:regeneration infinite 3 true"));
        add(10, () -> cmd("tp @a 0.5 -60 0.5", "fill -14 -60 -6 14 -42 20 minecraft:air"));
        add(10, () -> { for (String who : new String[]{"@s", "Guest"}) for (Style s : Style.breathings()) cmd("execute as " + who + " run slayer style " + s.id(), "execute as " + who + " run slayer forms " + s.count()); });
        add(40, () -> { MC.player.getInventory().selected = 0; cmd("tp Guest 0.5 -60 6.5 90 0", "tp @s 0.5 -60 0.5 0 6"); look(0, 6); });
        later("synced from the server", () -> ClientState.data.style == Style.SERPENT && ClientState.data.forms() == 5 && NichirinKatana.holding(MC.player));
        later("sees what the other one wears", () -> ClientState.WORN.get(other().getId()) != null && ClientState.WORN.get(other().getId()).wrap() == Style.SERPENT.wrap && NichirinKatana.holding(other()));
        later("both crows are here", () -> com.messickmedia.slayercraft.client.Crow.count() == 2);
        // he walks, runs, stands still and draws, all on his own; we watch for ten seconds
        add(1, () -> cmd("tell Guest walk"));
        for (int i = 0; i < 10; i++) { int k = i; add(18, () -> { var o = other(); if (o != null) { var v = o.position().subtract(MC.player.position()); look((float) Math.toDegrees(Math.atan2(-v.x, v.z)), 6); } }); add(1, () -> shot("c1_guest_" + (char) ('a' + k))); }
        for (Form f : new Form[]{Form.THUNDERCLAP, Form.ZIGZAG, Form.COIL_CHOKE}) {
            add(30, () -> { cmd("kill @e[type=slayercraft:stray_demon]", "execute as Guest run slayer style " + f.style.id(), "tp Guest -4.5 -60 7.5 -90 0", "tp @s 0.5 -60 0.5 0 6", "execute as @a run slayer breath", "summon slayercraft:stray_demon -1.5 -60 7.5 {Rotation:[90f,0f],NoAI:1b}"); look(0, 6); });
            float[] hp = {0};
            add(f == Form.THUNDERCLAP ? 11 : f == Form.ZIGZAG ? 29 : 36, () -> { hp[0] = health(); cmd("tell Guest cast " + f.ordinal()); });
            add(3, () -> shot("c2_guest_" + f.clip + "_a"));
            add(30, () -> shot("c2_guest_" + f.clip + "_b"));
            later("the guest's " + f.clip + " is seen and cuts", () -> health() < hp[0]);
        }
        later("neither has cut the other", () -> MC.player.getHealth() > 19 && other() != null && other().getHealth() > 19);
        later("his rank is known here", () -> ClientState.WORN.get(other().getId()).rank() >= 0);
        // both on one demon at the same moment
        add(40, () -> { cmd("kill @e[type=slayercraft:stray_demon]", "execute as @a run slayer style flame", "tp Guest 2.8 -60 6.5 90 0", "tp @s 0.5 -60 4.0 0 6", "execute as @a run slayer breath", "summon slayercraft:stray_demon 0.5 -60 6.5 {Rotation:[180f,0f],NoAI:1b,Kind:\"brute\"}"); look(0, 6); });
        float[] hp = {0};
        add(8, () -> { hp[0] = health(); MC.options.setCameraType(CameraType.THIRD_PERSON_BACK); cmd("tell Guest cast " + Form.BLAZING_UNIVERSE.ordinal()); Input.cast(Form.BLAZING_UNIVERSE); });
        add(30, () -> shot("c3_both"));
        add(2, () -> log("SMOKE both cut one demon: " + hp[0] + " to " + health()));
        add(2, () -> { cmd("execute as Guest run slayer style mist"); });
        add(20, () -> cmd("tell Guest cast " + Form.SEA_OF_CLOUDS.ordinal()));
        add(26, () -> shot("c4_guest_mist"));
        later("still unhurt by a friend", () -> MC.player.isAlive() && MC.player.getHealth() > 19);
        later("his mist lies on our ground too", () -> MistFx.banks() > 0);
        squadAndDuel();
        // death, and another dimension and back
        add(30, () -> cmd("effect clear @a", "kill Guest"));
        add(60, () -> cmd("item replace entity Guest hotbar.0 with slayercraft:nichirin_katana", "execute in minecraft:the_nether run forceload add 0 0", "execute in minecraft:the_nether run fill -3 99 -3 3 104 3 minecraft:air", "execute in minecraft:the_nether run fill -3 98 -3 3 99 3 minecraft:stone", "execute in minecraft:the_nether run tp @s 0.5 100 0.5"));
        add(80, () -> check(MistFx.banks() == 0, "nothing of the overworld's effects follows into the nether"));
        add(60, () -> cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5 0 6"));
        until(() -> MC.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && MC.player.getY() < -50, 1200, "back in the overworld");
        add(20, () -> cmd("tp Guest 0.5 -60 6.5 180 0"));
        until(() -> other() != null && ClientState.WORN.get(other().getId()) != null, 600, "he is there");
        add(40, () -> shot("c5_after_death"));
        later("forms are kept, and he is seen with his katana again", () -> ClientState.data.forms(Style.FLAME) == 6 && other() != null && ClientState.WORN.get(other().getId()) != null);
        add(20, () -> log("SMOKE OK"));
        add(20, () -> cmd("stop"));
        add(1, MC::stop);
    }

    private static void squadAndDuel() {
        add(20, () -> { cmd("kill @e[type=slayercraft:stray_demon]", "effect clear @a", "execute as @a run slayer style serpent", "tp Guest 0.5 -60 3.4 180 0", "tp @s 0.5 -60 0.5 0 6"); MC.options.setCameraType(CameraType.FIRST_PERSON); look(0, 6); });
        // a friend cannot be cut, not even by the sword itself
        add(20, () -> Input.cast(Form.WINDING_SLASH));
        add(30, () -> cmd("damage Guest 6 minecraft:player_attack by @s"));
        add(20, () -> {});
        later("no friendly fire", () -> other().getHealth() >= other().getMaxHealth() - .1f);
        // together
        add(10, () -> SquadScreen.send(Squads.INVITE, other().getUUID()));
        add(20, () -> cmd("tell Guest squad"));
        until(() -> Band.MATES.size() == 1, 200, "a squad of two");
        add(20, () -> MC.setScreen(new SquadScreen()));
        add(3, () -> shot("c6_squad_screen"));
        add(6, () -> MC.setScreen(null));
        add(20, () -> cmd("tp Guest 6.5 -60 40.5 180 0", "fill -4 -60 10 14 -55 10 minecraft:stone"));
        add(20, () -> look(-10, 2));
        add(2, () -> shot("c6_through_a_wall"));
        later("his mark is drawn, behind a wall", () -> Band.drawn == 1);
        add(10, () -> look(120, 2));
        add(2, () -> shot("c6_behind"));
        later("and at the edge when he is behind", () -> Band.drawn == 1);
        // no dojo, no duel
        add(10, () -> { cmd("fill -4 -60 10 14 -55 10 minecraft:air", "tp Guest 0.5 -60 3.0 180 0"); look(0, 6); });
        add(20, () -> SquadScreen.send(Squads.DUEL, other().getUUID()));
        add(10, () -> cmd("tell Guest duel"));
        later("no duel away from a dojo", () -> Band.foe == null);
        add(40, () -> cmd("summon slayercraft:water_teacher 5.5 -60 6.5 {Style:\"serpent\",NoAI:1b,Rotation:[120f,0f]}"));
        later("the teacher makes it a dojo", () -> Band.dojo);
        add(20, () -> SquadScreen.send(Squads.DUEL, other().getUUID()));
        add(20, () -> cmd("tell Guest duel"));
        until(() -> Band.foe != null, 200, "a duel is agreed");
        add(10, () -> shot("c7_countdown"));
        add(70, () -> {});
        add(1, () -> shot("c7_begin"));
        float[] was = {0};
        add(15, () -> { was[0] = other().getHealth(); cmd("tp Guest 0.5 -60 3.0 180 0", "tp @s 0.5 -60 0.5 0 6"); look(0, 6); Input.cast(Form.WINDING_SLASH); });
        add(20, () -> shot("c7_cut"));
        later("in a duel it cuts, a little", () -> other().getHealth() < was[0] && other().getHealth() > was[0] * .3f);
        add(10, () -> cmd("tell Guest cast " + Form.WINDING_SLASH.ordinal()));
        add(40, () -> cmd("damage Guest 200 minecraft:player_attack by @s"));
        add(6, () -> shot("c7_won"));
        add(10, () -> {});
        later("nobody died, and both are whole again", () -> Band.foe == null && other().isAlive() && other().getHealth() >= was[0] - .1f && MC.player.getHealth() >= 19.9f);
        add(20, () -> cmd("damage Guest 6 minecraft:player_attack by @s"));
        later("and friends again", () -> other().getHealth() >= was[0] - .1f);
        add(10, () -> SquadScreen.send(Squads.LEAVE, net.minecraft.Util.NIL_UUID));
        add(20, () -> cmd("kill @e[type=slayercraft:water_teacher]", "title @a clear", "effect give @a minecraft:regeneration infinite 3 true"));
        later("left the squad", () -> Band.MATES.isEmpty());
    }

    private static float health() { return (float) MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(24)).stream().mapToDouble(StrayDemon::getHealth).sum(); }

    // ---------------------------------------------------------------- the guest
    private static int walking;

    /** A whisper from the host. */
    static void told(String s) {
        int i = s.indexOf("cast ");
        if (i >= 0) { MC.player.getInventory().selected = 0; Input.cast(Form.byId(Integer.parseInt(s.substring(i + 5).trim()))); }
        else if (s.contains("squad")) SquadScreen.send(Squads.JOIN, net.minecraft.Util.NIL_UUID);
        else if (s.contains("duel")) SquadScreen.send(Squads.DUEL, Band.duel == null ? net.minecraft.Util.NIL_UUID : Band.duel);
        else if (s.contains("walk")) walking = 200;
    }

    static void guestTick() {
        if (MC.player.isDeadOrDying()) MC.player.respawn();
        if (walking <= 0) return;
        int t = 200 - walking--;
        MC.player.getInventory().selected = 0;
        MC.options.keyUp.setDown(t < 70);
        MC.player.setSprinting(t > 30 && t < 70);
        MC.options.keyShift.setDown(t > 72 && t < 84);
        MC.options.keyAttack.setDown(t > 188 && t < 191);
        if (t == 35) MC.player.setYRot(-90);
        if (walking == 0) MC.options.keyAttack.setDown(false);
    }

    private CoopScene() {}
}
