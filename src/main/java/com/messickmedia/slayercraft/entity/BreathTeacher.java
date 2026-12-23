package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.combat.Path;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An old swordsman who settled in the village. Teaches one breathing, form by form, and keeps demons off his neighbours. */
public class BreathTeacher extends PathfinderMob {
    private static final EntityDataAccessor<Byte> STYLE = SynchedEntityData.defineId(BreathTeacher.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> LEADER = SynchedEntityData.defineId(BreathTeacher.class, EntityDataSerializers.OPTIONAL_UUID);
    private int performing, guardCooldown;
    /** Not where he belongs: on the road with a student, or left by one in some other place. */
    private boolean guest;
    private int trip;

    public BreathTeacher(EntityType<? extends BreathTeacher> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STYLE, (byte) 0);
        b.define(LEADER, java.util.Optional.empty());
    }

    /** Whom he is following, or null. */
    public java.util.UUID leader() { return entityData.get(LEADER).orElse(null); }

    /** A dojo is where a teacher lives. One who is travelling, or only staying somewhere, does not make one. */
    public boolean away() { return guest || leader() != null; }

    // ---------------------------------------------------------------- on the road
    public static final int COME = 0, STAY = 1, HOME = 2;

    /** Someone he has taught at least one form may take him along: one teacher for each student, one student for each teacher. */
    public void travel(ServerPlayer p, int what) {
        SlayerData d = Reg.data(p);
        boolean mine = p.getUUID().equals(leader());
        if (performing() || distanceToSqr(p) > 100 || leader() != null && !mine || d.demon()) return;
        if (what == COME && !mine && d.forms(style()) > 0) {
            for (BreathTeacher t : level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(64), t -> p.getUUID().equals(t.leader()))) t.settle();
            d.companion = style().id();
            follow(p, ++d.trip);
            say(p, "travel.come");
        } else if (what == STAY && mine) {
            d.companion = "";
            settle();
            say(p, "travel.stay");
        } else if (what == HOME && (mine || guest)) {
            if (mine) d.companion = "";
            say(p, "travel.home");
            discard();
        }
        d.dirty = true;
    }

    private void say(ServerPlayer p, String line) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("teacher.slayercraft." + line, getName()), true); }

    private void follow(ServerPlayer p, int n) {
        entityData.set(LEADER, java.util.Optional.of(p.getUUID()));
        guest = true;
        trip = n;
        clearRestriction();
    }

    private void settle() {
        entityData.set(LEADER, java.util.Optional.empty());
        guest = true;
        restrictTo(blockPosition(), 8);
        getNavigation().stop();
    }

    /** Once a second for a student with a teacher on the road: if he has been out of reach for a while, he turns up again. */
    public static void catchUp(ServerPlayer p, SlayerData d) {
        if (d.companion.isEmpty()) return;
        boolean here = !p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(48), t -> p.getUUID().equals(t.leader()) && t.trip == d.trip).isEmpty();
        d.alone = here || !p.onGround() || p.level().dimension() != Level.OVERWORLD ? 0 : d.alone + 1;
        if (d.alone < 4) return;
        BreathTeacher t = Reg.TEACHER.get().create(p.level());
        if (t == null) return;
        t.style(Style.of(d.companion));
        if (!t.beside(p)) return;
        d.alone = 0;
        t.follow(p, ++d.trip);
        d.dirty = true;
        p.level().addFreshEntity(t);
    }

    /** Behind him, on solid ground, out of the way. */
    private boolean beside(ServerPlayer p) {
        Vec3 was = position();
        for (int i = 0; i < 16; i++) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 180 + (getRandom().nextFloat() - .5f) * 140).scale(2.5 + i * .15));
            BlockPos b = BlockPos.containing(at);
            for (int y = 1; y >= -2; y--) {
                BlockPos c = b.above(y);
                if (!p.level().getBlockState(c.below()).isFaceSturdy(p.level(), c.below(), net.minecraft.core.Direction.UP) || !p.level().getFluidState(c).isEmpty()) continue;
                moveTo(c.getX() + .5, c.getY(), c.getZ() + .5, p.getYRot(), 0);
                if (p.level().noCollision(this)) return true;
            }
        }
        setPos(was);
        return false;
    }

    private void walkWith() {
        if (!(level().getPlayerByUUID(leader()) instanceof ServerPlayer p)) return;
        SlayerData his = Reg.data(p);
        if (his.trip != trip || his.companion.isEmpty()) {                  // he has another by now, or sent him home when this one was not there to hear it
            discard();
            return;
        }
        double d = distanceTo(p);
        if (d > 44) {
            // too far to be carried over: the student's game would go on looking for him at the old place. He arrives anew instead.
            his.alone = Math.max(his.alone, 3);
            discard();
        } else if (d > 18) {
            if (p.onGround() && beside(p)) getNavigation().stop();
        } else if (d > 5) {
            if (tickCount % 8 == 0) getNavigation().moveTo(p, d > 9 ? 1.7 : 1.25);
        } else if (d < 3) getNavigation().stop();
    }

    public Style style() { return Style.byId(entityData.get(STYLE)); }

    public void style(Style s) { entityData.set(STYLE, (byte) s.ordinal()); }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() { return net.minecraft.network.chat.Component.translatable("entity.slayercraft." + style().id() + "_teacher"); }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 9f, 0.12f));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.65, 0.0006f) {
            @Override public boolean canUse() { return leader() == null && super.canUse(); }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    /** Never picked as a target by lock-on. */
    @Override
    public boolean canBeSeenAsEnemy() { return false; }

    public boolean performing() { return performing > 0; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (leader() != null && performing <= 0) {
            walkWith();                                      // the fighting is his student's: on the road he does not lift a hand
            return;
        }
        if (performing > 0) {
            getNavigation().stop();
            if (--performing == 0) {
                setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Forms.sound(this, Reg.KATANA_SHEATHE, 0.7f, 1f);
            }
        } else if (--guardCooldown <= 0) {
            guardCooldown = 12;
            StrayDemon near = level().getNearestEntity(StrayDemon.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forCombat().range(4.5), this,
                    getX(), getY(), getZ(), getBoundingBox().inflate(4.5, 2, 4.5));
            if (near != null && !near.severed()) {
                turnTo(near.position());
                perform(style().form(0), 0);
                Timeline.in(style() == Style.INSECT ? 12 : style() == Style.THUNDER ? 10 : 7, () -> {
                    if (near.isAlive() && !isRemoved()) {
                        if (style() == Style.INSECT) Duel.wilt(this, near);
                        else Duel.neckCut(this, near, false);
                    }
                });
            }
        }
    }

    private void turnTo(Vec3 at) {
        float y = (float) Math.toDegrees(Math.atan2(at.z - getZ(), at.x - getX())) - 90f;
        setYRot(y);
        yBodyRot = yHeadRot = y;
    }

    private void perform(Form f, int delay) {
        performing = f.length + 14 + delay;
        setItemInHand(InteractionHand.MAIN_HAND, NichirinKatana.make(style().wrap, 100));
        Forms.sound(this, Reg.KATANA_DRAW, 0.8f, 1f);
        if (delay <= 0) Forms.perform(this, f);
        else Timeline.in(delay, () -> {
            if (isAlive() && !isRemoved()) Forms.perform(this, f);
        });
    }

    // ---------------------------------------------------------------- talking

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && !performing()) {
            getNavigation().stop();
            turnTo(p.position());
            SlayerData d = Reg.data(p);
            String line;
            if (d.demon()) line = "demon";
            else if (d.stage == Stage.FORGE) line = "forge";
            else if (d.stage == Stage.HUNT) line = "hunt";
            else {
                Style s = style();
                int known = d.forms(s);
                d.goal = null;
                d.dirty = true;
                if (known == 0) {
                    // his first student today, or someone else's
                    line = d.stage == Stage.SEEK ? "meet" : "meet_other";
                    if (d.stage == Stage.SEEK) {
                        d.stage = Stage.LEARN;
                        d.use(s);
                    }
                } else {
                    line = known >= s.count() ? "master" : (d.lessonDone(s) ? "ready" : "practice") + (known + 1);
                }
                Net.sync(p, d);
            }
            if (d.breathes() && !d.demon()) equip(p, d);
            SlayerClips.play(this, "teacher_bow");
            Net.teacher(p, this, style().id() + "." + line);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** What the lesson needs and he has not got, he is given: a mat, a gourd, or a stone, unless there is one standing here. */
    private void equip(ServerPlayer p, SlayerData d) {
        Form f = d.lesson(style());
        var ask = com.messickmedia.slayercraft.data.Drill.of(f);
        if (ask.need() <= d.trained(style())) return;
        net.minecraft.world.item.Item i = switch (ask.drill()) { case MEDITATE -> Reg.MAT_ITEM.get(); case GOURD -> Reg.GOURD.get(); default -> Reg.BOULDER_ITEM.get(); };
        if (p.getInventory().contains(new ItemStack(i)) || p.getInventory().hasAnyMatching(s -> s.is(i))) return;
        if (ask.drill() == com.messickmedia.slayercraft.data.Drill.BOULDER && !level().getEntitiesOfClass(TrainingBoulder.class, getBoundingBox().inflate(24, 8, 24)).isEmpty()) return;
        if (ask.drill() == com.messickmedia.slayercraft.data.Drill.MEDITATE && BlockPos.findClosestMatch(blockPosition(), 16, 4, b -> level().getBlockState(b).is(Reg.MAT.get())).isPresent()) return;
        ItemStack s = new ItemStack(i);
        if (i == Reg.GOURD.get()) s.set(Reg.SIZE.get(), com.messickmedia.slayercraft.data.Drill.size(d.gourds));
        p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("teacher.slayercraft.gives", getName(), s.getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY));
        p.getInventory().placeItemBackInInventory(s);
    }

    /** "Teach me": he shows the form, then the student has it. */
    public void teach(ServerPlayer p, boolean take) {
        if (performing() || distanceToSqr(p) > 100 || Reg.data(p).demon()) return;
        Form f = Path.learn(p, style(), take);
        if (f == null) return;
        demonstrate(p, f);
    }

    /** "Show me again". */
    public void show(ServerPlayer p, int form) {
        if (performing() || distanceToSqr(p) > 100) return;
        Form f = Form.byId(form);
        if (f.style == style() && Reg.data(p).knows(f)) demonstrate(p, f);
    }

    /** Side-on to the student, so the whole cut can be seen. */
    private void demonstrate(ServerPlayer p, Form f) {
        Vec3 to = p.position().subtract(position());
        turnTo(position().add(new Vec3(-to.z, 0, to.x).normalize().add(to.normalize().scale(0.35))));
        perform(f, 10);
    }

    // ---------------------------------------------------------------- he does not die, wander or despawn
    @Override
    public boolean hurt(DamageSource s, float amount) {
        return s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(s, amount);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Style", style().id());
        t.putBoolean("Guest", guest);
        t.putInt("Trip", trip);
        if (leader() != null) t.putUUID("Leader", leader());
        if (hasRestriction()) t.putLong("home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        style(Style.of(t.getString("Style")));
        guest = t.getBoolean("Guest");
        trip = t.getInt("Trip");
        if (t.hasUUID("Leader")) entityData.set(LEADER, java.util.Optional.of(t.getUUID("Leader")));
        if (t.contains("home")) restrictTo(BlockPos.of(t.getLong("home")), 10);
        setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
