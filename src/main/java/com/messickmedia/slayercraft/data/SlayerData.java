package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** One player's path. Saved with the player, kept through death, mirrored to their own client when it changes. */
public final class SlayerData implements INBTSerializable<CompoundTag> {
    public static final float MAX_BREATH = 100;
    private static final int STYLES = Style.values().length;

    public Stage stage = Stage.FORGE;
    /** The breathing in use. */
    public Style style = Style.WATER;
    /** For each style: how many forms are known, in order; progress on its current lesson; and the chosen form. */
    private final int[] known = new int[STYLES], progress = new int[STYLES], selected = new int[STYLES];
    public int kills;
    public float breath = MAX_BREATH;
    public boolean carryBack;
    /** Where the objective points, or null. */
    public BlockPos goal;
    /** The breathing taught there. */
    public Style goalStyle = Style.WATER;

    /** What the crow has sent this slayer to do, where, how many are left, and how it stands: 0 on the way, 1 waiting for night, 2 fighting. */
    public Mission mission;
    public BlockPos missionAt = BlockPos.ZERO;
    public int missionLeft, missionStep;
    /** Night hunts finished, and times Lower Six has fallen. */
    public int hunts, lowerSix;

    // not saved
    public transient boolean dirty = true;
    public transient long busyUntil, clashUntil, lastHurt = -200, lastCombat = -200, veilUntil, guardUntil;
    /** The form in progress, or the last one. */
    public transient Form doing;
    public transient int clashChain, clashFoe = -1;
    public transient float lastExhaustion;
    public transient boolean skillsGiven, searching;
    public transient long nextFoes;
    public transient int wornHash = Integer.MIN_VALUE;

    /** Killing a Lower Moon leaves deeper lungs behind. */
    public float maxBreath() { return lowerSix > 0 ? MAX_BREATH + 20 : MAX_BREATH; }

    /** Every form of at least one breathing. */
    public boolean mastered() {
        for (Style s : Style.values()) if (forms(s) >= s.count()) return true;
        return false;
    }

    /** At least one form of anything. */
    public boolean breathes() {
        for (Style s : Style.values()) if (forms(s) > 0) return true;
        return false;
    }

    public boolean slayer() { return stage.ordinal() >= Stage.SEEK.ordinal(); }

    public int forms() { return known[style.ordinal()]; }
    public int forms(Style s) { return known[s.ordinal()]; }
    public int progress() { return progress[style.ordinal()]; }
    public Form chosen() { return style.form(selected[style.ordinal()]); }

    public void forms(Style s, int n) {
        known[s.ordinal()] = Math.max(0, Math.min(s.count(), n));
        progress[s.ordinal()] = 0;
        restage();
        dirty = true;
    }

    public void choose(Form f) {
        if (!knows(f)) return;
        style = f.style;
        selected[style.ordinal()] = f.index;
        restage();
        dirty = true;
    }

    /** Take up another breathing. */
    public void use(Style s) {
        style = s;
        restage();
        dirty = true;
    }

    /** The next breathing he knows besides this one, or null. */
    public Style next() {
        for (int i = 1; i < STYLES; i++) if (forms(Style.byId(style.ordinal() + i)) > 0) return Style.byId(style.ordinal() + i);
        return null;
    }

    private void restage() {
        if (stage == Stage.LEARN || stage == Stage.MASTER) stage = forms() >= style.count() ? Stage.MASTER : Stage.LEARN;
    }

    public boolean knows(Form f) { return f.index < known[f.style.ordinal()]; }

    /** The form of this style being worked toward, or null once all of them are known. */
    public Form lesson(Style s) { return slayer() && forms(s) < s.count() ? s.forms()[forms(s)] : null; }

    /** The lesson of the breathing in use, once a teacher has taken you on. */
    public Form lesson() { return stage == Stage.LEARN ? lesson(style) : null; }

    public int progress(Style s) { return progress[s.ordinal()]; }

    public boolean lessonDone(Style s) {
        Form f = lesson(s);
        return f != null && progress[s.ordinal()] >= f.need;
    }

    /** Counts toward the current lesson if it asks for this kind of practice. */
    public void practice(Form.Task task, int amount) {
        Form f = lesson();
        int i = style.ordinal();
        if (f == null || f.task != task || progress[i] >= f.need) return;
        progress[i] = Math.min(f.need, progress[i] + amount);
        dirty = true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        t.putString("stage", stage.name());
        t.putString("style", style.id());
        for (Style s : Style.values()) t.putIntArray(s.id(), new int[]{known[s.ordinal()], progress[s.ordinal()], selected[s.ordinal()]});
        t.putInt("kills", kills);
        t.putFloat("breath", breath);
        t.putBoolean("back", carryBack);
        if (goal != null) t.putLong("goal", goal.asLong());
        t.putString("goal_style", goalStyle.id());
        t.putInt("hunts", hunts);
        t.putInt("lower_six", lowerSix);
        if (mission != null) {
            t.putString("mission", mission.id());
            t.putLong("mission_at", missionAt.asLong());
            t.putInt("mission_left", missionLeft);
            t.putInt("mission_step", missionStep);
        }
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider p, CompoundTag t) {
        try {
            stage = Stage.valueOf(t.getString("stage"));
        } catch (IllegalArgumentException e) {
            stage = Stage.FORGE;
        }
        style = Style.of(t.getString("style"));
        for (Style s : Style.values()) {
            // before 2.3 there was only water, saved without a name
            int[] v = t.contains(s.id()) ? t.getIntArray(s.id()) : s == Style.WATER ? new int[]{t.getInt("forms"), t.getInt("progress"), t.getInt("selected")} : new int[3];
            if (v.length < 3) v = new int[3];
            known[s.ordinal()] = Math.max(0, Math.min(s.count(), v[0]));
            progress[s.ordinal()] = Math.max(0, v[1]);
            selected[s.ordinal()] = Math.max(0, Math.min(s.count() - 1, v[2]));
        }
        restage();
        kills = t.getInt("kills");
        breath = t.contains("breath") ? t.getFloat("breath") : MAX_BREATH;
        carryBack = t.getBoolean("back");
        goal = t.contains("goal") ? BlockPos.of(t.getLong("goal")) : null;
        goalStyle = Style.of(t.getString("goal_style"));
        hunts = t.getInt("hunts");
        lowerSix = t.getInt("lower_six");
        mission = Mission.of(t.getString("mission"));
        missionAt = BlockPos.of(t.getLong("mission_at"));
        missionLeft = t.getInt("mission_left");
        missionStep = t.getInt("mission_step");
        dirty = true;
    }
}
