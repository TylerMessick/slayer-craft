package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.entity.StrayDemon;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.Factions;
import yesman.epicfight.world.capabilities.entitypatch.MobPatch;
import yesman.epicfight.world.damagesource.StunType;

/** The demon on Epic Fight's skeleton. Its own goal does the fighting; Epic Fight only moves the body. */
public final class DemonPatch extends MobPatch<StrayDemon> {
    public DemonPatch(StrayDemon d) {
        super(d, Factions.UNDEAD);
    }

    @Override
    protected void initAI() {}

    @Override
    public void initAnimator(Animator a) {
        super.initAnimator(a);
        a.addLivingAnimation(LivingMotions.IDLE, SlayerClips.get("demon_idle"));
        a.addLivingAnimation(LivingMotions.WALK, SlayerClips.get("demon_walk"));
        a.addLivingAnimation(LivingMotions.CHASE, SlayerClips.get("demon_run"));
        a.addLivingAnimation(LivingMotions.FALL, Animations.BIPED_FALL);
        a.addLivingAnimation(LivingMotions.MOUNT, Animations.BIPED_MOUNT);
        a.addLivingAnimation(LivingMotions.DEATH, SlayerClips.get("demon_death"));
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        commonAggressiveMobUpdateMotion(considerInaction);
        // circling its prey is a prowl, not a sprint
        if (currentLivingMotion == LivingMotions.CHASE && original.walkAnimation.speed() < 0.55f) currentLivingMotion = currentCompositeMotion = LivingMotions.WALK;
    }

    /** No flinching out of an attack, a broken stance or a recoil; between them, hits stagger it briefly. */
    @Override
    public boolean applyStun(StunType type, float time) {
        if (original.attacking() || original.broken() || original.severed()) return false;
        original.stagger(6);
        return super.applyStun(type == StunType.NONE ? type : StunType.SHORT, 0f);
    }

    @Override
    public AnimationManager.AnimationAccessor<? extends StaticAnimation> getHitAnimation(StunType type) {
        return type == StunType.NONE ? null : Animations.BIPED_HIT_SHORT;
    }
}
