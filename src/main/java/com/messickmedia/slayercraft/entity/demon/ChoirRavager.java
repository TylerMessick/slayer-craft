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
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.LightningBolt;

/** Upper Moon Four, the Choir Ravager. Its emotions split off as fragments. Blood Demon Art: Thunder, Gale, Sorrow. */
public class ChoirRavager extends Ravager implements Demon {
    private final DemonState state = new DemonState();

    public ChoirRavager(EntityType<? extends ChoirRavager> type, Level level) {
        super(type, level);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder attributes() {
        return Ravager.createAttributes()
                .add(Attributes.MAX_HEALTH, 400)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.SCALE, 1.2)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 8;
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
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        double d = distanceTo(target);
        if (d < 24 && state.ready("thunder", now, 140)) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(target.blockPosition()));
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            DemonLogic.strike(this, target, 9f);
        }
        if (d < 8 && state.ready("gale", now, 100)) {
            Vec3 look = getLookAngle();
            for (LivingEntity t : DemonLogic.foes(this, 8)) {
                t.knockback(2.2, getX() - t.getX(), getZ() - t.getZ());
                t.hurtMarked = true;
                DemonLogic.strike(this, t, 5f);
            }
            level.sendParticles(ParticleTypes.CLOUD, getX() + look.x * 3, getY() + 1.5, getZ() + look.z * 3, 80, 2, 0.8, 2, 0.2);
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2f, 0.7f);
        }
        if (d < 14 && state.ready("sorrow", now, 200)) {
            DemonLogic.line(level, DemonLogic.chest(this), DemonLogic.chest(target), 0x3A6EA5);
            DemonLogic.strike(this, target, 10f);
        }
        int phase = getHealth() < getMaxHealth() * 0.33f ? 2 : getHealth() < getMaxHealth() * 0.66f ? 1 : 0;
        if (phase > state.counter && !state.echo) {
            state.counter = phase;
            String[] names = {"Fragment of Rage", "Fragment of Joy", "Fragment of Sorrow", "Fragment of Pleasure"};
            for (int i = 0; i < 2; i++) {
                Vex v = EntityType.VEX.create(level);
                if (v == null) continue;
                v.moveTo(getX() + random.nextGaussian(), getY() + 2, getZ() + random.nextGaussian(), 0, 0);
                v.setOwner(this);
                v.setLimitedLife(600);
                v.setCustomName(Component.literal(names[(phase - 1) * 2 + i]));
                v.setTarget(target);
                level.addFreshEntity(v);
            }
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2f, 0.5f);
        }
    }
}
