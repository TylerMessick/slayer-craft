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
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.damagesource.DamageSource;
import com.messickmedia.slayercraft.entity.SlashProjectile;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.registry.ModEntities;

/** Upper Moon Six, the Gilded Reaver. Splits into twins that must both fall within ten seconds of each other. */
public class GildedReaver extends PiglinBrute implements Demon {
    private final DemonState state = new DemonState();

    public GildedReaver(EntityType<? extends GildedReaver> type, Level level) {
        super(type, level);
        this.xpReward = 120;
    }

    public static AttributeSupplier.Builder attributes() {
        return PiglinBrute.createAttributes()
                .add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.SCALE, 1.3)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.38);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 6;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        DemonLogic.tick(this);
        if (state.downedUntil > 0) {
            long now = level().getGameTime();
            if (now < state.downedUntil) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (now % 5 == 0) ((ServerLevel) level()).sendParticles(DemonLogic.dust(0x8A0F1F, 1.5f), getX(), getY() + 1, getZ(), 6, 0.4, 0.6, 0.4, 0);
            } else {
                state.downedUntil = 0;
                setHealth(getMaxHealth() * 0.5f);
                ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 40, 0.5, 0.8, 0.5, 0.05);
            }
        }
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
    public void onFirstTick(ServerLevel level) {
        setImmuneToZombification(true);
        if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
    }

    private GildedReaver partner() {
        if (state.partner == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(state.partner) instanceof GildedReaver g && g.isAlive() ? g : null;
    }

    @Override
    public boolean allowDeath(DamageSource source) {
        if (!DemonLogic.isSlaying(source)) return false;
        GildedReaver other = partner();
        if (other == null) return true;
        long now = level().getGameTime();
        if (other.state.downedUntil > now) {
            other.state.partner = null;
            state.partner = null;
            other.kill();
            return true;
        }
        state.downedUntil = now + 200;
        setHealth(1f);
        if (source.getEntity() instanceof net.minecraft.world.entity.player.Player p) {
            p.displayClientMessage(Component.literal("Its twin still lives. Cut both down within ten seconds!").withStyle(ChatFormatting.GOLD), true);
        }
        return false;
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        if (distanceTo(target) < 20 && state.ready("sickles", now, 70)) {
            for (int i = -1; i <= 1; i += 2) {
                SlashProjectile s = new SlashProjectile(level, this, Style.FLAME, 9f, 1.6f);
                s.setColor(0xB3142A);
                Vec3 dir = target.getEyePosition().subtract(getEyePosition()).normalize();
                double r = Math.toRadians(i * 12);
                Vec3 d = new Vec3(dir.x * Math.cos(r) - dir.z * Math.sin(r), dir.y, dir.x * Math.sin(r) + dir.z * Math.cos(r));
                s.setPos(getX(), getEyeY() - 0.3, getZ());
                s.setDeltaMovement(d.scale(0.9));
                level.addFreshEntity(s);
            }
            level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1f, 0.6f);
        }
        if (!state.echo && state.partner == null && state.counter == 0 && getHealth() < getMaxHealth() * 0.5f) {
            state.counter = 1;
            GildedReaver twin = ModEntities.GILDED_REAVER.get().create(level);
            if (twin != null) {
                twin.state.echo = true;
                twin.state.initialized = false;
                twin.state.counter = 1;
                twin.setCustomName(Component.literal("Upper Moon Six, the Gilded Shade"));
                twin.moveTo(getX() + 2, getY(), getZ(), getYRot(), 0);
                twin.setHealth(twin.getMaxHealth() * 0.6f);
                twin.state.partner = getUUID();
                state.partner = twin.getUUID();
                twin.setTarget(target);
                level.addFreshEntity(twin);
                level.sendParticles(DemonLogic.dust(0xE3B23C, 2f), twin.getX(), twin.getY() + 1, twin.getZ(), 60, 0.5, 1, 0.5, 0);
                level.playSound(null, blockPosition(), SoundEvents.PIGLIN_BRUTE_ANGRY, SoundSource.HOSTILE, 1.5f, 0.6f);
            }
        }
    }
}
