package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.entity.DemonKind;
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
        moveLike(a, DemonKind.STRAY);
        a.addLivingAnimation(LivingMotions.FALL, Animations.BIPED_FALL);
        a.addLivingAnimation(LivingMotions.MOUNT, Animations.BIPED_MOUNT);
        a.addLivingAnimation(LivingMotions.DEATH, SlayerClips.get("demon_death"));
    }

    private DemonKind moves = DemonKind.STRAY;

    /** The shape arrives a moment after the body does, so the walk is changed when it is known. */
    private void moveLike(Animator a, DemonKind k) {
        moves = k;
        a.addLivingAnimation(LivingMotions.IDLE, SlayerClips.get(k.idle));
        a.addLivingAnimation(LivingMotions.WALK, SlayerClips.get(k.walk));
        a.addLivingAnimation(LivingMotions.CHASE, SlayerClips.get(k.run));
    }

    @Override
    public yesman.epicfight.api.utils.math.OpenMatrix4f getModelMatrix(float pt) {
        float s = original.getScale();
        return super.getModelMatrix(pt).scale(s, s, s);
    }

    @Override
    public void updateMotion(boolean considerInaction) {
        if (moves != original.kind()) moveLike(getAnimator(), original.kind());
        commonAggressiveMobUpdateMotion(considerInaction);
        // circling its prey is a prowl, not a sprint
        if (currentLivingMotion == LivingMotions.CHASE && original.walkAnimation.speed() < 0.55f) currentLivingMotion = currentCompositeMotion = LivingMotions.WALK;
    }

    /** No flinching out of an attack, a broken stance or a recoil; between them, hits stagger it briefly. */
    @Override
    public boolean applyStun(StunType type, float time) {
        if (original.steady() || original.attacking() || original.broken() || original.severed()) return false;
        original.stagger(6);
        return super.applyStun(type == StunType.NONE ? type : StunType.SHORT, 0f);
    }

    @Override
    public AnimationManager.AnimationAccessor<? extends StaticAnimation> getHitAnimation(StunType type) {
        return type == StunType.NONE ? null : Animations.BIPED_HIT_SHORT;
    }
}
