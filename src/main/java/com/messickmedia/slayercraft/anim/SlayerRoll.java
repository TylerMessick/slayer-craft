package com.messickmedia.slayercraft.anim;

import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * A slayer's roll: low, long and quick, in whatever direction he is going. Nothing touches him on the way.
 * If something would have, he comes up with breath to spare, and his next cut is the better for it.
 */
public final class SlayerRoll extends DodgeSkill {
    /** Ticks after a blow has been rolled under in which the answer lands harder, and by how much. */
    public static final int ANSWER = 40;
    public static final float HARDER = 1.6f;

    public SlayerRoll(DodgeSkill.Builder<?> b) { super(b); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static SlayerRoll make(net.minecraft.resources.ResourceLocation key) {
        DodgeSkill.Builder b = DodgeSkill.createDodgeBuilder((java.util.function.Function) (java.util.function.Function<DodgeSkill.Builder<?>, DodgeSkill>) SlayerRoll::new);
        b.setAnimations(new AnimationAccessor[2]);
        return (SlayerRoll) b.build(key);
    }

    @Override
    public boolean isExecutableState(PlayerPatch<?> patch) {
        return super.isExecutableState(patch) && !(patch.getOriginal() instanceof ServerPlayer p && p.level().getGameTime() < Reg.data(p).asleep);
    }

    @Override
    public void executeOnServer(SkillContainer c, CompoundTag args) {
        // the clips are known only once Epic Fight has read them, which is after this skill was made
        ((AnimationAccessor<? extends StaticAnimation>[]) animations)[0] = SlayerClips.get("roll");
        ((AnimationAccessor<? extends StaticAnimation>[]) animations)[1] = SlayerClips.get("roll_back");
        super.executeOnServer(c, args);
        ServerPlayer p = c.getServerExecutor().getOriginal();
        SlayerData d = Reg.data(p);
        d.rolled = p.level().getGameTime();
        d.slipped = false;
        Net.rollFx(p, args.getFloat("yRot"), args.getInt("direction") == 1);
        Forms.sound(p, Reg.ROLL, .8f, .95f + p.getRandom().nextFloat() * .1f);
    }

    /** Whether he is on his way through a roll: no push, pull or voice takes hold of him then. */
    public static boolean rolling(net.minecraft.world.entity.LivingEntity e) { return e instanceof ServerPlayer p && p.level().getGameTime() - Reg.data(p).rolled <= 11; }

    /** The same, and if so, it has gone past him. */
    public static boolean past(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.entity.Entity by) {
        if (!rolling(e)) return false;
        slipped((ServerPlayer) e, by);
        return true;
    }

    /** Something went through the place where he was. */
    static void slipped(ServerPlayer p, net.minecraft.world.entity.Entity by) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (d.slipped || now - d.rolled > 16 || !d.slayer()) return;
        d.slipped = true;
        d.answerUntil = now + ANSWER;
        d.lastCombat = now;
        d.breath = Math.min(d.maxBreath(), d.breath + 18);
        d.dirty = true;
        if (by instanceof StrayDemon s) s.addPosture(p, 8);
        Net.slipFx(p);
        p.playNotifySound(Reg.PARRY.get(), net.minecraft.sounds.SoundSource.PLAYERS, .7f, 1.5f);
    }

    /** The answer: used up by the first cut that lands. */
    public static float answer(ServerPlayer p) {
        SlayerData d = Reg.data(p);
        if (p.level().getGameTime() > d.answerUntil) return 1;
        d.answerUntil = 0;
        return HARDER;
    }
}
