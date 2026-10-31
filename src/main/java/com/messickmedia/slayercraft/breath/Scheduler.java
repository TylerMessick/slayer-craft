package com.messickmedia.slayercraft.breath;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Runs multi-tick form steps on the server thread. Ticked from ServerTickEvent. */
public final class Scheduler {
    private record Task(long due, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();
    private static long now;

    public static void schedule(int delayTicks, Runnable run) {
        PENDING.add(new Task(now + Math.max(1, delayTicks), run));
    }

    public static void tick() {
        now++;
        TASKS.addAll(PENDING);
        PENDING.clear();
        Iterator<Task> it = TASKS.iterator();
        List<Task> due = new ArrayList<>();
        while (it.hasNext()) {
            Task t = it.next();
            if (t.due <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.run.run();
            } catch (Exception e) {
                com.messickmedia.slayercraft.SlayerCraft.LOGGER.error("Form step failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
        PENDING.clear();
    }

    private Scheduler() {}
}
