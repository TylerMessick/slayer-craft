package com.messickmedia.slayercraft.entity;

import com.messickmedia.slayercraft.breath.FormEngine;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.entity.demon.Demon;
import com.messickmedia.slayercraft.registry.ModDamage;
import com.messickmedia.slayercraft.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** A flying crescent cut. Pierces everything it passes through; drawn entirely with particles. */
public class SlashProjectile extends Projectile {
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(SlashProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SlashProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SlashProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FROST = SynchedEntityData.defineId(SlashProjectile.class, EntityDataSerializers.BOOLEAN);

    private float damage;
    private int life;
    private final Set<UUID> hit = new HashSet<>();

    public SlashProjectile(EntityType<? extends SlashProjectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SlashProjectile(Level level, LivingEntity owner, Style style, float damage, float size) {
        this(ModEntities.SLASH.get(), level);
        setOwner(owner);
        this.damage = damage;
        this.entityData.set(STYLE, style.ordinal());
        this.entityData.set(SIZE, size);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STYLE, 0);
        builder.define(SIZE, 1.4f);
        builder.define(FROST, false);
        builder.define(COLOR, -1);
    }

    public Style style() {
        return Style.byId(entityData.get(STYLE));
    }

    /** Ice crescents (Frost Lotus) freeze instead of using a style element. */
    public void setFrost() {
        entityData.set(FROST, true);
    }

    /** Overrides the style color (demon blood sickles and the like). */
    public void setColor(int rgb) {
        entityData.set(COLOR, rgb);
    }

    public boolean frost() {
        return entityData.get(FROST);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        Vec3 next = position().add(v);
        if (level().isClientSide) {
            drawCrescent();
        } else {
            if (++life > 40) {
                discard();
                return;
            }
            if (!level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty()) {
                discard();
                return;
            }
            Entity owner = getOwner();
            float s = size();
            for (LivingEntity t : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(v).inflate(s * 0.6, 0.6, s * 0.6))) {
                if (!(owner instanceof LivingEntity o) || !FormEngine.isEnemy(o, t) || !hit.add(t.getUUID())) continue;
                t.invulnerableTime = 0;
                boolean ok = owner instanceof Player
                        ? t.hurt(ModDamage.source(level(), ModDamage.NICHIRIN, owner), damage)
                        : t.hurt(damageSources().mobAttack(o), damage);
                if (ok) {
                    if (frost()) {
                        t.setTicksFrozen(Math.min(t.getTicksRequiredToFreeze() + 120, t.getTicksFrozen() + 80));
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    } else if (style() == Style.FLAME || style() == Style.SUN) {
                        t.igniteForSeconds(4);
                    }
                    if (t instanceof Demon d && owner instanceof Player) d.demonState().wound(level().getGameTime(), 60);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 6, 0.3, 0.3, 0.3, 0.2);
                    }
                }
            }
        }
        setPos(next.x, next.y, next.z);
    }

    /** Set by the client: cube particles trailing the crescent. The crescent itself is drawn by SlashRenderer. */
    public static java.util.function.Consumer<SlashProjectile> clientTrail = e -> { };

    private void drawCrescent() {
        clientTrail.accept(this);
    }

    /** Color override (demon blood sickles), or -1 for the style color. */
    public int colorOverride() {
        return entityData.get(COLOR);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
