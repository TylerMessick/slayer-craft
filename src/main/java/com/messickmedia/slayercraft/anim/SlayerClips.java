package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.SlayerCraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.LinkedHashMap;
import java.util.Map;

/** Our clips, registered with Epic Fight like its own. The files come from tools/anim; lengths and ticks match clips.py. */
public final class SlayerClips {
    private enum Kind { DODGE, ACTION, STEER, UPPER, LOOP, DEATH }

    private record Clip(Kind kind, float blend, int lock) {}

    private static final Map<String, Clip> CLIPS = new LinkedHashMap<>();
    private static final Map<String, AnimationAccessor<? extends StaticAnimation>> READY = new LinkedHashMap<>();

    static {
        CLIPS.put("water_1", new Clip(Kind.ACTION, 0.10f, 12));
        CLIPS.put("water_2", new Clip(Kind.ACTION, 0.10f, 19));
        CLIPS.put("water_3", new Clip(Kind.STEER, 0.10f, 35));
        CLIPS.put("water_4", new Clip(Kind.STEER, 0.10f, 26));
        CLIPS.put("water_5", new Clip(Kind.ACTION, 0.15f, 28));
        CLIPS.put("mist_1", new Clip(Kind.ACTION, 0.08f, 12));
        CLIPS.put("mist_2", new Clip(Kind.STEER, 0.08f, 27));
        CLIPS.put("mist_3", new Clip(Kind.ACTION, 0.10f, 20));
        CLIPS.put("mist_4", new Clip(Kind.ACTION, 0.08f, 17));
        CLIPS.put("mist_5", new Clip(Kind.STEER, 0.10f, 36));
        CLIPS.put("mist_6", new Clip(Kind.STEER, 0.10f, 27));
        CLIPS.put("mist_7", new Clip(Kind.STEER, 0.15f, 43));
        CLIPS.put("flame_1", new Clip(Kind.ACTION, 0.08f, 14));
        CLIPS.put("flame_2", new Clip(Kind.ACTION, 0.10f, 16));
        CLIPS.put("flame_3", new Clip(Kind.ACTION, 0.10f, 21));
        CLIPS.put("flame_4", new Clip(Kind.STEER, 0.10f, 32));
        CLIPS.put("flame_5", new Clip(Kind.STEER, 0.10f, 36));
        CLIPS.put("flame_6", new Clip(Kind.STEER, 0.12f, 50));
        CLIPS.put("thunder_1", new Clip(Kind.STEER, 0.08f, 16));
        CLIPS.put("thunder_1b", new Clip(Kind.STEER, 0.02f, 11));
        CLIPS.put("thunder_2", new Clip(Kind.ACTION, 0.08f, 18));
        CLIPS.put("thunder_3", new Clip(Kind.STEER, 0.08f, 33));
        CLIPS.put("thunder_4", new Clip(Kind.ACTION, 0.10f, 25));
        CLIPS.put("thunder_5", new Clip(Kind.ACTION, 0.10f, 19));
        CLIPS.put("thunder_6", new Clip(Kind.STEER, 0.12f, 48));
        CLIPS.put("insect_1", new Clip(Kind.STEER, 0.08f, 26));
        CLIPS.put("insect_2", new Clip(Kind.ACTION, 0.08f, 15));
        CLIPS.put("insect_3", new Clip(Kind.STEER, 0.08f, 24));
        CLIPS.put("insect_4", new Clip(Kind.STEER, 0.08f, 37));
        CLIPS.put("serpent_1", new Clip(Kind.STEER, 0.08f, 20));
        CLIPS.put("serpent_2", new Clip(Kind.STEER, 0.08f, 19));
        CLIPS.put("serpent_3", new Clip(Kind.STEER, 0.08f, 37));
        CLIPS.put("serpent_4", new Clip(Kind.STEER, 0.08f, 24));
        CLIPS.put("serpent_5", new Clip(Kind.STEER, 0.08f, 47));
        CLIPS.put("meditate", new Clip(Kind.ACTION, 0.30f, 140));
        CLIPS.put("train_end", new Clip(Kind.ACTION, 0.35f, 2));
        CLIPS.put("gourd_blow", new Clip(Kind.ACTION, 0.18f, 40));
        CLIPS.put("gourd_burst", new Clip(Kind.ACTION, 0.04f, 16));
        CLIPS.put("boulder_ready", new Clip(Kind.ACTION, 0.20f, 44));
        CLIPS.put("boulder_cut", new Clip(Kind.ACTION, 0.04f, 24));
        CLIPS.put("boulder_split", new Clip(Kind.ACTION, 0.04f, 34));
        CLIPS.put("clash", new Clip(Kind.ACTION, 0.03f, 5));
        CLIPS.put("draw_back", new Clip(Kind.UPPER, 0.08f, 0));
        CLIPS.put("teacher_idle", new Clip(Kind.LOOP, 0.25f, 0));
        CLIPS.put("teacher_bow", new Clip(Kind.ACTION, 0.20f, 30));
        CLIPS.put("demon_idle", new Clip(Kind.LOOP, 0.20f, 0));
        CLIPS.put("demon_walk", new Clip(Kind.LOOP, 0.15f, 0));
        CLIPS.put("demon_run", new Clip(Kind.LOOP, 0.12f, 0));
        CLIPS.put("demon_rake", new Clip(Kind.ACTION, 0.10f, 24));
        CLIPS.put("demon_frenzy", new Clip(Kind.ACTION, 0.10f, 40));
        CLIPS.put("demon_pounce", new Clip(Kind.ACTION, 0.12f, 34));
        CLIPS.put("demon_recoil", new Clip(Kind.ACTION, 0.03f, 12));
        CLIPS.put("demon_broken", new Clip(Kind.ACTION, 0.05f, 64));
        CLIPS.put("demon_slam", new Clip(Kind.ACTION, 0.12f, 40));
        CLIPS.put("demon_leapback", new Clip(Kind.ACTION, 0.05f, 15));
        CLIPS.put("six_fold", new Clip(Kind.ACTION, 0.10f, 46));
        CLIPS.put("six_grasp", new Clip(Kind.ACTION, 0.10f, 38));
        CLIPS.put("six_palms", new Clip(Kind.ACTION, 0.12f, 44));
        CLIPS.put("six_call", new Clip(Kind.ACTION, 0.10f, 26));
        CLIPS.put("demon_rage", new Clip(Kind.ACTION, 0.10f, 28));
        for (String s : new String[]{"brute_idle", "brute_walk", "stalker_idle", "stalker_walk", "stalker_run", "howler_idle", "howler_walk", "six_idle", "six_walk", "six_run", "lasher_idle", "lasher_walk", "sinker_idle", "sinker_walk", "spitter_idle", "spitter_walk", "gnawer_idle", "gnawer_run", "bloater_idle", "bloater_walk", "moon_idle", "moon_walk", "moon_run", "drum_idle"}) CLIPS.put(s, new Clip(Kind.LOOP, 0.15f, 0));
        for (String s : new String[]{"fp_idle", "fp_walk", "fp_run", "fp_guard", "fp_free", "fp_sheath", "fp_boulder_ready", "fp_gourd_hold", "fp_gourd_blow"}) CLIPS.put(s, new Clip(Kind.LOOP, 0f, 0));
        for (String s : new String[]{"fp_draw", "fp_swing", "fp_cut_left", "fp_cut_right", "fp_cut_down", "fp_cut_up", "fp_cut_thrust", "fp_sheathe", "fp_iai", "fp_water_1", "fp_water_2", "fp_water_3", "fp_water_4", "fp_water_5", "fp_mist_1", "fp_mist_2", "fp_mist_3", "fp_mist_4", "fp_mist_5", "fp_mist_6", "fp_mist_7", "fp_flame_1", "fp_flame_2", "fp_flame_3", "fp_flame_4", "fp_flame_5", "fp_flame_6", "fp_thunder_1", "fp_thunder_1b", "fp_thunder_2", "fp_thunder_3", "fp_thunder_4", "fp_thunder_5", "fp_thunder_6", "fp_insect_1", "fp_insect_2", "fp_insect_3", "fp_insect_4", "fp_serpent_1", "fp_serpent_2", "fp_serpent_3", "fp_serpent_4", "fp_serpent_5", "fp_boulder_cut", "fp_boulder_split", "fp_roll"}) CLIPS.put(s, new Clip(Kind.UPPER, 0f, 0));
        CLIPS.put("roll", new Clip(Kind.DODGE, 0.05f, 9));
        CLIPS.put("roll_back", new Clip(Kind.DODGE, 0.05f, 9));
        CLIPS.put("sword_one", new Clip(Kind.ACTION, 0.06f, 12));
        CLIPS.put("sword_two", new Clip(Kind.ACTION, 0.06f, 22));
        CLIPS.put("blood_turn", new Clip(Kind.ACTION, 0.12f, 66));
        CLIPS.put("thorn_1", new Clip(Kind.STEER, 0.08f, 17));
        CLIPS.put("thorn_2", new Clip(Kind.ACTION, 0.08f, 20));
        CLIPS.put("thorn_3", new Clip(Kind.STEER, 0.08f, 21));
        CLIPS.put("thorn_4", new Clip(Kind.ACTION, 0.12f, 32));
        CLIPS.put("shadow_1", new Clip(Kind.STEER, 0.08f, 17));
        CLIPS.put("shadow_2", new Clip(Kind.STEER, 0.05f, 24));
        CLIPS.put("shadow_3", new Clip(Kind.STEER, 0.08f, 34));
        CLIPS.put("shadow_4", new Clip(Kind.ACTION, 0.12f, 32));
        for (String s : new String[]{"fp_thorn_1", "fp_thorn_2", "fp_thorn_3", "fp_thorn_4", "fp_shadow_1", "fp_shadow_2", "fp_shadow_3", "fp_shadow_4"}) CLIPS.put(s, new Clip(Kind.UPPER, 0f, 0));
        for (String s : new String[]{"corps_ready", "corps_step"}) CLIPS.put(s, new Clip(Kind.LOOP, 0.15f, 0));
        String[] moon = {"moon_weave", "moon_pull", "moon_cage", "moon_throw", "moon_throws", "moon_kick", "moon_point", "moon_lift", "moon_hush", "drum_one", "drum_left", "drum_roll", "fist_one", "fist_rush"};
        int[] lock = {36, 34, 50, 28, 52, 40, 32, 34, 46, 26, 26, 64, 22, 50};
        for (int i = 0; i < moon.length; i++) CLIPS.put(moon[i], new Clip(Kind.ACTION, 0.12f, lock[i]));
        CLIPS.put("lash", new Clip(Kind.ACTION, 0.10f, 34));
        CLIPS.put("sink_down", new Clip(Kind.ACTION, 0.08f, 20));
        CLIPS.put("sink_up", new Clip(Kind.ACTION, 0f, 26));
        CLIPS.put("spit", new Clip(Kind.ACTION, 0.10f, 34));
        CLIPS.put("bloat", new Clip(Kind.ACTION, 0.10f, 34));
        CLIPS.put("gnaw", new Clip(Kind.ACTION, 0.06f, 22));
        CLIPS.put("demon_death", new Clip(Kind.DEATH, 0.10f, 40));
    }

