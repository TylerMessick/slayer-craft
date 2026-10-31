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
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lower Moon Four, the Tide Wretch. Blood Demon Art: Undertow and Geyser. */
public class TideWretch extends Drowned implements Demon {
    private final DemonState state = new DemonState();

    public TideWretch(EntityType<? extends TideWretch> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder attributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 130)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.SCALE, 1.3)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 2;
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
    public void onFirstTick(ServerLevel level) {
        if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        double d = distanceTo(target);
        if (d > 4 && d < 14 && state.ready("undertow", now, 120)) {
            Vec3 pull = position().subtract(target.position()).normalize().scale(1.1);
            target.setDeltaMovement(pull.x, 0.2, pull.z);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            DemonLogic.line(level, DemonLogic.chest(target), DemonLogic.chest(this), 0x2A9DB5);
            level.sendParticles(ParticleTypes.BUBBLE, target.getX(), target.getY() + 1, target.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1f, 0.7f);
        }
        if (d < 12 && state.ready("geyser", now, 160)) {
            Vec3 at = target.position();
            DemonLogic.ring(level, at.add(0, 0.1, 0), 1.2, 0x2A9DB5);
            com.messickmedia.slayercraft.breath.Scheduler.schedule(15, () -> {
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1, at.z, 80, 0.4, 1.5, 0.4, 0.2);
                level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, at.x, at.y + 0.5, at.z, 40, 0.3, 1.5, 0.3, 0.1);
                for (LivingEntity t : DemonLogic.foes(this, 20)) {
                    if (t.position().distanceTo(at) < 1.8) {
                        DemonLogic.strike(this, t, 6f);
                        t.setDeltaMovement(t.getDeltaMovement().x, 1.0, t.getDeltaMovement().z);
                        t.hurtMarked = true;
                    }
                }
            });
        }
    }
}
