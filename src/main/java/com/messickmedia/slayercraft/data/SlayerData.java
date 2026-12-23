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
    private final int[] known = new int[STYLES], progress = new int[STYLES], selected = new int[STYLES], trained = new int[STYLES];
    /** Gourds burst so far; they get bigger. */
    public int gourds;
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
    /** The breathing of the teacher who travels with him, or empty, and which of them is the real one: an older one that turns up somewhere is not. */
    public String companion = "";
    public int trip;
    /** Night hunts finished, and times Lower Six has fallen. */
    public int hunts, lowerSix;
    /** One bit for each of the Twelve he has cut down, Lower Six first. */
    public int moons;
    /** Whose turn it is: the weakest he has not beaten yet; once all have fallen, any of them. */
    public boolean fit(com.messickmedia.slayercraft.entity.DemonKind k) { return demon() ? standing().ordinal() >= Blood.CHOSEN.ordinal() : mastered() && (!k.upper() || rank() == Rank.HASHIRA); }
    public com.messickmedia.slayercraft.entity.DemonKind nextMoon() {
        var all = com.messickmedia.slayercraft.entity.DemonKind.moons();
        int done = demon() ? seats : moons;
        for (int i = 0; i < all.length; i++) if ((done >> i & 1) == 0) return all[i];
        return all[(hunts + lowerSix) % all.length];
    }

    // ---------------------------------------------------------------- the king's blood
    /** What he is: 0 a human being, 1 a demon who kept his breathing, 2 and 3 a demon with an art of his own (Thorn, Shadow), 4 a demon who has not chosen yet. */
    public static final int HUMAN = 0, DARK = 1, THORN = 2, SHADOW = 3, UNCHOSEN = 4;
    public int nature;
    /** Drunk from slayers, and one bit for each seat among the Twelve he has taken, Lower Six first. */
    public int blood, seats;
    /** The highest he has been told about, and swordsmen of each breathing killed since he last took a form from one. */
    public int bloodRank;
    public final int[] taken = new int[STYLES];

    public boolean demon() { return nature != HUMAN; }
    public Blood standing() { return Blood.of(this); }
    public Style art() { return nature == THORN ? Style.THORN : nature == SHADOW ? Style.SHADOW : null; }
    /** Whether this is his to use as he is now. */
    public boolean usable(Style s) { return demon() && art() != null ? s == art() : !s.art(); }
    public boolean dark() { return nature == DARK; }
    /** The mark of a pillar. It is always there; it wakes in a fight. */
    public boolean marked() { return !demon() && rank() == Rank.HASHIRA; }
    public transient boolean markAwake;
    public static final float MARK = 1.25f;

    public int hearts() { return demon() ? standing().hearts() : rank().hearts(); }
    public float edge() { return demon() ? standing().edge() : rank().edge() * (marked() && markAwake ? MARK : 1); }
    public float press() { return 1 + (edge() - 1) * .45f; }
    public boolean outclasses() { return demon() || rank().outclasses(); }
    public transient int sunned;
    public transient long turnedAt = -1000;

    /** What he has earned, and the rank he holds; -1 until it has been counted for the first time. */
    public int merit, rank = -1;
    /** Ticks of his life spent in the middle of a fight, and how settled his breath is in this one, 0 to 1. */
    public int fought;
    public float flow;
    /** Seconds of fighting for each level of Total Concentration. */
    private static final int[] DEPTH = {90, 240, 480, 840, 1320};

    // not saved
    /** The training under way: what, since when, when its pose began and the last beat fell, how far along, where he stood, and which stone. */
    public transient Drill drill = Drill.NONE;
    public transient long drillStart, drillPose, drillBeat;
    public transient int drillCount;
    public transient net.minecraft.world.phys.Vec3 drillAt = net.minecraft.world.phys.Vec3.ZERO;
    public transient com.messickmedia.slayercraft.entity.TrainingBoulder drillRock;
    /** The First Form of Thunder in a row, and until when it can go on. */
    public transient int chain, alone;
    /** Near a teacher, when last looked. */
    public transient boolean dojo;
    public transient int dojoAt = -100;
    /** Ticks of running without a break. */
    public transient int running;
    public transient long chainUntil, nextLeap;
    public transient float shownFlow;
    public transient boolean dirty = true;
    /** Put to sleep until then, and not again before then. */
    public transient long asleep, wakeful;
    public transient boolean drowning;
    /** When he last rolled, whether that roll has already paid, and until when his next cut answers it. */
    public transient long rolled = -100, answerUntil;
    public transient boolean slipped;
    public transient long busyUntil, clashUntil, lastHurt = -200, lastCombat = -200, veilUntil, guardUntil;
    /** The form in progress, or the last one. */
    public transient Form doing;
    public transient int clashChain, clashFoe = -1;
    public transient float lastExhaustion;
    public transient boolean skillsGiven, searching;
    public transient long nextFoes;
    public transient int wornHash = Integer.MIN_VALUE;

    /** Killing a Lower Moon leaves deeper lungs behind. */
    public float maxBreath() { return MAX_BREATH + (moons > 0 ? 14 + Integer.bitCount(moons) * 6 : 0) + focus() * 10; }

    /** Total Concentration, 0 to 5: ten more breath each, and it comes back faster while fighting. */
    public int focus() {
        int n = 0;
        while (n < DEPTH.length && fought >= DEPTH[n] * 20) n++;
        return n;
    }

    /** How far to the next level, 0 to 1. */
    public float focusing() {
        int n = focus();
        if (n >= DEPTH.length) return 1;
        float a = n == 0 ? 0 : DEPTH[n - 1] * 20;
        return (fought - a) / (DEPTH[n] * 20 - a);
    }

    public void focus(int n) { fought = n <= 0 ? 0 : DEPTH[Math.min(DEPTH.length, n) - 1] * 20; dirty = true; }

    public Rank rank() { return Rank.byId(rank); }

    /** Sixfold; eightfold for one who knows all of Thunder. */
    public int chainMost() { return forms(Style.THUNDER) >= Style.THUNDER.count() ? 8 : 6; }

    /** Every form of at least one breathing. */
    public boolean mastered() {
        for (Style s : Style.breathings()) if (forms(s) >= s.count()) return true;
        return false;
    }

    /** At least one form of anything. */
    public boolean breathes() {
        for (Style s : Style.values()) if (usable(s) && forms(s) > 0) return true;
        return false;
    }

    public boolean slayer() { return stage.ordinal() >= Stage.SEEK.ordinal(); }

    public int forms() { return known[style.ordinal()]; }
    public int forms(Style s) { return known[s.ordinal()]; }
    public int progress() { return progress[style.ordinal()]; }
    public Form chosen() { return style.form(selected[style.ordinal()]); }

    public void forms(Style s, int n) {
        known[s.ordinal()] = Math.max(0, Math.min(s.count(), n));
        progress[s.ordinal()] = trained[s.ordinal()] = 0;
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

    /** Remembers a form as the chosen one of its own breathing, without taking that breathing up. */
    public void pick(Form f) { if (knows(f)) selected[f.style.ordinal()] = f.index; }

    /** Take up another breathing. */
    public void use(Style s) {
        style = s;
        restage();
        dirty = true;
    }

    /** The next breathing he knows besides this one, or null. */
    public Style next() {
        for (int i = 1; i < STYLES; i++) if (usable(Style.byId(style.ordinal() + i)) && forms(Style.byId(style.ordinal() + i)) > 0) return Style.byId(style.ordinal() + i);
        return null;
    }

    private void restage() {
        if (stage == Stage.LEARN || stage == Stage.MASTER) stage = forms() >= style.count() ? Stage.MASTER : Stage.LEARN;
    }

    public boolean knows(Form f) { return f.index < known[f.style.ordinal()]; }

    /** The form of this style being worked toward, or null once all of them are known. */
    public Form lesson(Style s) { return slayer() && !demon() && !s.art() && forms(s) < s.count() ? s.forms()[forms(s)] : null; }

    /** The lesson of the breathing in use, once a teacher has taken you on. */
    public Form lesson() { return stage == Stage.LEARN ? lesson(style) : null; }

    public int progress(Style s) { return progress[s.ordinal()]; }

    public boolean lessonDone(Style s) {
        Form f = lesson(s);
        return f != null && progress[s.ordinal()] >= f.need && trained[s.ordinal()] >= Drill.of(f).need();
    }

    public int trained(Style s) { return trained[s.ordinal()]; }

    /** One sitting finished. True if the lesson had asked for it. */
    public boolean train(Drill k) {
        Drill.Ask a = Drill.of(lesson());
        if (a.drill() != k || k == Drill.NONE || trained[style.ordinal()] >= a.need()) return false;
        trained[style.ordinal()]++;
        dirty = true;
        return true;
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
        for (Style s : Style.values()) t.putIntArray(s.id(), new int[]{known[s.ordinal()], progress[s.ordinal()], selected[s.ordinal()], trained[s.ordinal()]});
        t.putInt("kills", kills);
        t.putFloat("breath", breath);
        t.putBoolean("back", carryBack);
        if (goal != null) t.putLong("goal", goal.asLong());
        t.putString("goal_style", goalStyle.id());
        t.putInt("hunts", hunts);
        t.putInt("lower_six", lowerSix);
        t.putInt("moons", moons);
        if (nature != HUMAN || blood > 0 || seats > 0) {
            t.putInt("nature", nature);
            t.putInt("blood", blood);
            t.putInt("seats", seats);
            t.putInt("blood_rank", bloodRank);
            t.putIntArray("taken", taken);
        }
        t.putInt("merit", merit);
        if (!companion.isEmpty()) t.putString("companion", companion);
        t.putInt("trip", trip);
        t.putInt("gourds", gourds);
        t.putInt("rank", rank);
        t.putInt("fought", fought);
        t.putFloat("flow", flow);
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
            trained[s.ordinal()] = v.length > 3 ? Math.max(0, v[3]) : 0;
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
        moons = t.getInt("moons") | (lowerSix > 0 ? 1 : 0);
        nature = t.getInt("nature");
        blood = t.getInt("blood");
        seats = t.getInt("seats");
        bloodRank = t.getInt("blood_rank");
        int[] took = t.getIntArray("taken");
        System.arraycopy(took, 0, taken, 0, Math.min(took.length, taken.length));
        if (t.contains("rank")) {
            merit = t.getInt("merit");
            rank = t.getInt("rank");
        } else {
            // from before there were ranks: what is on record counts
            merit = kills + hunts * 6 + (lowerSix > 0 ? 25 + (lowerSix - 1) * 10 : 0);
            for (Style s : Style.breathings()) merit += forms(s) * 3 + (forms(s) >= s.count() ? 10 : 0);
            rank = -1;
        }
        fought = t.getInt("fought");
        companion = t.getString("companion");
        trip = t.getInt("trip");
        gourds = t.getInt("gourds");
        flow = t.getFloat("flow");
        mission = Mission.of(t.getString("mission"));
        missionAt = BlockPos.of(t.getLong("mission_at"));
        missionLeft = t.getInt("mission_left");
        missionStep = t.getInt("mission_step");
        dirty = true;
    }
}
