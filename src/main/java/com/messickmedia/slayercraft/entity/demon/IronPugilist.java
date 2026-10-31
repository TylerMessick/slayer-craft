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
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import com.messickmedia.slayercraft.breath.Scheduler;
import com.messickmedia.slayercraft.registry.ModAttachments;

/** Upper Moon Three, the Iron Pugilist. Reads fighting spirit to dodge; only the Slayer Mark hides yours. */
public class IronPugilist extends IronGolem implements Demon {
    private final DemonState state = new DemonState();

    public IronPugilist(EntityType<? extends IronPugilist> type, Level level) {
        super(type, level);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder attributes() {
        return IronGolem.createAttributes()
                .add(Attributes.MAX_HEALTH, 500)
                .add(Attributes.ATTACK_DAMAGE, 18)
                .add(Attributes.SCALE, 1.1)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 9;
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
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.9, 32f));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Called when a player's melee lands. Returns true if the hit was read and dodged. */
    public boolean tryDodge(Player attacker) {
        if (ModAttachments.get(attacker).mark && attacker.getHealth() < attacker.getMaxHealth() * 0.5f) return false;
        if (random.nextFloat() > 0.3f || !(level() instanceof ServerLevel level)) return false;
        Vec3 to = attacker.position().subtract(position()).normalize();
        Vec3 side = new Vec3(-to.z, 0, to.x).scale(random.nextBoolean() ? 2.5 : -2.5);
        randomTeleport(getX() + side.x, getY(), getZ() + side.z, false);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 15, 0.4, 0.6, 0.4, 0.3);
        DemonLogic.ring(level, position().add(0, 0.1, 0), 1.6, 0x3E5BC2);
        DemonLogic.strike(this, attacker, 8f);
        if (!state.warned) {
            state.warned = true;
            attacker.displayClientMessage(Component.literal("It reads your fighting spirit before you move.").withStyle(ChatFormatting.BLUE), true);
        }
        return true;
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        double d = distanceTo(target);
        if (d < 10 && onGround() && state.ready("shatter", now, 120)) {
            level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 2f, 0.5f);
            for (int r = 1; r <= 3; r++) {
                final int radius = r * 2;
                Scheduler.schedule(r * 3, () -> {
                    DemonLogic.ring(level, position().add(0, 0.1, 0), radius, 0x3E5BC2);
                    level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, radius * 0.5, 0, radius * 0.5, 0);
                    for (LivingEntity t : DemonLogic.foes(this, radius + 1)) {
                        double dist = t.distanceTo(this);
                        if (t.onGround() && dist > radius - 2 && dist <= radius + 1) {
                            DemonLogic.strike(this, t, 10f);
                            t.setDeltaMovement(t.getDeltaMovement().add(0, 0.7, 0));
                            t.hurtMarked = true;
                        }
                    }
                });
            }
        }
        if (d < 12 && d > 3 && state.ready("barrage", now, 160)) {
            Vec3 to = target.position().subtract(position()).normalize();
            Vec3 dest = target.position().subtract(to.scale(1.8));
            DemonLogic.line(level, DemonLogic.chest(this), DemonLogic.chest(target), 0x3E5BC2);
            teleportTo(dest.x, dest.y, dest.z);
            for (int i = 0; i < 6; i++) {
                Scheduler.schedule(2 + i * 2, () -> {
                    if (!target.isAlive() || distanceTo(target) > 4) return;
                    DemonLogic.strike(this, target, 3.5f);
                    level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.2, target.getZ(), 6, 0.3, 0.3, 0.3, 0.3);
                    level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 0.8f, 1.2f);
                });
            }
        }
    }
}
