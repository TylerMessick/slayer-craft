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
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import com.messickmedia.slayercraft.breath.Scheduler;
import com.messickmedia.slayercraft.registry.ModDamage;
import com.messickmedia.slayercraft.registry.ModEntities;
import com.messickmedia.slayercraft.data.Moons;

/** The Ender Demon, the final boss. Three phases; at zero health it must be held until dawn. */
public class EnderDemon extends EnderMan implements Demon {
    private final DemonState state = new DemonState();

    public EnderDemon(EntityType<? extends EnderDemon> type, Level level) {
        super(type, level);
        this.xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return EnderMan.createAttributes()
                .add(Attributes.MAX_HEALTH, 1200)
                .add(Attributes.ATTACK_DAMAGE, 16)
                .add(Attributes.SCALE, 1.6)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 12;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        DemonLogic.tick(this);
        if (state.phase == 2 && level() instanceof ServerLevel sl) dawnTick(sl);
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

    private long dawnStart = -1;
    private long dayReached = -1;

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    public static boolean isNight(ServerLevel level) {
        long t = level.getDayTime() % 24000L;
        return t >= 13000 && t < 23000;
    }

    /** Spawns the Ender Demon ten blocks in front of the summoner. */
    public static void summon(ServerLevel level, Player player) {
        EnderDemon demon = ModEntities.ENDER_DEMON.get().create(level);
        if (demon == null) return;
        Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize().scale(10);
        int x = (int) Math.floor(player.getX() + look.x), z = (int) Math.floor(player.getZ() + look.z);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        demon.moveTo(x + 0.5, y, z + 0.5, player.getYRot() + 180, 0);
        demon.setTarget(player);
        level.addFreshEntity(demon);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(demon.position());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, demon.getX(), demon.getY() + 2, demon.getZ(), 200, 1, 2, 1, 0.1);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(Component.literal("The Ender Demon has answered the summons.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            p.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1f, 0.6f);
        }
    }

    @Override
    public boolean allowDeath(DamageSource source) {
        if (state.phase < 2) {
            if (DemonLogic.isSlaying(source)) enterDawnPhase();
            return false;
        }
        return source.is(ModDamage.SUNLIGHT) || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private void enterDawnPhase() {
        if (!(level() instanceof ServerLevel level)) return;
        state.phase = 2;
        setHealth(getMaxHealth() * 0.3f);
        setInvulnerable(true);
        dawnStart = level.getDayTime();
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) < 96 * 96) {
                p.sendSystemMessage(Component.literal("It will not die by the blade. Hold it here until dawn!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
        if (state.bar != null) {
            state.bar.setName(Component.literal("SURVIVE UNTIL DAWN").withStyle(ChatFormatting.GOLD));
            state.bar.setColor(BossEvent.BossBarColor.YELLOW);
        }
        level.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3f, 0.5f);
    }

    private void dawnTick(ServerLevel level) {
        if (dawnStart < 0) dawnStart = level.getDayTime();
        if (isNight(level)) {
            level.setDayTime(level.getDayTime() + 12);
        } else if (dayReached < 0) {
            dayReached = level.getGameTime();
        }
        long t = level.getDayTime() % 24000L;
        long start = dawnStart % 24000L;
        float total = (23000 - start + 24000) % 24000;
        float done = (t - start + 24000) % 24000;
        if (state.bar != null) state.bar.setProgress(isNight(level) ? Math.max(0f, 1f - done / Math.max(1f, total)) : 0f);
        if (dayReached >= 0 && level.getGameTime() - dayReached > 100) burnAway(level);
    }

    @Override
    public boolean onSunlight(ServerLevel level) {
        if (state.phase == 2) {
            burnAway(level);
            return true;
        }
        return false;
    }

    private void burnAway(ServerLevel level) {
        if (!isAlive()) return;
        setInvulnerable(false);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 200, 0.8, 2, 0.8, 0.05);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2, getZ(), 120, 0.8, 2, 0.8, 0.05);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) < 128 * 128) {
                p.sendSystemMessage(Component.literal("The sun rises. The Ender Demon crumbles to ash.").withStyle(ChatFormatting.GOLD));
            }
        }
        hurt(ModDamage.sunlight(level), Float.MAX_VALUE);
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        boolean enraged = state.phase >= 1;
        if (state.phase == 0 && getHealth() < getMaxHealth() * 0.6f) {
            state.phase = 1;
            enraged = true;
            for (int i = 0; i < 2; i++) {
                int moon = 6 + random.nextInt(6);
                Mob echo = ModEntities.MOONS.get(moon).get().create(level);
                if (echo instanceof Demon d) {
                    d.demonState().echo = true;
                    echo.moveTo(getX() + random.nextGaussian() * 3, getY(), getZ() + random.nextGaussian() * 3, 0, 0);
                    echo.setHealth(echo.getMaxHealth() * 0.3f);
                    echo.setTarget(target);
                    level.addFreshEntity(echo);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, echo.getX(), echo.getY() + 1, echo.getZ(), 80, 0.5, 1, 0.5, 0.1);
                }
            }
            level.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3f, 0.7f);
        }
        boolean rage = state.phase == 2;
        int lash = rage ? 30 : enraged ? 45 : 60;
        if (distanceTo(target) < 16 && state.ready("lash", now, lash)) {
            for (LivingEntity t : DemonLogic.foes(this, 14)) {
                DemonLogic.line(level, DemonLogic.chest(this), DemonLogic.chest(t), 0x7A0A1A);
                DemonLogic.line(level, DemonLogic.chest(this).add(0, 0.4, 0), DemonLogic.chest(t), 0x200814);
                DemonLogic.strike(this, t, 9f);
                t.knockback(1.0, getX() - t.getX(), getZ() - t.getZ());
            }
            level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.4f);
        }
        if (state.ready("abyss", now, rage ? 60 : 100)) {
            Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 2, getZ(), 60, 0.5, 1.5, 0.5, 0.5);
            teleportTo(behind.x, target.getY(), behind.z);
            level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.5f, 0.6f);
            DemonLogic.strike(this, target, 12f);
        }
        if (enraged && state.ready("bloom", now, rage ? 80 : 120)) {
            for (int i = 0; i < 8; i++) {
                Vec3 at = target.position().add(random.nextGaussian() * 4, 0.1, random.nextGaussian() * 4);
                DemonLogic.ring(level, at, 1.2, 0x7A0A1A);
                Scheduler.schedule(15, () -> {
                    level.sendParticles(DemonLogic.dust(0x5A0612, 2f), at.x, at.y + 1.2, at.z, 40, 0.2, 1.2, 0.2, 0);
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y + 1, at.z, 20, 0.3, 1, 0.3, 0);
                    for (LivingEntity t : DemonLogic.foes(this, 30)) {
                        if (t.position().distanceTo(at) < 1.8) {
                            DemonLogic.strike(this, t, 14f);
                            t.setDeltaMovement(t.getDeltaMovement().add(0, 0.9, 0));
                            t.hurtMarked = true;
                        }
                    }
                });
            }
        }
    }
}
