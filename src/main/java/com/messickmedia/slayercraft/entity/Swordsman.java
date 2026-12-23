package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.combat.Kin;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * One of the corps. They live in the villages: walk about, practise, sit, bow to each other; and at night they are the reason the village is still there.
 * Demons are what they are for, whatever shape one comes in. No slayer is ever their enemy, not even one who hits them.
 */
public class Swordsman extends PathfinderMob {
    /** health, damage, chance to meet a blow, forms he knows, blood in him */
    public enum Tier {
        CORPS(70, 5, .16f, 2, 4), SENIOR(190, 9, .28f, 4, 8), PILLAR(560, 15, .40f, 9, 20);

        public final int health, damage, forms, blood;
        final float guard;

        Tier(int health, int damage, float guard, int forms, int blood) {
            this.health = health;
            this.damage = damage;
            this.guard = guard;
            this.forms = forms;
            this.blood = blood;
        }
    }

    public static final int LOOKS = 12, NAMES = 24, LINES = 12;
    private static final EntityDataAccessor<Byte> STYLE = SynchedEntityData.defineId(Swordsman.class, EntityDataSerializers.BYTE), TIER = SynchedEntityData.defineId(Swordsman.class, EntityDataSerializers.BYTE),
            NAME = SynchedEntityData.defineId(Swordsman.class, EntityDataSerializers.BYTE), STANCE = SynchedEntityData.defineId(Swordsman.class, EntityDataSerializers.BYTE);

    /** The demon he was sent after, or null: such ones are not saved. */
    public java.util.UUID hunter;
    /** The village he belongs to, as Teachers knows it, or 0. */
    public long village;
    private int busy, cool = 20, formCool = 60, guardCool, spare, sheathe;
    private long staggered, blinded, shakenAt;
    private float stance;
    private final java.util.Map<LivingEntity, Long> lastCut = new java.util.WeakHashMap<>();

