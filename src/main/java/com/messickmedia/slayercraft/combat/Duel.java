package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.MistField;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Steel against claw: clashes, parries, broken stances and the neck cut. Server side. */
public final class Duel {
    /** The follow-up window shrinks as a chain goes on. LAG is grace for the round trip. */
    private static final int[] WINDOW = {0, 8, 6, 5, 4, 4};
    private static final int LAG = 3, MAX_CHAIN = 5;
    /** For each enemy, when each swordsman last cut it. Kept apart, so two slayers never block each other's cuts. */
    private static final Map<LivingEntity, it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap> LAST_CUT = new WeakHashMap<>();

    /** One beat of a breathing form lands. */
    public static void formHit(ServerPlayer p, LivingEntity t, Form f, float dmg, float posture, int once) {
        long now = p.level().getGameTime();
        var last = LAST_CUT.computeIfAbsent(t, k -> new it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap());
        if (last.containsKey(p.getId()) && now - last.get(p.getId()) < once) return;
        last.put(p.getId(), now);
        SlayerData d = Reg.data(p);
        d.lastCombat = now;
        Net.hitFx(p, t, f);
        boolean dark = d.dark() && !f.style.art();
        if (dark) dmg *= Dark.HARDER;
        if (t instanceof StrayDemon demon) {
            d.practice(Form.Task.FORM_HITS, 1);
            boolean sting = f.style == com.messickmedia.slayercraft.breath.Style.INSECT;
            if (sting) demon.envenom(p, com.messickmedia.slayercraft.breath.InsectForms.doses(f, posture));
            if (d.outclasses() && demon.kind().moon() == 0) {
                if (sting) wilt(p, demon);
                else neckCut(p, demon, f == Form.BLESSED_RAIN);
                return;
            }
            if (demon.broken()) {
                // a point cannot take a head; into a demon that can no longer stand it only has to put in enough
                if (!sting) neckCut(p, demon, f == Form.BLESSED_RAIN);
                else if (demon.venom() >= StrayDemon.DEADLY) wilt(p, demon);
                return;
            }
            // a form always beats a bare claw: the demon's attack is cut short
            if (demon.striking()) {
                demon.interrupt();
                posture += 10;
            }
            float answer = com.messickmedia.slayercraft.anim.SlayerRoll.answer(p);
            dmg *= answer;
            posture *= answer;
            if (ambush(p, demon)) {
                dmg *= AMBUSH;
                posture *= AMBUSH;
            }
            if (f.style == com.messickmedia.slayercraft.breath.Style.FLAME) demon.ignite(p, com.messickmedia.slayercraft.breath.FlameForms.burns(f));
            demon.wound(p, dmg, posture);
            if (f.style == com.messickmedia.slayercraft.breath.Style.SERPENT) demon.coil(p, com.messickmedia.slayercraft.breath.SerpentForms.coils(f, posture));
            if (f.style == com.messickmedia.slayercraft.breath.Style.THUNDER) com.messickmedia.slayercraft.breath.ThunderForms.leap(p, demon, dmg, posture);
            if (dark) Dark.land(p, demon, f, dmg);
            return;
        }
        if (t instanceof ServerPlayer q) {
            Duels.formLands(p, q, f, dmg);
            if (dark && !Duels.in(q)) Dark.land(p, q, f, dmg);
            return;
        }
        t.invulnerableTime = 0;
        t.hurt(Reg.damage(p.level(), Reg.NICHIRIN, p), dmg);
        if (t instanceof com.messickmedia.slayercraft.entity.Swordsman w && w.isAlive()) w.shaken(posture);
        if (dark) Dark.land(p, t, f, dmg);
        if (f.style == com.messickmedia.slayercraft.breath.Style.FLAME && !dark) t.igniteForTicks(80);
    }

    /** How much harder a cut lands on a demon that cannot see where it came from. */
    public static final float AMBUSH = 1.5f;

    /** True if this demon has lost sight of the player in the mist. Counts, and shows it. */
    public static boolean ambush(ServerPlayer p, StrayDemon demon) {
        if (demon.getTarget() == p || !MistField.hidden(p)) return false;
        Reg.data(p).practice(Form.Task.AMBUSH, 1);
        Net.ambushFx(demon);
        return true;
    }

