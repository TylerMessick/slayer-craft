package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.block.ForgeBlockEntity;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.client.fx.MistFx;
import com.messickmedia.slayercraft.client.ClientState;
import com.messickmedia.slayercraft.client.Input;
import com.messickmedia.slayercraft.client.fx.WaterFx;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** CI only (-Dslayercraft.smoke=true): plays the path from ingots to the Fifth Form through the same calls a player's clicks make, checks each step and takes pictures. */
@EventBusSubscriber(modid = SlayerCraft.ID, value = Dist.CLIENT)
public final class SmokeDriver {
    public static final boolean ON = Boolean.getBoolean("slayercraft.smoke");
    private static final Minecraft MC = Minecraft.getInstance();

    record Step(int delay, Runnable run) {}

    static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static boolean started, built;
    private static float breathAt;
    private static int title, wait, maxCubes, hammerWait;
    private static final BlockPos FORGE = new BlockPos(2, -60, 3);

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        if (!ON) return;
        if (!started) {
            if (MC.screen instanceof AccessibilityOnboardingScreen) MC.setScreen(new TitleScreen());
            else if (MC.screen instanceof TitleScreen && ++title > 20) {
                started = true;
                log("SMOKE begin");
                if (CoopScene.HOST || CoopScene.GUEST) { CoopScene.connect(); return; }
                MC.createWorldOpenFlows().createFreshLevel("smoke", new LevelSettings("smoke", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(77L, true, false), r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow("villages".equals(System.getProperty("slayercraft.scene")) || "perf".equals(System.getProperty("slayercraft.scene")) ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
            }
            return;
        }
        if (CoopScene.GUEST && built && MC.level == null) { log("SMOKE OK"); MC.stop(); return; }
        if (CoopScene.HOST && !built && MC.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen && ++title % 100 == 0) CoopScene.connect();      // the server is still starting
        if (CoopScene.GUEST && !built && MC.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen && ++title % 100 == 0) CoopScene.connect();
        if (MC.level == null || MC.player == null) return;
        if (CoopScene.GUEST && built) CoopScene.guestTick();
        if (MC.screen != null && !MC.screen.getClass().getName().contains("slayercraft") && !MC.screen.getClass().getName().startsWith("xaero.map") && !(MC.screen instanceof net.minecraft.client.gui.screens.InBedChatScreen)) {
            if (built) MC.setScreen(null);
            return;
        }
        if (!built) {
            built = true;
            log("SMOKE in world");
            if ("villages".equals(System.getProperty("slayercraft.scene"))) VillageTour.scene();
            else if ("perf".equals(System.getProperty("slayercraft.scene"))) PerfScene.scene();
            else if (System.getProperty("slayercraft.scene", "").matches("moons|uppers|roll")) MoonScene.scene();
            else if (System.getProperty("slayercraft.scene", "").matches("blood|dark")) BloodScene.scene();
            else if ("fresh".equals(System.getProperty("slayercraft.scene"))) FreshScene.scene();
            else if (CoopScene.HOST) CoopScene.host();
            else if (!CoopScene.GUEST) scene();
        }
        maxCubes = Math.max(maxCubes, WaterFx.cubesAlive());
        if (wait > 0) { wait--; return; }
        Step s = STEPS.poll();
        if (s == null) return;
        try {
            s.run.run();
        } catch (Throwable t) {
            log("SMOKE FAIL step threw " + t);
            SlayerCraft.LOG.error("smoke step failed", t);
        }
        wait = s.delay;
    }

    @SubscribeEvent
    static void heard(net.neoforged.neoforge.client.event.ClientChatReceivedEvent e) { if (ON && CoopScene.GUEST) CoopScene.told(e.getMessage().getString()); }

    /** What effects cost since last asked. */
    static void cost(String what) { add(0, () -> { double[] c = WaterFx.cost(); log("SMOKE cost " + what + ": " + String.format(java.util.Locale.ROOT, "%.3f ms average, %.2f ms worst, over %.0f frames", c[0], c[1], c[2])); }); }

    // ---------------------------------------------------------------- helpers
    static void add(int wait, Runnable r) { STEPS.add(new Step(wait, r)); }
    static void cmd(String... c) { for (String s : c) MC.player.connection.sendCommand(s); }
    static void check(boolean ok, String what) { log((ok ? "SMOKE ok " : "SMOKE FAIL ") + what); }
    static void later(String what, BooleanSupplier ok) { add(0, () -> check(ok.getAsBoolean(), what)); }

    static void shot(String n) {
        MC.gui.getChat().clearMessages(false);
        Screenshot.grab(MC.gameDirectory, n + ".png", MC.getMainRenderTarget(), m -> {});
        log("SMOKE shot " + n);
    }

    static void server(Consumer<ServerPlayer> r) {
        var s = MC.getSingleplayerServer();
        s.execute(() -> {
            try { r.accept(s.getPlayerList().getPlayer(MC.player.getUUID())); }
            catch (Throwable t) { log("SMOKE FAIL server step threw " + t); SlayerCraft.LOG.error("smoke", t); }
        });
    }

    static void until(BooleanSupplier c, int max, String what) {
        int[] left = {max};
        Runnable[] self = new Runnable[1];
        self[0] = () -> {
            if (c.getAsBoolean()) log("SMOKE ok " + what);
            else if (--left[0] <= 0) log("SMOKE FAIL timed out: " + what);
            else STEPS.addFirst(new Step(0, self[0]));
        };
        add(0, self[0]);
    }

    static void look(float yaw, float pitch) {
        var p = MC.player;
        p.setYRot(yaw); p.yRotO = yaw; p.yBodyRot = yaw; p.yBodyRotO = yaw; p.yHeadRot = yaw; p.yHeadRotO = yaw; p.setXRot(pitch); p.xRotO = pitch;
    }

    static void camera(CameraType t) { MC.options.setCameraType(t); }

    static ForgeBlockEntity forge() { return MC.level.getBlockEntity(FORGE) instanceof ForgeBlockEntity f ? f : null; }

    static void useForge() { MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(FORGE).add(0, .4, 0), Direction.UP, FORGE, false)); }

    static void clearDemons() { server(p -> { java.util.List<Entity> all = new java.util.ArrayList<>(); p.serverLevel().getAllEntities().forEach(all::add); for (Entity e : all) if (e instanceof StrayDemon || e instanceof BreathTeacher || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb) e.discard(); }); }

    static StrayDemon demon() { return MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().findFirst().orElse(null); }

    static BreathTeacher teacher() { return MC.level.getEntitiesOfClass(BreathTeacher.class, MC.player.getBoundingBox().inflate(24)).stream().findFirst().orElse(null); }

    static void press(int i) {
        if (MC.screen == null) { log("SMOKE FAIL no dialogue open"); return; }
        ((AbstractButton) MC.screen.children().stream().filter(c -> c instanceof AbstractButton).toList().get(i)).onPress();
    }

    // ---------------------------------------------------------------- the scene
    private static void scene() {
        add(80, () -> {
            MC.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            cmd("gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "time set 1000", "weather clear", "difficulty normal",
                    "tp @s 0.5 -60 0.5 0 10", "kill @e[type=!player]");
        });
        forging();
        moving();
        hunt();
        teacherPart();
        formsByTeacher(Style.WATER, WATER_AT);
        formsByPlayer();
        fight();
        firstPerson();
        sheath();
        demonKinds();
        mist();
        flame();
        thunder();
        insect();
        energy();
        CrowScene.crow();
        CrowScene.six();
        CrowScene.sense();
        world();
        add(10, () -> {
            log("SMOKE max cubes " + maxCubes);
            log("SMOKE OK");
            MC.stop();
        });
    }

