package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.breath.Style;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.UUID;

/** Everything a slayer carries between sessions. Lives on the player as an attachment and survives death. */
public class SlayerData implements INBTSerializable<CompoundTag> {
    public float breath = 100;
    public int xp;
    public int rank;
    public boolean concentrating;
    public int concentrationTicks;
    public boolean constant;
    public boolean mark;
    /** Bits 0-5: Lower Six..Lower One, 6-11: Upper Six..Upper One, 12: Ender Demon. */
    public int defeated;
    public int demonKills;
    public final int[][] uses = new int[Style.values().length][];
    public final int[] selected = new int[Style.values().length];
    public long cooldownUntil;
    public long counterUntil;
    public int counterCharges;
    public float counterDamage;
    public int counterStyle;
    public int fluxStacks;
    public long fluxUntil;
    public boolean forged;
    public UUID crow;
    public int missionMoon = -1;
    public UUID missionEntity;
    public long nextMission;

    /** Not saved: set whenever the client needs a fresh copy. */
    public transient boolean dirty = true;

    public SlayerData() {
        for (Style s : Style.values()) uses[s.ordinal()] = new int[s.forms().size()];
    }

    public int uses(Style s, int form) {
        int[] u = uses[s.ordinal()];
        return form >= 0 && form < u.length ? u[form] : 0;
    }

    public boolean hasDefeated(int moon) {
        return (defeated & (1 << moon)) != 0;
    }

    public float maxBreath() {
        return 100 + 8 * rank;
    }

    public void markDirty() {
        dirty = true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag t = new CompoundTag();
        t.putFloat("breath", breath);
        t.putInt("xp", xp);
        t.putInt("rank", rank);
        t.putBoolean("tc", concentrating);
        t.putInt("tcTicks", concentrationTicks);
        t.putBoolean("constant", constant);
        t.putBoolean("mark", mark);
        t.putInt("defeated", defeated);
        t.putInt("kills", demonKills);
        for (Style s : Style.values()) {
            t.putIntArray("uses_" + s.name(), uses[s.ordinal()]);
        }
        t.putIntArray("selected", selected);
        t.putLong("cooldown", cooldownUntil);
        t.putLong("counterUntil", counterUntil);
        t.putInt("counterCharges", counterCharges);
        t.putInt("flux", fluxStacks);
        t.putLong("fluxUntil", fluxUntil);
        t.putBoolean("forged", forged);
        if (crow != null) t.putUUID("crow", crow);
        t.putInt("missionMoon", missionMoon);
        if (missionEntity != null) t.putUUID("missionEntity", missionEntity);
        t.putLong("nextMission", nextMission);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag t) {
        breath = t.getFloat("breath");
        xp = t.getInt("xp");
        rank = t.getInt("rank");
        concentrating = t.getBoolean("tc");
        concentrationTicks = t.getInt("tcTicks");
        constant = t.getBoolean("constant");
        mark = t.getBoolean("mark");
        defeated = t.getInt("defeated");
        demonKills = t.getInt("kills");
        for (Style s : Style.values()) {
            int[] saved = t.getIntArray("uses_" + s.name());
            int[] into = uses[s.ordinal()];
            System.arraycopy(saved, 0, into, 0, Math.min(saved.length, into.length));
        }
        int[] sel = t.getIntArray("selected");
        System.arraycopy(sel, 0, selected, 0, Math.min(sel.length, selected.length));
        cooldownUntil = t.getLong("cooldown");
        counterUntil = t.getLong("counterUntil");
        counterCharges = t.getInt("counterCharges");
        fluxStacks = t.getInt("flux");
        fluxUntil = t.getLong("fluxUntil");
        forged = t.getBoolean("forged");
        crow = t.hasUUID("crow") ? t.getUUID("crow") : null;
        missionMoon = t.contains("missionMoon") ? t.getInt("missionMoon") : -1;
        missionEntity = t.hasUUID("missionEntity") ? t.getUUID("missionEntity") : null;
        nextMission = t.getLong("nextMission");
        dirty = true;
    }
}
