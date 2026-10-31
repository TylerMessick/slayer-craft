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
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.messickmedia.slayercraft.breath.FormEngine;
import com.messickmedia.slayercraft.breath.Style;

/** Upper Moon One, the Crescent Revenant. Fights with Moon Breathing; drops the Moon Fragment. */
public class CrescentRevenant extends WitherSkeleton implements Demon {
    private final DemonState state = new DemonState();

    public CrescentRevenant(EntityType<? extends CrescentRevenant> type, Level level) {
        super(type, level);
        this.xpReward = 200;
    }

    public static AttributeSupplier.Builder attributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 700)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.SCALE, 1.35)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ARMOR, 8);
    }

    @Override
    public DemonState demonState() {
        return state;
    }

    @Override
    public int moonIndex() {
        return 11;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        DemonLogic.tick(this);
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
        if (getMainHandItem().isEmpty() || getMainHandItem().is(Items.STONE_SWORD)) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        }
        reassessWeaponGoal();
    }

    @Override
    public void bloodDemonArt(ServerLevel level, LivingEntity target, long now) {
        if (state.phase == 0 && getHealth() < getMaxHealth() * 0.4f) {
            state.phase = 1;
            level.sendParticles(DemonLogic.dust(0x8E44FF, 2f), getX(), getY() + 1.5, getZ(), 80, 0.8, 1.2, 0.8, 0);
            for (net.minecraft.server.level.ServerPlayer p : level.players()) {
                if (p.distanceToSqr(this) < 40 * 40) {
                    p.sendSystemMessage(Component.literal("The Revenant's blade splits into branches of crescent moons.").withStyle(ChatFormatting.DARK_PURPLE));
                }
            }
        }
        double d = distanceTo(target);
        if (d < 14 && state.ready("moon", now, state.phase == 1 ? 30 : 50)) {
            var forms = Style.MOON.forms();
            int pick = state.phase == 1 ? random.nextInt(forms.size()) : random.nextInt(forms.size() - 2);
            FormEngine.cast(this, Style.MOON, forms.get(pick), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.55f);
        }
    }
}
