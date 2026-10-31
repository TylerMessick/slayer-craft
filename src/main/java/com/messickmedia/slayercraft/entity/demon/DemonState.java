package com.messickmedia.slayercraft.entity.demon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-demon runtime state. */
public class DemonState {
    public ServerBossEvent bar;
    public long woundUntil;
    public boolean initialized;
    /** Echoes and twins give no rewards. */
    public boolean echo;
    public int phase;
    public boolean warned;
    public UUID partner;
    public long downedUntil;
    public int counter;
    private final Map<String, Long> ready = new HashMap<>();

    public void wound(long now, int ticks) {
        woundUntil = Math.max(woundUntil, now + ticks);
    }

    /** True (and starts the cooldown) when the named ability is off cooldown. */
    public boolean ready(String key, long now, int cooldown) {
        Long t = ready.get(key);
        if (t == null) {
            ready.put(key, now + cooldown / 2);
            return false;
        }
        if (now < t) return false;
        ready.put(key, now + cooldown);
        return true;
    }

    public void save(CompoundTag tag) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("echo", echo);
        t.putInt("phase", phase);
        t.putBoolean("init", initialized);
        if (partner != null) t.putUUID("partner", partner);
        tag.put("slayercraft_demon", t);
    }

    public void load(CompoundTag tag) {
        CompoundTag t = tag.getCompound("slayercraft_demon");
        echo = t.getBoolean("echo");
        phase = t.getInt("phase");
        initialized = t.getBoolean("init");
        partner = t.hasUUID("partner") ? t.getUUID("partner") : null;
    }
}
