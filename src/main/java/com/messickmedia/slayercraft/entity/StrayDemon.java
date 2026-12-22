package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.WaterForm;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The one demon of this version: a dead villager remade. Regenerates, burns in the sun, and dies only at the neck. */
public class StrayDemon extends Monster {
    public static final int BROKEN = 50;
    private static final EntityDataAccessor<Float> POSTURE = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.BYTE);
    private static final int F_BROKEN = 1, F_SEVERED = 2, F_GLINT = 4;

    final DemonFight fight;
    private long brokenUntil, lastWound = -200, staggerUntil;
    private Vec3 cutFrom = Vec3.ZERO;

    public StrayDemon(EntityType<? extends StrayDemon> type, Level level) {
        super(type, level);
        xpReward = 8;
        fight = new DemonFight(this);
        if (!level.isClientSide) goalSelector.addGoal(1, fight);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.35).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 2);
    }

    /** Dark places only, and never a crowd: a few dangerous demons, not a horde. */
    public static boolean canSpawn(EntityType<StrayDemon> type, ServerLevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource rnd) {
        if (!Monster.checkMonsterSpawnRules(type, level, why, pos, rnd)) return false;
        if (why != MobSpawnType.NATURAL && why != MobSpawnType.CHUNK_GENERATION) return true;
        return level.getEntitiesOfClass(StrayDemon.class, new net.minecraft.world.phys.AABB(pos).inflate(40, 24, 40)).size() < 4;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeSunGoal(this, 1.3));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, StrayDemon.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(POSTURE, 0f);
        b.define(FLAGS, (byte) 0);
    }

    // ---------------------------------------------------------------- state
    private boolean flag(int f) { return (entityData.get(FLAGS) & f) != 0; }

    private void flag(int f, boolean on) {
        byte b = entityData.get(FLAGS);
        entityData.set(FLAGS, (byte) (on ? b | f : b & ~f));
    }

    public float posture() { return entityData.get(POSTURE); }
    public boolean broken() { return flag(F_BROKEN); }
    public boolean severed() { return flag(F_SEVERED); }
    /** The red glint before an attack that cannot be guarded. */
    public boolean glint() { return flag(F_GLINT); }
    void glint(boolean on) { flag(F_GLINT, on); }
    /** Its claws are committed right now: the moment a blade can clash with them. */
    public boolean striking() { return fight.striking(); }
    public boolean attacking() { return fight.busy(); }
    boolean staggered() { return level().getGameTime() < staggerUntil; }

    public void addPosture(LivingEntity by, float amount) {
        if (broken() || severed() || !isAlive()) return;
        lastWound = level().getGameTime();
        float tired = getHealth() < getMaxHealth() * 0.35f ? 1.4f : 1f;
        float v = posture() + amount * tired;
        entityData.set(POSTURE, Math.min(100, v));
        if (v >= 100) breakStance(by, BROKEN);
    }

    /** Damage and posture from a breathing form. */
    public void wound(ServerPlayer by, float dmg, float posture) {
        invulnerableTime = 0;
        hurt(Reg.damage(level(), Reg.NICHIRIN, by), dmg);
        addPosture(by, posture);
        if (!broken() && !attacking()) Ef.flinch(this);
    }

    public void breakStance(LivingEntity by, int ticks) {
        if (broken() || severed()) return;
        fight.cancel();
        flag(F_BROKEN, true);
        entityData.set(POSTURE, 100f);
        brokenUntil = level().getGameTime() + ticks;
        SlayerClips.play(this, "demon_broken");
        Forms.sound(this, Reg.STANCE_BREAK, 1f, 1f);
        Net.breakFx(this);
        if (by instanceof ServerPlayer p) {
            Reg.data(p).practice(WaterForm.Task.BREAK, 1);
            Reg.data(p).dirty = true;
        }
    }

    /** Thrown back mid-attack. */
    public void recoil() {
        fight.cancel();
        stagger(12);
        SlayerClips.play(this, "demon_recoil");
    }

    public void stagger(int ticks) {
        staggerUntil = Math.max(staggerUntil, level().getGameTime() + ticks);
        getNavigation().stop();
    }

    public void sever(LivingEntity by) {
        flag(F_SEVERED, true);
        flag(F_BROKEN, false);
        flag(F_GLINT, false);
        fight.cancel();
        invulnerableTime = 0;
        hurt(Reg.damage(level(), Reg.NICHIRIN, by), 10000f);
        if (isAlive()) kill();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        long now = level.getGameTime();
        if (broken()) {
            getNavigation().stop();
            if (now >= brokenUntil) {
                flag(F_BROKEN, false);
                entityData.set(POSTURE, 0f);
                heal(getMaxHealth() * 0.4f);
                Forms.sound(this, Reg.DEMON_WARN, 1f, 0.9f);
            }
        } else if (now - lastWound > 40 && posture() > 0) {
            entityData.set(POSTURE, Math.max(0, posture() - 0.8f));
        }
        if (!broken() && now % 20 == 0 && now - lastWound > 60) heal(2);
        if (now % 10 == 0 && level.isDay() && !level.isRainingAt(blockPosition()) && level.canSeeSky(BlockPos.containing(getX(), getEyeY(), getZ()))) {
            Net.burnFx(this);
            hurt(Reg.damage(level, Reg.SUNLIGHT, null), 6);
        }
    }

    // ---------------------------------------------------------------- the end
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) return;
        if (deathTime == 4) Net.ashFx(this, 44);
        if (deathTime >= 46) remove(RemovalReason.KILLED);
    }

    @Override
    public boolean isPushable() { return !broken() && super.isPushable(); }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) { return false; }

    @Override
    protected SoundEvent getAmbientSound() { return broken() ? null : Reg.DEMON_IDLE.get(); }

    @Override
    public int getAmbientSoundInterval() { return 160; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return Reg.DEMON_HURT.get(); }

    @Override
    protected SoundEvent getDeathSound() { return Reg.DEMON_DEATH.get(); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.ZOMBIE_STEP, 0.12f, 0.8f); }

    /** Turns the whole body toward a point, at most max degrees this tick. */
    void face(Vec3 at, float max) {
        float want = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90f;
        float y = Mth.approachDegrees(getYRot(), want, max);
        setYRot(y);
        yBodyRot = y;
        yHeadRot = y;
    }
}