    public Swordsman(EntityType<? extends Swordsman> t, Level l) {
        super(t, l);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 28)
                .add(Attributes.KNOCKBACK_RESISTANCE, .45).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STYLE, (byte) 0);
        b.define(TIER, (byte) 0);
        b.define(NAME, (byte) 0);
        b.define(STANCE, (byte) 0);
    }

    /** Who he is. Given once, when he is made. */
    public Swordsman as(Style s, Tier t) {
        entityData.set(STYLE, (byte) s.ordinal());
        entityData.set(TIER, (byte) t.ordinal());
        entityData.set(NAME, (byte) getRandom().nextInt(NAMES));
        strength();
        setHealth(getMaxHealth());
        return this;
    }

    private void strength() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(tier().health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(tier().damage);
        getAttribute(Attributes.ARMOR).setBaseValue(4 + tier().ordinal() * 4);
    }

    public Style style() { return Style.breathings()[Mth.clamp(entityData.get(STYLE), 0, 5)]; }
    public Tier tier() { return Tier.values()[Mth.clamp(entityData.get(TIER), 0, 2)]; }
    /** One of two people for each breathing. */
    public String look() { return "corps_" + style().id() + (entityData.get(NAME) % 2 == 0 ? "" : "_2"); }
    /** How near his guard is to breaking, 0 to 1. */
    public float stance() { return entityData.get(STANCE) / 100f; }

    @Override
    protected Component getTypeName() { return Component.translatable("entity.slayercraft.swordsman.named", Component.translatable("tier.slayercraft." + tier().name().toLowerCase(java.util.Locale.ROOT)), Component.translatable("name.slayercraft." + entityData.get(NAME))); }

    // ---------------------------------------------------------------- a day in the village
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Fight());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.85));
        goalSelector.addGoal(3, new Pastime());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.62, 0.004f));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f, 0.03f));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    /** What he does when nothing is trying to eat anyone: his forms, a while on the ground with his eyes shut, or a bow to a friend. */
    private final class Pastime extends Goal {
        private int what, t;
        private Swordsman friend;

        Pastime() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null || hunter != null || !onGround() || getRandom().nextInt(500) != 0) return false;
            what = getRandom().nextInt(level().isDay() ? 3 : 2) == 0 ? 1 : 0;
            friend = null;
            for (Swordsman o : level().getEntitiesOfClass(Swordsman.class, getBoundingBox().inflate(7, 2, 7))) if (o != Swordsman.this && o.getTarget() == null && o.busy <= 0) friend = o;
            if (friend != null && getRandom().nextBoolean()) what = 2;
            return true;
        }

        @Override public boolean canContinueToUse() { return t > 0 && getTarget() == null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            getNavigation().stop();
            if (what == 0) {
                Form f = style().form(getRandom().nextInt(Math.min(2, tier().forms)));
                draw(true);
                t = f.length + 30;
                Timeline.in(14, () -> { if (isAlive() && getTarget() == null) Forms.perform(Swordsman.this, f); });
            } else if (what == 1) {
                t = 170;
                SlayerClips.play(Swordsman.this, "meditate");
            } else {
                t = 44;
                SlayerClips.play(Swordsman.this, "teacher_bow");
                Swordsman o = friend;
                Timeline.in(9, () -> { if (o.isAlive() && o.getTarget() == null) { o.turn(position(), 180); SlayerClips.play(o, "teacher_bow"); } });
            }
        }

        @Override
        public void tick() {
            t--;
            getNavigation().stop();
            if (what == 2 && friend != null) turn(friend.position(), 30);
            if (what == 1 && t == 20) SlayerClips.play(Swordsman.this, "train_end");
        }

        @Override
        public void stop() {
            t = 0;
            if (getTarget() == null) draw(false);
        }
    }

    // ---------------------------------------------------------------- and a night
    private final class Fight extends Goal {
        Fight() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { draw(true); cool = 6 + getRandom().nextInt(10); }

        @Override
        public void stop() {
            getNavigation().stop();
            sheathe = 60;
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            long now = level().getGameTime();
            cool--;
            formCool--;
            if (now < staggered || now < blinded) {
                getNavigation().stop();
                return;
            }
            double d = distanceTo(t) - t.getBbWidth() / 2;
            if (busy > 0) {
                getNavigation().stop();
                if (busy > 4) turn(t.position(), 9);
                return;
            }
            turn(t.position(), 40);
            getLookControl().setLookAt(t, 40, 40);
            boolean sees = hasLineOfSight(t);
            if (sees && formCool <= 0 && d < 5.2) {
                form(t, d);
                return;
            }
            if (d > 2.5) {
                getNavigation().moveTo(t, d > 6 ? 1.42 : 1.15);
                return;
            }
            getNavigation().stop();
            if (cool > 0) {
                // never quite still: round it, half a step back, in again
                getMoveControl().strafe(d < 1.6 ? -.55f : .05f, (getId() + (int) (now / 45)) % 2 == 0 ? .42f : -.42f);
                return;
            }
            if (sees) cuts(t);
        }

        private void form(LivingEntity t, double d) {
            Style s = style();
            Form f = s.form(getRandom().nextInt(Math.min(s.count(), tier().forms)));
            formCool = (tier() == Tier.PILLAR ? 55 : tier() == Tier.SENIOR ? 85 : 130) + getRandom().nextInt(50);
            busy = f.lock + 4;
            cool = 10;
            Forms.perform(Swordsman.this, f);
            // the ground a player's own legs would cover
            Vec3 to = t.position().subtract(position()).multiply(1, 0, 1).normalize();
            for (int i = 3; i < Math.min(f.lock - 4, 22); i += 2) Timeline.in(i, () -> {
                if (!isAlive() || level().getGameTime() < staggered || getTarget() == null) return;
                double left = distanceTo(getTarget()) - 1.9;
                if (left > .2) setDeltaMovement(to.x * Math.min(.62, left * .4), Math.min(.05, getDeltaMovement().y), to.z * Math.min(.62, left * .4));
            });
        }

        private void cuts(LivingEntity t) {
            boolean back = getRandom().nextBoolean() || tier() == Tier.PILLAR;
            busy = back ? 24 : 14;
            cool = (tier() == Tier.PILLAR ? 5 : tier() == Tier.SENIOR ? 12 : 20) + getRandom().nextInt(12);
            SlayerClips.play(Swordsman.this, back ? "sword_two" : "sword_one");
            Forms.sound(Swordsman.this, Reg.SWORD_CUT, .8f, 1f);
            Timeline.in(6, () -> swing(t));
            if (back) {
                Timeline.in(13, () -> { if (isAlive()) Forms.sound(Swordsman.this, Reg.SWORD_CUT, .8f, 1.12f); });
                Timeline.in(16, () -> swing(t));
            }
        }

        private void swing(LivingEntity t) {
            if (!isAlive() || level().getGameTime() < staggered || t.distanceTo(Swordsman.this) - t.getBbWidth() / 2 > 3.1 || !Forms.enemy(Swordsman.this, t)) return;
            strike(t, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 11);
        }
    }

    /** One beat of a breathing form of his lands. */
    public void formHit(LivingEntity t, Form f, float dmg, float posture, int once) {
        long now = level().getGameTime();
        if (getTarget() == null && !(t instanceof StrayDemon) || lastCut.getOrDefault(t, -100L) + Math.max(3, once) > now) return;
        lastCut.put(t, now);
        strike(t, dmg * (t instanceof StrayDemon ? .85f : .45f), posture * .8f);
    }

    private void strike(LivingEntity t, float dmg, float posture) {
        if (t instanceof StrayDemon d) {
            if (d.broken()) {
                if (d.kind().moon() == 0) Duel.neckCut(this, d, false);
                return;
            }
            if (d.striking() && getRandom().nextFloat() < .5f) {
                d.recoil();
                Net.clashFx((ServerLevel) level(), getEyePosition().add(d.getEyePosition()).scale(.5), 1);
                Forms.sound(this, Reg.CLASH, .9f, 1f);
                return;
            }
            d.invulnerableTime = 0;
            d.hurt(Reg.damage(level(), Reg.NICHIRIN, this), dmg * 1.6f);
            d.addPosture(this, posture);
        } else Ef.swordHit(this, t, dmg);
    }

    private void draw(boolean on) {
        boolean has = NichirinKatana.holding(this);
        if (on) sheathe = 0;
        if (on == has) return;
        setItemInHand(InteractionHand.MAIN_HAND, on ? NichirinKatana.make(style().wrap, 40 + tier().ordinal() * 30) : ItemStack.EMPTY);
        Forms.sound(this, on ? Reg.KATANA_DRAW : Reg.KATANA_SHEATHE, .6f, 1f);
    }

    private void turn(Vec3 at, float max) {
        float want = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90f, y = Mth.approachDegrees(getYRot(), want, max);
        setYRot(y);
        yBodyRot = yHeadRot = y;
    }

    // ---------------------------------------------------------------- being hit
    /** For this long he can do nothing. */
    public void stagger(int ticks) {
        staggered = Math.max(staggered, level().getGameTime() + ticks);
        busy = 0;
        getNavigation().stop();
    }

    /** Cannot see what is in front of him. */
    public void blind(int ticks) { blinded = Math.max(blinded, level().getGameTime() + ticks); }

    /** His guard gives way a little; at a hundred it is gone, and for two seconds everything lands twice as hard. */
    public void shaken(float amount) {
        if (level().getGameTime() < openUntil) return;
        shakenAt = level().getGameTime();
        stance += amount * (tier() == Tier.PILLAR ? .4f : tier() == Tier.SENIOR ? .7f : 1.1f);
        if (stance >= 100) {
            stance = 0;
            openUntil = level().getGameTime() + 44;
            stagger(44);
            SlayerClips.play(this, "demon_broken");
            Forms.sound(this, Reg.STANCE_BREAK, 1f, 1.1f);
            Net.openFx(this);
        }
        entityData.set(STANCE, (byte) Math.min(100, stance));
    }

    private long openUntil;

    public boolean open() { return level().getGameTime() < openUntil; }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, amount);
        if (level().isClientSide) return false;
        if (s.getEntity() instanceof Player p && !Kin.demon(p)) {
            // one of his own. He looks at you, and that is all
            if (tickCount - spare > 40) {
                spare = tickCount;
                turn(p.position(), 180);
                p.displayClientMessage(Component.translatable("corps.slayercraft.said", getName(), Component.translatable("corps.slayercraft.hit." + getRandom().nextInt(4))), true);
            }
            return false;
        }
        if (s.getEntity() instanceof Swordsman || s.getEntity() instanceof BreathTeacher || s.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return false;
        long now = level().getGameTime();
        boolean form = s.is(Reg.NICHIRIN), melee = s.getEntity() != null && s.getEntity() == s.getDirectEntity() && !s.is(Reg.ROT);
        if (open()) amount *= 2;
        else if (melee && now > staggered && now > blinded && --guardCool <= 0 && busy <= 0 && getRandom().nextFloat() < tier().guard * (form ? .5f : 1)) {
            // steel on steel
            guardCool = 2;
            turn(s.getEntity().position(), 180);
            draw(true);
            SlayerClips.play(this, "clash");
            Net.clashFx((ServerLevel) level(), getEyePosition().add(s.getEntity().getEyePosition()).scale(.5).subtract(0, .2, 0), 1);
            Forms.sound(this, Reg.CLASH, 1f, 1.05f);
            Vec3 away = position().subtract(s.getEntity().position()).multiply(1, 0, 1).normalize();
            Duel.push(this, away.scale(.3));
            cool = Math.min(cool, 4);
            if (s.getEntity() instanceof LivingEntity by) mind(by);
            return false;
        }
        boolean was = super.hurt(s, amount);
        if (was && s.getEntity() instanceof LivingEntity by) mind(by);
        return was;
    }

    private void mind(LivingEntity by) {
        if (Forms.enemy(this, by)) {
            setLastHurtByMob(by);
            if (getTarget() == null || distanceToSqr(by) < distanceToSqr(getTarget())) setTarget(by);
        }
    }

    @Override
    public boolean canAttack(LivingEntity t) { return (level().isClientSide || Forms.enemy(this, t)) && super.canAttack(t); }

    @Override
    public void setTarget(LivingEntity t) { super.setTarget(t != null && !level().isClientSide && !Forms.enemy(this, t) ? null : t); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        if (busy > 0) busy--;
        if (sheathe > 0 && --sheathe == 0 && getTarget() == null) draw(false);
        if (getTarget() != null && (!getTarget().isAlive() || !Forms.enemy(this, getTarget()) || getTarget() instanceof StrayDemon d && d.severed() || distanceToSqr(getTarget()) > 34 * 34)) setTarget(null);
        if (tickCount % 10 == 0) {
            if (getTarget() == null || distanceToSqr(getTarget()) > 100) watch();
            if (stance > 0 && now - shakenAt > 60) {
                stance = Math.max(0, stance - 8);
                entityData.set(STANCE, (byte) stance);
            }
            if (getTarget() == null && getHealth() < getMaxHealth()) heal(1 + getMaxHealth() * .01f);
        }
    }

    /** The nearest demon he can see; one who used to be a man counts. */
    private void watch() {
        LivingEntity best = null;
        double near = hunter != null ? 40 : 20;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(near, 8, near), e -> (e instanceof StrayDemon || e instanceof ServerPlayer) && Forms.enemy(this, e))) {
            if (e instanceof StrayDemon d && (d.severed() || d.kind().moon() > 0) || !hasLineOfSight(e) || best != null && distanceToSqr(e) > distanceToSqr(best)) continue;
            best = e;
        }
        if (best != null) setTarget(best);
    }

    // ---------------------------------------------------------------- talk
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && getTarget() == null && !Kin.demon(p) && busy <= 0) {
            getNavigation().stop();
            turn(p.position(), 180);
            SlayerClips.play(this, "teacher_bow");
            SlayerData d = Reg.data(p);
            String line = !d.slayer() ? "stranger." + getRandom().nextInt(3) : d.marked() ? "pillar." + getRandom().nextInt(3) : (level().isDay() ? "day." : "night.") + getRandom().nextInt(LINES / 2);
            p.displayClientMessage(Component.translatable("corps.slayercraft.said", getName(), Component.translatable("corps.slayercraft." + line)), false);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---------------------------------------------------------------- the end, and the rest
    @Override
    public void die(DamageSource s) {
        boolean was = dead;
        super.die(s);
        if (was || !dead || level().isClientSide) return;
        if (s.getEntity() instanceof ServerPlayer p) Kin.feed(p, this);
        com.messickmedia.slayercraft.world.Missions.fell(this);
        if (village != 0) com.messickmedia.slayercraft.world.Teachers.lost((ServerLevel) level(), village);
    }

    @Override public boolean shouldBeSaved() { return hunter == null && super.shouldBeSaved(); }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public int getMaxFallDistance() { return 12; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return net.minecraft.sounds.SoundEvents.PLAYER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return net.minecraft.sounds.SoundEvents.PLAYER_DEATH; }
    @Override protected void dropCustomDeathLoot(ServerLevel l, DamageSource s, boolean by) {}

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Style", style().id());
        t.putByte("Tier", entityData.get(TIER));
        t.putByte("Name", entityData.get(NAME));
        t.putLong("Village", village);
        if (hasRestriction()) { t.putLong("home", getRestrictCenter().asLong()); t.putInt("homeR", (int) getRestrictRadius()); }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        float hp = getHealth();
        if (t.contains("Tier")) entityData.set(TIER, t.getByte("Tier"));
        if (t.contains("Style")) entityData.set(STYLE, (byte) Style.of(t.getString("Style")).ordinal());
        entityData.set(NAME, t.contains("Name") ? t.getByte("Name") : (byte) getRandom().nextInt(NAMES));
        strength();
        setHealth(t.contains("Health", 99) ? hp : getMaxHealth());
        village = t.getLong("Village");
        if (t.contains("home")) restrictTo(BlockPos.of(t.getLong("home")), Math.max(8, t.getInt("homeR")));
        setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor l, net.minecraft.world.DifficultyInstance d, net.minecraft.world.entity.MobSpawnType why, net.minecraft.world.entity.SpawnGroupData g) {
        if (why == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || why == net.minecraft.world.entity.MobSpawnType.COMMAND) as(Style.breathings()[getRandom().nextInt(6)], getRandom().nextInt(4) == 0 ? Tier.SENIOR : Tier.CORPS);
        return super.finalizeSpawn(l, d, why, g);
    }
}
