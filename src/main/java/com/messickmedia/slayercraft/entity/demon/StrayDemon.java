package com.messickmedia.slayercraft.entity.demon;

import com.messickmedia.slayercraft.entity.demon.Demon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.monster.Zombie;

/** A common demon. Fast, regenerating, and only a Nichirin blade or the sun will finish it. */
public class StrayDemon extends Zombie implements Demon {
    private final DemonState state = new DemonState();

    public StrayDemon(EntityType<? extends StrayDemon> type, Level level) {
        super(type, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.SCALE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.26);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return -1;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        DemonLogic.tick(this);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        DemonLogic.removed(this);
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        state.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        state.load(tag);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public void setBaby(boolean baby) {
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        double d = distanceTo(target);
        if (d > 3 && d < 9 && onGround() && state.ready("pounce", now, 80)) {
            Vec3 v = target.position().subtract(position()).normalize();
            setDeltaMovement(v.x * 0.9, 0.45, v.z * 0.9);
            hurtMarked = true;
            level.sendParticles(DemonLogic.dust(0x8A0F1F, 1.2f), getX(), getY() + 1, getZ(), 8, 0.3, 0.4, 0.3, 0);
        }
    }
}
