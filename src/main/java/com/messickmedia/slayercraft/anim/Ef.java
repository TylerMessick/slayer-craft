package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPAddLearnedSkill;
import yesman.epicfight.network.server.SPChangeSkill;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageSources;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;
import yesman.epicfight.world.damagesource.StunType;

import java.util.List;

/** Everything else we ask of Epic Fight. */
public final class Ef {

    public static void init(IEventBus bus) {
        EpicFightEventHooks.Registry.ENTITY_PATCH.registerEvent(e -> {
            e.registerEntityPatch(Reg.DEMON.get(), DemonPatch::new);
            e.registerEntityPatch(Reg.LOWER_SIX.get(), d -> six(d));
            for (var m : Reg.moons()) e.registerEntityPatch(m, d -> six(d));
            e.registerEntityPatch(Reg.TEACHER.get(), TeacherPatch::new);
            e.registerEntityPatch(Reg.SWORDSMAN.get(), SwordsmanPatch::new);
        }, "slayercraft_patches");
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            Armatures.registerEntityTypeArmature(Reg.DEMON.get(), Armatures.BIPED);
            Armatures.registerEntityTypeArmature(Reg.LOWER_SIX.get(), Armatures.BIPED);
            for (var m : Reg.moons()) Armatures.registerEntityTypeArmature(m, Armatures.BIPED);
            Armatures.registerEntityTypeArmature(Reg.TEACHER.get(), Armatures.BIPED);
            Armatures.registerEntityTypeArmature(Reg.SWORDSMAN.get(), Armatures.BIPED);
        }));
        // runs after the guard skill has judged the blow
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(e -> {
            if (e.isParried() && e.getEntityPatch().getOriginal() instanceof ServerPlayer p && e.getDamageSource().getEntity() instanceof StrayDemon d) Duel.parried(p, d);
            if (e.isParried() && e.getEntityPatch().getOriginal() instanceof ServerPlayer p && e.getDamageSource().getEntity() instanceof com.messickmedia.slayercraft.entity.Swordsman w) Duel.parried(p, w);
        }, "slayercraft_parry", -1000);
        EpicFightEventHooks.Entity.ON_DODGE.registerEvent(e -> {
            if (e.getEntityPatch().getOriginal() instanceof ServerPlayer p) SlayerRoll.slipped(p, e.getDamageSource().getEntity());
        }, "slayercraft_roll");
    }

    /** The patch belongs to every kind of demon; Epic Fight's signature only knows the exact class. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends com.messickmedia.slayercraft.entity.Moon> yesman.epicfight.world.capabilities.entitypatch.EntityPatch<T> six(T d) { return (yesman.epicfight.world.capabilities.entitypatch.EntityPatch) new DemonPatch(d); }

    /** A slayer's training: a quick step, and a guard that can deflect. Never replaces a skill the player chose. */
    public static void grantSkills(ServerPlayer p) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(p, ServerPlayerPatch.class);
        if (patch == null) return;
        patch.getPlayerSkills().addLearnedSkill(EpicFightSkills.GUARD.get());
        patch.getPlayerSkills().addLearnedSkill(EpicFightSkills.PARRYING.get());
        patch.getPlayerSkills().addLearnedSkill(EpicFightSkills.STEP.get());
        patch.getPlayerSkills().addLearnedSkill(Reg.SLAYER_ROLL.get());
        EpicFightNetworkManager.sendToPlayer(new SPAddLearnedSkill(List.of(holder(EpicFightSkills.GUARD.get()), holder(EpicFightSkills.PARRYING.get()), holder(EpicFightSkills.STEP.get()), holder(Reg.SLAYER_ROLL.get()))), p);
        equip(p, patch, SkillSlots.GUARD, EpicFightSkills.PARRYING.get(), EpicFightSkills.GUARD.get());
        SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
        equip(p, patch, SkillSlots.DODGE, Reg.SLAYER_ROLL.get(), dodge.getSkill() == EpicFightSkills.ROLL.get() ? EpicFightSkills.ROLL.get() : EpicFightSkills.STEP.get());
    }

    private static Holder<Skill> holder(Skill s) {
        return s.holder();
    }

    private static void equip(ServerPlayer p, ServerPlayerPatch patch, SkillSlots slot, Skill skill, Skill replaces) {
        SkillContainer c = patch.getSkill(slot);
        if (c.getSkill() != null && c.getSkill() != replaces) return;
        c.setSkill(skill);
        EpicFightNetworkManager.sendToPlayer(new SPChangeSkill(slot, p.getId(), holder(skill)), p);
    }

    /** Drawing the katana means business: switch to the fighting stance. */
    public static void battleStance(ServerPlayer p) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(p, ServerPlayerPatch.class);
        if (patch != null && patch.getPlayerMode() != PlayerPatch.PlayerMode.EPICFIGHT) patch.toMode(PlayerPatch.PlayerMode.EPICFIGHT, true);
    }

    public static void flinch(LivingEntity e) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(e, LivingEntityPatch.class);
        if (patch != null) patch.applyStun(StunType.SHORT, 0f);
    }

    /** A claw lands. Epic Fight decides whether it is guarded, deflected or dodged. */
    public static void demonHit(StrayDemon d, LivingEntity target, float dmg, boolean unblockable) {
        if (com.messickmedia.slayercraft.combat.Kin.leaves(d, target) || SlayerRoll.past(target, d)) return;
        EpicFightDamageSource s = EpicFightDamageSources.mobAttack(d).setStunType(unblockable ? StunType.LONG : StunType.SHORT).setBaseImpact(unblockable ? 2.2f : 1.1f)
                .setInitialPosition(d.position());
        if (unblockable) s.addRuntimeTag(EpicFightDamageTypeTags.UNBLOCKALBE);
        if (target instanceof ServerPlayer p && p.level().getGameTime() < Reg.data(p).busyUntil) s.setStunType(StunType.NONE);
        if (target instanceof ServerPlayer p) Reg.data(p).lastCombat = p.level().getGameTime();
        target.hurt(s, dmg);
    }

    /** Steel in a swordsman's hand: guarded, deflected and rolled under like a claw. */
    public static boolean swordHit(com.messickmedia.slayercraft.entity.Swordsman w, LivingEntity target, float dmg) {
        if (SlayerRoll.past(target, w)) return false;
        EpicFightDamageSource s = EpicFightDamageSources.mobAttack(w).setStunType(StunType.SHORT).setBaseImpact(1f).setInitialPosition(w.position());
        if (target instanceof ServerPlayer p) {
            if (p.level().getGameTime() < Reg.data(p).busyUntil) s.setStunType(StunType.NONE);
            Reg.data(p).lastCombat = p.level().getGameTime();
        }
        return target.hurt(s, dmg);
    }

    private Ef() {}
}
