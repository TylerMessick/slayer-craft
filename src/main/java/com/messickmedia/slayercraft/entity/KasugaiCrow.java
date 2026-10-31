package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.event.Missions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/** Your messenger crow. Follows you everywhere, relays missions, and points you to demons. Built on the parrot rig. */
public class KasugaiCrow extends Parrot {

    public KasugaiCrow(EntityType<? extends KasugaiCrow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Parrot.createAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.FLYING_SPEED, 0.6).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new FollowOwner(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isTame() || !isOwnedBy(player)) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            if (player.isShiftKeyDown()) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
            } else {
                Missions.report(sp, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player p && isOwnedBy(p)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return false;
    }

    @Override
    public SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f + random.nextFloat() * 0.1f;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Flies after the owner and teleports back when left far behind. */
    static class FollowOwner extends Goal {
        private final KasugaiCrow crow;

        FollowOwner(KasugaiCrow crow) {
            this.crow = crow;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = crow.getOwner();
            return owner != null && !crow.isOrderedToSit() && crow.distanceToSqr(owner) > 16;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity owner = crow.getOwner();
            return owner != null && !crow.isOrderedToSit() && crow.distanceToSqr(owner) > 6;
        }

        @Override
        public void tick() {
            LivingEntity owner = crow.getOwner();
            if (owner == null) return;
            crow.getLookControl().setLookAt(owner, 10f, crow.getMaxHeadXRot());
            if (crow.distanceToSqr(owner) > 30 * 30) {
                crow.teleportTo(owner.getX() + crow.random.nextGaussian(), owner.getY() + 2.5, owner.getZ() + crow.random.nextGaussian());
                crow.getNavigation().stop();
            } else {
                crow.getNavigation().moveTo(owner.getX(), owner.getY() + 2.2, owner.getZ(), 1.4);
            }
        }

        @Override
        public void stop() {
            crow.getNavigation().stop();
        }
    }
}
