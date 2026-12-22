package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.SlayerCraft;

import java.util.ArrayList;

/** Runs the timed beats of forms on the server thread. Beats are kept in a flat list; nothing is allocated on an idle tick. */
public final class Timeline {
    private record Beat(long due, Runnable run) {}

    private static final ArrayList<Beat> BEATS = new ArrayList<>(), DUE = new ArrayList<>();
    private static long now;

    public static void in(int ticks, Runnable run) {
        BEATS.add(new Beat(now + Math.max(1, ticks), run));
    }

    public static void tick() {
        now++;
        if (BEATS.isEmpty()) return;
        for (int i = 0; i < BEATS.size(); ) {
            if (BEATS.get(i).due <= now) DUE.add(BEATS.remove(i));
            else i++;
        }
        for (Beat b : DUE) {
            try {
                b.run.run();
            } catch (Exception e) {
                SlayerCraft.LOG.error("A timed beat failed", e);
            }
        }
        DUE.clear();
    }

    public static void clear() {
        BEATS.clear();
        DUE.clear();
    }

    private Timeline() {}
}
