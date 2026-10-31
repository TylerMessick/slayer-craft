package com.messickmedia.slayercraft.entity.demon;

import com.messickmedia.slayercraft.data.Moons;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.event.Missions;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.messickmedia.slayercraft.registry.ModDamage;
import com.messickmedia.slayercraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class DemonLogic {

    public static boolean isSlaying(DamageSource src) {
        if (src.is(ModDamage.NICHIRIN) || src.is(ModDamage.SUNLIGHT) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return src.getEntity() instanceof Player p && src.getDirectEntity() == p
                && p.getMainHandItem().getItem() instanceof NichirinBladeItem;
    }

    public static boolean inSunlight(Mob m) {
        ServerLevel level = (ServerLevel) m.level();
        if (!level.isDay() || level.dimensionType().hasFixedTime()) return false;
        if (m.isInWaterRainOrBubble()) return false;
        return level.canSeeSky(BlockPos.containing(m.getX(), m.getEyeY(), m.getZ()));
    }

    /** Called from each demon's customServerAiStep. */
    public static void tick(Mob m) {
        if (!(m.level() instanceof ServerLevel level) || !m.isAlive()) return;
        Demon d = (Demon) m;
        DemonState s = d.demonState();
        long now = level.getGameTime();
        if (!s.initialized) {
            s.initialized = true;
            d.onFirstTick(level);
        }

        if (now % 10 == 0 && inSunlight(m) && !d.onSunlight(level)) {
            int moon = d.moonIndex();
            float amount = moon < 6 ? 8f : m.getMaxHealth() * 0.03f;
            m.hurt(ModDamage.sunlight(level), amount);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
            level.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
        }

        if (now % 20 == 0 && m.getHealth() < m.getMaxHealth() && now > s.woundUntil) {
            int moon = d.moonIndex();
            float regen = moon < 0 ? 1f : moon < 6 ? 2f + moon * 0.4f : m.getMaxHealth() * (moon == Moons.ENDER ? 0.008f : 0.015f);
            m.heal(regen);
            if (m.getHealth() < m.getMaxHealth() * 0.9f) {
                level.sendParticles(dust(0x8A0F1F, 1.2f), m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 4, 0.3, 0.4, 0.3, 0);
            }
        }

        if (d.moonIndex() >= 0) bossBar(m, d, s, level, now);

        LivingEntity target = m.getTarget();
        if (target != null && target.isAlive() && s.downedUntil <= now) {
            d.bloodDemonArt(level, target, now);
        }
    }

    private static void bossBar(Mob m, Demon d, DemonState s, ServerLevel level, long now) {
        if (s.bar == null) {
            int i = d.moonIndex();
            String title = m.hasCustomName() ? m.getCustomName().getString() : s.echo ? "Echo of " + Moons.full(i) : Moons.full(i);
            BossEvent.BossBarColor color = i == Moons.ENDER ? BossEvent.BossBarColor.PURPLE
                    : Moons.isUpper(i) ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PINK;
            s.bar = new ServerBossEvent(Component.literal(title), color,
                    i == Moons.ENDER ? BossEvent.BossBarOverlay.NOTCHED_20 : BossEvent.BossBarOverlay.PROGRESS);
            s.bar.setDarkenScreen(i == Moons.ENDER);
        }
        s.bar.setProgress(Math.max(0f, Math.min(1f, m.getHealth() / m.getMaxHealth())));
        if (now % 10 == 0) {
            List<ServerPlayer> keep = new ArrayList<>();
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(m) < 48 * 48) keep.add(p);
            }
            for (ServerPlayer p : new ArrayList<>(s.bar.getPlayers())) {
                if (!keep.contains(p)) s.bar.removePlayer(p);
            }
            for (ServerPlayer p : keep) s.bar.addPlayer(p);
        }
    }

    public static void removed(Mob m) {
        DemonState s = ((Demon) m).demonState();
        if (s.bar != null) s.bar.removeAllPlayers();
    }

    /** Death gate + rewards. Wired to LivingDeathEvent. */
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob m) || !(m instanceof Demon d) || !(m.level() instanceof ServerLevel level)) return;
        DemonState s = d.demonState();
        DamageSource src = e.getSource();
        if (!d.allowDeath(src)) {
            e.setCanceled(true);
            if (m.getHealth() <= 0) m.setHealth(Math.max(1f, m.getMaxHealth() * 0.05f));
            if (!s.warned && src.getEntity() instanceof Player p) {
                s.warned = true;
                p.displayClientMessage(Component.literal("It regenerates. Only a Nichirin blade or sunlight can kill a demon.")
                        .withStyle(ChatFormatting.DARK_RED), true);
            }
            return;
        }
        if (s.bar != null) s.bar.removeAllPlayers();
        if (s.echo) return;

        int moon = d.moonIndex();
        ServerPlayer killer = src.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (killer == null) {
            Player near = level.getNearestPlayer(m, 32);
            if (near instanceof ServerPlayer sp) killer = sp;
        }

        if (moon < 0) {
            if (killer != null) {
                SlayerData data = ModAttachments.get(killer);
                data.demonKills++;
                Progression.addXp(killer, data, 30);
            }
            return;
        }

        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(m) < 128 * 128) {
                p.sendSystemMessage(Component.literal(Moons.full(moon) + " has been slain!")
                        .withStyle(Moons.isUpper(moon) || moon == Moons.ENDER ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
            }
        }
        for (ServerPlayer p : level.players()) {
            if (p == killer || p.distanceToSqr(m) < 48 * 48) {
                SlayerData data = ModAttachments.get(p);
                data.defeated |= 1 << moon;
                data.demonKills++;
                Progression.addXp(p, data, p == killer ? Moons.XP[moon] : Moons.XP[moon] / 2);
                Missions.onMoonSlain(p, data, m);
            }
        }
        if (moon < 6) m.spawnAtLocation(new ItemStack(ModItems.LOWER_MOON_EYE.get()));
        else if (moon < 12) m.spawnAtLocation(new ItemStack(ModItems.UPPER_MOON_EYE.get()));
        if (moon == 11) m.spawnAtLocation(new ItemStack(ModItems.MOON_FRAGMENT.get()));
        if (moon == Moons.ENDER) m.spawnAtLocation(new ItemStack(ModItems.PROGENITOR_HEART.get()));
    }

    // ------------------------------------------------------------------ helpers for Blood Demon Arts

    public static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    public static void line(ServerLevel level, Vec3 a, Vec3 b, int rgb) {
        double len = a.distanceTo(b);
        int n = Math.max(2, (int) (len * 4));
        DustParticleOptions dust = dust(rgb, 1.5f);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, (double) i / n);
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    public static void ring(ServerLevel level, Vec3 c, double r, int rgb) {
        DustParticleOptions dust = dust(rgb, 1.6f);
        int n = (int) Math.max(16, r * 10);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(dust, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static Vec3 chest(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.6, 0);
    }

    /** Damage from a demon's Blood Demon Art. */
    public static boolean strike(Mob demon, LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        return target.hurt(demon.damageSources().mobAttack(demon), amount);
    }

    public static List<LivingEntity> foes(Mob demon, double radius) {
        return demon.level().getEntitiesOfClass(LivingEntity.class, demon.getBoundingBox().inflate(radius),
                e -> com.messickmedia.slayercraft.breath.FormEngine.isEnemy(demon, e) || e == demon.getTarget());
    }

    private DemonLogic() {}
}
