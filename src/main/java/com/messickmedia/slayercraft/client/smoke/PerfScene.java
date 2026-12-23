package com.messickmedia.slayercraft.client.smoke;

import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.DemonKind;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.add;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.clearDemons;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.cmd;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.log;
import static com.messickmedia.slayercraft.client.smoke.SmokeDriver.server;

/** CI only: how long a server tick takes in real country at night, and what it is spent on. Looks at what the server thread is doing every few milliseconds. */
final class PerfScene {
    private static final Minecraft MC = Minecraft.getInstance();
    private static volatile boolean on;
    private static final Map<String, Integer> SEEN = new HashMap<>();
    private static int samples, idle;
    private static long from, ticks, worst, spent;

    private static void start() {
        SEEN.clear();
        samples = idle = 0;
        worst = spent = ticks = 0;
        on = true;
        Thread server = MC.getSingleplayerServer().getRunningThread();
        Thread t = new Thread(() -> {
            while (on) {
                StackTraceElement[] st = server.getStackTrace();
                synchronized (SEEN) {
                    samples++;
                    boolean waits = false;
                    for (StackTraceElement e : st) if (e.getMethodName().equals("waitUntilNextTick") || e.getMethodName().equals("managedBlock") && st.length < 25) waits = true;
                    if (waits) idle++;
                    else {
                        Set<String> once = new HashSet<>();
                        for (StackTraceElement e : st) {
                            String c = e.getClassName();
                            String n = c.substring(c.lastIndexOf('.') + 1) + "." + e.getMethodName();
                            if (once.add(n)) SEEN.merge((c.startsWith("com.messickmedia") ? "OURS " : c.startsWith("yesman") ? "EF " : "") + n, 1, Integer::sum);
                        }
                    }
                }
                try { Thread.sleep(4); } catch (InterruptedException x) { return; }
            }
        }, "slayercraft-prof");
        t.setDaemon(true);
        t.start();
    }

    private static void stop(String what) {
        on = false;
        var s = MC.getSingleplayerServer();
        long[] times = s.getTickTimesNanos();
        long sum = 0, max = 0;
        for (long l : times) { sum += l; max = Math.max(max, l); }
        synchronized (SEEN) {
            int busy = Math.max(1, samples - idle);
            log(String.format(java.util.Locale.ROOT, "SMOKE perf %s: last 100 ticks %.1f ms average, %.0f ms worst; busy %d%% of the time", what, sum / 1e6 / times.length, max / 1e6, 100 * busy / Math.max(1, samples)));
            SEEN.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).filter(e -> e.getKey().startsWith("OURS")).limit(14).forEach(e -> log("SMOKE perf    " + 100 * e.getValue() / busy + "% " + e.getKey()));
            SEEN.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).filter(e -> !e.getKey().startsWith("OURS")).skip(8).limit(34).forEach(e -> log("SMOKE perf       " + 100 * e.getValue() / busy + "% " + e.getKey()));
        }
    }

    static void scene() {
        add(100, () -> cmd("gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule keepInventory true", "time set 18000", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:regeneration infinite 4 true", "spreadplayers 200 200 0 50 false @s"));
        add(400, () -> server(p -> { Reg.data(p).stage = Stage.LEARN; Reg.data(p).dirty = true; }));
        add(700, PerfScene::start);
        add(20, () -> stop("a night, standing still"));
        add(2, () -> server(p -> log("SMOKE perf demons about: " + p.serverLevel().getEntitiesOfClass(StrayDemon.class, p.getBoundingBox().inflate(100)).size())));
        add(40, () -> { clearDemons(); cmd("gamerule doMobSpawning false"); server(p -> ring(p, 10)); });
        add(400, PerfScene::start);
        add(20, () -> stop("ten of them, hunting"));
        add(40, () -> { clearDemons(); server(p -> { var at = p.blockPosition(); for (int i = 0; i < 14; i++) p.serverLevel().setBlockAndUpdate(at.above(i), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()); p.teleportTo(at.getX() + .5, at.getY() + 14, at.getZ() + .5); ring(p, 10); }); });
        add(400, PerfScene::start);
        add(20, () -> stop("ten of them, who cannot get up to him"));
        add(40, () -> { clearDemons(); cmd("gamerule doMobSpawning true"); });
        add(10, PerfScene::start);
        for (int i = 0; i < 14; i++) add(50, () -> cmd("tp @s ~70 200 ~", "effect give @s minecraft:slow_falling 5 0 true"));
        add(20, () -> stop("going through new country"));
        add(10, () -> { log("SMOKE OK"); MC.stop(); });
    }

    private static void ring(net.minecraft.server.level.ServerPlayer p, int n) {
        var l = p.serverLevel();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int x = (int) (p.getX() + Math.cos(a) * 14), z = (int) (p.getZ() + Math.sin(a) * 14);
            StrayDemon d = Reg.DEMON.get().create(l);
            d.moveTo(x + .5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + .5, 0, 0);
            d.setKind(DemonKind.values()[i % 4]);
            d.setTarget(p);
            l.addFreshEntity(d);
        }
    }

    private PerfScene() {}
}