    public static void init(IEventBus bus) {
        bus.addListener(AnimationManager.AnimationRegistryEvent.class, e -> e.newBuilder(SlayerCraft.ID, SlayerClips::build));
    }

    private static void build(AnimationManager.AnimationBuilder b) {
        READY.clear();
        CLIPS.forEach((name, c) -> {
            String path = "biped/" + name;
            READY.put(name, switch (c.kind) {
                case UPPER -> b.<StaticAnimation>nextAccessor(path, a -> new StaticAnimation(c.blend, false, a, Armatures.BIPED));
                case LOOP -> b.<StaticAnimation>nextAccessor(path, a -> new StaticAnimation(c.blend, true, a, Armatures.BIPED));
                // untouchable from the first tick to the last; free to cut again a little before that
                case DODGE -> b.<yesman.epicfight.api.animation.types.DodgeAnimation>nextAccessor(path, a -> new yesman.epicfight.api.animation.types.DodgeAnimation(c.blend, c.lock / 20f, a, .6f, .9f, Armatures.BIPED));
                default -> b.<ActionAnimation>nextAccessor(path, a -> {
                    ActionAnimation anim = new ActionAnimation(c.blend, c.lock / 20f, a, Armatures.BIPED);
                    anim.addProperty(ActionAnimationProperty.STOP_MOVEMENT, c.kind == Kind.ACTION);
                    anim.addProperty(ActionAnimationProperty.MOVE_VERTICAL, false);
                    if (c.kind == Kind.STEER) anim.addStateRemoveOld(EntityState.TURNING_LOCKED, false);
                    if (c.kind == Kind.DEATH) anim.addProperty(ActionAnimationProperty.IS_DEATH_ANIMATION, true);
                    return anim;
                });
            });
        });
    }

    public static AnimationAccessor<? extends StaticAnimation> get(String name) {
        return READY.get(name);
    }

    /** Plays a clip for everyone who can see the entity. Server side; quietly does nothing for entities Epic Fight does not animate. */
    public static void play(LivingEntity e, String name) {
        AnimationAccessor<? extends StaticAnimation> a = READY.get(name);
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(e, LivingEntityPatch.class);
        if (a == null || patch == null || e.level().isClientSide) return;
        patch.playAnimationSynchronized(a, 0f);
    }

    private SlayerClips() {}
}
