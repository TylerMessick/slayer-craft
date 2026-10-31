package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.SlashProjectile;
import com.messickmedia.slayercraft.net.Fx;
import com.messickmedia.slayercraft.entity.demon.Demon;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.messickmedia.slayercraft.registry.ModDamage;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Turns a Form into movement, particles and cuts. Server side only. */
public final class FormEngine {

    /** Everything a form needs while it plays out. dir is where the caster is aiming. */
    public record Cast(ServerLevel level, LivingEntity caster, Style style, Form form, float damage, Vec3 dir) {
        float yaw() {
            return (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        }
    }

    public static void cast(LivingEntity caster, Style style, Form form, float baseDamage) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        Vec3 dir = caster.getLookAngle();
        if (caster instanceof Mob m && m.getTarget() != null) {
            dir = m.getTarget().getEyePosition().subtract(caster.getEyePosition());
            if (dir.lengthSqr() < 1.0E-4) dir = caster.getLookAngle();
            dir = dir.normalize();
        }
        Cast c = new Cast(level, caster, style, form, baseDamage * form.dmg(), dir);
        sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f + level.random.nextFloat() * 0.3f);
        sound(c, styleSound(style), 0.7f, 1.1f);
        if (caster instanceof Player) caster.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);

        switch (form.arch()) {
            case SWEEP -> sweep(c, form.a(), form.b(), 1f);
            case DASH -> dash(c, form.a(), form.b() >= 1);
            case CHAIN -> chain(c, Math.round(form.a()), form.b(), 0, new HashSet<>());
            case SPIN -> spin(c, form.a(), Math.max(1, Math.round(form.b())));
            case MULTI -> multi(c, Math.round(form.a()), form.b());
            case THRUST -> thrust(c, form.a());
            case RISING -> rising(c, form.a());
            case SLAM -> slam(c, form.a());
            case WAVE -> wave(c, Math.max(1, Math.round(form.a())), form.b() <= 0 ? 1.1f : form.b());
            case STORM -> storm(c, form.a(), Math.round(form.b()));
            case COUNTER -> counter(c, Math.round(form.a()), Math.round(form.b()));
            case AURA -> aura(c, Math.round(form.a()));
        }
    }

    // ------------------------------------------------------------------ archetypes

    static void sweep(Cast c, float radius, float arcDeg, float mult) {
        LivingEntity p = c.caster;
        Vec3 center = p.position().add(0, p.getBbHeight() * 0.55, 0);
        float yaw = c.yaw();
        arc(c, center, yaw, radius, arcDeg, 0f);
        arcLight(c, center.add(0, 0.25, 0), yaw, radius * 0.7f, arcDeg * 0.9f, 0.25f, 12);
        for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(radius + 1))) {
            Vec3 to = t.position().subtract(p.position());
            float tyaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            if (flat <= radius + t.getBbWidth() / 2 && Mth.degreesDifferenceAbs(yaw, tyaw) <= arcDeg / 2 + 10) {
                hit(c, t, mult);
            }
        }
    }

    static void dash(Cast c, float distance, boolean flash) {
        LivingEntity p = c.caster;
        Vec3 flat = new Vec3(c.dir.x, Mth.clamp(c.dir.y, -0.25, 0.25), c.dir.z).normalize();
        Vec3 start = p.position();
        if (flash) {
            Vec3 eye = p.getEyePosition();
            var hitRes = c.level.clip(new ClipContext(eye, eye.add(flat.scale(distance)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 endEye = hitRes.getLocation().subtract(flat.scale(0.7));
            Vec3 end = endEye.subtract(0, p.getEyeHeight(), 0);
            for (LivingEntity t : enemies(c, new AABB(start, end).inflate(2))) {
                if (distToSegment(t.position().add(0, t.getBbHeight() / 2, 0), start.add(0, p.getBbHeight() / 2, 0),
                        end.add(0, p.getBbHeight() / 2, 0)) <= 1.6 + t.getBbWidth() / 2) {
                    hit(c, t, 1f);
                }
            }
            line(c, start.add(0, p.getBbHeight() * 0.5, 0), end.add(0, p.getBbHeight() * 0.5, 0), 0.25);
            p.teleportTo(end.x, end.y, end.z);
            p.resetFallDistance();
            burst(c, end.add(0, 1, 0), 12);
        } else {
            p.setDeltaMovement(flat.scale(distance / 5.0).add(0, 0.15, 0));
            p.hurtMarked = true;
            Set<LivingEntity> already = new HashSet<>();
            for (int i = 1; i <= 7; i++) {
                Scheduler.schedule(i, () -> {
                    if (!p.isAlive()) return;
                    ring(c, p.position().add(0, p.getBbHeight() * 0.5, 0), 1.2f, 8);
                    for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(2.2))) {
                        if (already.add(t)) hit(c, t, 1f);
                    }
                    p.resetFallDistance();
                });
            }
        }
    }

    static void chain(Cast c, int steps, float range, int i, Set<LivingEntity> done) {
        LivingEntity p = c.caster;
        if (i >= steps || !p.isAlive()) return;
        LivingEntity best = null;
        double bestD = range * range;
        for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(range))) {
            if (done.contains(t)) continue;
            double d = t.distanceToSqr(p);
            if (d < bestD) { bestD = d; best = t; }
        }
        Vec3 from = p.position().add(0, p.getBbHeight() * 0.5, 0);
        if (best != null) {
            Vec3 dir = best.position().subtract(p.position()).multiply(1, 0, 1);
            if (dir.lengthSqr() < 1.0E-4) dir = c.dir;
            dir = dir.normalize();
            Vec3 dest = best.position().add(dir.scale(best.getBbWidth() / 2 + 1.0));
            if (!c.level.noCollision(p, p.getBoundingBox().move(dest.subtract(p.position())))) dest = p.position();
            p.teleportTo(dest.x, dest.y, dest.z);
            p.resetFallDistance();
            done.add(best);
            hit(c, best, 1f);
            line(c, from, dest.add(0, p.getBbHeight() * 0.5, 0), 0.25);
        } else {
            Vec3 flat = new Vec3(c.dir.x, 0, c.dir.z).normalize();
            double ang = (i % 2 == 0 ? 35 : -35) * Math.PI / 180;
            Vec3 zig = new Vec3(flat.x * Math.cos(ang) - flat.z * Math.sin(ang), 0, flat.x * Math.sin(ang) + flat.z * Math.cos(ang));
            Vec3 eye = p.getEyePosition();
            var hitRes = c.level.clip(new ClipContext(eye, eye.add(zig.scale(4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 dest = hitRes.getLocation().subtract(zig.scale(0.6)).subtract(0, p.getEyeHeight(), 0);
            p.teleportTo(dest.x, dest.y, dest.z);
            p.resetFallDistance();
            line(c, from, dest.add(0, p.getBbHeight() * 0.5, 0), 0.25);
        }
        sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.4f);
        Scheduler.schedule(3, () -> chain(c, steps, range, i + 1, done));
    }

    static void spin(Cast c, float radius, int repeats) {
        LivingEntity p = c.caster;
        for (int r = 0; r < repeats; r++) {
            Scheduler.schedule(1 + r * 4, () -> {
                if (!p.isAlive()) return;
                Vec3 center = p.position().add(0, p.getBbHeight() * 0.5, 0);
                ring(c, center, radius, 36);
                ring(c, center.add(0, 0.3, 0), radius * 0.6f, 20);
                for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(radius, 1.5, radius))) {
                    if (t.distanceTo(p) <= radius + t.getBbWidth() / 2) hit(c, t, 1f);
                }
                sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.2f);
            });
        }
    }

    static void multi(Cast c, int hits, float radius) {
        LivingEntity p = c.caster;
        for (int h = 0; h < hits; h++) {
            final int n = h;
            Scheduler.schedule(1 + h * 2, () -> {
                if (!p.isAlive()) return;
                Vec3 center = p.position().add(0, p.getBbHeight() * 0.55 + (n % 2 == 0 ? 0.3 : -0.2), 0);
                float yaw = p instanceof Player ? (float) Math.toDegrees(Math.atan2(-p.getLookAngle().x, p.getLookAngle().z)) : c.yaw();
                arc(c, center, yaw + (n % 2 == 0 ? -10 : 10), radius, 150, n % 2 == 0 ? 0.4f : -0.4f);
                for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(radius + 1))) {
                    Vec3 to = t.position().subtract(p.position());
                    float tyaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                    if (Math.sqrt(to.x * to.x + to.z * to.z) <= radius + t.getBbWidth() / 2 && Mth.degreesDifferenceAbs(yaw, tyaw) <= 85) {
                        hit(c, t, 1f);
                    }
                }
                sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 1.3f + n * 0.03f);
            });
        }
    }

    static void thrust(Cast c, float reach) {
        LivingEntity p = c.caster;
        Vec3 a = p.getEyePosition().subtract(0, 0.2, 0);
        var hitRes = c.level.clip(new ClipContext(a, a.add(c.dir.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 b = hitRes.getLocation();
        line(c, a, b, 0.15);
        line(c, a.add(0, 0.05, 0), b, 0.3);
        for (LivingEntity t : enemies(c, new AABB(a, b).inflate(1.5))) {
            if (distToSegment(t.position().add(0, t.getBbHeight() / 2, 0), a, b) <= 1.0 + t.getBbWidth() / 2) {
                hit(c, t, 1f);
                t.push(c.dir.x * 0.6, 0.1, c.dir.z * 0.6);
                t.hurtMarked = true;
            }
        }
        if (p instanceof Player) {
            p.setDeltaMovement(p.getDeltaMovement().add(c.dir.x * 0.5, 0, c.dir.z * 0.5));
            p.hurtMarked = true;
        }
        burst(c, b, 10);
    }

    static void rising(Cast c, float radius) {
        LivingEntity p = c.caster;
        Vec3 base = p.position();
        float yaw = c.yaw();
        arc(c, base.add(0, 0.2, 0), yaw, radius, 140, 0f);
        for (int i = 1; i < 6; i++) {
            arcLight(c, base.add(0, 0.2 + i * 0.35, 0), yaw, radius * (1 - i * 0.08f), 140, 0f, 10);
        }
        for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(radius + 1, 2, radius + 1))) {
            Vec3 to = t.position().subtract(base);
            float tyaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            if (Math.sqrt(to.x * to.x + to.z * to.z) <= radius + t.getBbWidth() / 2 && Mth.degreesDifferenceAbs(yaw, tyaw) <= 80) {
                hit(c, t, 1f);
                t.setDeltaMovement(t.getDeltaMovement().x, 0.85, t.getDeltaMovement().z);
                t.hurtMarked = true;
            }
        }
        p.setDeltaMovement(p.getDeltaMovement().x, 0.55, p.getDeltaMovement().z);
        p.hurtMarked = true;
    }

    static void slam(Cast c, float radius) {
        LivingEntity p = c.caster;
        Vec3 flat = new Vec3(c.dir.x, 0, c.dir.z).normalize();
        p.setDeltaMovement(flat.x * 0.5, 0.95, flat.z * 0.5);
        p.hurtMarked = true;
        ring(c, p.position().add(0, 0.2, 0), 1.2f, 12);
        Scheduler.schedule(9, () -> {
            if (!p.isAlive()) return;
            p.setDeltaMovement(p.getDeltaMovement().x * 0.3, -1.8, p.getDeltaMovement().z * 0.3);
            p.hurtMarked = true;
            line(c, p.position().add(0, 2, 0), p.position(), 0.2);
        });
        Scheduler.schedule(13, () -> {
            if (!p.isAlive()) return;
            p.resetFallDistance();
            Vec3 at = p.position().add(0, 0.15, 0);
            Fx.send(c.level, Fx.SLAM, c.style, (float) at.x, (float) p.getY(), (float) at.z, radius);
            sound(c, SoundEvents.ANVIL_LAND, 0.6f, 0.6f);
            for (LivingEntity t : enemies(c, new AABB(at, at).inflate(radius, 3, radius))) {
                if (t.distanceToSqr(at) <= (radius + 1) * (radius + 1)) {
                    hit(c, t, 1f);
                    t.setDeltaMovement(t.getDeltaMovement().add(0, 0.4, 0));
                    t.hurtMarked = true;
                }
            }
        });
        Scheduler.schedule(20, p::resetFallDistance);
    }

    static void wave(Cast c, int count, float speed) {
        LivingEntity p = c.caster;
        float spread = count >= 6 ? 9f : 13f;
        float size = count == 1 ? 2.6f : 1.4f;
        for (int i = 0; i < count; i++) {
            float off = (i - (count - 1) / 2f) * spread;
            double rad = Math.toRadians(off);
            Vec3 d = new Vec3(c.dir.x * Math.cos(rad) - c.dir.z * Math.sin(rad), c.dir.y, c.dir.x * Math.sin(rad) + c.dir.z * Math.cos(rad)).normalize();
            SlashProjectile s = new SlashProjectile(c.level, p, c.style, c.damage, size);
            Vec3 eye = p.getEyePosition().subtract(0, 0.3, 0);
            s.setPos(eye.x, eye.y, eye.z);
            s.setDeltaMovement(d.scale(speed));
            s.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            c.level.addFreshEntity(s);
        }
    }

    static void storm(Cast c, float radius, int cuts) {
        LivingEntity p = c.caster;
        for (int i = 0; i < cuts; i++) {
            Scheduler.schedule(1 + i * 2, () -> {
                if (!p.isAlive()) return;
                List<LivingEntity> near = enemies(c, p.getBoundingBox().inflate(radius, 2, radius));
                Vec3 at;
                if (!near.isEmpty()) {
                    LivingEntity t = near.get(c.level.random.nextInt(near.size()));
                    at = t.position().add(0, t.getBbHeight() * 0.5, 0);
                    hit(c, t, 1f);
                } else {
                    double a = c.level.random.nextDouble() * Math.PI * 2;
                    double r = c.level.random.nextDouble() * radius;
                    at = p.position().add(Math.cos(a) * r, 1 + c.level.random.nextDouble(), Math.sin(a) * r);
                }
                cross(c, at, 1.4f);
                sound(c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.4f, 1.5f + c.level.random.nextFloat() * 0.3f);
            });
        }
    }

    static void counter(Cast c, int duration, int charges) {
        if (c.caster instanceof Player player) {
            SlayerData d = ModAttachments.get(player);
            d.counterUntil = c.level.getGameTime() + duration;
            d.counterCharges = Math.max(1, charges);
            d.counterDamage = c.damage;
            d.counterStyle = c.style.ordinal();
            d.markDirty();
        }
        Vec3 at = c.caster.position().add(0, 0.05, 0);
        ring(c, at, 2.5f, 40);
        ring(c, at, 4f, 50);
    }

    /** A counter stance answered an attack. Called from the damage event. */
    public static void counterStrike(Player player, SlayerData d, LivingEntity attacker) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Style style = Style.byId(d.counterStyle);
        Vec3 dir = attacker.position().subtract(player.position()).normalize();
        Cast c = new Cast(level, player, style, style.forms().get(0), d.counterDamage, dir);
        line(c, player.position().add(0, 1, 0), attacker.position().add(0, attacker.getBbHeight() / 2, 0), 0.2);
        arc(c, player.position().add(0, 1, 0), c.yaw(), 2.5f, 160, 0f);
        hit(c, attacker, 1f);
        sound(c, SoundEvents.PLAYER_ATTACK_CRIT, 1f, 1.2f);
    }

    static void aura(Cast c, int kind) {
        LivingEntity p = c.caster;
        Vec3 at = p.position().add(0, 1, 0);
        switch (kind) {
            case 0 -> { // Stone Skin
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
                dress(c, Style.STONE, p.position().add(0, 0.3, 0), 0.6f, 2f);
                ring(c, p.position().add(0, 0.05, 0), 1.2f, 30);
            }
            case 1 -> { // Obscuring Clouds
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0));
                for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(10))) {
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    if (t instanceof Mob m && m.getTarget() == p) m.setTarget(null);
                }
                dress(c, Style.MIST, p.position().add(0, 0.8, 0), 1.5f, 3f);
                c.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 40, 4, 1.2, 4, 0.02);
            }
            case 2 -> { // Spatial Awareness
                for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(48))) {
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                }
                ring(c, p.position().add(0, 0.1, 0), 6f, 60);
            }
            case 4 -> { // Equinoctial Vermilion Eye
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 300, 1));
                Scheduler.schedule(300, () -> {
                    if (!p.isAlive()) return;
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
                });
                dress(c, Style.FLOWER, p.position().add(0, 1.7, 0), 0.8f, 3f);
            }
            case 5 -> { // Fake Rainbow
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 2));
                for (LivingEntity t : enemies(c, p.getBoundingBox().inflate(12))) {
                    if (t instanceof Mob m && m.getTarget() == p) m.setTarget(null);
                }
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5;
                    Vec3 ghost = p.position().add(Math.cos(a) * 1.6, 0, Math.sin(a) * 1.6);
                    line(c, ghost, ghost.add(0, 1.8, 0), 0.15);
                }
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ hits

    public static boolean isEnemy(LivingEntity caster, LivingEntity e) {
        if (e == caster || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (caster instanceof Player) {
            if (e instanceof Player) return false;
            if (e instanceof TamableAnimal t && t.isTame()) return false;
            if (e instanceof AbstractVillager) return false;
            return e instanceof Enemy || e instanceof Demon || (e instanceof Mob m && m.getTarget() == caster);
        }
        if (e instanceof Demon) return false;
        if (e instanceof Player pl) return !pl.isCreative();
        return e instanceof TamableAnimal || e instanceof AbstractVillager || (e instanceof Mob m && m.getTarget() == caster);
    }

    static List<LivingEntity> enemies(Cast c, AABB box) {
        return c.level.getEntitiesOfClass(LivingEntity.class, box, e -> isEnemy(c.caster, e));
    }

    static void hit(Cast c, LivingEntity t, float mult) {
        float dmg = c.damage * mult;
        if (c.style == Style.SUN && t instanceof Demon) dmg *= 1.5f;
        DamageSource src = c.caster instanceof Player
                ? ModDamage.source(c.level, ModDamage.NICHIRIN, c.caster)
                : c.caster.damageSources().mobAttack(c.caster);
        t.invulnerableTime = 0;
        if (!t.hurt(src, dmg)) return;
        if (t instanceof Demon d && c.caster instanceof Player) {
            d.demonState().wound(c.level.getGameTime(), c.style == Style.SUN ? 200 : 60);
        }
        element(c, t);
        burst(c, t.position().add(0, t.getBbHeight() * 0.6, 0), 6);
    }

    static void element(Cast c, LivingEntity t) {
        LivingEntity p = c.caster;
        switch (c.style) {
            case WATER -> c.level.sendParticles(ParticleTypes.SPLASH, t.getX(), t.getY() + 1, t.getZ(), 20, 0.4, 0.4, 0.4, 0.1);
            case FLAME, SUN -> t.igniteForSeconds(4);
            case THUNDER -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4));
            case WIND -> t.knockback(1.1, p.getX() - t.getX(), p.getZ() - t.getZ());
            case STONE -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            case MIST -> t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            case SERPENT -> t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            case INSECT -> {
                t.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            }
            case FLOWER -> t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            case LOVE -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            case SOUND -> {
                c.level.sendParticles(ParticleTypes.EXPLOSION, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                t.knockback(0.6, p.getX() - t.getX(), p.getZ() - t.getZ());
            }
            case BEAST -> t.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
            case MOON -> {
                if (c.level.random.nextFloat() < 0.35f) {
                    Scheduler.schedule(3, () -> {
                        if (!t.isAlive()) return;
                        Vec3 at = t.position().add(0, t.getBbHeight() * 0.5, 0);
                        arc(c, at.subtract(c.dir.scale(1.2)), c.yaw() + 90, 1.4f, 120, 0.5f);
                        t.invulnerableTime = 0;
                        t.hurt(c.caster instanceof Player ? ModDamage.source(c.level, ModDamage.NICHIRIN, c.caster)
                                : c.caster.damageSources().mobAttack(c.caster), c.damage * 0.3f);
                    });
                }
            }
        }
    }

    // ------------------------------------------------------------------ visuals
    // Every visual is an Fx primitive sent to nearby players; FxClient draws it as glowing 3D trails and cube
    // particles dressed in the style's look. Only a few vanilla particles remain as accents.

    static Vec3 yawDir(float yawDeg) {
        double r = Math.toRadians(yawDeg);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** A blade arc. tilt raises one end of the arc. */
    static void arc(Cast c, Vec3 center, float yaw, float radius, float arcDeg, float tilt) {
        Fx.send(c.level, Fx.ARC, c.style, (float) center.x, (float) center.y, (float) center.z, yaw, radius, arcDeg, tilt, 0, 0);
    }

    /** A lighter arc for repeated or layered cuts (no extra style layers). */
    static void arcLight(Cast c, Vec3 center, float yaw, float radius, float arcDeg, float tilt, int life) {
        Fx.send(c.level, Fx.ARC, c.style, (float) center.x, (float) center.y, (float) center.z, yaw, radius, arcDeg, tilt, 1, life);
    }

    /** Shockwave ring. Few points = a light single ring (used every tick while dashing). */
    static void ring(Cast c, Vec3 center, float radius, int points) {
        Fx.send(c.level, Fx.RING, c.style, (float) center.x, (float) center.y, (float) center.z, radius, 0, points <= 12 ? 1 : 0);
    }

    static void line(Cast c, Vec3 a, Vec3 b, double step) {
        Fx.send(c.level, Fx.LINE, c.style, (float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z);
    }

    static void cross(Cast c, Vec3 at, float size) {
        Fx.send(c.level, Fx.CROSS, c.style, (float) at.x, (float) at.y, (float) at.z, size, c.yaw());
    }

    static void burst(Cast c, Vec3 at, int count) {
        Fx.send(c.level, Fx.IMPACT, c.style, (float) at.x, (float) at.y, (float) at.z);
    }

    static void dress(Cast c, Style look, Vec3 at, float radius, float amount) {
        Fx.send(c.level, Fx.DRESS, look, (float) at.x, (float) at.y, (float) at.z, radius, amount);
    }

    static void sound(Cast c, SoundEvent s, float vol, float pitch) {
        LivingEntity p = c.caster;
        c.level.playSound(null, p.getX(), p.getY(), p.getZ(), s, p instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, vol, pitch);
    }

    static SoundEvent styleSound(Style s) {
        return switch (s) {
            case WATER -> SoundEvents.PLAYER_SPLASH;
            case FLAME, SUN -> SoundEvents.FIRECHARGE_USE;
            case THUNDER -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case WIND -> SoundEvents.PHANTOM_FLAP;
            case STONE -> SoundEvents.ANVIL_LAND;
            case MIST -> SoundEvents.FIRE_EXTINGUISH;
            case SERPENT -> SoundEvents.SILVERFISH_AMBIENT;
            case INSECT -> SoundEvents.BEE_STING;
            case FLOWER -> SoundEvents.CHERRY_LEAVES_BREAK;
            case LOVE -> SoundEvents.CAT_PURREOW;
            case SOUND -> SoundEvents.FIREWORK_ROCKET_BLAST;
            case BEAST -> SoundEvents.WOLF_GROWL;
            case MOON -> SoundEvents.ENCHANTMENT_TABLE_USE;
        };
    }

    static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        if (len2 < 1.0E-6) return p.distanceTo(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / len2, 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private FormEngine() {}
}
