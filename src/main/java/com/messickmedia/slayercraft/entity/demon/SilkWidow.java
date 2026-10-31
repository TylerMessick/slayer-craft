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
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameRules;
import com.messickmedia.slayercraft.breath.Scheduler;

/** Lower Moon Five, the Silk Widow. Blood Demon Art: Steel Thread and Thread Cage. */
public class SilkWidow extends Spider implements Demon {
    private final DemonState state = new DemonState();

    public SilkWidow(EntityType<? extends SilkWidow> type, Level level) {
        super(type, level);
        this.xpReward = 45;
    }

    public static AttributeSupplier.Builder attributes() {
        return Spider.createAttributes()
                .add(Attributes.MAX_HEALTH, 110)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.SCALE, 1.4)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 1;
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
        if (d < 16 && hasLineOfSight(target) && state.ready("thread", now, 90)) {
            DemonLogic.line(level, DemonLogic.chest(this), DemonLogic.chest(target), 0xF2E9F0);
            DemonLogic.line(level, DemonLogic.chest(this).add(0, 0.1, 0), DemonLogic.chest(target), 0xB0102A);
            DemonLogic.strike(this, target, 7f);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            level.playSound(null, blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1f, 1.6f);
        }
        if (d < 12 && state.ready("cage", now, 200) && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            BlockPos c = target.blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, 0, -1), c.offset(1, 1, 1))) {
                if (p.equals(c) || !level.getBlockState(p).isAir()) continue;
                BlockPos fixed = p.immutable();
                level.setBlockAndUpdate(fixed, Blocks.COBWEB.defaultBlockState());
                Scheduler.schedule(100, () -> {
                    if (level.getBlockState(fixed).is(Blocks.COBWEB)) level.removeBlock(fixed, false);
                });
            }
        }
    }
}
