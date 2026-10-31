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
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;

/** Lower Moon One, the Dream Wraith. Blood Demon Art: Lullaby and Dream Rift. */
public class DreamWraith extends Phantom implements Demon {
    private final DemonState state = new DemonState();

    public DreamWraith(EntityType<? extends DreamWraith> type, Level level) {
        super(type, level);
        this.xpReward = 65;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.SCALE, 1.6)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 5;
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
        if (distanceTo(target) < 20 && state.ready("lullaby", now, 160)) {
            for (LivingEntity t : DemonLogic.foes(this, 18)) {
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 1));
                if (t instanceof net.minecraft.world.entity.player.Player p) {
                    p.displayClientMessage(Component.literal("A lullaby drifts in. Your eyelids grow heavy...").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
                level.sendParticles(ParticleTypes.NOTE, t.getX(), t.getY() + 2.2, t.getZ(), 6, 0.5, 0.3, 0.5, 1);
            }
            DemonLogic.ring(level, position(), 4, 0xF0A6E8);
        }
        if (state.ready("rift", now, 240)) {
            for (int i = 0; i < 2; i++) {
                Vex v = EntityType.VEX.create(level);
                if (v == null) continue;
                v.moveTo(getX() + random.nextGaussian(), getY(), getZ() + random.nextGaussian(), 0, 0);
                v.setOwner(this);
                v.setLimitedLife(400);
                v.setTarget(target);
                level.addFreshEntity(v);
            }
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY(), getZ(), 40, 1, 1, 1, 0.3);
        }
    }
}
