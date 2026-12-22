package com.messickmedia.slayercraft.breath;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The five Water Breathing forms of this version. Times are ticks into the clip and match tools/anim/clips.py.
 * need/task: what the teacher asks before teaching this form.
 */
public enum WaterForm {
    SURFACE_SLASH("water_1", 20, 12, 15, 26, Task.NONE, 0),
    WATER_WHEEL("water_2", 26, 19, 24, 44, Task.FORM_HITS, 8),
    FLOWING_DANCE("water_3", 40, 35, 34, 70, Task.DEFLECT, 5),
    STRIKING_TIDE("water_4", 32, 26, 32, 64, Task.SLAY, 5),
    BLESSED_RAIN("water_5", 36, 28, 20, 50, Task.BREAK, 5);

    public enum Task { NONE, FORM_HITS, DEFLECT, SLAY, BREAK }

    public final String clip;
    public final int length, lock, cost, cooldown, need;
    public final Task task;

    WaterForm(String clip, int length, int lock, int cost, int cooldown, Task task, int need) {
        this.clip = clip;
        this.length = length;
        this.lock = lock;
        this.cost = cost;
        this.cooldown = cooldown;
        this.task = task;
        this.need = need;
    }

    public static WaterForm byId(int i) {
        return values()[Math.max(0, Math.min(values().length - 1, i))];
    }

    public MutableComponent title() {
        return Component.translatable("form.slayercraft." + clip);
    }

    public MutableComponent ordinalName() {
        return Component.translatable("form.slayercraft." + clip + ".ordinal");
    }

    public MutableComponent describe() {
        return Component.translatable("form.slayercraft." + clip + ".desc");
    }

    public MutableComponent taskText() {
        return Component.translatable("task.slayercraft." + task.name().toLowerCase(java.util.Locale.ROOT));
    }
}
