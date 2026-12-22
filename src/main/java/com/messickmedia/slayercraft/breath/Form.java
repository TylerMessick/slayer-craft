package com.messickmedia.slayercraft.breath;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Every breathing form. Times are ticks into the clip and match tools/anim/clips.py.
 * need/task: what the teacher asks before teaching this form.
 */
public enum Form {
    SURFACE_SLASH(Style.WATER, "water_1", 20, 12, 15, Task.NONE, 0),
    WATER_WHEEL(Style.WATER, "water_2", 26, 19, 24, Task.FORM_HITS, 8),
    FLOWING_DANCE(Style.WATER, "water_3", 40, 35, 34, Task.DEFLECT, 5),
    STRIKING_TIDE(Style.WATER, "water_4", 32, 26, 32, Task.SLAY, 5),
    BLESSED_RAIN(Style.WATER, "water_5", 36, 28, 20, Task.BREAK, 5),

    LOW_CLOUDS(Style.MIST, "mist_1", 20, 12, 14, Task.NONE, 0),
    EIGHT_LAYERS(Style.MIST, "mist_2", 34, 27, 26, Task.FORM_HITS, 8),
    SCATTERING_SPLASH(Style.MIST, "mist_3", 28, 20, 24, Task.VANISH, 3),
    SHIFTING_FLOW(Style.MIST, "mist_4", 26, 17, 20, Task.DEFLECT, 4),
    SEA_OF_CLOUDS(Style.MIST, "mist_5", 44, 36, 36, Task.AMBUSH, 4),
    LUNAR_MIST(Style.MIST, "mist_6", 36, 27, 34, Task.SLAY, 6),
    OBSCURING_CLOUDS(Style.MIST, "mist_7", 52, 43, 46, Task.BREAK, 6);

    /** VANISH: make a demon lose you in the mist. AMBUSH: cut one that cannot see you. */
    public enum Task { NONE, FORM_HITS, DEFLECT, SLAY, BREAK, VANISH, AMBUSH }

    public final Style style;
    /** Place within its style, from 0. */
    public final int index;
    public final String clip;
    public final int length, lock, cost, need;
    public final Task task;

    Form(Style style, String clip, int length, int lock, int cost, Task task, int need) {
        this.style = style;
        this.index = clip.charAt(clip.length() - 1) - '1';
        this.clip = clip;
        this.length = length;
        this.lock = lock;
        this.cost = cost;
        this.task = task;
        this.need = need;
    }

    public static Form byId(int i) { return values()[Math.max(0, Math.min(values().length - 1, i))]; }

    public MutableComponent title() { return Component.translatable("form.slayercraft." + clip); }

    public MutableComponent ordinalName() { return Component.translatable("form.slayercraft.ordinal" + (index + 1)); }

    public MutableComponent taskText() { return Component.translatable("task.slayercraft." + task.name().toLowerCase(java.util.Locale.ROOT)); }
}
