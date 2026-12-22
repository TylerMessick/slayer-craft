package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.breath.WaterForm;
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

/** An old swordsman who settled in the village. Teaches Water Breathing, form by form, and keeps demons off his neighbours. */
public class WaterTeacher extends PathfinderMob {
    private int performing, guardCooldown;

    public WaterTeacher(EntityType<? extends WaterTeacher> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 9f, 0.12f));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.65, 0.0006f));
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
                perform(WaterForm.SURFACE_SLASH, 0);
                Timeline.in(7, () -> {
                    if (near.isAlive() && !isRemoved()) Duel.neckCut(this, near, false);
                });
            }
        }
    }

    private void turnTo(Vec3 at) {
        float y = (float) Math.toDegrees(Math.atan2(at.z - getZ(), at.x - getX())) - 90f;
        setYRot(y);
        yBodyRot = yHeadRot = y;
    }

    private void perform(WaterForm f, int delay) {
        performing = f.length + 14 + delay;
        setItemInHand(InteractionHand.MAIN_HAND, NichirinKatana.make(BladeSpec.WATER_BLUE, 100));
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
            if (d.stage == Stage.FORGE) line = "forge";
            else if (d.stage == Stage.HUNT) line = "hunt";
            else {
                if (d.stage == Stage.SEEK) {
                    d.stage = Stage.LEARN;
                    d.goal = null;
                    d.dirty = true;
                    line = "meet";
                } else if (d.stage == Stage.MASTER) line = "master";
                else line = d.lessonDone() ? "ready" + (d.forms + 1) : "practice" + (d.forms + 1);
                Net.sync(p, d);
            }
            SlayerClips.play(this, "teacher_bow");
            Net.teacher(p, this, line);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** "Teach me": he shows the form, then the student has it. */
    public void teach(ServerPlayer p) {
        if (performing() || distanceToSqr(p) > 100) return;
        WaterForm f = Path.learn(p);
        if (f == null) return;
        demonstrate(p, f);
    }

    /** "Show me again". */
    public void show(ServerPlayer p, int form) {
        if (performing() || distanceToSqr(p) > 100) return;
        WaterForm f = WaterForm.byId(form);
        if (Reg.data(p).knows(f)) demonstrate(p, f);
    }

    /** Side-on to the student, so the whole cut can be seen. */
    private void demonstrate(ServerPlayer p, WaterForm f) {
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
        if (hasRestriction()) t.putLong("home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("home")) restrictTo(BlockPos.of(t.getLong("home")), 10);
        setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
