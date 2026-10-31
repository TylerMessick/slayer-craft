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

/** Lower Moon Six, the Grave Husk. Blood Demon Art: Grave Grasp and Risen Dead. */
public class GraveHusk extends Zombie implements Demon {
    private final DemonState state = new DemonState();

    public GraveHusk(EntityType<? extends GraveHusk> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder attributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 90)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.SCALE, 1.25)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 0;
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
        return false;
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
        if (distanceTo(target) < 12 && state.ready("grasp", now, 120)) {
            for (LivingEntity t : DemonLogic.foes(this, 10)) {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
                DemonLogic.strike(this, t, 4f);
                level.sendParticles(ParticleTypes.SOUL, t.getX(), t.getY() + 0.1, t.getZ(), 12, 0.4, 0.05, 0.4, 0.02);
                DemonLogic.ring(level, t.position().add(0, 0.1, 0), 1.0, 0x3B2A20);
            }
            level.playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.8f, 0.6f);
        }
        if (state.counter == 0 && getHealth() < getMaxHealth() * 0.5f) {
            state.counter = 1;
            for (int i = 0; i < 3; i++) {
                net.minecraft.world.entity.monster.Zombie z = EntityType.ZOMBIE.create(level);
                if (z == null) continue;
                double a = i * Math.PI * 2 / 3;
                z.moveTo(getX() + Math.cos(a) * 2, getY(), getZ() + Math.sin(a) * 2, getYRot(), 0);
                z.setTarget(target);
                level.addFreshEntity(z);
                level.sendParticles(ParticleTypes.SOUL, z.getX(), z.getY() + 0.5, z.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }
}
