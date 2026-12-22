package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;

/**
 * Rokuhara, Lower Six: a spider that learned to pray. Six arms, and a Blood Demon Art that pulls hands of hardened blood out of the ground.
 * A cut to the neck of its broken body takes a pair of arms instead, twice. The third time there is nothing left to put in the way.
 */
public final class LowerSix extends StrayDemon {
    private static final EntityDataAccessor<Byte> PAIRS = SynchedEntityData.defineId(LowerSix.class, EntityDataSerializers.BYTE);
    /** The move in progress, and a count that changes each time one begins, so the same move twice is seen twice. */
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(LowerSix.class, EntityDataSerializers.INT);

    private record Hand(Vec3 at, long due, float r, float damage) {}

    private final ArrayList<Hand> hands = new ArrayList<>();
    private int alone;
    private int calls;

    public LowerSix(EntityType<? extends LowerSix> type, Level level) {
        super(type, level);
        xpReward = 120;
        if (!level.isClientSide) setKind(DemonKind.LOWER_SIX);
    }

    @Override
    Fight mind() { return new SixFight(this); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(PAIRS, (byte) 2);
        b.define(ACT, 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType why, SpawnGroupData g) {
        SpawnGroupData out = super.finalizeSpawn(level, d, why, g);
        setKind(DemonKind.LOWER_SIX);
        return out;
    }

    @Override
    public void setKind(DemonKind k) {
        super.setKind(DemonKind.LOWER_SIX);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        getAttribute(Attributes.ARMOR).setBaseValue(6);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putByte("Pairs", (byte) pairs());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("Pairs")) entityData.set(PAIRS, t.getByte("Pairs"));
    }

    /** Stronger against more slayers: half as much health again for each one after the first. */
    public void against(int slayers) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(DemonKind.LOWER_SIX.health * (1 + .5 * Math.max(0, slayers - 1)));
        setHealth(getMaxHealth());
    }

    /** Pairs of back arms it still has: the high pair goes first. */
    public int pairs() { return entityData.get(PAIRS); }

    public int act() { return entityData.get(ACT); }

    void act(int what) { entityData.set(ACT, (act() >> 4) + 1 << 4 | what); }

    /** Goes through a move without meaning it: for pictures and the test client. */
    public void show(SixFight.Move m) {
        act(m.ordinal() + 1);
        com.messickmedia.slayercraft.anim.SlayerClips.play(this, m.clip);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        if (m == SixFight.Move.PALMS) for (int i = 0; i < 6; i++) hand(getX() + f.x * (2.4 + i * 1.35), getY(), getZ() + f.z * (2.4 + i * 1.35), 20 + i * 2, 1, 0);
    }

    @Override
    public boolean steady() { return true; }

    @Override
    public void interrupt() {}

    @Override
    public void recoil() {
        super.recoil();
        act(SixFight.RECOIL);
    }

    @Override
    public boolean givesInstead(LivingEntity by) {
        if (pairs() <= 0) return false;
        int left = pairs() - 1;
        entityData.set(PAIRS, (byte) left);
        rise(left == 1 ? .8f : .65f);
        hands.clear();
        calls = 0;
        Net.armsFx(this, left);
        Forms.sound(this, Reg.NECK_CUT, 1f, .8f);
        Forms.sound(this, Reg.DEMON_HURT, 1.4f, .6f);
        if (left == 0) enrage();
        ((SixFight) fight).wail();
        return true;
    }

    // ---------------------------------------------------------------- Blood Demon Art
    /** A hand climbs out of the ground here, this many ticks from now. The ground shows it first. */
    void hand(double x, double y, double z, int delay, float r, float damage) {
        double floor = floor(x, y, z);
        if (Double.isNaN(floor)) return;
        Vec3 at = new Vec3(x, floor, z);
        hands.add(new Hand(at, level().getGameTime() + delay, r, damage));
        Net.handFx((ServerLevel) level(), at, delay, r);
    }

    private double floor(double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 2; k >= -4; k--) {
            p.set(x, Math.floor(y + .1) + k, z);
            VoxelShape s = level().getBlockState(p).getCollisionShape(level(), p);
            if (!s.isEmpty()) return k == 2 ? Double.NaN : p.getY() + s.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    /** The next few beats come up under whoever it is hunting. */
    void callUnder(int times) { calls = times * 9; }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        long now = level.getGameTime();
        if (level.isDay() && isAlive() && !severed()) {
            leave();
            return;
        }
        super.customServerAiStep();
        if (calls > 0 && !broken()) {
            if (calls-- % 9 == 0 && getTarget() != null && getTarget().distanceToSqr(this) < 28 * 28) {
                Vec3 t = getTarget().position();
                hand(t.x, t.y, t.z, 15, 1.15f, 6);
                if (pairs() == 0) {                                              // at the end, two more on either side
                    Vec3 v = t.subtract(position()).multiply(1, 0, 1).normalize();
                    hand(t.x - v.z * 1.9, t.y, t.z + v.x * 1.9, 19, .95f, 5);
                    hand(t.x + v.z * 1.9, t.y, t.z - v.x * 1.9, 19, .95f, 5);
                }
            }
        } else calls = 0;
        for (int i = hands.size() - 1; i >= 0; i--) {
            Hand h = hands.get(i);
            if (now < h.due) continue;
            hands.remove(i);
            level.playSound(null, h.at.x, h.at.y, h.at.z, Reg.BLOOD_HAND.get(), net.minecraft.sounds.SoundSource.HOSTILE, .55f, .85f + getRandom().nextFloat() * .3f);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(h.at, h.at).inflate(h.r + .3, 0, h.r + .3).expandTowards(0, 1.5, 0))) {
                if (e instanceof StrayDemon || !(e == getTarget() || e instanceof ServerPlayer) || e.position().subtract(h.at).horizontalDistance() > h.r + e.getBbWidth() / 2) continue;
                float before = e.getHealth();
                Ef.demonHit(this, e, h.damage, true);
                if (e.getHealth() < before) {
                    e.setDeltaMovement(e.getDeltaMovement().x * .2, .46, e.getDeltaMovement().z * .2);
                    e.hurtMarked = true;
                }
            }
        }
        // nobody left to fight: it goes back to wherever it prays
        if (now % 20 == 0) {
            alone = level.getNearestPlayer(this, 56) == null ? alone + 1 : 0;
            if (hunter != null && alone > 15) discard();
        }
    }

    /** It will not wait for the sun. */
    private void leave() {
        Net.ashFx(this, 24);
        Net.howlFx(this);
        Forms.sound(this, Reg.DEMON_WARN, 1.4f, .6f);
        for (ServerPlayer p : ((ServerLevel) level()).players()) if (p.distanceToSqr(this) < 64 * 64) p.displayClientMessage(Component.translatable("message.slayercraft.six_flees"), true);
        discard();
    }

    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) discard();
        else noActionTime = 0;
    }

    @Override
    public int getAmbientSoundInterval() { return 220; }

    @Override
    public float getVoicePitch() { return .72f; }
}
