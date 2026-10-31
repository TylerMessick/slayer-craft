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
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import com.messickmedia.slayercraft.entity.SlashProjectile;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.breath.Scheduler;
import java.util.EnumSet;

/** Upper Moon Two, the Frost Lotus. Blood Demon Art: Frozen Shards, Frozen Haze, Ice Effigies, Lotus Bloom. */
public class FrostLotus extends Blaze implements Demon {
    private final DemonState state = new DemonState();

    public FrostLotus(EntityType<? extends FrostLotus> type, Level level) {
        super(type, level);
        this.xpReward = 170;
    }

    public static AttributeSupplier.Builder attributes() {
        return Blaze.createAttributes()
                .add(Attributes.MAX_HEALTH, 450)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.SCALE, 1.3)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 10;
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
        goalSelector.addGoal(4, new HoverGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    /** Keeps a fighting distance and floats toward its target. */
    static class HoverGoal extends Goal {
        private final FrostLotus lotus;

        HoverGoal(FrostLotus lotus) {
            this.lotus = lotus;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = lotus.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = lotus.getTarget();
            if (t == null) return;
            lotus.getLookControl().setLookAt(t, 10f, 10f);
            double d = lotus.distanceTo(t);
            if (d > 9) lotus.getMoveControl().setWantedPosition(t.getX(), t.getY() + 1.5, t.getZ(), 1.0);
            else if (d < 4) {
                Vec3 away = lotus.position().subtract(t.position()).normalize().scale(4);
                lotus.getMoveControl().setWantedPosition(lotus.getX() + away.x, lotus.getY(), lotus.getZ() + away.z, 1.0);
            }
        }
    }

    private void shard(ServerLevel level, Vec3 dir) {
        SlashProjectile s = new SlashProjectile(level, this, Style.MIST, 7f, 1.2f);
        s.setFrost();
        s.setPos(getX(), getEyeY() - 0.2, getZ());
        s.setDeltaMovement(dir.scale(0.8));
        level.addFreshEntity(s);
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        double d = distanceTo(target);
        if (d < 22 && hasLineOfSight(target) && state.ready("shards", now, 40)) {
            Vec3 dir = target.getEyePosition().subtract(getEyePosition()).normalize();
            for (int i = -1; i <= 1; i++) {
                double r = Math.toRadians(i * 10);
                shard(level, new Vec3(dir.x * Math.cos(r) - dir.z * Math.sin(r), dir.y, dir.x * Math.sin(r) + dir.z * Math.cos(r)));
            }
            level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.8f, 1.6f);
        }
        if (d < 9 && state.ready("haze", now, 160)) {
            for (LivingEntity t : DemonLogic.foes(this, 8)) {
                t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 160, t.getTicksFrozen() + 160));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                DemonLogic.strike(this, t, 5f);
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 200, 4, 1.5, 4, 0.02);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 60, 4, 1, 4, 0.01);
        }
        if (state.ready("effigy", now, 400)) {
            for (int i = 0; i < 2; i++) {
                Stray s = EntityType.STRAY.create(level);
                if (s == null) continue;
                s.moveTo(getX() + random.nextGaussian() * 2, getY(), getZ() + random.nextGaussian() * 2, 0, 0);
                s.setCustomName(Component.literal("Ice Effigy"));
                s.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
                s.reassessWeaponGoal();
                s.setTarget(target);
                level.addFreshEntity(s);
                Scheduler.schedule(600, () -> { if (s.isAlive()) s.discard(); });
            }
        }
        if (state.counter == 0 && getHealth() < getMaxHealth() * 0.3f) {
            state.counter = 1;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2 / 12;
                shard(level, new Vec3(Math.cos(a), -0.05, Math.sin(a)));
            }
            DemonLogic.ring(level, position().add(0, 1, 0), 3, 0xBFE9FF);
        }
    }
}
