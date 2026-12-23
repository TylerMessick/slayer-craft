package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.combat.Training;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Drill;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A stone twice as wide as the one who has to cut it, with a rope round it. It opens a little with every good cut and falls in two at the last; a new one is there the next morning, or sooner. */
public class TrainingBoulder extends Entity {
    private static final EntityDataAccessor<Integer> CRACK = SynchedEntityData.defineId(TrainingBoulder.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SPLIT = SynchedEntityData.defineId(TrainingBoulder.class, EntityDataSerializers.BOOLEAN);
    private static final int AGAIN = 900, FORGET = 1200;
    /** Belongs to a dojo: nobody carries it off. */
    public boolean rooted;
    private int since;
    /** Client: ticks since it fell apart, and since it was struck. */
    public int open = -1, struck = 100;

    public TrainingBoulder(EntityType<? extends TrainingBoulder> t, Level l) {
        super(t, l);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(CRACK, 0);
        b.define(SPLIT, false);
    }

    /** 0 to 8. */
    public int crack() { return entityData.get(CRACK); }
    public boolean split() { return entityData.get(SPLIT); }

    /** On the side it is being cut from, this high up. */
    public Vec3 face(Entity from, double y) {
        Vec3 to = from.position().subtract(position()).multiply(1, 0, 1).normalize();
        return position().add(to.scale(1.2)).add(0, y, 0);
    }

    public void cut(int depth, boolean last) {
        entityData.set(CRACK, depth);
        since = 0;
        if (last) entityData.set(SPLIT, true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> a) {
        super.onSyncedDataUpdated(a);
        if (!level().isClientSide) return;
        if (SPLIT.equals(a)) open = split() ? tickCount < 5 ? 100 : 0 : -1;
        if (CRACK.equals(a) && crack() > 0) struck = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (open >= 0) open++;
            struck++;
            return;
        }
        if (!onGround() || tickCount % 40 == 0) {
            setDeltaMovement(0, Math.max(-1.5, getDeltaMovement().y - .06), 0);
            move(MoverType.SELF, getDeltaMovement());
        }
        if ((split() || crack() > 0) && ++since > (split() ? AGAIN : FORGET)) {
            since = 0;
            entityData.set(CRACK, 0);
            entityData.set(SPLIT, false);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            if (p.isSecondaryUseActive() && !rooted && p.getMainHandItem().isEmpty()) {
                p.getInventory().placeItemBackInInventory(new ItemStack(Reg.BOULDER_ITEM.get()));
                discard();
            } else if (split()) p.displayClientMessage(Component.translatable("drill.slayercraft.boulder.later"), true);
            else if (!NichirinKatana.holding(p)) p.displayClientMessage(Component.translatable("drill.slayercraft.boulder.blade"), true);
            else if (Reg.data(p).drill == Drill.NONE) {
                for (Player o : level().players()) if (o != p && Reg.data(o).drillRock == this) return InteractionResult.CONSUME;
                stand(p);
                Training.start(p, Drill.BOULDER, this);
                if (Reg.data(p).drill == Drill.BOULDER) {
                    entityData.set(CRACK, 0);
                    since = 0;
                }
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** At sword's length, square to it; and the stone is cut from where he stands. */
    private void stand(ServerPlayer p) {
        Vec3 to = p.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (to.lengthSqr() < .1) to = new Vec3(0, 0, 1);
        Vec3 at = position().add(to.scale(2.35)).add(0, p.getY() - getY(), 0);
        float yaw = (float) Math.toDegrees(Math.atan2(to.x, -to.z));
        if (!p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))) at = p.position();
        p.connection.teleport(at.x, at.y, at.z, yaw, 6);
        setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return !split(); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public ItemStack getPickResult() { return new ItemStack(Reg.BOULDER_ITEM.get()); }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        rooted = t.getBoolean("Rooted");
        entityData.set(SPLIT, t.getBoolean("Split"));
        entityData.set(CRACK, t.getBoolean("Split") ? 8 : 0);
        since = t.getInt("Since");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putBoolean("Rooted", rooted);
        t.putBoolean("Split", split());
        t.putInt("Since", since);
    }
}