    private static void forging() {
        add(10, () -> cmd("setblock 2 -60 3 slayercraft:swordsmith_forge[facing=west]", "setblock 4 -60 3 slayercraft:scarlet_ore", "setblock 4 -59 3 slayercraft:deepslate_scarlet_ore",
                "item replace entity @s hotbar.0 with slayercraft:scarlet_ingot 3", "item replace entity @s hotbar.1 with minecraft:string 4", "tp @s 0.6 -60 3.5 -90 42"));
        add(20, () -> look(-90, 42));
        add(4, () -> shot("01_forge_empty"));
        for (int i = 0; i < 3; i++) add(8, () -> { MC.player.getInventory().selected = 0; useForge(); });
        add(25, () -> shot("02_forge_heating"));
        until(() -> forge() != null && forge().step() == ForgeBlockEntity.Step.HAMMER, 100, "ingots heated");
        for (int b = 0; b < ForgeBlockEntity.BLOWS; b++) {
            int n = b;
            add(0, () -> hammerWait = 0);
            until(() -> {
                ForgeBlockEntity f = forge();
                return ++hammerWait > 9 && f != null && f.blows() == n && Math.abs(f.marker(f.age(0) + 1) - f.zone()) < .03;
            }, 200, "marker reached the bright mark for blow " + (n + 1));
            add(3, SmokeDriver::useForge);
            if (n == 1 || n == 3) add(2, () -> shot("03_forge_blow" + (n + 1)));
        }
        until(() -> forge().step() == ForgeBlockEntity.Step.WRAP, 100, "blade quenched");
        add(6, () -> shot("04_forge_wrap"));
        add(10, () -> { MC.player.getInventory().selected = 1; useForge(); });
        until(() -> MC.player.getInventory().items.stream().anyMatch(NichirinKatana::is), 40, "katana received");
        add(12, () -> {
            for (ItemStack s : MC.player.getInventory().items) if (NichirinKatana.is(s)) log("SMOKE katana quality " + NichirinKatana.spec(s).quality());
        });
        add(12, () -> shot("05_katana_made"));
        later("stage is HUNT after forging", () -> ClientState.data.stage == Stage.HUNT);
        add(6, () -> cmd("title @s clear", "clear @s", "time set 14000", "tp @s 0.5 -60 0.5 0 5"));
        add(6, () -> server(p -> p.getInventory().setItem(0, NichirinKatana.make(BladeSpec.UNDYED, 100))));
        // carried at the hip, then on the back
        add(25, () -> { cmd("time set 6000"); MC.player.getInventory().selected = 4; camera(CameraType.THIRD_PERSON_FRONT); look(35, 8); });
        add(4, () -> shot("06_carry_hip"));
        add(25, () -> { look(35, 8); camera(CameraType.THIRD_PERSON_BACK); Input.send(Net.CARRY, 0); });
        add(4, () -> shot("07_carry_back"));
        add(25, () -> { Input.send(Net.CARRY, 0); MC.player.getInventory().selected = 0; camera(CameraType.THIRD_PERSON_FRONT); look(-30, 8); });
        add(4, () -> shot("08_held"));
        add(8, () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
        add(4, () -> shot("09_first_person"));
    }

    /** Every way of getting about with the blade in hand, seen from outside: Epic Fight lays a second animation over some of these. */
    private static void moving() {
        for (CameraType c : new CameraType[]{CameraType.THIRD_PERSON_BACK, CameraType.FIRST_PERSON}) {
            String n = c.isFirstPerson() ? "09_fp_" : "09_";
            add(6, () -> { camera(c); cmd("tp @s 0.5 -60 -20.5 180 10"); look(180, 10); MC.player.getInventory().selected = 0; });
            add(14, () -> MC.options.keyUp.setDown(true));
            add(2, () -> shot(n + "walk"));
            add(16, () -> MC.player.setSprinting(true));
            add(2, () -> shot(n + "run"));
            add(12, () -> MC.options.keyJump.setDown(true));
            add(8, () -> { MC.options.keyJump.setDown(false); MC.player.setSprinting(false); });
            add(14, () -> MC.options.keyShift.setDown(true));
            add(2, () -> shot(n + "sneak"));
            add(8, () -> { MC.options.keyShift.setDown(false); MC.options.keyUse.setDown(true); });
            add(8, () -> MC.options.keyUse.setDown(false));
            add(8, () -> { MC.options.keyUp.setDown(false); MC.options.keyDown.setDown(true); });
            add(8, () -> { MC.options.keyDown.setDown(false); MC.options.keyLeft.setDown(true); });
            add(6, () -> MC.options.keyLeft.setDown(false));
            later("walked, ran, jumped, sneaked and guarded with the blade out", () -> MC.player.isAlive());
        }
        add(8, () -> { camera(CameraType.FIRST_PERSON); cmd("tp @s 0.5 -60 0.5 0 5"); look(0, 5); });
    }

    private static void hunt() {
        add(6, () -> cmd("time set 14000", "effect give @s minecraft:night_vision infinite 0 true"));
        add(20, () -> cmd("summon slayercraft:stray_demon 0.5 -60 4.0 {Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("10_demon_front"));
        // it burns in the open by day, and gets up again without a Nichirin blade
        add(10, () -> server(p -> { StrayDemon d = p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12)).getFirst(); d.breakStance(p, 200); }));
        add(4, () -> shot("11_demon_broken"));
        add(5, () -> server(p -> Duel.neckCut(p, p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12)).getFirst(), false)));
        add(7, () -> shot("12_neck_cut"));
        add(14, () -> shot("13_head_falls"));
        add(20, () -> shot("14_ash"));
        add(60, () -> {});
        later("became a slayer", () -> ClientState.data.stage == Stage.SEEK);
        later("demon turned to ash", () -> demon() == null);
        later("nearest village found", () -> ClientState.data.goal != null);
        add(4, () -> shot("15_seek_objective"));
        add(20, () -> cmd("gamemode creative @s", "summon slayercraft:stray_demon 0.5 -60 6.0 {Rotation:[180f,0f]}", "time set 6000"));
        add(30, () -> shot("16_sun_burns"));
        until(() -> demon() == null || !demon().isAlive(), 260, "sunlight killed a demon");
        add(10, () -> { clearDemons(); cmd("time set 14000", "title @s clear", "gamemode survival @s"); });
    }

    private static void teacherPart() {
        add(30, () -> cmd("summon slayercraft:water_teacher 0.5 -60 3.6 {Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("20_teacher"));
        add(30, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
        add(4, () -> shot("21_teacher_talk"));
        later("stage is LEARN after meeting", () -> ClientState.data.stage == Stage.LEARN);
        add(0, () -> { if (MC.screen != null) MC.setScreen(null); });
        for (Form f : Style.WATER.forms()) {
            int n = f.ordinal() + 1;
            if (n > 1) add(6, () -> cmd("slayer lesson"));
            add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
            if (n == 3) add(2, () -> shot("22_teacher_lesson3"));
            add(20, () -> press(0));
            if (n == 1) add(1, () -> shot("23_teacher_shows"));
            until(() -> ClientState.data.forms() == n, 160, "learned form " + n);
            if (n == 1) add(1, () -> shot("24_learned"));
            add(75, () -> cmd("title @s clear"));
        }
        later("stage is MASTER", () -> ClientState.data.stage == Stage.MASTER);
        later("blade turned blue", () -> NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == BladeSpec.WATER_BLUE);
        add(8, () -> Input.forceStance = true);
        add(3, () -> shot("25_form_strip"));
        add(10, () -> { Input.forceStance = false; clearDemons(); });
    }

    /** Side view: the teacher performs each form at an angle, over uneven ground, among demons. */
    private static final int[][] WATER_AT = {{7, 9, 13}, {7, 11, 15, 19}, {8, 16, 24, 33}, {8, 15, 22, 29}, {8, 15, 22, 30}},
            MIST_AT = {{6, 8, 12}, {8, 14, 21, 25}, {8, 13, 18}, {6, 9, 14}, {8, 17, 24, 31, 37}, {9, 14, 19, 23}, {10, 16, 25, 34, 38}},
            FLAME_AT = {{6, 8, 10, 14}, {7, 9, 11, 15}, {8, 12, 14, 20}, {7, 13, 18, 26}, {9, 13, 20, 27, 29, 32}, {10, 18, 22, 26, 30, 38}},
            THUNDER_AT = {{5, 9, 10, 11, 13, 17}, {6, 8, 11, 14}, {8, 14, 22, 31}, {9, 12, 15, 21}, {6, 9, 11, 16}, {8, 14, 20, 27, 35, 38, 42}},
            INSECT_AT = {{7, 11, 15, 19}, {5, 8, 9, 13}, {7, 10, 13, 17}, {8, 14, 20, 28, 31}};

    static void formsByTeacher(Style style, int[][] at) {
        String group = style == Style.WATER ? "3" : style == Style.MIST ? "92_side_" : style == Style.SERPENT ? "n4_side_" : style == Style.INSECT ? "e2_side_" : style == Style.THUNDER ? "b2_side_" : "a2_side_";
        for (Form f : style.forms()) {
            add(25, () -> {
                clearDemons();
                MC.options.hideGui = true;
                camera(CameraType.FIRST_PERSON);
                cmd("effect clear @s minecraft:night_vision", "time set 13100", "tp @s 65.2 -60 1.9 90 8");
            });
            add(14, () -> { if (f == Form.FLAME_TIGER || f == Form.RENGOKU || style == Style.THUNDER || style == Style.INSECT || style == Style.SERPENT) cmd("tp @s 66.6 -60 3.4 90 8", "effect give @s minecraft:night_vision infinite 0 true"); cmd("summon slayercraft:water_teacher 60.5 -60 0.5 {Style:\"" + style.id() + "\",Rotation:[-25f,0f],NoAI:1b}", "summon slayercraft:stray_demon 61.6 -60 3.0 {Rotation:[155f,0f],NoAI:1b}", "summon slayercraft:stray_demon 59.6 -60 4.4 {Rotation:[180f,0f],NoAI:1b}"); look(82, 9); });
            add(0, () -> server(p -> {
                BreathTeacher t = p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(16)).getFirst();
                t.setItemInHand(InteractionHand.MAIN_HAND, NichirinKatana.make(style.wrap, 100));
                t.setYRot(-25); t.yBodyRot = t.yHeadRot = -25;
                Forms.perform(t, f);
            }));
            int[] ts = at[f.index];
            add(ts[0], () -> {});
            for (int i = 0; i < ts.length; i++) {
                int k = i;
                add(i + 1 < ts.length ? ts[i + 1] - ts[i] - 1 : 20, () -> shot(group + (f.index + 1) + "_side_" + (char) ('a' + k)));
            }
        }
        add(6, () -> { clearDemons(); MC.options.hideGui = false; });
    }

    /** The player's own casts, from behind, facing 40 degrees off the axis. */
    private static void formsByPlayer() {
        int[][] at = {{6, 9}, {9, 16}, {12, 26}, {12, 21}, {13, 21}};
        for (Form f : Style.WATER.forms()) {
            add(24, () -> { clearDemons(); cmd("tp @s 60.5 -60 0.5 40 14", "slayer breath"); camera(CameraType.THIRD_PERSON_BACK); });
            add(20, () -> { cmd("summon slayercraft:stray_demon 58.6 -60 2.8 {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon 56.6 -60 3.6 {Rotation:[-140f,0f],NoAI:1b}"); look(40, 14); });
            float[] hp = {0};
            add(at[f.ordinal()][0], () -> { hp[0] = total(); Input.cast(f); });
            add(at[f.ordinal()][1] - at[f.ordinal()][0] - 1, () -> shot("4" + (f.ordinal() + 1) + "_cast_a"));
            add(24, () -> shot("4" + (f.ordinal() + 1) + "_cast_b"));
            later("form " + (f.ordinal() + 1) + " hurt demons, spent breath", () -> total() < hp[0] && ClientState.data.breath < SlayerData.MAX_BREATH);
            add(20, () -> {});
        }
        add(4, () -> server(p -> Reg.data(p).breath = 3));
        add(8, () -> { Reg.data(MC.player); server(p -> Reg.data(p).dirty = true); });
        add(4, () -> Input.cast(Form.STRIKING_TIDE));
        add(1, () -> shot("49_no_breath"));
        later("refused without breath", () -> ClientState.refusedWhy == Forms.NO_BREATH);
        // mercy: the Fifth Form ends a broken demon
        add(20, () -> { clearDemons(); cmd("slayer breath", "tp @s 60.5 -60 0.5 0 10"); });
        add(12, () -> { cmd("summon slayercraft:stray_demon 60.5 -60 3.0 {Rotation:[180f,0f],NoAI:1b}"); look(0, 10); });
        add(6, () -> server(p -> p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12)).getFirst().breakStance(p, 200)));
        add(22, () -> Input.cast(Form.BLESSED_RAIN));
        add(10, () -> shot("50_mercy_a"));
        add(40, () -> shot("51_mercy_b"));
        later("mercy ended the demon", () -> demon() == null || demon().severed() || !demon().isAlive());
    }

    static float total() { return (float) MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().mapToDouble(d -> d.getHealth()).sum(); }

    /** A live demon: it comes, it strikes, steel meets claws. */
    private static void fight() {
        add(20, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("tp @s 60.5 -60 0.5 0 12", "effect give @s minecraft:regeneration infinite 3 true"); });
        add(1, () -> cmd("summon slayercraft:stray_demon 60.5 -60 9.0 {Rotation:[180f,0f]}"));
        until(() -> demon() != null && demon().distanceTo(MC.player) < 4.5, 200, "demon hunted the player");
        add(0, () -> shot("60_demon_comes"));
        until(() -> MC.player.hurtTime > 0, 300, "demon landed an attack");
        add(1, () -> shot("61_demon_hits"));
        add(6, () -> server(p -> Duel.clash(p, p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12)).getFirst())));
        add(1, () -> shot("62_clash"));
        add(6, () -> { ClientState.clashPressed = true; Input.send(Net.CLASH, 0); });
        add(1, () -> shot("63_clash_press"));
        add(6, () -> {});
        add(4, () -> { StrayDemon d = demon(); log("SMOKE demon posture " + (d == null ? "gone" : d.posture() + " broken=" + d.broken())); });
        // ordinary cuts with the attack button, Epic Fight's own combo
        add(30, () -> { clearDemons(); cmd("tp @s 60.5 -60 0.5 0 12"); });
        add(10, () -> { cmd("summon slayercraft:stray_demon 60.5 -60 2.6 {Rotation:[180f,0f],NoAI:1b}"); look(0, 12); });
        float[] hp = {0};
        add(0, () -> hp[0] = total());
        for (int i = 0; i < 4; i++) {
            int n = i;
            add(7, () -> { MC.options.keyAttack.setDown(true); net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()); });
            add(6, () -> { MC.options.keyAttack.setDown(false); shot("64_combo_" + (n + 1)); });
        }
        add(10, () -> {});
        add(0, () -> { StrayDemon d = demon(); check(d != null && total() < hp[0] && d.posture() > 0, "ordinary cuts wound and shake its stance: health " + hp[0] + " to " + total() + ", stance " + (d == null ? -1 : d.posture())); });
        // a broken stance, then one ordinary cut takes the head
        add(8, () -> server(p -> p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12)).getFirst().breakStance(p, 200)));
        for (int i = 0; i < 2; i++) {
            add(7, () -> { MC.options.keyAttack.setDown(true); net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()); });
            add(8, () -> MC.options.keyAttack.setDown(false));
        }
        add(4, () -> shot("65_neck_by_blade"));
        later("an ordinary cut takes the head of a broken demon", () -> demon() == null || demon().severed());
        add(20, () -> { camera(CameraType.FIRST_PERSON); clearDemons(); cmd("effect clear @s", "tp @s 60.5 -60 0.5 0 5"); });
    }

    static void click() { MC.options.keyAttack.setDown(true); net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()); }

    /** The view that was broken: the blade must be in sight in every motion. */
    private static void firstPerson() {
        add(20, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("time set 6000", "tp @s 60.5 -60 0.5 40 5", "slayer breath"); });
        add(16, () -> look(40, 5));
        add(1, () -> shot("80_fp_idle"));
        later("first person draws the katana", com.messickmedia.slayercraft.client.FirstPerson::showing);
        add(14, () -> MC.options.keyUp.setDown(true));
        add(5, () -> shot("80_fp_walk_a"));
        add(1, () -> shot("80_fp_walk_b"));
        add(14, () -> MC.player.setSprinting(true));
        add(4, () -> shot("80_fp_run_a"));
        add(1, () -> shot("80_fp_run_b"));
        add(16, () -> MC.options.keyUp.setDown(false));
        add(14, () -> yesman.epicfight.client.input.EpicFightKeyMappings.GUARD.setDown(true));
        add(1, () -> shot("80_fp_guard"));
        later("guard raises the blade in view", () -> com.messickmedia.slayercraft.client.FirstPerson.now().equals("fp_guard"));
        add(14, () -> yesman.epicfight.client.input.EpicFightKeyMappings.GUARD.setDown(false));
        add(4, () -> { MC.player.getInventory().selected = 3; });
        add(6, () -> MC.player.getInventory().selected = 0);
        add(1, () -> shot("80_fp_draw"));
        add(20, () -> cmd("item replace entity @s weapon.offhand with minecraft:torch 4"));
        add(1, () -> shot("80_fp_torch"));
        add(10, () -> cmd("item replace entity @s weapon.offhand with minecraft:air"));
        add(14, () -> { cmd("tp @s 60.5 -60 0.5 40 5", "summon slayercraft:stray_demon 58.3 -60 3.1 {Rotation:[-140f,0f],NoAI:1b,attributes:[{id:\"minecraft:generic.max_health\",base:400}],Health:400f}"); look(40, 5); });
        for (int i = 0; i < 5; i++) {
            int n = i;
            add(6, SmokeDriver::click);
            add(2, () -> { shot("81_fp_combo_" + (n + 1) + "a"); log("SMOKE view " + com.messickmedia.slayercraft.client.FirstPerson.now()); });
            add(1, () -> { MC.options.keyAttack.setDown(false); shot("81_fp_combo_" + (n + 1) + "b"); });
        }
        later("a combo stops at sword's length", () -> { StrayDemon d = demon(); if (d == null) return false; double r = d.position().subtract(MC.player.position()).horizontalDistance(); log("SMOKE distance after combo " + r); return r > 1.2 && Math.abs(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(d.getX() - MC.player.getX()), d.getZ() - MC.player.getZ())) - MC.player.getYRot())) < 80; });
        int[][] at = {{6, 9, 12}, {8, 12, 17}, {8, 16, 25}, {9, 15, 21}, {8, 15, 22}};
        for (Form f : Style.WATER.forms()) {
            add(24, () -> { clearDemons(); cmd("tp @s 60.5 -60 0.5 40 5", "slayer breath"); });
            add(20, () -> { cmd("summon slayercraft:stray_demon 58.6 -60 2.8 {Rotation:[-140f,0f],NoAI:1b}"); look(40, 5); });
            int[] t = at[f.ordinal()];
            add(t[0], () -> Input.cast(f));
            for (int i = 0; i < 3; i++) {
                int k = i;
                add(i < 2 ? t[i + 1] - t[i] - 1 : 24, () -> shot("82_fp_form" + (f.ordinal() + 1) + (char) ('a' + k)));
            }
        }
    }

    private static yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch served(ServerPlayer p) {
        return yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class);
    }

    private static void home(String what, float most) {
        float[] m = com.messickmedia.slayercraft.client.Peek.sheathMiss();
        check(m[0] < most && m[1] < 6, what + ": blade is " + m[0] + " blocks and " + m[1] + " degrees from home");
    }

    /** Standing still puts the blade away; the next cut comes out of the scabbard. */
    private static void sheath() {
        for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            String n = eye ? "99_fp_sheath_" : "99_sheath_";
            Runnable cam = () -> camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT);
            // the blade is out; wait for the stance
            add(24, () -> { clearDemons(); cam.run(); cmd("time set 6000", "tp @s 60.5 -60 0.5 40 5", "effect give @s minecraft:regeneration infinite 4 true"); });
            add(6, () -> look(40, 5));
            add(2, SmokeDriver::click);
            add(16, () -> MC.options.keyAttack.setDown(false));
            add(2, () -> shot(n + "0_out"));
            until(() -> com.messickmedia.slayercraft.client.Peek.resheathing(), 300, "stands still, blade goes back");
            add(1, () -> shot(n + "1_going_in_0"));
            add(1, () -> shot(n + "1_going_in_1"));
            add(3, () -> shot(n + "1_going_in"));
            add(12, () -> shot(n + "1_going_in_b"));
            add(3, () -> { shot(n + "2_home"); home("sheathed stance", 0.03f); });
            if (!eye) { add(20, () -> camera(CameraType.THIRD_PERSON_BACK)); add(2, () -> { shot(n + "2_home_back"); home("sheathed stance, a second later", 0.03f); });
                add(10, () -> MC.options.keyUp.setDown(true)); add(2, () -> { shot(n + "2_walking"); home("walking in the stance", 0.06f); }); add(6, () -> MC.player.setSprinting(true)); add(4, () -> shot(n + "2_running")); add(6, () -> { MC.player.setSprinting(false); MC.options.keyUp.setDown(false); }); add(6, cam); }
            else later("first person shows the sheathed stance", () -> com.messickmedia.slayercraft.client.FirstPerson.now().equals("fp_sheath"));
            add(20, () -> { if (eye) cmd("summon slayercraft:stray_demon 58.6 -60 2.8 {Rotation:[-140f,0f],NoAI:1b,Invulnerable:1b}"); });
            add(1, SmokeDriver::click);
            add(1, () -> { MC.options.keyAttack.setDown(false); shot(n + "3_draw_a"); });
            add(1, () -> shot(n + "3_draw_b"));
            add(2, () -> shot(n + "3_draw_c"));
            add(24, () -> shot(n + "3_draw_d"));
            add(2, () -> shot(n + "4_back_on_hip"));
            // the skill, blade out: in, held, out
            add(6, () -> server(p -> served(p).playAnimationSynchronized(yesman.epicfight.gameasset.Animations.BATTOJUTSU, 0f)));
            add(5, () -> shot(n + "5_skill_a"));
            add(1, () -> { shot(n + "5_skill_b"); home("sheath attack, before the draw", 0.05f); });
            add(3, () -> {});
            for (int i = 0; i < 5; i++) { char k = (char) ('c' + i); add(1, () -> shot(n + "5_skill_" + k)); }
            add(30, () -> {});
        }
    }

    /** All four shapes side by side, then each one's own way of fighting, live. */
    private static void demonKinds() {
        add(24, () -> { clearDemons(); MC.options.hideGui = true; camera(CameraType.FIRST_PERSON); cmd("time set 6000", "tp @s 60.5 -60 0.5 0 6"); look(0, 6); });
        add(30, () -> cmd("summon slayercraft:stray_demon 63.0 -60 5.2 {Rotation:[155f,0f],NoAI:1b,Invulnerable:1b}", "summon slayercraft:stray_demon 61.4 -60 5.4 {Kind:\"brute\",Rotation:[165f,0f],NoAI:1b,Invulnerable:1b}",
                "summon slayercraft:stray_demon 59.6 -60 5.0 {Kind:\"stalker\",Rotation:[190f,0f],NoAI:1b,Invulnerable:1b}", "summon slayercraft:stray_demon 58.0 -60 5.2 {Kind:\"howler\",Rotation:[205f,0f],NoAI:1b,Invulnerable:1b}"));
        add(1, () -> shot("83_kinds"));
        later("four kinds in the world", () -> MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().map(StrayDemon::kind).distinct().count() == 4);
        for (String k : new String[]{"brute", "stalker", "howler"}) {
            add(24, () -> { clearDemons(); cmd("tp @s 60.5 -60 0.5 0 8"); look(0, 8); });
            add(30, () -> cmd("summon slayercraft:stray_demon 60.5 -60 3.4 {Kind:\"" + k + "\",Rotation:[205f,0f],NoAI:1b,Invulnerable:1b}"));
            add(1, () -> shot("83_" + k));
        }
        add(4, () -> { MC.options.hideGui = false; cmd("time set 14000", "effect give @s minecraft:night_vision infinite 0 true", "effect give @s minecraft:regeneration infinite 4 true", "effect give @s minecraft:resistance infinite 2 true"); });
        live("brute", "SLAM", 3, 14, 18, 21, 25);
        live("stalker", "LEAPBACK", 6, 3, 7, 11);
        live("howler", "HOWL", 8, 9, 13, 18);
        // nearly beaten: it rages, once
        add(24, () -> { clearDemons();  cmd("tp @s 60.5 -60 0.5 0 10"); look(0, 10); });
        add(10, () -> cmd("summon slayercraft:stray_demon 60.5 -60 5.0 {Kind:\"brute\",Rotation:[180f,0f]}"));
        add(0, () -> server(p -> live().setHealth(18)));
        until(() -> demon() != null && demon().raged(), 200, "a nearly beaten demon rages");
        add(8, () -> {});
        add(6, () -> shot("85_rage_a"));
        add(1, () -> shot("85_rage_b"));
        add(20, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("effect clear @s", "tp @s 60.5 -60 0.5 0 5", "effect give @s minecraft:night_vision infinite 0 true"); });
        // chosen at random when they rise by themselves
        add(0, () -> server(p -> {
            Map<String, Integer> n = new TreeMap<>();
            for (int i = 0; i < 80; i++) {
                StrayDemon d = Reg.DEMON.get().create(p.serverLevel());
                d.moveTo(p.position());
                d.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.NATURAL, null);
                n.merge(d.kind().id() + " " + (int) d.getMaxHealth() + "hp", 1, Integer::sum);
                var saved = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                StrayDemon again = Reg.DEMON.get().create(p.serverLevel());
                again.load(saved);
                if (again.kind() != d.kind() || again.getHealth() != d.getHealth()) log("SMOKE FAIL a " + d.kind() + " does not survive saving");
            }
            check(n.size() >= 9, "random kinds: " + n);
        }));
        add(4, () -> {});
    }

    static StrayDemon live() {
        var s = MC.getSingleplayerServer();
        return s.getPlayerList().getPlayer(MC.player.getUUID()).level().getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(20)).stream().findFirst().orElse(null);
    }

    static void live(String kind, String move, double z, int... at) {
        add(24, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("tp @s 60.5 -60 0.5 0 4"); look(0, 4); });
        add(2, () -> cmd("summon slayercraft:stray_demon 60.5 -60 " + (0.5 + z) + " {Kind:\"" + kind + "\",Rotation:[180f,0f]}"));
        until(() -> { StrayDemon d = live(); if (d != null) { Vec3 v = d.position().subtract(MC.player.position()); look((float) Math.toDegrees(Math.atan2(-v.x, v.z)), 4); } return d != null && d.move().equals(move); }, 500, kind + " uses " + move);
        add(at[0], () -> {});
        for (int i = 0; i < at.length; i++) {
            int k = i;
            add(i + 1 < at.length ? at[i + 1] - at[i] - 1 : 8, () -> shot("84_" + kind + "_" + (char) ('a' + k)));
        }
    }

    /** The second breathing: a new teacher, seven lessons, then what mist does. */
    private static void mist() {
        add(24, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "time set 6000", "tp @s 80.5 -60 0.5 0 5"); look(0, 5); });
        add(30, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.6 {Style:\"mist\",Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("90_mist_teacher"));
        later("the teacher has a style of his own", () -> teacher() != null && teacher().style() == Style.MIST);
        for (Form f : Style.MIST.forms()) {
            int n = f.index + 1;
            if (n > 1) add(6, () -> cmd("slayer lesson"));
            add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
            if (n == 1 || n == 7) add(2, () -> shot("90_mist_talk" + n));
            add(12, () -> press(n == 1 ? 1 : 0));
            until(() -> ClientState.data.forms(Style.MIST) == n, 160, "learned mist form " + n);
            add(f.length + 26, () -> cmd("title @s clear"));
        }
        later("mist is mastered, water is kept", () -> ClientState.data.style == Style.MIST && ClientState.data.stage == Stage.MASTER && ClientState.data.forms(Style.WATER) == 5);
        later("blade turned pale", () -> NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.MIST.wrap);
        add(8, () -> { clearDemons(); Input.forceStance = true; });
        add(3, () -> shot("91_mist_strip"));
        add(10, () -> Input.forceStance = false);
        formsByTeacher(Style.MIST, MIST_AT);
        for (Form f : Style.MIST.forms()) for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            int[] t = MIST_AT[f.index];
            add(30, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set 6000", "tp @s 60.5 -60 0.5 40 " + (eye ? 5 : 14), "slayer breath"); });
            add(20, () -> { cmd("summon slayercraft:stray_demon 58.6 -60 2.8 {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon 56.8 -60 3.8 {Rotation:[-140f,0f],NoAI:1b}"); look(40, eye ? 5 : 14); });
            float[] hp = {0};
            add(t[0], () -> { hp[0] = total(); Input.cast(f); });
            for (int i = 0; i < t.length; i++) {
                int k = i;
                if (i == 0) add(0, () -> breathAt = ClientState.data.breath);
                add(i + 1 < t.length ? t[i + 1] - t[i] - 1 : 26, () -> shot((eye ? "94_fp_mist" : "93_mist") + (f.index + 1) + (char) ('a' + k)));
            }
            if (eye && f != Form.SHIFTING_FLOW) add(0, () -> { double r = MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(12)).stream().mapToDouble(d -> d.position().subtract(MC.player.position()).horizontalDistance()).min().orElse(9); check(r > 1.2, "mist form " + (f.index + 1) + " ends clear of the demon: " + r); });
            if (!eye) later("mist form " + (f.index + 1) + " hurt demons, spent breath", () -> total() < hp[0] && breathAt < SlayerData.MAX_BREATH);
        }
        // the mist a form leaves behind, and a live demon losing him in it
        add(280, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("time set 13200", "tp @s 60.5 -60 -30.5 0 16", "slayer breath", "effect give @s minecraft:regeneration infinite 3 true"); });
        add(40, () -> { look(0, 16); Input.cast(Form.EIGHT_LAYERS); });
        later("a form leaves mist to step into", () -> MistFx.banks() > 0);
        add(24, () -> server(p -> MistField.spread(p, p.position(), 4.4f, 400)));
        add(4, () -> server(p -> { check(MistField.covers(p), "the server hides him too"); check(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).hasModifier(com.messickmedia.slayercraft.SlayerCraft.id("mist_stride")), "faster inside mist"); }));
        add(2, () -> cmd("summon slayercraft:stray_demon 60.5 -60 -17.0 {Rotation:[180f,0f]}"));
        add(1, () -> server(p -> { live().setTarget(p); Reg.data(p).forms(Style.MIST, 2); }));
        until(() -> live() != null && live().getTarget() == null, 80, "a demon loses him in the mist");
        add(2, () -> server(p -> { check(Reg.data(p).progress(Style.MIST) == 1, "and the lesson counts it: " + Reg.data(p).progress(Style.MIST)); Reg.data(p).forms(Style.MIST, 7); Reg.data(p).choose(Form.OBSCURING_CLOUDS); }));
        add(10, () -> { camera(CameraType.THIRD_PERSON_BACK); look(0, 14); });
        add(4, () -> shot("96_lost"));
        float[] cut = {0, 0};
        add(2, () -> server(p -> {
            StrayDemon d = live();
            d.setNoAi(true);
            d.setTarget(null);
            d.moveTo(p.getX(), p.getY(), p.getZ() + 2.2, 0, 0);
            float before = d.getHealth();
            Duel.formHit(p, d, Form.LOW_CLOUDS, 4, 10, 1);
            cut[0] = before - d.getHealth();
            d.setHealth(before);
        }));
        add(24, () -> shot("96_ambush"));
        add(2, () -> server(p -> {
            StrayDemon d = live();
            d.setTarget(p);
            float before = d.getHealth();
            Duel.formHit(p, d, Form.LOW_CLOUDS, 4, 10, 1);
            cut[1] = before - d.getHealth();
        }));
        add(3, () -> check(cut[0] > cut[1] * 1.3f && cut[1] > 0, "a cut out of the mist is heavier: " + cut[0] + " against " + cut[1]));
        // back to water with one key, and to mist again
        add(6, () -> Input.send(Net.STYLE, Style.WATER.ordinal()));
        later("changed to water", () -> ClientState.data.style == Style.WATER && NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.WATER.wrap);
        add(8, () -> Input.forceStance = true);
        add(3, () -> shot("97_two_styles"));
        add(6, () -> { Input.forceStance = false; Input.send(Net.STYLE, Style.MIST.ordinal()); });
        later("and back to mist", () -> ClientState.data.style == Style.MIST);
        // a volley thrown back by the Third Form
        add(20, () -> { clearDemons(); cmd("tp @s 60.5 -60 40.5 0 5", "slayer breath"); look(0, 5); });
        add(6, () -> Input.cast(Form.SCATTERING_SPLASH));
        add(6, () -> cmd("summon minecraft:arrow 60.5 -58.8 44.0 {Motion:[0.0,0.0,-0.5],Tags:[\"volley\"]}"));
        add(1, () -> server(p -> check(p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, p.getBoundingBox().inflate(14)).stream().allMatch(a -> a.getDeltaMovement().z > 0 || a.getOwner() == p), "arrows are blown back")));
        add(20, () -> {});
    }

    /** The third breathing: heavy cuts, demons that burn, and a guard nothing gets through. */
    private static void flame() {
        add(24, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "time set 6000", "tp @s 80.5 -60 0.5 0 5"); look(0, 5); });
        add(30, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.2 {Style:\"flame\",Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("a0_flame_teacher"));
        later("a teacher of flame", () -> teacher() != null && teacher().style() == Style.FLAME);
        for (Form f : Style.FLAME.forms()) {
            int n = f.index + 1;
            if (n > 1) add(6, () -> cmd("slayer lesson"));
            add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
            if (n == 1 || n == 6) add(2, () -> shot("a0_flame_talk" + n));
            add(12, () -> press(n == 1 ? 1 : 0));
            until(() -> ClientState.data.forms(Style.FLAME) == n, 160, "learned flame form " + n);
            add(f.length + 26, () -> { if (n == 6) shot("a0_ninth_title"); cmd("title @s clear"); });
        }
        later("flame is mastered, the others are kept", () -> ClientState.data.style == Style.FLAME && ClientState.data.stage == Stage.MASTER && ClientState.data.forms(Style.WATER) == 5 && ClientState.data.forms(Style.MIST) == 7);
        later("blade turned red", () -> NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.FLAME.wrap);
        add(8, () -> { clearDemons(); Input.forceStance = true; });
        add(3, () -> shot("a1_flame_strip"));
        add(10, () -> Input.forceStance = false);
        for (Style s : new Style[]{Style.WATER, Style.MIST, Style.FLAME}) { add(6, () -> Input.send(Net.STYLE, s.ordinal())); later("changes to " + s.id(), () -> ClientState.data.style == s); }
        cost("before");
        formsByTeacher(Style.FLAME, FLAME_AT);
        cost("flame forms");
        for (Form f : Style.FLAME.forms()) for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            int[] t = FLAME_AT[f.index];
            add(60, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set " + (eye ? 6000 : 13000), "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 0.5 40 " + (eye ? 5 : 14), "slayer breath"); });
            add(20, () -> { cmd("summon slayercraft:stray_demon 58.4 -60 3.0 {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon 55.8 -60 5.0 {Rotation:[-140f,0f],NoAI:1b}"); look(40, eye ? 5 : 14); });
            float[] hp = {0};
            add(t[0], () -> { hp[0] = total(); Input.cast(f); });
            for (int i = 0; i < t.length; i++) {
                int k = i;
                add(i + 1 < t.length ? t[i + 1] - t[i] - 1 : f.length - t[t.length - 1] + 6, () -> shot((eye ? "a4_fp_flame" : "a3_flame") + (f.index + 1) + (char) ('a' + k)));
            }
            if (!eye) later("flame form " + (f.index + 1) + " hurt demons and set them alight", () -> total() < hp[0] && MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().anyMatch(StrayDemon::alight));
            if (f == Form.RENGOKU) add(4, () -> shot(eye ? "a4_fp_line" : "a3_line"));
        }
        // the guard, the burn, and standing firm
        float[] v = new float[3];
        add(100, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("time set 13200", "effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 40.5 0 12", "slayer breath"); });
        add(20, () -> cmd("summon slayercraft:stray_demon 60.5 -60 46.5 {Rotation:[180f,0f],NoAI:1b}", "summon minecraft:arrow 60.5 -58.8 48.0 {NoGravity:1b,Motion:[0.0,0.0,-0.35]}"));
        add(6, () -> { look(0, 12); Input.cast(Form.BLOOMING_FLAME); });
        add(1, () -> server(p -> {
            StrayDemon d = live();
            float hp = p.getHealth(), post = d.posture();
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(d), 6);
            check(p.getHealth() == hp && d.posture() > post, "the Fourth Form swallows a blow and shakes the demon: health " + p.getHealth() + " of " + hp + ", stance " + post + " to " + d.posture());
            double was = p.getDeltaMovement().horizontalDistance();
            p.knockback(1.5, 0, 1);
            check(p.getDeltaMovement().horizontalDistance() <= was + 1e-6, "he is not pushed back");
        }));
        add(1, () -> shot("a5_guard"));
        add(36, () -> server(p -> check(p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, p.getBoundingBox().inflate(12)).stream().noneMatch(a -> a.getDeltaMovement().lengthSqr() > .02), "arrows burn up in it")));
        add(2, () -> server(p -> { StrayDemon d = live(); d.setNoAi(false); d.stagger(400); d.ignite(p, 90); d.addPosture(p, 30); v[0] = d.posture(); v[1] = d.getHealth(); }));
        add(75, () -> shot("a5_alight"));
        add(2, () -> server(p -> { StrayDemon d = live(); check(d.posture() >= v[0] - .1f && d.getHealth() < v[1], "a burning demon neither steadies nor heals: stance " + v[0] + " to " + d.posture() + ", health " + v[1] + " to " + d.getHealth()); }));
        add(110, () -> {});
        add(2, () -> server(p -> check(!live().alight() && live().posture() < v[0], "the fire goes out, and it steadies again")));
        // two slayers never block each other's cuts
        add(20, () -> { clearDemons(); });
        add(20, () -> cmd("summon slayercraft:stray_demon 60.5 -60 43.5 {Rotation:[180f,0f],NoAI:1b,Kind:\"brute\"}"));
        add(2, () -> server(p -> {
            StrayDemon d = live();
            var friend = net.neoforged.neoforge.common.util.FakePlayerFactory.get(p.serverLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Friend"));
            float a = d.getHealth();
            Duel.formHit(p, d, Form.UNKNOWING_FIRE, 5, 1, 10);
            float b = d.getHealth();
            Duel.formHit(p, d, Form.UNKNOWING_FIRE, 5, 1, 10);
            float c = d.getHealth();
            Duel.formHit(friend, d, Form.UNKNOWING_FIRE, 5, 1, 10);
            check(b < a && c == b && d.getHealth() < c, "one cut each, however close together: " + a + ", " + b + ", " + c + ", " + d.getHealth());
        }));
        // as bad as it gets: ten burning demons in a field of mist, and the Ninth Form through the middle
        add(20, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("time set 13200", "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 40.5 0 14", "slayer breath"); look(0, 14); });
        for (int i = 0; i < 10; i++) { int k = i; add(0, () -> cmd("summon slayercraft:stray_demon " + (56.5 + k % 5 * 2) + " -60 " + (46.5 + k / 5 * 3) + " {Rotation:[180f,0f],NoAI:1b}")); }
        add(20, () -> server(p -> { for (int i = 0; i < 24; i++) MistField.spread(p, p.position().add(i % 6 * 4 - 10, 0, i / 6 * 4), 3.4f, 260); p.serverLevel().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(30)).forEach(d -> d.ignite(p, 200)); }));
        cost("before");
        add(30, () -> Input.cast(Form.RENGOKU));
        add(30, () -> shot("a7_worst_case"));
        cost("worst case");
        add(200, () -> clearDemons());
        cost("clearing");
        add(60, () -> {});
        add(0, () -> { double[] c = WaterFx.cost(); check(c[2] < 200, "nothing is drawn once nothing is left: " + (int) c[2] + " frames"); });
        // asking after the others
        add(20, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("tp @s 80.5 -60 0.5 0 5"); look(0, 5); server(p -> { Reg.data(p).forms(Style.WATER, 0); Reg.data(p).forms(Style.MIST, 0); }); });
        add(20, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.2 {Style:\"flame\",Rotation:[180f,0f],NoAI:1b}"));
        add(30, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
        add(4, () -> shot("a6_ask"));
        add(20, () -> { MC.setScreen(null); server(p -> { Reg.data(p).forms(Style.WATER, 5); Reg.data(p).forms(Style.MIST, 7); }); });
    }

    /** The fourth breathing, the ranks, and the breath that grows. */
    private static void thunder() {
        add(24, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "time set 6000", "tp @s 80.5 -60 0.5 0 5"); look(0, 5); });
        add(30, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.2 {Style:\"thunder\",Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("b0_thunder_teacher"));
        for (Form f : Style.THUNDER.forms()) {
            int n = f.index + 1;
            if (n > 1) add(6, () -> cmd("slayer lesson"));
            add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
            if (n == 1 || n == 6) add(2, () -> shot("b0_thunder_talk" + n));
            add(12, () -> press(n == 1 ? 1 : 0));
            until(() -> ClientState.data.forms(Style.THUNDER) == n, 160, "learned thunder form " + n);
            add(f.length + 26, () -> cmd("title @s clear"));
        }
        later("thunder is mastered, the others are kept", () -> ClientState.data.style == Style.THUNDER && ClientState.data.stage == Stage.MASTER && ClientState.data.forms(Style.FLAME) == 6);
        later("the wrap is gold", () -> NichirinKatana.spec(MC.player.getInventory().getItem(0)).wrap() == Style.THUNDER.wrap);
        add(8, () -> { clearDemons(); Input.forceStance = true; });
        add(3, () -> shot("b1_thunder_strip"));
        add(10, () -> Input.forceStance = false);
        cost("before");
        formsByTeacher(Style.THUNDER, THUNDER_AT);
        for (Form f : Style.THUNDER.forms()) for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            int[] t = THUNDER_AT[f.index];
            add(40, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set " + (eye ? 6000 : 13000), "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 0.5 40 " + (eye ? 5 : 14), "slayer breath"); });
            add(20, () -> { double d = f == Form.DISTANT_THUNDER ? 3.4 : f == Form.THUNDERCLAP ? 1.6 : 1;
                cmd("summon slayercraft:stray_demon " + (60.5 - 2.1 * d) + " -60 " + (.5 + 2.5 * d) + " {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon " + (60.5 - 4.4 * d) + " -60 " + (.5 + 4.2 * d) + " {Rotation:[-140f,0f],NoAI:1b}"); look(40, eye ? 5 : 14); });
            float[] hp = {0};
            double[] at = new double[2];
            add(t[0], () -> { hp[0] = total(); at[0] = MC.player.getX(); at[1] = MC.player.getZ(); Input.cast(f); });
            for (int i = 0; i < t.length; i++) {
                int k = i;
                add(i + 1 < t.length ? t[i + 1] - t[i] - 1 : f.length - t[t.length - 1] + 6, () -> shot((eye ? "b4_fp_thunder" : "b3_thunder") + (f.index + 1) + (char) ('a' + k)));
            }
            if (!eye) add(0, () -> { float now = total(); check(now < hp[0], "thunder form " + (f.index + 1) + " hurt demons: " + hp[0] + " to " + now); });
            if (f == Form.THUNDERCLAP) add(0, () -> { double d = Math.hypot(MC.player.getX() - at[0], MC.player.getZ() - at[1]); check(d > 5, "he is " + d + " blocks from where he was, behind it"); });
        }
        cost("thunder forms");
        // held down: from one to the next
        int[] most = {0};
        for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            add(40, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set 13000", "tp @s 60.5 -60 40.5 0 12", "slayer breath"); server(p -> Reg.data(p).choose(Form.THUNDERCLAP)); });
            String far = ",attributes:[{id:\"minecraft:generic.max_health\",base:600}],Health:600f}";
            add(20, () -> { cmd("summon slayercraft:stray_demon 60.5 -60 46.5 {NoAI:1b" + far, "summon slayercraft:stray_demon 55.5 -60 50.5 {NoAI:1b" + far, "summon slayercraft:stray_demon 65.5 -60 51.5 {NoAI:1b" + far); look(0, 12); most[0] = 0; });
            add(0, () -> { Input.CAST.setDown(true); net.minecraft.client.KeyMapping.click(Input.CAST.getKey()); });
            for (int i = 0; i < 24; i++) { int k = i; add(2, () -> { most[0] = Math.max(most[0], ClientState.form == Form.THUNDERCLAP ? ClientState.step : 0); if (k > 1) shot((eye ? "b5_fp_chain_" : "b5_chain_") + (char) ('a' + k)); }); }
            add(0, () -> { Input.CAST.setDown(false); log("SMOKE chain got to " + (most[0] + 1) + ", breath left " + ClientState.data.breath); check(most[0] >= 4, "held down it goes on by itself"); });
        }
        // lightning leaps to the one beside it
        add(60, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("tp @s 60.5 -60 40.5 0 12", "slayer breath"); });
        add(20, () -> cmd("summon slayercraft:stray_demon 60.5 -60 43.2 {Rotation:[180f,0f],NoAI:1b}", "summon slayercraft:stray_demon 64.0 -60 44.8 {Rotation:[180f,0f],NoAI:1b}"));
        add(2, () -> server(p -> {
            var two = p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(12));
            two.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
            float a = two.get(1).getHealth();
            Duel.formHit(p, two.get(0), Form.RICE_SPIRIT, 10, 5, 1);
            check(two.get(1).getHealth() < a && two.get(1).posture() > 0, "it leaps to the next one: " + a + " to " + two.get(1).getHealth());
        }));
        add(1, () -> shot("b6_leap"));
        // what the sixth looks like with ten of them round him
        add(20, () -> { clearDemons(); cmd("tp @s 60.5 -60 40.5 0 20", "slayer breath"); });
        for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; int k = i; add(0, () -> cmd("summon slayercraft:stray_demon " + (60.5 + Math.cos(a) * (3 + k % 3 * 2.4)) + " -60 " + (40.5 + Math.sin(a) * (3 + k % 3 * 2.4)) + " {NoAI:1b}")); }
        add(20, () -> look(0, 20));
        cost("before");
        add(35, () -> Input.cast(Form.RUMBLE_AND_FLASH));
        for (int i = 0; i < 5; i++) { int k = i; add(1, () -> shot("b7_worst_" + (char) ('a' + k))); }
        add(20, () -> {});
        cost("ten of them and the Sixth");
        add(50, () -> {});
        // ---- the run
        double[] far = new double[3];
        for (int view = 0; view < 2; view++) {
            boolean eye = view == 0;
            add(30, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set 6000", "effect clear @s", "tp @s 60.5 -60 100.5 0 4", "fill 56 -60 120 57 -57 121 minecraft:spruce_log", "fill 64 -60 126 65 -56 127 minecraft:stone", "fill 55 -60 134 56 -58 135 minecraft:spruce_log", "fill 65 -60 142 66 -57 143 minecraft:stone_bricks"); look(0, 4); server(p -> com.messickmedia.slayercraft.combat.Path.use(p, Style.FLAME)); });
            add(20, () -> look(0, 4));
            if (eye) add(1, () -> shot("bb_run_0_still"));
            add(1, () -> { MC.options.keyUp.setDown(true); MC.player.setSprinting(true); });
            add(8, () -> MC.player.setSprinting(true));
            add(1, () -> shot((eye ? "bb_run_fp_" : "bb_run_") + "a"));
            add(26, () -> {});
            add(20, () -> { far[0] = MC.player.getZ(); far[1] = ClientState.tick; });
            add(0, () -> { double v = (MC.player.getZ() - far[0]) / (ClientState.tick - far[1]); check(v > .33 && v < .37 && com.messickmedia.slayercraft.client.fx.Rush.amount() > .7, "a slayer runs " + v + " blocks a tick (others .28), warp " + com.messickmedia.slayercraft.client.fx.Rush.amount()); });
            add(1, () -> shot((eye ? "bb_run_fp_" : "bb_run_") + "b"));
            add(3, () -> shot((eye ? "bb_run_fp_" : "bb_run_") + "c"));
            add(30, () -> { MC.options.keyUp.setDown(false); MC.player.setSprinting(false); });
            later("standing still it is gone", () -> com.messickmedia.slayercraft.client.fx.Rush.amount() == 0);
        }
        add(20, () -> server(p -> com.messickmedia.slayercraft.combat.Path.use(p, Style.THUNDER)));
        // ---- ranks
        add(10, () -> { clearDemons(); cmd("effect clear @s", "time set 6000", "tp @s 60.5 -60 40.5 0 5"); server(p -> { var d = Reg.data(p); d.merit = 0; d.rank = 0; d.lowerSix = 0; d.dirty = true; }); });
        add(4, () -> cmd("slayer merit 7"));
        later("seven merit is not enough", () -> ClientState.data.rank().ordinal() == 0);
        add(60, () -> cmd("slayer merit 32"));
        add(2, () -> shot("b8_rank_title"));
        later("thirty-nine make a Kanoe", () -> ClientState.data.rank() == com.messickmedia.slayercraft.data.Rank.KANOE);
        add(30, () -> server(p -> check(p.getMaxHealth() == 20 + 2 * Reg.data(p).rank().hearts(), "and more hearts: " + p.getMaxHealth())));
        add(4, () -> cmd("slayer merit 600"));
        add(60, () -> server(p -> check(Reg.data(p).rank() == com.messickmedia.slayercraft.data.Rank.KINOE, "without a Lower Moon nobody becomes a pillar: " + Reg.data(p).rank())));
        add(4, () -> MC.setScreen(null));
        add(20, () -> net.minecraft.client.KeyMapping.click(Input.CROW.getKey()));
        add(2, () -> shot("b8_crow_gate"));
        add(4, () -> MC.setScreen(null));
        add(90, () -> server(p -> { var d = Reg.data(p); d.lowerSix = 1; d.dirty = true; }));
        add(30, () -> shot("b8_hashira"));
        later("then he is one", () -> ClientState.data.rank() == com.messickmedia.slayercraft.data.Rank.HASHIRA);
        add(4, () -> server(p -> {
            check(p.getMaxHealth() == 80, "forty hearts at the top: " + p.getMaxHealth());
            var old = new SlayerData();
            var t = Reg.data(p).serializeNBT(p.registryAccess());
            for (String k : new String[]{"merit", "rank", "fought", "flow"}) t.remove(k);
            t.putInt("kills", 30); t.putInt("hunts", 2); t.putInt("lower_six", 1);
            old.deserializeNBT(p.registryAccess(), t);
            check(old.rank == -1 && old.merit > 30 + 12 + 25 && old.focus() == 0, "a slayer from before the ranks is given what he has earned: " + old.merit);
        }));
        // ---- Total Concentration
        float[] b = new float[4];
        add(100, () -> cmd("title @s clear", "slayer concentration 0"));
        for (int round = 0; round < 2; round++) {
            int r = round;
            add(4, () -> server(p -> { var d = Reg.data(p); d.focus(r * 5); d.flow = r; d.breath = 10; d.busyUntil = 0; d.lastCombat = p.level().getGameTime(); b[r * 2] = p.level().getGameTime(); }));
            for (int i = 0; i < 4; i++) add(15, () -> server(p -> Reg.data(p).lastCombat = p.level().getGameTime()));
            add(0, () -> server(p -> b[r * 2 + 1] = (Reg.data(p).breath - 10) / (p.level().getGameTime() - b[r * 2]) * 20));
            add(1, () -> shot("b9_breath_" + r));
        }
        add(0, () -> check(b[1] > 7 && b[1] < 11 && b[3] > 18, "breath a second in a fight: " + b[1] + " for a beginner, " + b[3] + " at the end of the road"));
        later("and more of it", () -> ClientState.data.maxBreath() == 170);
        add(4, () -> server(p -> { var d = Reg.data(p); d.focus(0); d.fought = 90 * 20 - 30; d.flow = .4f; d.lastCombat = p.level().getGameTime(); d.breath = 20; }));
        add(50, () -> {});
        add(2, () -> shot("b9_level_up"));
        later("one level deeper after ninety seconds of fighting", () -> ClientState.data.focus() == 1);
        add(60, () -> server(p -> { var d = Reg.data(p); d.focus(3); d.dirty = true; }));
        add(2, () -> {});
        add(4, () -> net.minecraft.client.KeyMapping.click(Input.CROW.getKey()));
        add(20, () -> {});
        add(2, () -> shot("b9_crow_screen"));
        add(10, () -> MC.setScreen(null));
        // as it was for what follows
        add(10, () -> server(p -> { var d = Reg.data(p); d.lowerSix = 0; d.merit = 0; d.rank = 0; d.focus(0); d.flow = 0; com.messickmedia.slayercraft.combat.Path.use(p, Style.FLAME); }));
        add(10, () -> { clearDemons(); cmd("title @s clear"); });
    }

    /** The fifth breathing: stabs, and what they leave behind. */
    private static void insect() {
        add(24, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); cmd("effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "time set 6000", "tp @s 80.5 -60 0.5 0 5"); look(0, 5); });
        add(30, () -> cmd("summon slayercraft:water_teacher 80.5 -60 3.2 {Style:\"insect\",Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> shot("e0_insect_teacher"));
        for (Form f : Style.INSECT.forms()) {
            int n = f.index + 1;
            if (n > 1) add(6, () -> cmd("slayer lesson"));
            add(40, () -> MC.gameMode.interact(MC.player, teacher(), InteractionHand.MAIN_HAND));
            if (n == 1 || n == 4) add(2, () -> shot("e0_insect_talk" + n));
            add(12, () -> press(n == 1 ? 1 : 0));
            until(() -> ClientState.data.forms(Style.INSECT) == n, 160, "learned insect dance " + n);
            add(f.length + 26, () -> { if (n == 4) shot("e0_dance_title"); });
            add(80, () -> cmd("title @s clear"));
        }
        later("insect is mastered", () -> ClientState.data.style == Style.INSECT && ClientState.data.stage == Stage.MASTER);
        add(8, () -> { clearDemons(); Input.forceStance = true; });
        add(3, () -> shot("e1_insect_strip"));
        add(10, () -> Input.forceStance = false);
        cost("before");
        formsByTeacher(Style.INSECT, INSECT_AT);
        for (Form f : Style.INSECT.forms()) for (int view = 0; view < 2; view++) {
            boolean eye = view == 1;
            int[] t = INSECT_AT[f.index];
            add(40, () -> { clearDemons(); camera(eye ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); cmd("time set " + (eye ? 6000 : 13000), "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 0.5 40 " + (eye ? 5 : 14), "slayer breath"); });
            add(20, () -> { double d = f == Form.ZIGZAG ? 3.2 : 1.2;
                cmd("summon slayercraft:stray_demon " + (60.5 - 2.1 * d) + " -60 " + (.5 + 2.5 * d) + " {Rotation:[-140f,0f],NoAI:1b}", "summon slayercraft:stray_demon " + (60.5 - 3.6 * d) + " -60 " + (.5 + 3.0 * d) + " {Rotation:[-140f,0f],NoAI:1b}"); look(40, eye ? 5 : 14); });
            float[] hp = {0};
            add(t[0], () -> { hp[0] = total(); Input.cast(f); });
            for (int i = 0; i < t.length; i++) {
                int k = i;
                add(i + 1 < t.length ? t[i + 1] - t[i] - 1 : f.length - t[t.length - 1] + 6, () -> shot((eye ? "e4_fp_insect" : "e3_insect") + (f.index + 1) + (char) ('a' + k)));
            }
            if (!eye) add(0, () -> { int most = MC.level.getEntitiesOfClass(StrayDemon.class, MC.player.getBoundingBox().inflate(16)).stream().mapToInt(StrayDemon::venom).max().orElse(0); check(total() < hp[0] && most > 0, "insect dance " + (f.index + 1) + " hurt demons: " + hp[0] + " to " + total() + ", doses " + most); });
        }
        cost("insect dances");
        // ---- poison
        float[] v = new float[4];
        add(40, () -> { clearDemons(); camera(CameraType.THIRD_PERSON_BACK); cmd("time set 13200", "effect clear @s", "effect give @s minecraft:night_vision infinite 0 true", "tp @s 60.5 -60 40.5 0 10", "slayer breath"); look(0, 10); });
        add(20, () -> cmd("summon slayercraft:stray_demon 60.5 -60 44.0 {Rotation:[180f,0f],Kind:\"brute\"}"));
        add(2, () -> server(p -> { StrayDemon d = live(); d.stagger(400); v[0] = d.getHealth(); v[1] = (float) d.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED); d.envenom(p, 10); }));
        add(2, () -> server(p -> ClientState.watch(demon())));
        add(80, () -> {});
        add(1, () -> shot("e5_poisoned"));
        add(2, () -> server(p -> { StrayDemon d = live(); float s = (float) d.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED); check(d.venom() == 10 && d.getHealth() < v[0] - 8 && s < v[1] * .7f, "ten doses: health " + v[0] + " to " + d.getHealth() + ", speed " + v[1] + " to " + s); }));
        add(2, () -> server(p -> { StrayDemon d = live(); d.setHealth(2); v[2] = Reg.data(p).kills; v[3] = Reg.data(p).merit; }));
        for (int i = 0; i < 6; i++) { int k = i; add(5, () -> shot("e5_wilt_" + (char) ('a' + k))); }
        add(2, () -> server(p -> check(p.level().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(16), d -> !d.wilted()).isEmpty() && Reg.data(p).kills == v[2] + 1 && Reg.data(p).merit > v[3], "the poison finishes it, and it counts as his")));
        // too little is not enough, and it wears off
        add(60, () -> cmd("summon slayercraft:stray_demon 60.5 -60 44.0 {Rotation:[180f,0f],NoAI:1b}"));
        add(4, () -> cmd("effect give @s minecraft:resistance infinite 4 true"));
        add(2, () -> server(p -> { StrayDemon d = live(); d.setNoAi(false); d.stagger(600); d.setHealth(1.2f); d.envenom(p, 2); }));
        add(60, () -> {});
        add(2, () -> server(p -> check(live() != null && live().isAlive() && !live().severed(), "two doses do not kill")));
        add(230, () -> {});
        add(2, () -> server(p -> check(live().venom() == 0, "and they wear off: " + live().venom())));
        // Lower Six gives a pair of arms for it, like for anything else
        add(20, () -> clearDemons());
        add(20, () -> cmd("time set 18000", "summon slayercraft:lower_six 60.5 -60 46.0 {Rotation:[180f,0f]}"));
        add(4, () -> server(p -> { StrayDemon d = live(); d.stagger(200); d.setHealth(1.5f); d.envenom(p, 8); }));
        add(24, () -> {});
        add(2, () -> server(p -> { var six = (com.messickmedia.slayercraft.entity.LowerSix) live(); check(six.isAlive() && six.pairs() == 1 && six.getHealth() > 50, "poison costs Lower Six a pair of arms, not his life: " + six.pairs() + " left, health " + six.getHealth()); }));
        add(20, () -> { clearDemons(); cmd("effect clear @s", "time set 6000", "title @s clear"); server(p -> { Reg.data(p).rank = 0; Reg.data(p).merit = 0; com.messickmedia.slayercraft.combat.Path.use(p, Style.FLAME); }); });
    }

    /** What only a slayer sees around them. */
    private static void energy() {
        String line = "NoAI:1b,Invulnerable:1b}";
        add(30, () -> { clearDemons(); camera(CameraType.FIRST_PERSON); MC.options.hideGui = true; cmd("effect clear @s", "time set 13600", "tp @s 20.5 -60 -30.5 0 4"); look(0, 4); });
        add(40, () -> cmd("summon slayercraft:stray_demon 23.2 -60 -25.2 {Rotation:[155f,0f]," + line, "summon slayercraft:stray_demon 21.4 -60 -25.0 {Kind:\"brute\",Rotation:[165f,0f]," + line,
                "summon slayercraft:stray_demon 19.6 -60 -25.4 {Kind:\"stalker\",Rotation:[190f,0f]," + line, "summon slayercraft:stray_demon 17.8 -60 -25.2 {Kind:\"howler\",Rotation:[205f,0f]," + line));
        add(3, () -> shot("98_energy_night"));
        add(6, () -> server(p -> MistField.spread(p, p.position().add(0, 0, 4.6), 5.5f, 200)));
        add(34, () -> {});
        add(3, () -> shot("98_energy_mist"));
        add(4, () -> { clearDemons(); MistFx.banks(); });
        add(8, () -> server(p -> { Reg.data(p).stage = Stage.HUNT; Reg.data(p).dirty = true; }));
        add(20, () -> cmd("tp @s 0.5 -60 -60.5 0 4", "summon slayercraft:stray_demon 0.5 -60 -56.6 {Rotation:[180f,0f]," + line));
        add(3, () -> shot("98_energy_not_a_slayer"));
        add(8, () -> server(p -> { Reg.data(p).stage = Stage.LEARN; Reg.data(p).use(Style.MIST); }));
        add(3, () -> shot("98_energy_slayer"));
        add(10, () -> { MC.options.hideGui = false; clearDemons(); });
    }

    private static void world() {
        add(20, () -> server(p -> {
            ServerLevel l = p.serverLevel();
            // a vanilla monster that something still tries to spawn never appears
            for (int i = 0; i < 12; i++) EntityType.ZOMBIE.spawn(l, new BlockPos(-40 + i * 6, -60, 40), MobSpawnType.NATURAL);
            int z = l.getEntities(EntityType.ZOMBIE, x -> true).size();
            check(z == 0, "vanilla zombies do not spawn (" + z + ")");
            var reg = l.registryAccess().registryOrThrow(Registries.BIOME);
            int bad = 0, demons = 0, ore = 0, all = 0;
            for (var b : reg.holders().toList()) {
                if (!b.is(net.minecraft.tags.BiomeTags.IS_OVERWORLD)) continue;
                all++;
                for (var s : b.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap()) {
                    if (s.type == Reg.DEMON.get()) demons++;
                    else if (!(s.type.create(l) instanceof net.minecraft.world.entity.monster.Enemy)) continue;
                    else { bad++; log("SMOKE leftover " + BuiltInRegistries.ENTITY_TYPE.getKey(s.type) + " in " + b.key().location()); }
                }
                for (var step : b.value().getGenerationSettings().features()) for (var f : step) if (f.unwrapKey().map(k -> k.location().getNamespace().equals(SlayerCraft.ID)).orElse(false)) ore++;
            }
            check(bad == 0 && demons == all && ore == all * 2, "biomes: " + all + " overworld, demon spawns " + demons + ", vanilla hostiles left " + bad + ", ore features " + ore);
        }));
        add(4, () -> cmd("time set 18000", "gamerule doMobSpawning true"));
        add(700, () -> cmd("gamemode creative @s"));
        add(5, () -> server(p -> {
            Map<String, Integer> n = new TreeMap<>();
            for (Entity e : p.serverLevel().getAllEntities()) if (e.getType().getCategory() == MobCategory.MONSTER) n.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
            int near = p.serverLevel().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(40)).size();
            log("SMOKE demons within 40 blocks: " + near);
            check(n.getOrDefault("slayercraft:stray_demon", 0) > 0 && n.size() == 1, "natural night spawns: " + n);
            Entity d = p.serverLevel().getEntities(Reg.DEMON.get(), x -> true).stream().findFirst().map(x -> (Entity) x).orElse(null);
            if (d != null) log("SMOKE nearest natural demon at " + d.blockPosition());
        }));
        add(2, () -> shot("70_night"));
        // the nearest real village: a teacher is waiting there without anyone placing him
        add(30, () -> { clearDemons(); cmd("gamerule doMobSpawning false", "time set 1000"); server(p -> { SlayerData d = Reg.data(p); d.stage = Stage.SEEK; com.messickmedia.slayercraft.world.Teachers.pointToVillage(p); }); });
        until(() -> ClientState.data.goal != null, 100, "village located");
        add(200, () -> cmd("tp @s " + ClientState.data.goal.getX() + " -60 " + ClientState.data.goal.getZ()));
        until(() -> !MC.level.getEntitiesOfClass(BreathTeacher.class, MC.player.getBoundingBox().inflate(80)).isEmpty(), 200, "a water teacher lives in the village");
        add(4, () -> server(p -> {
            var here = p.serverLevel().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(90));
            var start = p.serverLevel().structureManager().getStructureWithPieceAt(p.blockPosition(), net.minecraft.tags.StructureTags.VILLAGE);
            check(here.size() == 1 && (!start.isValid() || here.getFirst().style() == com.messickmedia.slayercraft.world.Teachers.taught(p.serverLevel(), start.getChunkPos())), "one teacher here, and he teaches " + here.getFirst().style().id());
            long t0 = System.nanoTime();
            for (Style s : Style.breathings()) {
                BlockPos g = com.messickmedia.slayercraft.world.Teachers.nearest(p, s);
                check(g != null && com.messickmedia.slayercraft.world.Teachers.taught(p.serverLevel(), new net.minecraft.world.level.ChunkPos(g)) == s, "a village that teaches " + s.id() + " is at " + g);
            }
            log("SMOKE looking for all of them took " + (System.nanoTime() - t0) / 1000000 + " ms");
        }));
        add(30, () -> { var t = MC.level.getEntitiesOfClass(BreathTeacher.class, MC.player.getBoundingBox().inflate(80)).getFirst();
            for (int a = 0; a < 360; a += 15) {
                Vec3 v = Vec3.directionFromRotation(0, a), at = t.position().subtract(v.scale(4.5));
                if (!MC.level.noCollision(MC.player, MC.player.getDimensions(MC.player.getPose()).makeBoundingBox(at))) continue;
                if (MC.level.clip(new net.minecraft.world.level.ClipContext(at.add(0, 1.6, 0), t.getEyePosition(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, MC.player)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                cmd("tp @s " + at.x + " " + at.y + " " + at.z + " " + a + " 6");
                break;
            } });
        add(2, () -> shot("71_village_teacher"));
    }

    static void log(String s) {
        SlayerCraft.LOG.info(s);
        try {
            Path p = MC.gameDirectory.toPath().resolve("smoke.log");
            Files.writeString(p, s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (java.io.IOException ignored) {}
    }

    private SmokeDriver() {}
}
