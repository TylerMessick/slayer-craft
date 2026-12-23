package com.messickmedia.slayercraft.breath;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Server side of the breathing forms: rules for casting, and which ticks cut what. Bodies move on the owner's client (FormMotion). */
public final class Forms {

    /** Why a cast was refused; sent back so the HUD can show it. */
    public static final int OK = 0, NO_BLADE = 1, UNKNOWN = 2, NO_BREATH = 3, BUSY = 4;

    public static int cast(ServerPlayer p, Form f) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (!f.style.art() && !NichirinKatana.holding(p)) return NO_BLADE;
        if (!d.knows(f) || !d.usable(f.style)) return UNKNOWN;
        if (d.nature == SlayerData.UNCHOSEN) return BUSY;
        if (f.style != d.style) return BUSY;                 // sent just before he changed breathing: it must not change him back
        if (now < d.asleep) return BUSY;
        if (d.drill != com.messickmedia.slayercraft.data.Drill.NONE) return BUSY;
        int step = f == Form.THUNDERCLAP && now <= d.chainUntil && d.chain < d.chainMost() ? d.chain : 0;
        if (now < d.busyUntil || !p.isAlive() || p.isSpectator() || p.isPassenger() || p.isSleeping()) return BUSY;
        if (d.breath < f.cost(step) && !p.getAbilities().instabuild) return NO_BREATH;
        if (!p.getAbilities().instabuild) d.breath -= f.cost(step);
        d.choose(f);
        d.busyUntil = now + f.lock(step) - 4;          // the tail of a form flows into the next one
        d.doing = f;
        d.lastCombat = now;
        d.dirty = true;
        d.chain = f == Form.THUNDERCLAP ? step + 1 : 0;
        d.chainUntil = d.busyUntil + 12;
        if (step > 0) d.practice(Form.Task.CHAIN, 1);
        perform(p, f, step);
        return OK;
    }

    /** Plays a form on any swordsman. Only players cut; the teacher's demonstration is for show. */
    public static void perform(LivingEntity e, Form f) { perform(e, f, 0); }

    public static void perform(LivingEntity e, Form f, int step) {
        SlayerClips.play(e, f.clip(step));
        Net.form(e, f, step);
        if (step == 0) sound(e, Reg.BREATH, 0.55f, 1f);
        float base = (float) e.getAttributeValue(Attributes.ATTACK_DAMAGE) * NichirinKatana.spec(e.getMainHandItem()).bonus();
        if (f.style.art()) {
            if (e instanceof ServerPlayer p) DemonArts.perform(p, f, base);
            return;
        }
        if (f.style == Style.MIST) {
            MistForms.perform(e, f, base);
            return;
        }
        if (f.style == Style.FLAME) {
            FlameForms.perform(e, f, base);
            return;
        }
        if (f.style == Style.THUNDER) {
            ThunderForms.perform(e, f, base, step);
            return;
        }
        if (f.style == Style.INSECT) {
            InsectForms.perform(e, f, base);
            return;
        }
        if (f.style == Style.SERPENT) {
            SerpentForms.perform(e, f, base);
            return;
        }
        switch (f) {
            case SURFACE_SLASH -> {
                at(e, 4, () -> sound(e, Reg.WATER_SLASH, 1f, 1f));
                for (int t = 6; t <= 8; t++) at(e, t, () -> arc(e, f, 4.2, 95, 1.6f * base, 24, 6));
            }
            case WATER_WHEEL -> {
                at(e, 4, () -> sound(e, Reg.WATER_WHEEL, 1f, 1f));
                for (int t : new int[]{8, 12, 15}) at(e, t, () -> ball(e, f, 3.0, base * (e.fallDistance > 2 ? 1.25f : 1f), 13));
            }
            case FLOWING_DANCE -> {
                at(e, 3, () -> sound(e, Reg.WATER_FLOW, 1f, 1f));
                for (int t : new int[]{6, 12, 25}) at(e, t, () -> arc(e, f, 3.7, 80, 0.75f * base, 9, 1));
                at(e, 18, () -> ball(e, f, 3.8, 0.9f * base, 11));
                at(e, 32, () -> arc(e, f, 4.2, 45, 1.3f * base, 16, 1));
            }
            case STRIKING_TIDE -> {
                at(e, 4, () -> sound(e, Reg.WATER_TIDE, 0.8f, 1.15f));
                at(e, 11, () -> sound(e, Reg.WATER_TIDE, 0.8f, 1.05f));
                at(e, 18, () -> sound(e, Reg.WATER_TIDE, 1.2f, 0.8f));
                at(e, 6, () -> arc(e, f, 4.4, 60, 0.9f * base, 18, 1));
                at(e, 13, () -> arc(e, f, 4.4, 60, 0.9f * base, 18, 1));
                at(e, 21, () -> lane(e, f, 6.5, 1.9, 1.7f * base, 30, 1, 0.8));
            }
            case BLESSED_RAIN -> {
                at(e, 8, () -> sound(e, Reg.WATER_RAIN, 1f, 1f));
                for (int t = 15; t <= 17; t++) at(e, t, () -> arc(e, f, 3.9, 75, 1.3f * base, 14, 6));
            }
            default -> { }
        }
    }

    static void at(LivingEntity e, int tick, Runnable r) {
        Timeline.in(tick, () -> {
            if (e.isAlive() && !e.isRemoved()) r.run();
        });
    }

    public static void sound(Entity e, Supplier<SoundEvent> s, float vol, float pitch) {
        e.level().playSound(null, e.getX(), e.getY() + 1, e.getZ(), s.get(), e instanceof StrayDemon ? SoundSource.HOSTILE : SoundSource.PLAYERS, vol,
                pitch * (0.96f + e.getRandom().nextFloat() * 0.08f));
    }

    // ---------------------------------------------------------------- shapes

    /** A fan in front, half-angle in degrees. once: ticks during which the same enemy is not cut again. */
    static void arc(LivingEntity e, Form f, double reach, double half, float dmg, float posture, int once) {
        float yaw = e.getYRot();
        for (LivingEntity t : near(e, reach + 1)) {
            Vec3 to = t.position().subtract(e.position());
            double d = Math.sqrt(to.x * to.x + to.z * to.z) - t.getBbWidth() / 2;
            float a = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
            if (d <= reach && Math.abs(to.y) < 2.6 && (d < 1 || Mth.degreesDifferenceAbs(yaw, a) <= half)) cut(e, t, f, dmg, posture, once);
        }
    }

    static void ball(LivingEntity e, Form f, double r, float dmg, float posture) { ball(e, f, r, dmg, posture, 1); }

    static void ball(LivingEntity e, Form f, double r, float dmg, float posture, int once) {
        Vec3 c = e.position().add(0, 1, 0);
        for (LivingEntity t : near(e, r + 1)) if (t.getBoundingBox().getCenter().distanceTo(c) - t.getBbWidth() / 2 <= r) cut(e, t, f, dmg, posture, once);
    }

    /** A straight path ahead; carry: how hard it carries enemies along. */
    static void lane(LivingEntity e, Form f, double len, double half, float dmg, float posture, int once, double carry) {
        Vec3 fwd = Vec3.directionFromRotation(0, e.getYRot());
        for (LivingEntity t : near(e, len + 1)) {
            Vec3 to = t.position().subtract(e.position());
            double along = to.x * fwd.x + to.z * fwd.z, side = Math.abs(to.x * fwd.z - to.z * fwd.x);
            if (along > -1 && along <= len && side <= half + t.getBbWidth() / 2 && Math.abs(to.y) < 3) {
                cut(e, t, f, dmg, posture, once);
                if (carry <= 0) continue;
                if (t.isAlive() && !(t instanceof StrayDemon s && s.broken())) t.push(fwd.x * carry, 0.22, fwd.z * carry);
                t.hurtMarked = true;
            }
        }
    }

    static Iterable<LivingEntity> near(LivingEntity e, double r) {
        return e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(r, 2.5, r), t -> enemy(e, t));
    }

    /** The same round a place. */
    static java.util.List<LivingEntity> near(LivingEntity e, Vec3 at, double r) {
        return e.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 3, r), t -> enemy(e, t) && t.position().subtract(at).horizontalDistance() - t.getBbWidth() / 2 <= r);
    }

    /** Forms never cut villagers, pets or passive animals, and only cut players when PvP is on. */
    public static boolean enemy(LivingEntity by, LivingEntity t) {
        if (t == by || !t.isAlive() || t.isSpectator() || t.isInvulnerable() || t.isAlliedTo(by)) return false;
        if (t instanceof AbstractVillager || t instanceof BreathTeacher || t instanceof TamableAnimal a && a.isTame()) return false;
        // the corps: nobody's enemy but a demon's, and every demon's
        if (by instanceof com.messickmedia.slayercraft.entity.Swordsman) return com.messickmedia.slayercraft.combat.Kin.demon(t) && !(t instanceof StrayDemon d && d.under()) && !(t instanceof Player q && q.getAbilities().invulnerable);
        if (t instanceof com.messickmedia.slayercraft.entity.Swordsman) return by instanceof Player && com.messickmedia.slayercraft.combat.Kin.demon(by);
        if (t instanceof Animal || t instanceof StrayDemon d && d.under()) return false;
        // nobody's form cuts a friend, outside a duel
        if (t instanceof Player q) return by instanceof Player p && !q.getAbilities().invulnerable && com.messickmedia.slayercraft.combat.Duels.may(p, q);
        return true;
    }

    static void cut(LivingEntity e, LivingEntity t, Form f, float dmg, float posture, int once) {
        if (e instanceof com.messickmedia.slayercraft.entity.Swordsman w && w.hasLineOfSight(t)) w.formHit(t, f, dmg, posture, once);
        if (!(e instanceof ServerPlayer p)) return;
        if (!p.hasLineOfSight(t)) return;
        Duel.formHit(p, t, f, dmg, posture, once);
    }

    /** Roots and shadows go round corners. */
    static void cutThrough(ServerPlayer p, LivingEntity t, Form f, float dmg, float posture, int once) { Duel.formHit(p, t, f, dmg, posture, once); }

    private Forms() {}
}
