package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.entity.Swordsman;
import com.messickmedia.slayercraft.item.NichirinKatana;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.Factions;
import yesman.epicfight.world.capabilities.entitypatch.MobPatch;
import yesman.epicfight.world.damagesource.StunType;

/** A slayer of the corps on Epic Fight's skeleton: hands empty in the village, blade up in a fight. */
public final class SwordsmanPatch extends MobPatch<Swordsman> {
    private boolean armed;

    public SwordsmanPatch(Swordsman s) { super(s, Factions.VILLAGER); }

    @Override
    protected void initAI() {}

    @Override
    public void initAnimator(Animator a) {
        super.initAnimator(a);
        carry(a, false);
        a.addLivingAnimation(LivingMotions.FALL, Animations.BIPED_FALL);
        a.addLivingAnimation(LivingMotions.MOUNT, Animations.BIPED_MOUNT);
        a.addLivingAnimation(LivingMotions.DEATH, Animations.BIPED_DEATH);
    }

    private void carry(Animator a, boolean on) {
        armed = on;
        a.addLivingAnimation(LivingMotions.IDLE, on ? SlayerClips.get("corps_ready") : SlayerClips.get("teacher_idle"));
        a.addLivingAnimation(LivingMotions.WALK, on ? SlayerClips.get("corps_step") : Animations.BIPED_WALK);
        a.addLivingAnimation(LivingMotions.CHASE, on ? Animations.BIPED_RUN_UCHIGATANA : Animations.BIPED_RUN);
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        if (armed != NichirinKatana.holding(original)) carry(getAnimator(), !armed);
        if (armed) {
            commonAggressiveMobUpdateMotion(considerInaction);
            if (currentLivingMotion == LivingMotions.CHASE && original.walkAnimation.speed() < 0.6f) currentLivingMotion = currentCompositeMotion = LivingMotions.WALK;
        } else commonMobUpdateMotion(considerInaction);
    }

    @Override
    public boolean applyStun(StunType type, float time) { return false; }

    @Override
    public AnimationManager.AnimationAccessor<? extends StaticAnimation> getHitAnimation(StunType type) { return null; }
}
