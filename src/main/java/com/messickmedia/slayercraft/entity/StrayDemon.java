package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.MistField;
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

/** A demon: a dead villager remade, in one of many shapes (DemonKind). Regenerates, burns in the sun, and dies only at the neck. */
public class StrayDemon extends Monster {
    public static final int BROKEN = 50;
    private static final EntityDataAccessor<Float> POSTURE = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.BYTE);
    private static final int F_BROKEN = 1, F_SEVERED = 2, F_GLINT = 4, F_RAGE = 8, F_ALIGHT = 16, F_WILTED = 32, F_BOUND = 64, F_UNDER = 128;
    private static final EntityDataAccessor<Byte> VENOM = SynchedEntityData.defineId(StrayDemon.class, EntityDataSerializers.BYTE);
    private static final net.minecraft.resources.ResourceLocation SICK = com.messickmedia.slayercraft.SlayerCraft.id("venom");
    /** The most poison one body holds, and how much of it is enough to kill at the last heart. */
    public static final int FULL = 10, DEADLY = 4;
    private static final net.minecraft.resources.ResourceLocation RAGE_SPEED = com.messickmedia.slayercraft.SlayerCraft.id("rage");

    final Fight fight;
    /** Whose mission this demon belongs to, or null. Such demons are never saved: the mission puts them back. */
    public java.util.UUID hunter;
    private long alightUntil;
    private long brokenUntil, lastWound = -200, staggerUntil;
    private Vec3 cutFrom = Vec3.ZERO;

    public StrayDemon(EntityType<? extends StrayDemon> type, Level level) {
        super(type, level);
        xpReward = 8;
        fight = mind();
        if (!level.isClientSide) goalSelector.addGoal(1, fight);
    }

    /** Called while the body is still being built. */
    Fight mind() { return new DemonFight(this); }

    @Override
    public boolean shouldBeSaved() { return hunter == null && super.shouldBeSaved(); }

    @Override
    public void die(DamageSource src) {
        boolean was = dead;
        super.die(src);
        if (!was && dead && !level().isClientSide) com.messickmedia.slayercraft.world.Missions.slain(this);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 64).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.35).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 2);
    }

    /** Dark places only, and never a crowd: a few dangerous demons, not a horde. */
    /** Every demon there is, by level. The game asks for new ones hundreds of times a second at night, and looking through the world for old ones each time is dear. */
    private static final java.util.Map<Level, java.util.Set<StrayDemon>> ALL = new java.util.WeakHashMap<>();

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) ALL.computeIfAbsent(level(), l -> new java.util.HashSet<>()).add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!level().isClientSide && ALL.get(level()) instanceof java.util.Set<StrayDemon> s) s.remove(this);
    }

    private static int near(Level l, BlockPos p) {
        int n = 0;
        if (ALL.get(l) instanceof java.util.Set<StrayDemon> s) for (StrayDemon d : s) if (Math.abs(d.getX() - p.getX()) < 56 && Math.abs(d.getZ() - p.getZ()) < 56 && Math.abs(d.getY() - p.getY()) < 24) n++;
        return n;
    }

    /** One of the Twelve is within this many blocks. */
    public static boolean moonNear(Level l, double x, double z, double r) {
        if (ALL.get(l) instanceof java.util.Set<StrayDemon> s) for (StrayDemon d : s) if (d.kind().moon() > 0 && d.isAlive() && Math.abs(d.getX() - x) < r && Math.abs(d.getZ() - z) < r) return true;
        return false;
    }

    /** Demons do not work together. Whatever lesser one is about when a Moon comes sinks away and is gone. */
    static void clear(ServerLevel l, Moon m) {
        if (!(ALL.get(l) instanceof java.util.Set<StrayDemon> s)) return;
        for (StrayDemon d : java.util.List.copyOf(s)) {
            if (d.kind().moon() > 0 || d.severed() || Math.abs(d.getX() - m.getX()) > Moon.REALM || Math.abs(d.getZ() - m.getZ()) > Moon.REALM) continue;
            Net.riseFx(d);
            Net.ashFx(d, 14);
            d.discard();
        }
    }

    /** Nobody is hunted by more than this many at once: the rest wait until there is room. */
    private static final int HUNTERS = 2;

    @Override
    public void setTarget(LivingEntity t) {
        if (t != null && !level().isClientSide && com.messickmedia.slayercraft.combat.Kin.leaves(this, t)) return;
        if (t instanceof Player && t != getTarget() && kind().moon() == 0 && !level().isClientSide && ALL.get(level()) instanceof java.util.Set<StrayDemon> s) {
            int n = 0;
            StrayDemon far = null;
            for (StrayDemon d : s) if (d != this && d.isAlive() && !d.severed() && d.getTarget() == t) {
                n++;
                if (!d.attacking() && !d.broken() && (far == null || d.distanceToSqr(t) > far.distanceToSqr(t))) far = d;
            }
            if (n >= HUNTERS) {
                // whoever has just been cut has the better claim, and takes the place of the one farthest off
                if (getLastHurtByMob() != t || far == null || level().getGameTime() < lostUntil) return;
                far.setLastHurtByMob(null);
                far.lostUntil = level().getGameTime() + 60;
                far.setTarget(null);
            }
        }
        super.setTarget(t);
    }

    public static boolean canSpawn(EntityType<StrayDemon> type, ServerLevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource rnd) {
        if (why != MobSpawnType.NATURAL && why != MobSpawnType.CHUNK_GENERATION) return Monster.checkMonsterSpawnRules(type, level, why, pos, rnd);
        // a quarter fewer than there used to be: one attempt in four comes to nothing, and the most there can be at once is two in most places, three in some
        if (rnd.nextInt(4) == 0) return false;
        long land = net.minecraft.util.Mth.getSeed(pos.getX() >> 7, (int) (level.getLevel().getDayTime() / 24000), pos.getZ() >> 7);
        // what costs least is asked first
        return near(level.getLevel(), pos) < ((land & 3) == 0 ? 3 : 2) && !moonNear(level.getLevel(), pos.getX(), pos.getZ(), Moon.REALM + 16) && Monster.checkMonsterSpawnRules(type, level, why, pos, rnd);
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
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Swordsman.class, 20, true, false, null));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(POSTURE, 0f);
        b.define(FLAGS, (byte) 0);
        b.define(KIND, (byte) 0);
        b.define(VENOM, (byte) 0);
    }

    // ---------------------------------------------------------------- shape
    public DemonKind kind() { return DemonKind.of(entityData.get(KIND)); }

    public void setKind(DemonKind k) {
        entityData.set(KIND, (byte) k.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(k.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(k.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(k.speed);
        getAttribute(Attributes.SCALE).setBaseValue(k.size);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(k == DemonKind.BRUTE ? 0.8 : 0.35);
        setHealth(getMaxHealth());
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance d, MobSpawnType why, net.minecraft.world.entity.SpawnGroupData g) {
        DemonKind k = DemonKind.roll(level.getRandom());
        // a pack is a crowd by itself: only where there is nobody yet
        for (int i = 0; i < 8 && k.pack() && why == MobSpawnType.NATURAL && near(level.getLevel(), blockPosition()) > 0; i++) k = DemonKind.roll(level.getRandom());
        setKind(k);
        if (kind().pack() && (why == MobSpawnType.NATURAL || why == MobSpawnType.SPAWN_EGG)) for (int i = kind() == DemonKind.BITER ? 0 : 1; i < 2; i++) {
            StrayDemon o = Reg.DEMON.get().create(level.getLevel());
            if (o == null) break;
            o.moveTo(getX() + getRandom().nextGaussian() * .8, getY(), getZ() + getRandom().nextGaussian() * .8, getYRot(), 0);
            o.setKind(kind());
            if (level.noCollision(o)) level.addFreshEntity(o);
        }
        return super.finalizeSpawn(level, d, why, g);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Kind", kind().id());
        t.putBoolean("Raged", raged());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("Kind")) {
            float health = getHealth();
            setKind(DemonKind.of(t.getString("Kind")));
            if (t.contains("Health", 99)) setHealth(health);
        }
        if (t.getBoolean("Raged")) enrage();
    }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() { return net.minecraft.network.chat.Component.translatable("entity.slayercraft.stray_demon." + kind().id()); }

    /** Nearly beaten: from here on it is faster and gives no rest. Happens once. */
    public boolean raged() { return flag(F_RAGE); }

    void enrage() {
        flag(F_RAGE, true);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (!speed.hasModifier(RAGE_SPEED)) speed.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(RAGE_SPEED, 0.22, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && under()) {
            return;
        }
        if (level().isClientSide && raged() && isAlive() && tickCount % 3 == 0)
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, getRandomX(0.6), getY() + 0.5 + getRandom().nextDouble() * getBbHeight() * 0.6, getRandomZ(0.6), 0, 0.03, 0);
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
    // ---------------------------------------------------------------- mist
    private int unseen;
    private long lostUntil;
    private boolean inMist;

    /** Prey hidden in mist cannot be picked as a target until it is within reach. Whoever it already hunts is dropped by lookForPrey, a moment later. */
    @Override
    public boolean canAttack(LivingEntity t) {
        return super.canAttack(t) && (level().isClientSide || !com.messickmedia.slayercraft.combat.Kin.leaves(this, t)) && (level().isClientSide || !(t instanceof Player) || t == getTarget() || level().getGameTime() >= lostUntil && !MistField.hides(t, this));
    }

    /** Loses track of someone, and looks for them where they were last. */
    public void lose(ServerPlayer p, int ticks) {
        if (broken() || severed() || getTarget() != p) return;
        Vec3 last = p.position();
        fight.cancel();
        setTarget(null);
        setLastHurtByMob(null);
        lostUntil = level().getGameTime() + ticks;
        unseen = 0;
        getNavigation().moveTo(last.x + getRandom().nextGaussian() * 2, last.y, last.z + getRandom().nextGaussian() * 2, 0.8);
        Net.lostFx(this);
        Forms.sound(this, Reg.DEMON_IDLE, 0.9f, 1.15f);
        Reg.data(p).practice(Form.Task.VANISH, 1);
    }

    private void lookForPrey() {
        if (getTarget() != null && com.messickmedia.slayercraft.combat.Kin.leaves(this, getTarget())) {
            fight.cancel();
            super.setTarget(null);
            setLastHurtByMob(null);
        }
        if (tickCount % 5 == 0) inMist = MistField.covers(this);
        if (!(getTarget() instanceof ServerPlayer p) || !MistField.hides(p, this)) unseen = 0;
        else if (++unseen > 9 && !attacking()) lose(p, 40);
    }

    /** The red glint before an attack that cannot be guarded. */
    public boolean glint() { return flag(F_GLINT); }
    void glint(boolean on) { flag(F_GLINT, on); }
    /** Its claws are committed right now: the moment a blade can clash with them. */
    public boolean striking() { return fight.striking(); }
    /** Name of the attack in progress, or empty. */
    public String move() { return fight.move(); }
    public boolean attacking() { return fight.busy(); }
    boolean staggered() { return level().getGameTime() < staggerUntil; }

    public void addPosture(LivingEntity by, float amount) {
        if (broken() || severed() || !isAlive()) return;
        lastWound = level().getGameTime();
        float tired = getHealth() < getMaxHealth() * 0.35f ? 1.4f : 1f;
        float v = posture() + amount * tired * kind().shaken * (bound() ? 1.3f : 1) * (by instanceof ServerPlayer p ? Reg.data(p).press() : 1);
        entityData.set(POSTURE, Math.min(100, v));
        if (v >= 100) breakStance(by, BROKEN);
    }

    /** Burning from a Flame cut: its stance does not recover and its flesh does not close. Water puts it out. */
    public boolean alight() { return flag(F_ALIGHT); }

    public void ignite(ServerPlayer by, int ticks) {
        if (severed() || isInWaterOrRain()) return;
        if (!alight()) {
            flag(F_ALIGHT, true);
            Reg.data(by).practice(Form.Task.BURN, 1);
        }
        alightUntil = Math.max(alightUntil, level().getGameTime() + ticks);
    }

    private void smoulder(long now) {
        if (now >= alightUntil || isInWaterOrRain()) flag(F_ALIGHT, false);
        else if (now % 10 == 0) setHealth(Math.max(1, getHealth() - 1));
    }

    // ---------------------------------------------------------------- poison
    private java.util.UUID poisoner;
    private long venomFades;

    /** Doses of wisteria poison in its blood, 0 to FULL. */
    public int venom() { return entityData.get(VENOM); }

    /** Killed by it: goes to ash whole. */
    public boolean wilted() { return flag(F_WILTED); }

    /** More poison. It eats health the whole time, slows it, and it cannot heal while any is left. Each dose lasts; the last one in keeps the others going. */
    public void envenom(ServerPlayer by, int doses) {
        if (severed() || !isAlive() || doses <= 0) return;
        if (venom() == 0) Reg.data(by).practice(Form.Task.POISON, 1);
        poisoner = by.getUUID();
        venomFades = level().getGameTime() + 160;
        venom(Math.min(FULL, venom() + doses));
    }

    private void venom(int n) {
        entityData.set(VENOM, (byte) n);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SICK);
        if (n > 0) speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SICK, -.035 * n, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private void sicken(long now) {
        int n = venom();
        if (now >= venomFades) {
            venomFades = now + 40;                                   // it leaves a dose at a time
            venom(n - 1);
            return;
        }
        if (now % 10 != 0) return;
        lastWound = Math.max(lastWound, now - 45);                   // too sick to mend, though it still finds its feet
        float left = getHealth() - .17f * n;
        if (left > 1) setHealth(left);
        else {
            setHealth(1);
            if (n >= DEADLY) com.messickmedia.slayercraft.combat.Duel.wilt(poisoner != null && level().getPlayerByUUID(poisoner) instanceof ServerPlayer p ? p : null, this);
        }
    }

    /** The poison wins. */
    public void wilt(LivingEntity by) {
        flag(F_WILTED, true);
        sever(by);
    }

    /** Below ground: nothing can be seen of it but the black pool it moves in, and nothing reaches it. */
    public boolean under() { return flag(F_UNDER); }

    void under(boolean on) { if (on != under()) flag(F_UNDER, on); }

    @Override
    public boolean isInvulnerableTo(DamageSource s) { return under() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(s); }

    @Override
    public boolean isPickable() { return !under() && super.isPickable(); }

    // ---------------------------------------------------------------- coils
    private int coils;
    private long coilsUntil, boundUntil, freeUntil;

    public boolean bound() { return flag(F_BOUND); }

    /** Another turn of the serpent round it. Four within a few seconds hold it fast. */
    public void coil(ServerPlayer by, int n) {
        if (severed() || !isAlive()) return;
        long now = level().getGameTime();
        if (now > coilsUntil) coils = 0;
        coils += n;
        coilsUntil = now + 100;
        if (coils >= 4) bind(by, 32);
    }

    /** It cannot move or strike, and its stance gives way more easily. Never twice in a row; the great ones shake it off sooner. */
    public void bind(ServerPlayer by, int ticks) {
        long now = level().getGameTime();
        if (severed() || broken() || now < freeUntil) return;
        if (steady()) ticks = Math.min(ticks, 16);
        coils = 0;
        boundUntil = now + ticks;
        freeUntil = boundUntil + 110;
        flag(F_BOUND, true);
        flag(F_GLINT, false);
        fight.cancel();
        stagger(ticks);
        SlayerClips.play(this, "demon_recoil");
        Net.bindFx(this, ticks);
        Forms.sound(this, Reg.SERPENT_PULL, 0.8f, 1.1f);
        Reg.data(by).practice(Form.Task.BIND, 1);
    }

    /** Damage and posture from a breathing form. */
    public void wound(ServerPlayer by, float dmg, float posture) {
        invulnerableTime = 0;
        hurt(Reg.damage(level(), Reg.NICHIRIN, by), dmg);
        addPosture(by, posture);
        if (!broken() && !attacking() && !steady()) Ef.flinch(this);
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
            Reg.data(p).practice(Form.Task.BREAK, 1);
            Reg.data(p).dirty = true;
        }
    }

    /** Hits do not make it flinch. */
    public boolean steady() { return false; }

    /** A breathing form lands in the middle of its attack. */
    public void interrupt() { recoil(); }

    /** A blade reaches its neck. True if it gave something else instead, and lives. */
    public boolean givesInstead(LivingEntity by) { return false; }

    /** Up again before its time, with this much of its health. */
    void rise(float share) {
        flag(F_BROKEN, false);
        entityData.set(POSTURE, 0f);
        lastWound = level().getGameTime();
        venom(venom() / 2);
        setHealth(getMaxHealth() * share);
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
        lookForPrey();
        if (alight()) smoulder(now);
        if (venom() > 0 && !severed()) sicken(now);
        if (bound()) {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (now >= boundUntil || broken()) flag(F_BOUND, false);
        }
        if (severed()) return;
        if (broken()) {
            getNavigation().stop();
            if (now >= brokenUntil) {
                flag(F_BROKEN, false);
                entityData.set(POSTURE, 0f);
                heal(getMaxHealth() * (venom() > 0 ? 0.2f : 0.4f));
                Forms.sound(this, Reg.DEMON_WARN, 1f, 0.9f);
            }
        } else if (now - lastWound > 40 && posture() > 0 && !alight()) {
            entityData.set(POSTURE, Math.max(0, posture() - 0.8f));
        }
        if (!broken() && !alight() && venom() == 0 && now % 20 == 0 && now - lastWound > 60) heal(2);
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
    public float getVoicePitch() { return super.getVoicePitch() * (kind() == DemonKind.BITER ? 1.6f : kind() == DemonKind.GNAWER ? 1.35f : kind() == DemonKind.LASHER ? 1.15f : kind() == DemonKind.SINKER ? .85f : 1); }

    @Override
    protected SoundEvent getAmbientSound() { return under() || broken() ? null : Reg.DEMON_IDLE.get(); }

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
        float y = Mth.approachDegrees(getYRot(), want, inMist ? max * 0.5f : max);
        setYRot(y);
        yBodyRot = y;
        yHeadRot = y;
    }
}
