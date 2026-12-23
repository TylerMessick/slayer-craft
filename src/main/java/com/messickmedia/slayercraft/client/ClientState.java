package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;

/** What this client knows: its own slayer data, who wears a katana, and short-lived HUD state. Times are client game ticks. */
public final class ClientState {
    public static SlayerData data = new SlayerData();
    public static final Int2ObjectOpenHashMap<Net.Worn> WORN = new Int2ObjectOpenHashMap<>();
    public static int tick;
    /** When the king's blood took hold of him. */
    public static int turnAt = -1000;
    public static Form form, refusedForm;
    public static int formAt = -1000, refusedAt = -1000, refusedWhy;
    public static int clashAt = -1000, clashLen, clashChain;
    public static boolean clashPressed;
    public static StrayDemon foe;
    public static int foeAt = -1000;
    public static float trauma;
    /** Asleep on his feet until this tick, and since when. */
    public static int asleep, asleepAt;
    /** Not asleep: under water. */
    public static boolean drowning;

    /** How many times the form in progress has followed itself. */
    public static int step;

    static void formStart(Form f, int n) {
        form = f;
        step = n;
        formAt = tick;
    }

    /** Ticks until another form can begin (0 = now). */
    public static int busy() {
        return form == null ? 0 : Math.max(0, formAt + form.lock(step) - 4 - tick);
    }

    /** The First Form of Thunder is under way or only just over, and can go straight on. */
    public static boolean chains() { return form == Form.THUNDERCLAP && step + 1 < data.chainMost() && tick <= formAt + form.lock(step) - 4 + 11; }

    static void clash(int ticks, int chain) {
        clashChain = chain;
        clashPressed = false;
        clashAt = tick;
        clashLen = ticks;
        shake(ticks == 0 ? 0.5f : 0.35f + chain * 0.06f);
    }

    static void refuse(int why, Form f) {
        refusedWhy = why;
        refusedForm = f;
        refusedAt = tick;
    }

    public static void shake(float amount) { trauma = Math.min(1f, trauma + amount); }

    static void tick() {
        tick++;
        trauma = Math.max(0, trauma - 0.07f);
        if (foe != null && (foe.isRemoved() || tick - foeAt > 120)) foe = null;
        // one of the Twelve is never out of mind while he is near
        if (tick % 20 == 0 && !(foe instanceof com.messickmedia.slayercraft.entity.Moon) && Minecraft.getInstance().player != null && data.slayer())
            for (var s : Minecraft.getInstance().level.getEntitiesOfClass(com.messickmedia.slayercraft.entity.Moon.class, Minecraft.getInstance().player.getBoundingBox().inflate(40, 20, 40))) if (s.isAlive()) watch(s);
        if (foe instanceof com.messickmedia.slayercraft.entity.Moon s && s.isAlive() && s.distanceToSqr(Minecraft.getInstance().player) < 44 * 44) foeAt = tick;
        if (Minecraft.getInstance().crosshairPickEntity instanceof StrayDemon d) watch(d);
    }

    public static void watch(StrayDemon d) {
        if (foe instanceof com.messickmedia.slayercraft.entity.Moon && foe.isAlive() && !(d instanceof com.messickmedia.slayercraft.entity.Moon)) return;
        foe = d;
        foeAt = tick;
    }

    static void reset() {
        data = new SlayerData();
        WORN.clear();
        form = null;
        foe = null;
        trauma = 0;
        Sheath.clear();
        Crow.clear();
        Band.clear();
        Drills.clear();
    }

    private ClientState() {}
}
