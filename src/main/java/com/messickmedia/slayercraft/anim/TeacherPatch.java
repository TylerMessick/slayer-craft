package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.entity.BreathTeacher;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.Factions;
import yesman.epicfight.world.capabilities.entitypatch.MobPatch;
import yesman.epicfight.world.damagesource.StunType;

public final class TeacherPatch extends MobPatch<BreathTeacher> {
    public TeacherPatch(BreathTeacher t) {
        super(t, Factions.VILLAGER);
    }

    @Override
    protected void initAI() {}

    @Override
    public void initAnimator(Animator a) {
        super.initAnimator(a);
        a.addLivingAnimation(LivingMotions.IDLE, SlayerClips.get("teacher_idle"));
        a.addLivingAnimation(LivingMotions.WALK, Animations.BIPED_WALK);
        a.addLivingAnimation(LivingMotions.FALL, Animations.BIPED_FALL);
        a.addLivingAnimation(LivingMotions.MOUNT, Animations.BIPED_MOUNT);
        a.addLivingAnimation(LivingMotions.DEATH, Animations.BIPED_DEATH);
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        commonMobUpdateMotion(considerInaction);
    }

    @Override
    public AnimationManager.AnimationAccessor<? extends StaticAnimation> getHitAnimation(StunType type) {
        return null;
    }
}
