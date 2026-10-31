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
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.messickmedia.slayercraft.breath.Scheduler;

/** Lower Moon Three, the Hollow Archer. Blood Demon Art: Bone Rain. */
public class HollowArcher extends Stray implements Demon {
    private final DemonState state = new DemonState();

    public HollowArcher(EntityType<? extends HollowArcher> type, Level level) {
        super(type, level);
        this.xpReward = 55;
    }

    public static AttributeSupplier.Builder attributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 140)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.SCALE, 1.3)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 3;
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
    public void onFirstTick(ServerLevel level) {
        if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        reassessWeaponGoal();
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        if (distanceTo(target) < 24 && state.ready("rain", now, 140)) {
            for (int i = 0; i < 6; i++) {
                Vec3 at = target.position().add(random.nextGaussian() * 2.2, 0.1, random.nextGaussian() * 2.2);
                DemonLogic.ring(level, at, 1.2, 0xC21E3A);
                Scheduler.schedule(20 + i * 2, () -> {
                    level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 4, at.z, 30, 0.3, 2, 0.3, 0.6);
                    level.sendParticles(DemonLogic.dust(0xE8E2D0, 1.4f), at.x, at.y + 2, at.z, 20, 0.2, 2, 0.2, 0);
                    for (LivingEntity t : DemonLogic.foes(this, 40)) {
                        if (t.position().distanceTo(at) < 1.6) DemonLogic.strike(this, t, 7f);
                    }
                    level.playSound(null, at.x, at.y, at.z, SoundEvents.ARROW_HIT, SoundSource.HOSTILE, 0.8f, 0.8f);
                });
            }
        }
    }
}
