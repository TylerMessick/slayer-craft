package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * One of the Twelve. Its neck has to be reached more than once, and each time it comes back worse.
 * It fights alone: no other demon stays where one of these is, and none will come. It is gone before the sun is up.
 */
public class Moon extends StrayDemon {
    private static final EntityDataAccessor<Byte> LIVES = SynchedEntityData.defineId(Moon.class, EntityDataSerializers.BYTE);
    /** No lesser demon comes nearer than this. */
    public static final int REALM = 112;

    private final DemonKind who;
    private int alone;

    public Moon(EntityType<? extends Moon> type, Level level, DemonKind who) {
        super(type, level);
        this.who = who;
        xpReward = 120 + 40 * who.moon();
        if (!level.isClientSide) {
            setKind(who);
            entityData.set(LIVES, (byte) who.necks());
        }
    }

    @Override
    Fight mind() { return new MoonFight(this); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LIVES, (byte) 3);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType why, SpawnGroupData g) {
        SpawnGroupData out = super.finalizeSpawn(level, d, why, g);
        setKind(who);
        return out;
    }

    /** It is who it is. */
    @Override
    public void setKind(DemonKind k) {
        super.setKind(who);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(56);
        getAttribute(Attributes.ARMOR).setBaseValue(6 + Math.min(12, who.moon()));
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putByte("Lives", entityData.get(LIVES));
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("Lives")) entityData.set(LIVES, t.getByte("Lives"));
    }

    /** Stronger against more slayers: half as much health again for each one after the first. */
    public void against(int slayers) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1024, who.health * (1 + .5 * Math.max(0, slayers - 1))));
        setHealth(getMaxHealth());
    }

    /** Times its neck must still be reached. */
    public int lives() { return entityData.get(LIVES); }

    /** Times it already has been. */
    int worse() { return Math.max(0, who.necks() - lives()); }

    /** What a blow of ordinary weight from it does. */
    float power() { return who.damage * (1 + .12f * worse()); }

    /** Goes through a move without meaning it: for pictures and the test client. */
    public void show(MoonFight.Art a, LivingEntity at) { ((MoonFight) fight).show(a, at); }

    @Override
    public boolean steady() { return true; }

    /** A form costs it its stance, never its move. */
    @Override
    public void interrupt() {}

    @Override
    public boolean givesInstead(LivingEntity by) {
        if (lives() <= 1) return false;
        entityData.set(LIVES, (byte) (lives() - 1));
        rise(who.upper() ? 1 : lives() == 2 ? .9f : .8f);
        Net.breakFx(this);
        Net.howlFx(this);
        Forms.sound(this, Reg.NECK_CUT, 1f, .8f);
        Forms.sound(this, Reg.SIX_WAIL, 1.6f, voice());
        if (lives() == 1) enrage();
        fight.cancel();
        for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(6, 3, 6))) {
            if (p.isSpectator() || p.isCreative()) continue;
            var v = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            p.setDeltaMovement(v.x * 1.2, .38, v.z * 1.2);
            p.hurtMarked = true;
        }
        return true;
    }

    private float voice() { return switch (who) { case LOWER_FIVE -> 1.35f; case LOWER_FOUR -> 1.55f; case LOWER_THREE -> 1.1f; case LOWER_TWO -> .75f; case LOWER_ONE -> 1.7f; case UPPER_SIX -> 1.25f; case UPPER_FIVE -> .9f; case UPPER_FOUR -> .8f; case UPPER_THREE -> .55f; case UPPER_TWO -> 1.6f; case UPPER_ONE -> .5f; default -> 1; }; }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        long now = level.getGameTime();
        if (level.isDay() && isAlive() && !severed()) {
            leave();
            return;
        }
        super.customServerAiStep();
        if (now % 20 == 0) {
            clear(level, this);
            // nobody left to fight: it goes back to wherever it came from
            alone = level.getNearestPlayer(this, 64) == null ? alone + 1 : 0;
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
    public float getVoicePitch() { return voice(); }
}
