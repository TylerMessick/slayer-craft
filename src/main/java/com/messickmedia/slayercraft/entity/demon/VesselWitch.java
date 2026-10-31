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
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Silverfish;
import com.messickmedia.slayercraft.breath.Scheduler;

/** Upper Moon Five, the Vessel Witch. Blood Demon Art: Cursed Vessels, Vase Step and Binding Waters. */
public class VesselWitch extends Witch implements Demon {
    private final DemonState state = new DemonState();

    public VesselWitch(EntityType<? extends VesselWitch> type, Level level) {
        super(type, level);
        this.xpReward = 120;
    }

    public static AttributeSupplier.Builder attributes() {
        return Witch.createAttributes()
                .add(Attributes.MAX_HEALTH, 280)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.SCALE, 1.2)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 7;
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
        if (d < 16 && state.ready("vessels", now, 180)) {
            for (int i = 0; i < 4; i++) {
                Silverfish s = EntityType.SILVERFISH.create(level);
                if (s == null) continue;
                double a = i * Math.PI / 2;
                s.moveTo(target.getX() + Math.cos(a) * 2, target.getY(), target.getZ() + Math.sin(a) * 2, 0, 0);
                s.setTarget(target);
                level.addFreshEntity(s);
                level.sendParticles(DemonLogic.dust(0x1E4B4F, 1.4f), s.getX(), s.getY() + 0.3, s.getZ(), 10, 0.3, 0.3, 0.3, 0);
            }
            level.playSound(null, target.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.HOSTILE, 1f, 0.8f);
        }
        if (d < 4 && state.ready("step", now, 120)) {
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 40, 0.5, 1, 0.5, 0.3);
            for (int i = 0; i < 12; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                if (randomTeleport(getX() + Math.cos(a) * 9, getY(), getZ() + Math.sin(a) * 9, true)) break;
            }
        }
        if (d < 14 && state.ready("bind", now, 220)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
            for (int i = 0; i < 3; i++) {
                Scheduler.schedule(1 + i * 10, () -> {
                    if (!target.isAlive()) return;
                    level.sendParticles(ParticleTypes.BUBBLE, target.getX(), target.getY() + 1, target.getZ(), 40, 0.5, 0.8, 0.5, 0.02);
                    level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 1.6, target.getZ(), 20, 0.5, 0.4, 0.5, 0.1);
                    DemonLogic.strike(this, target, 4f);
                });
            }
        }
    }
}
