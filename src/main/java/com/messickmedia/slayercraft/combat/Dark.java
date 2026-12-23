package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.Swordsman;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What a breathing does once a demon breathes it. All of them drink: a share of every wound comes back as his own. And each has gone wrong in its own way.
 * Water drags you under. Mist rots what it touches. The fire is black, does not go out, and feeds him. The lightning is black, and hits everyone near. The poison jumps from the dead to the living. The serpent is bone, and holds.
 */
public final class Dark {
    /** How much harder, and how much of it he keeps. */
    public static final float HARDER = 1.2f, DRINK = .10f;

    private static final class Rot { ServerPlayer by; Style style; int left, stacks; float each; }

    private static final Map<LivingEntity, Rot> ROTS = new WeakHashMap<>();
    private static boolean leaping;

    /** After a form of a dark breathing has landed. */
    static void land(ServerPlayer p, LivingEntity t, Form f, float dmg) {
        p.heal(Math.min(3, dmg * DRINK));
        if (leaping || !t.isAlive()) return;
        boolean heavy = t instanceof com.messickmedia.slayercraft.entity.Moon;
        switch (f.style) {
            case WATER -> {
                Vec3 in = p.position().subtract(t.position()).multiply(1, 0, 1);
                if (!heavy && in.length() > 1.6) {
                    in = in.normalize().scale(.42);
                    t.setDeltaMovement(in.x, Math.min(.05, t.getDeltaMovement().y), in.z);
                    t.hurtMarked = true;
                }
                slow(t, 50, 2);
            }
            case MIST -> {
                rot(p, t, f.style, 60, dmg * .06f, 5);
                if (t instanceof Swordsman w) w.blind(30);
                else if (t instanceof ServerPlayer q) q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            }
            case FLAME -> rot(p, t, f.style, 140, dmg * .08f, 3);
            case THUNDER -> {
                leaping = true;
                int n = 0;
                for (LivingEntity o : p.level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5, 2, 5), o -> o != t && com.messickmedia.slayercraft.breath.Forms.enemy(p, o))) {
                    if (n++ >= 3) break;
                    Net.leapFx(p, t, o);
                    Duel.formHit(p, o, f, dmg * .5f, 8, 4);
                }
                leaping = false;
                if (t instanceof Swordsman w) w.stagger(8);
            }
            case INSECT -> rot(p, t, f.style, 160, dmg * .05f, 6);
            case SERPENT -> {
                Rot r = rot(p, t, f.style, 80, dmg * .04f, 4);
                if (r != null && r.stacks >= 3) {
                    r.stacks = 0;
                    slow(t, 34, 9);
                    if (t instanceof Swordsman w) w.stagger(30);
                    Net.holdFx(t, 34);
                }
            }
            default -> { }
        }
    }

    static void slow(LivingEntity t, int ticks, int how) { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, how, false, false)); }

    private static Rot rot(ServerPlayer p, LivingEntity t, Style s, int ticks, float each, int most) {
        Rot r = ROTS.computeIfAbsent(t, k -> new Rot());
        if (r.style != s) r.stacks = 0;
        r.by = p;
        r.style = s;
        r.left = Math.max(r.left, ticks);
        r.stacks = Math.min(most, r.stacks + 1);
        r.each = Math.max(r.each, each);
        return r;
    }

    static void tick(int tick) {
        if (tick % 10 != 0 || ROTS.isEmpty()) return;
        for (var e : new java.util.ArrayList<>(ROTS.entrySet())) {
            LivingEntity t = e.getKey();
            Rot r = e.getValue();
            if (t == null) continue;
            if (!t.isAlive()) {
                // it does not die with him: whoever is standing there has it now
                if (r.style == Style.INSECT && !r.by.hasDisconnected() && r.by.level() == t.level()) for (LivingEntity o : t.level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5, 2, 5), o -> o != t && com.messickmedia.slayercraft.breath.Forms.enemy(r.by, o))) {
                    Rot n = rot(r.by, o, r.style, 120, r.each, 6);
                    n.stacks = Math.max(n.stacks, r.stacks);
                    Net.rotFx(o, r.style.ordinal(), true);
                }
                ROTS.remove(t);
                continue;
            }
            if ((r.left -= 10) <= 0 || r.by.hasDisconnected()) {
                ROTS.remove(t);
                continue;
            }
            float d = r.each * (r.style == Style.SERPENT ? 1 : r.stacks);
            if (t instanceof StrayDemon s) { if (!s.broken() && !s.severed()) s.setHealth(Math.max(1, s.getHealth() - d)); }
            else {
                int was = t.invulnerableTime;
                t.invulnerableTime = 0;
                t.hurt(Reg.damage(t.level(), Reg.ROT, r.by), d);
                t.invulnerableTime = was;
            }
            if (r.style == Style.FLAME) r.by.heal(.5f);
            Net.rotFx(t, r.style.ordinal(), false);
        }
    }

    static void clear() { ROTS.clear(); }

    /** For the test client. */
    public static int stacks(LivingEntity t) { return ROTS.get(t) instanceof Rot r ? r.stacks : 0; }

    private Dark() {}
}