    /** An ordinary cut met the demon's own strike. */
    public static void clash(ServerPlayer p, StrayDemon demon) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        d.clashChain = now <= d.clashUntil + 10 && d.clashFoe == demon.getId() ? Math.min(MAX_CHAIN, d.clashChain + 1) : 1;
        d.clashFoe = demon.getId();
        d.lastCombat = now;
        int window = WINDOW[d.clashChain];
        d.clashUntil = now + window + LAG;
        SlayerClips.play(p, "clash");
        demon.recoil();
        Vec3 apart = p.position().subtract(demon.position()).multiply(1, 0, 1).normalize();
        double force = 0.22 + d.clashChain * 0.05;
        push(p, apart.scale(force));
        push(demon, apart.scale(-force));
        Vec3 at = p.getEyePosition().add(demon.getEyePosition()).scale(0.5).subtract(0, 0.25, 0);
        Net.clashFx(p.serverLevel(), at, d.clashChain);
        Forms.sound(p, Reg.CLASH, 1f, 0.94f + d.clashChain * 0.07f);
        d.practice(Form.Task.DEFLECT, 1);
        Net.clashWindow(p, window, d.clashChain);
    }

    /** The player pressed attack inside the window. */
    public static void clashFollowUp(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (now > d.clashUntil || !(p.level().getEntity(d.clashFoe) instanceof StrayDemon demon) || !demon.isAlive() || demon.distanceToSqr(p) > 36) return;
        d.clashUntil = 0;
        if (d.clashChain < MAX_CHAIN && !demon.broken() && p.getRandom().nextFloat() < 0.38f) {
            d.clashUntil = now;           // the demon answers in kind: meet again, faster
            clash(p, demon);
            return;
        }
        d.breath = Math.min(d.maxBreath(), d.breath + 12);
        d.dirty = true;
        demon.stagger(14);
        demon.addPosture(p, 24 + 5 * d.clashChain);
        Net.clashWindow(p, 0, d.clashChain);
        Forms.sound(p, Reg.PARRY, 0.9f, 1.1f);
        Net.clashFx(p.serverLevel(), demon.position().add(0, 1.3, 0), 5);
    }

    /** Epic Fight reported a perfect guard. */
    public static void parried(ServerPlayer p, StrayDemon demon) {
        SlayerData d = Reg.data(p);
        d.breath = Math.min(d.maxBreath(), d.breath + 10);
        d.dirty = true;
        d.lastCombat = p.level().getGameTime();
        demon.recoil();
        demon.addPosture(p, 26);
        d.practice(Form.Task.DEFLECT, 1);
        Net.clashFx(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(0.9)).subtract(0, 0.2, 0), 2);
        Forms.sound(p, Reg.PARRY, 1f, 1f);
    }

    /** The same, against a swordsman. */
    public static void parried(ServerPlayer p, com.messickmedia.slayercraft.entity.Swordsman w) {
        SlayerData d = Reg.data(p);
        d.breath = Math.min(d.maxBreath(), d.breath + 10);
        d.dirty = true;
        d.lastCombat = p.level().getGameTime();
        w.shaken(45);
        w.stagger(16);
        Net.clashFx(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(0.9)).subtract(0, 0.2, 0), 2);
        Forms.sound(p, Reg.PARRY, 1f, 1f);
    }

    /** The end of every demon: its stance is broken and a Nichirin blade reaches its neck. */
    public static void neckCut(LivingEntity by, StrayDemon demon, boolean mercy) {
        if (demon.severed() || !demon.isAlive()) return;
        if (demon.givesInstead(by)) {
            if (by instanceof ServerPlayer p) {
                SlayerData d = Reg.data(p);
                d.breath = Math.min(d.maxBreath(), d.breath + 40);
                d.dirty = true;
            }
            return;
        }
        demon.sever(by);
        Net.neckFx(demon, by, mercy);
        Forms.sound(demon, Reg.NECK_CUT, 1f, mercy ? 0.85f : 1f);
        if (by instanceof ServerPlayer p) {
            SlayerData d = Reg.data(p);
            d.breath = Math.min(d.maxBreath(), d.breath + (mercy ? 40 : 15));
            if (mercy) p.heal(4);
            d.dirty = true;
            Path.demonSlain(p, demon.kind().moon() > 0 ? null : demon.kind());
        }
    }

    /** The other end of a demon: the poison has it. The head stays on. */
    public static void wilt(LivingEntity by, StrayDemon demon) {
        if (demon.severed() || !demon.isAlive()) return;
        SlayerData d = by instanceof ServerPlayer p ? Reg.data(p) : null;
        Net.wiltFx(demon);
        if (demon.givesInstead(by)) {
            if (d != null) { d.breath = Math.min(d.maxBreath(), d.breath + 40); d.dirty = true; }
            return;
        }
        demon.wilt(by);
        Forms.sound(demon, Reg.INSECT_WILT, 1f, 1f);
        if (d == null) return;
        d.breath = Math.min(d.maxBreath(), d.breath + 20);
        d.dirty = true;
        d.practice(Form.Task.WILT, 1);
        Path.demonSlain((ServerPlayer) by, demon.kind().moon() > 0 ? null : demon.kind());
    }

    public static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(e.getDeltaMovement().scale(0.3).add(v.x, 0.08, v.z));
        e.hurtMarked = true;
    }

    private Duel() {}
}
