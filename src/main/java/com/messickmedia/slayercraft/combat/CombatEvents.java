package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.Ef;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Damage rules for demons, and the slayer's body: breath, slow hunger, fast healing. */
public final class CombatEvents {
    /** Share of normal hunger a slayer loses. */
    public static final float HUNGER = 0.4f;

    public static void init(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, CombatEvents::incoming);
        bus.addListener(EventPriority.LOWEST, CombatEvents::damage);
        bus.addListener(CombatEvents::playerTick);
        // Flame gives no ground
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.level().getGameTime() < Reg.data(p).busyUntil && firm(Reg.data(p))) e.setCanceled(true);
        });
        bus.addListener((ServerTickEvent.Post e) -> {
            Timeline.tick();
            Duels.tick(e.getServer());
            Dark.tick(e.getServer().getTickCount());
            MistField.tick(e.getServer().getTickCount());
        });
        bus.addListener((ServerStoppedEvent e) -> {
            Timeline.clear();
            Duels.clear();
            Dark.clear();
            MistField.clear();
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { Duels.left(p); Training.stop(p, false); } });
        // not even a push, outside a duel
        bus.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof ServerPlayer q && Duels.forbidden(q, p)) e.setCanceled(true); });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> refresh(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> refresh(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            SlayerData d = Reg.data(e.getEntity());
            d.breath = d.maxBreath();
            d.busyUntil = d.clashUntil = 0;
            refresh(e.getEntity());
            if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered()) {
                d.flow = 0;
                Ranks.body(p, d);
                p.setHealth(p.getMaxHealth());
            }
        });
        // a slayer works at night: he may sleep through the day, and wakes as it gets dark
        bus.addListener((net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent e) -> {
            if (e.getProblem() == net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_POSSIBLE_NOW && Reg.data(e.getEntity()).slayer()) e.setProblem(null);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent e) -> {
            if (e.getProblem() == net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_POSSIBLE_NOW && e.getEntity() instanceof ServerPlayer p && Reg.data(p).slayer()) e.setContinueSleeping(true);
        });
        bus.addListener((net.neoforged.neoforge.event.level.SleepFinishedTimeEvent e) -> {
            if (!(e.getLevel() instanceof net.minecraft.server.level.ServerLevel l) || !l.isDay()) return;
            long now = l.getDayTime(), dusk = now - now % 24000 + 13000;
            e.setTimeAddition(dusk > now ? dusk : dusk + 24000);
        });
        bus.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof ServerPlayer seen && e.getEntity() instanceof ServerPlayer by) Net.worn(seen, by);
        });
    }

    private static void refresh(net.minecraft.world.entity.player.Player p) {
        SlayerData d = Reg.data(p);
        d.dirty = true;
        d.skillsGiven = false;
        d.wornHash = Integer.MIN_VALUE;
    }

    private static boolean firm(SlayerData d) { return d.doing != null && d.doing.style == Style.FLAME; }

    private static boolean blade(DamageSource s) {
        // a demon's claws reach a neck as well as a blade does
        if (s.getEntity() instanceof ServerPlayer p && s.getDirectEntity() == p && Reg.data(p).demon()) return true;
        return s.is(Reg.NICHIRIN) || s.getEntity() instanceof ServerPlayer p && s.getDirectEntity() == p && NichirinKatana.holding(p);
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        if (e.getEntity().level().isClientSide) return;
        DamageSource src = e.getSource();
        if (e.getEntity() instanceof ServerPlayer p) {
            SlayerData d = Reg.data(p);
            long now = p.level().getGameTime();
            if (src.getEntity() instanceof ServerPlayer by && by != p) {
                if (Duels.forbidden(p, by)) {
                    e.setCanceled(true);
                    return;
                }
                if (Duels.in(p)) {
                    e.setAmount(Duels.soften(e.getAmount(), src.is(Reg.NICHIRIN)));
                    d.lastCombat = Reg.data(by).lastCombat = now;
                }
            }
            if (com.messickmedia.slayercraft.breath.FlameForms.swallow(p, src.getEntity())) {
                e.setCanceled(true);
                return;
            }
            if (src.getEntity() instanceof StrayDemon) d.lastCombat = now;
            if (d.asleep > now && !d.drowning && e.getAmount() > 0) com.messickmedia.slayercraft.entity.Arts.wake(p, d, now);
            // committed to a form: blows are half as heavy, and lighter still on someone who does not step back
            if (now < d.busyUntil && src.getEntity() instanceof StrayDemon) e.setAmount(e.getAmount() * (firm(d) ? 0.35f : 0.5f));
            return;
        }
        // a demon's hands are weapons too; against the corps his standing counts whatever he hits with
        if (e.getEntity() instanceof com.messickmedia.slayercraft.entity.Swordsman w && src.getEntity() instanceof ServerPlayer p && !src.is(Reg.ROT)) {
            SlayerData d = Reg.data(p);
            d.lastCombat = p.level().getGameTime();
            float answer = src.is(Reg.NICHIRIN) ? 1 : com.messickmedia.slayercraft.anim.SlayerRoll.answer(p);
            e.setAmount(Math.max(e.getAmount(), src.is(Reg.NICHIRIN) ? 0 : 5) * d.edge() * answer);
            if (!src.is(Reg.NICHIRIN)) {
                w.shaken(9 * answer);
                d.breath = Math.min(d.maxBreath(), d.breath + 4);
                d.dirty = true;
                p.heal(.5f);
            }
            return;
        }
        if (!(e.getEntity() instanceof StrayDemon demon) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(Reg.SUNLIGHT)) return;
        if (demon.severed()) return;
        if (!(src.getEntity() instanceof ServerPlayer p)) return;
        if (!blade(src)) return;
        e.setAmount(e.getAmount() * NichirinKatana.spec(p.getMainHandItem()).bonus() * Reg.data(p).edge());
        Reg.data(p).lastCombat = p.level().getGameTime();
        if (src.is(Reg.NICHIRIN)) return;                       // forms were judged before they got here
        boolean below = Reg.data(p).outclasses() && demon.kind().moon() == 0;       // it never stood a chance
        if (below || demon.broken()) {
            e.setCanceled(true);
            Duel.neckCut(p, demon, false);
        } else if (demon.striking() && facing(p, demon)) {
            e.setCanceled(true);
            Duel.clash(p, demon);
        } else {
            float answer = com.messickmedia.slayercraft.anim.SlayerRoll.answer(p);
            if (answer > 1) e.setAmount(e.getAmount() * answer);
            boolean unseen = Duel.ambush(p, demon);
            if (unseen) e.setAmount(e.getAmount() * Duel.AMBUSH);
            demon.addPosture(p, (unseen ? 14 : 9) * answer);
            SlayerData d = Reg.data(p);
            d.breath = Math.min(d.maxBreath(), d.breath + 4);
            d.dirty = true;
        }
    }

    private static boolean facing(ServerPlayer p, StrayDemon d) {
        var to = d.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot());
        var its = net.minecraft.world.phys.Vec3.directionFromRotation(0, d.getYRot());
        return look.dot(to) > 0.25 && its.dot(to) < -0.25;
    }

    /** Wounds alone never kill a demon: at the last heart its stance breaks instead. */
    private static void damage(LivingDamageEvent.Pre e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            e.setNewDamage(Duels.hit(p, e.getSource(), e.getNewDamage()));
            return;
        }
        if (!(e.getEntity() instanceof StrayDemon demon) || demon.level().isClientSide || demon.severed()) return;
        DamageSource src = e.getSource();
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(Reg.SUNLIGHT)) return;
        float floor = demon.getHealth() - 1f;
        if (e.getNewDamage() < floor) return;
        e.setNewDamage(Math.max(0, floor));
        if (demon.broken()) return;
        boolean blade = blade(src);
        demon.breakStance(src.getEntity() instanceof ServerPlayer p ? p : null, blade ? StrayDemon.BROKEN : 160);
        if (!blade && src.getEntity() instanceof ServerPlayer p) {
            p.displayClientMessage(Component.translatable("message.slayercraft.regenerates").withStyle(ChatFormatting.RED), true);
        }
    }

    private static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        Training.tick(p, d, now);
        com.messickmedia.slayercraft.entity.Arts.sleeping(p, d, now);
        Ranks.breathe(p, d, now);
        Kin.tick(p, d, now);
        d.markAwake = d.marked() && now - d.lastCombat < 200;
        if (d.slayer()) body(p, d, now);
        if (now % 20 == 0) {
            if (d.slayer()) Ranks.check(p, 60);
            Ranks.body(p, d);
        }
        if (!d.skillsGiven && p.tickCount > 20) {
            d.skillsGiven = true;
            if (d.slayer()) Ef.grantSkills(p);
        }
        if (now % 4 == 0) {
            Net.wornIfChanged(p, d);
            stride(p, d);
            // every slayer runs faster than other people, once he is into his stride
            d.running = d.slayer() && p.isSprinting() && !p.isPassenger() && !p.isInWater() ? d.running + 4 : 0;
            var speed = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            set(speed, RUN, d.running > 4, RUN_SPEED / 2, true);
            set(speed, MARKED, d.markAwake, .12, true);
            set(speed, FULL_RUN, d.running > 20, RUN_SPEED / 2, true);
        }
        if (d.dirty) Net.sync(p, d);
    }

    /** How much faster a slayer sprints, in two steps. */
    public static final double RUN_SPEED = 0.25;
    private static final net.minecraft.resources.ResourceLocation RUN = com.messickmedia.slayercraft.SlayerCraft.id("run"), FULL_RUN = com.messickmedia.slayercraft.SlayerCraft.id("full_run"), MARKED = com.messickmedia.slayercraft.SlayerCraft.id("mark");
    private static final net.minecraft.resources.ResourceLocation STRIDE = com.messickmedia.slayercraft.SlayerCraft.id("mist_stride"), QUICK = com.messickmedia.slayercraft.SlayerCraft.id("thunder_stride"), OVER = com.messickmedia.slayercraft.SlayerCraft.id("thunder_step");

    /** A Mist slayer moves faster inside mist, a Thunder slayer whenever his blade is out. */
    private static void stride(ServerPlayer p, SlayerData d) {
        var speed = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        set(speed, STRIDE, d.style == Style.MIST && d.forms() > 0 && MistField.covers(p), 0.18, true);
        // Thunder is quick on its feet with a blade in hand, and no kerb stops it
        boolean quick = d.style == Style.THUNDER && d.forms() > 0 && NichirinKatana.holding(p);
        set(speed, QUICK, quick, 0.12, true);
        set(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT), OVER, quick, 0.5, false);
    }

    private static void set(net.minecraft.world.entity.ai.attributes.AttributeInstance a, net.minecraft.resources.ResourceLocation id, boolean on, double v, boolean share) {
        if (on == a.hasModifier(id)) return;
        if (on) a.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, v, share ? net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        else a.removeModifier(id);
    }

    /** Hunger drains at 40%; health returns quickly once the slayer is out of reach. */
    private static void body(ServerPlayer p, SlayerData d, long now) {
        FoodData food = p.getFoodData();
        float ex = food.getExhaustionLevel();
        if (ex > d.lastExhaustion) {
            ex = d.lastExhaustion + (ex - d.lastExhaustion) * HUNGER;
            food.setExhaustion(ex);
        }
        d.lastExhaustion = ex;
        if (p.hurtTime == p.hurtDuration && p.hurtTime > 0) d.lastHurt = now;
        if (Duels.in(p) || p.getHealth() >= p.getMaxHealth() || food.getFoodLevel() <= 0 || !p.isAlive()) return;
        long since = now - d.lastHurt;
        if (since > 60 ? now % 10 == 0 : now % 50 == 0) p.heal(1);
    }

    private CombatEvents() {}
}
