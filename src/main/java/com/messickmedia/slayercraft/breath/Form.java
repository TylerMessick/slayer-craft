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
    OBSCURING_CLOUDS(Style.MIST, "mist_7", 52, 43, 46, Task.BREAK, 6),

    UNKNOWING_FIRE(Style.FLAME, "flame_1", 24, 14, 18, Task.NONE, 0),
    RISING_SUN(Style.FLAME, "flame_2", 26, 16, 20, Task.FORM_HITS, 8),
    BLAZING_UNIVERSE(Style.FLAME, "flame_3", 32, 21, 27, Task.BURN, 6),
    BLOOMING_FLAME(Style.FLAME, "flame_4", 40, 32, 30, Task.BREAK, 4),
    FLAME_TIGER(Style.FLAME, "flame_5", 46, 36, 40, Task.DEFLECT, 6),
    /** The Ninth. Nobody alive has written down the Sixth, Seventh and Eighth. */
    RENGOKU(Style.FLAME, "flame_6", 64, 50, 62, Task.SLAY, 8),

    THUNDERCLAP(Style.THUNDER, "thunder_1", 28, 16, 20, Task.NONE, 0),
    RICE_SPIRIT(Style.THUNDER, "thunder_2", 28, 18, 22, Task.CHAIN, 5),
    THUNDER_SWARM(Style.THUNDER, "thunder_3", 42, 33, 32, Task.FORM_HITS, 12),
    DISTANT_THUNDER(Style.THUNDER, "thunder_4", 36, 25, 30, Task.DEFLECT, 5),
    HEAT_LIGHTNING(Style.THUNDER, "thunder_5", 30, 19, 24, Task.ARC, 6),
    RUMBLE_AND_FLASH(Style.THUNDER, "thunder_6", 60, 48, 58, Task.SLAY, 8),

    CAPRICE(Style.INSECT, "insect_1", 36, 26, 18, Task.NONE, 0),
    TRUE_FLUTTER(Style.INSECT, "insect_2", 26, 15, 16, Task.POISON, 6),
    COMPOUND_EYE(Style.INSECT, "insect_3", 36, 24, 28, Task.FORM_HITS, 15),
    ZIGZAG(Style.INSECT, "insect_4", 48, 37, 46, Task.WILT, 5),

    WINDING_SLASH(Style.SERPENT, "serpent_1", 32, 20, 16, Task.NONE, 0),
    VENOM_FANGS(Style.SERPENT, "serpent_2", 30, 19, 22, Task.FORM_HITS, 10),
    COIL_CHOKE(Style.SERPENT, "serpent_3", 48, 37, 34, Task.DEFLECT, 5),
    TWIN_HEADED(Style.SERPENT, "serpent_4", 36, 24, 28, Task.BIND, 4),
    SLITHERING(Style.SERPENT, "serpent_5", 60, 47, 52, Task.SLAY, 8),

    BRIAR_LASH(Style.THORN, "thorn_1", 26, 17, 16, Task.NONE, 0),
    THORN_FURROW(Style.THORN, "thorn_2", 30, 20, 24, Task.NONE, 0),
    BLOOD_ROSE(Style.THORN, "thorn_3", 32, 21, 30, Task.NONE, 0),
    CROWN_OF_BRIARS(Style.THORN, "thorn_4", 48, 32, 55, Task.NONE, 0),

    GRASP(Style.SHADOW, "shadow_1", 26, 17, 16, Task.NONE, 0),
    UNDERSTEP(Style.SHADOW, "shadow_2", 30, 24, 22, Task.NONE, 0),
    HUNDRED_HANDS(Style.SHADOW, "shadow_3", 44, 34, 38, Task.NONE, 0),
    STARLESS_NIGHT(Style.SHADOW, "shadow_4", 48, 32, 55, Task.NONE, 0);

    /** VANISH: make a demon lose you in the mist. AMBUSH: cut one that cannot see you. BURN: set one alight. CHAIN: the First Form of Thunder again, straight out of itself. ARC: lightning leaps from one demon to the next. POISON: get poison into a clean one. WILT: let the poison finish it. BIND: coil one up until it cannot move. */
    public enum Task { NONE, FORM_HITS, DEFLECT, SLAY, BREAK, VANISH, AMBUSH, BURN, CHAIN, ARC, POISON, WILT, BIND }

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

    /** What the form is called by: its place, except for the Ninth of Flame. */
    public int number() { return this == RENGOKU ? 9 : index + 1; }

    /** The First Form of Thunder can follow itself: no crouch, only the next draw. step: how many have gone before in a row. */
    public String clip(int step) { return step > 0 && this == THUNDERCLAP ? clip + "b" : clip; }
    public int lock(int step) { return step > 0 && this == THUNDERCLAP ? 11 : lock; }
    public int cost(int step) { return step > 0 && this == THUNDERCLAP ? 9 : cost; }

    public static Form byId(int i) { return values()[Math.max(0, Math.min(values().length - 1, i))]; }

    public MutableComponent title() { return Component.translatable("form.slayercraft." + clip); }

    /** The same, as a demon calls it. */
    public MutableComponent title(boolean dark) { return dark && !style.art() ? Component.translatable("form.slayercraft.dark." + clip) : title(); }

    public MutableComponent ordinalName() { return style.art() ? Component.translatable("form.slayercraft.art") : Component.translatable((style == Style.INSECT ? "form.slayercraft.dance" : "form.slayercraft.ordinal") + number()); }

    public MutableComponent taskText() { return Component.translatable("task.slayercraft." + task.name().toLowerCase(java.util.Locale.ROOT)); }
}
