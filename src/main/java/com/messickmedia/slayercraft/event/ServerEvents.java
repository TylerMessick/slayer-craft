package com.messickmedia.slayercraft.event;

import com.messickmedia.slayercraft.breath.FormEngine;
import com.messickmedia.slayercraft.breath.Scheduler;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.demon.Demon;
import com.messickmedia.slayercraft.entity.demon.DemonLogic;
import com.messickmedia.slayercraft.entity.demon.IronPugilist;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.net.Net;
import com.messickmedia.slayercraft.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ServerEvents {

    public static void register(IEventBus bus) {
        bus.addListener(ServerEvents::playerTick);
        bus.addListener(ServerEvents::incomingDamage);
        bus.addListener(ServerEvents::death);
        bus.addListener(ServerEvents::serverTick);
        bus.addListener(ServerEvents::stopped);
        bus.addListener(ServerEvents::login);
        bus.addListener(ServerEvents::respawn);
        bus.addListener(ServerEvents::dimension);
        bus.addListener((RegisterCommandsEvent e) -> SlayerCommands.register(e.getDispatcher()));
    }

    public static boolean markActive(Player p, SlayerData d) {
        return d.mark && p.getHealth() < p.getMaxHealth() * 0.5f;
    }

    static void serverTick(ServerTickEvent.Post e) {
        Scheduler.tick();
    }

    static void stopped(ServerStoppedEvent e) {
        Scheduler.clear();
    }

    static void login(PlayerEvent.PlayerLoggedInEvent e) {
        ModAttachments.get(e.getEntity()).markDirty();
    }

    static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        SlayerData d = ModAttachments.get(e.getEntity());
        d.breath = d.maxBreath();
        d.concentrating = false;
        d.markDirty();
    }

    static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        ModAttachments.get(e.getEntity()).markDirty();
    }

    static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        SlayerData d = ModAttachments.get(p);
        long now = p.level().getGameTime();

        // Breath
        float max = d.maxBreath();
        if (d.breath < max) {
            float rate = 0.35f;
            if (d.constant) rate *= 1.75f;
            if (d.concentrating) rate *= 2.5f;
            if (markActive(p, d)) rate *= 1.5f;
            d.breath = Math.min(max, d.breath + rate);
            if (now % 5 == 0) d.markDirty();
        } else if (d.breath > max) {
            d.breath = max;
        }

        // Total Concentration
        if (d.concentrating) {
            d.concentrationTicks++;
            p.causeFoodExhaustion(0.012f);
            if (now % 30 == 0) {
                Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(0.4));
                p.serverLevel().sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y - 0.1, mouth.z, 3, 0.05, 0.02, 0.05, 0.01);
            }
            if (p.getFoodData().getFoodLevel() <= 2) {
                d.concentrating = false;
                d.markDirty();
                p.displayClientMessage(Component.literal("Too hungry to keep Total Concentration").withStyle(ChatFormatting.GRAY), true);
            }
            if (!d.constant && d.rank >= Progression.CONSTANT_RANK && d.concentrationTicks >= Progression.CONSTANT_TICKS) {
                d.constant = true;
                d.markDirty();
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Total Concentration").withStyle(ChatFormatting.AQUA)));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Constant. You breathe this way even in sleep.")));
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
            }
        }

        // Slayer Mark
        if (now % 20 == 0) {
            if (!d.mark && d.rank >= Progression.HASHIRA && p.getHealth() < p.getMaxHealth() * 0.35f && moonNearby(p)) {
                d.mark = true;
                d.markDirty();
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Slayer Mark").withStyle(ChatFormatting.RED)));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("A crimson mark blooms across your face.")));
                p.level().playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.5f);
            }
            if (markActive(p, d)) {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false));
                p.serverLevel().sendParticles(DemonLogic.dust(0xD0202A, 1.0f), p.getX(), p.getEyeY(), p.getZ(), 4, 0.2, 0.15, 0.2, 0);
            }
        }

        if (now % 100 == 0) Missions.tick(p, d);
        if (d.dirty) Net.sync(p, d);
    }

    static boolean moonNearby(ServerPlayer p) {
        return !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32),
                m -> m instanceof Demon d && d.moonIndex() >= 0 && m.isAlive()).isEmpty();
    }

    static void incomingDamage(LivingIncomingDamageEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide) return;
        var src = e.getSource();

        if (target instanceof ServerPlayer p && src.getEntity() instanceof LivingEntity attacker && attacker != p) {
            SlayerData d = ModAttachments.get(p);
            if (d.counterCharges > 0 && p.level().getGameTime() < d.counterUntil) {
                e.setCanceled(true);
                d.counterCharges--;
                d.markDirty();
                FormEngine.counterStrike(p, d, attacker);
                return;
            }
        }

        if (target instanceof IronPugilist pug && src.getDirectEntity() instanceof Player attacker && src.getEntity() == attacker) {
            if (pug.tryDodge(attacker)) {
                e.setCanceled(true);
                return;
            }
        }

        if (target instanceof Demon d && DemonLogic.isSlaying(src)) {
            d.demonState().wound(target.level().getGameTime(), 60);
        }
    }

    static void death(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        DemonLogic.onDeath(e);
        if (e.isCanceled()) return;
        LivingEntity dead = e.getEntity();
        if (!(dead instanceof Demon) && dead instanceof Enemy && e.getSource().getEntity() instanceof ServerPlayer p
                && p.getMainHandItem().getItem() instanceof NichirinBladeItem) {
            Progression.addXp(p, ModAttachments.get(p), 3);
        }
    }

    private ServerEvents() {}
}
