package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.breath.WaterForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** One player's path. Saved with the player, kept through death, mirrored to their own client when it changes. */
public final class SlayerData implements INBTSerializable<CompoundTag> {
    public static final float MAX_BREATH = 100;

    public Stage stage = Stage.FORGE;
    /** How many Water forms are known, in order (0 to 5). */
    public int forms;
    /** Progress on the current lesson. */
    public int progress;
    public int kills;
    public int selected;
    public float breath = MAX_BREATH;
    public boolean carryBack;
    /** Where the objective points, or null. */
    public BlockPos goal;

    // not saved
    public transient boolean dirty = true;
    public transient long busyUntil, clashUntil, lastHurt = -200, lastCombat = -200;
    public transient int clashChain, clashFoe = -1;
    public transient float lastExhaustion;
    public transient boolean skillsGiven;
    public transient int wornHash = Integer.MIN_VALUE;

    public boolean slayer() {
        return stage.ordinal() >= Stage.SEEK.ordinal();
    }

    public boolean knows(WaterForm f) {
        return f.ordinal() < forms;
    }

    /** The form being worked toward, or null once all five are known. */
    public WaterForm lesson() {
        return stage == Stage.LEARN && forms < WaterForm.values().length ? WaterForm.values()[forms] : null;
    }

    public boolean lessonDone() {
        WaterForm f = lesson();
        return f != null && progress >= f.need;
    }

    /** Counts toward the current lesson if it asks for this kind of practice. */
    public void practice(WaterForm.Task task, int amount) {
        WaterForm f = lesson();
        if (f == null || f.task != task || progress >= f.need) return;
        progress = Math.min(f.need, progress + amount);
        dirty = true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        t.putString("stage", stage.name());
        t.putInt("forms", forms);
        t.putInt("progress", progress);
        t.putInt("kills", kills);
        t.putInt("selected", selected);
        t.putFloat("breath", breath);
        t.putBoolean("back", carryBack);
        if (goal != null) t.putLong("goal", goal.asLong());
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider p, CompoundTag t) {
        try {
            stage = Stage.valueOf(t.getString("stage"));
        } catch (IllegalArgumentException e) {
            stage = Stage.FORGE;
        }
        forms = Math.max(0, Math.min(WaterForm.values().length, t.getInt("forms")));
        progress = t.getInt("progress");
        kills = t.getInt("kills");
        selected = Math.max(0, Math.min(WaterForm.values().length - 1, t.getInt("selected")));
        breath = t.contains("breath") ? t.getFloat("breath") : MAX_BREATH;
        carryBack = t.getBoolean("back");
        goal = t.contains("goal") ? BlockPos.of(t.getLong("goal")) : null;
        dirty = true;
    }
}
