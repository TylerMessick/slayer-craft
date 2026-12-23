package com.messickmedia.slayercraft.combat;

import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Timeline;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.Drill;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.TrainingBoulder;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Meditation, the gourd and the boulder. The rhythm is judged where it is seen, on the player's own client (client/Drills); what arrives here is one beat at a time.
 * This side keeps the body in its pose, checks that nothing comes faster than it can, and says when a sitting is finished.
 */
public final class Training {
    public static final int STOP = 0, GOOD = 1, MISS = 2, PERFECT = 3;
    /** Lengths of the poses that are played over and over, and the shortest time between two beats. */
    private static final int[] POSE = {0, 140, 40, 44}, APART = {0, 116, 13, 22};

    public static void start(ServerPlayer p, Drill kind, TrainingBoulder rock) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (d.drill == kind && kind != Drill.BOULDER) return;
        if (!d.slayer()) {
            p.displayClientMessage(Component.translatable("drill.slayercraft.not_yet"), true);
            return;
        }
        if (d.drill != Drill.NONE || now < d.busyUntil || Duels.in(p) || p.isPassenger() || !p.onGround()) return;
        if (now - d.lastCombat < 60) {
            p.displayClientMessage(Component.translatable("drill.slayercraft.fighting"), true);
            return;
        }
        d.drill = kind;
        d.drillStart = d.drillPose = now;
        d.drillBeat = now;
        d.drillCount = 0;
        d.drillAt = p.position();
        d.drillRock = rock;
        p.setSprinting(false);
        pose(p, kind);
        Net.drill(p, kind, 0, kind.beats(d.gourds));
        if (kind == Drill.MEDITATE) Forms.sound(p, Reg.TRAIN_IN, .7f, 1f);
    }

    private static void pose(ServerPlayer p, Drill k) { SlayerClips.play(p, k == Drill.MEDITATE ? "meditate" : k == Drill.GOURD ? "gourd_blow" : "boulder_ready"); }

    public static void stop(ServerPlayer p, boolean settle) {
        SlayerData d = Reg.data(p);
        if (d.drill == Drill.NONE) return;
        d.drill = Drill.NONE;
        d.drillRock = null;
        if (settle && p.isAlive()) SlayerClips.play(p, "train_end");
        Net.drill(p, Drill.NONE, 0, 0);
    }

    /** Whatever he was doing has to still be possible. */
    static void tick(ServerPlayer p, SlayerData d, long now) {
        if (d.drill == Drill.NONE) return;
        boolean on = p.isAlive() && !p.isPassenger() && p.position().distanceToSqr(d.drillAt) < 1.4 && now - d.lastHurt > 5 && now >= d.busyUntil && switch (d.drill) {
            case MEDITATE -> p.level().getBlockState(BlockPos.containing(p.getX(), p.getY() + .01, p.getZ())).is(Reg.MAT.get());
            case GOURD -> p.getMainHandItem().is(Reg.GOURD.get());
            default -> d.drillRock != null && !d.drillRock.isRemoved() && NichirinKatana.holding(p);
        };
        if (!on) {
            stop(p, true);
            return;
        }
        long at = now - d.drillPose;
        if (at >= POSE[d.drill.ordinal()]) {
            d.drillPose = now;
            pose(p, d.drill);
            at = 0;
        }
        if (d.drill == Drill.MEDITATE) {
            if (at == 0) Forms.sound(p, Reg.TRAIN_IN, .6f, 1f);
            if (at == 74) Forms.sound(p, Reg.TRAIN_OUT, .6f, 1f);
            // a quiet body mends, and a quiet breath deepens
            if (now % 20 == 0) {
                d.breath = Math.min(d.maxBreath(), d.breath + 12);
                d.dirty = true;
                if (p.getHealth() < p.getMaxHealth()) p.heal(1);
            }
        } else if (d.drill == Drill.GOURD && at == 9) Forms.sound(p, Reg.GOURD_BLOW, .8f, 1.12f - .14f * Drill.size(d.gourds));
    }

    public static void beat(ServerPlayer p, int grade) {
        SlayerData d = Reg.data(p);
        long now = p.level().getGameTime();
        if (d.drill == Drill.NONE) return;
        if (grade == STOP) {
            stop(p, true);
            return;
        }
        if (now - d.drillBeat < APART[d.drill.ordinal()]) return;
        d.drillBeat = now;
        int most = d.drill.beats(d.gourds);
        switch (d.drill) {
            case MEDITATE -> {
                d.drillCount = Math.max(0, d.drillCount + (grade == MISS ? -1 : 1));
                if (grade != MISS) {
                    d.fought += 100;
                    Forms.sound(p, Reg.TRAIN_CALM, .7f, .9f + d.drillCount * .06f);
                    Net.trainFx(p.serverLevel(), p, p.position(), 0);
                }
                if (d.drillCount >= most) finish(p, d, 900);
            }
            case GOURD -> {
                d.drillCount = Math.max(0, d.drillCount + (grade == MISS ? -2 : 1));
                if (d.drillCount >= most) {
                    int size = Drill.size(d.gourds);
                    d.gourds++;
                    Forms.sound(p, Reg.GOURD_BURST, 1f, 1.15f - size * .15f);
                    Net.trainFx(p.serverLevel(), p, p.getEyePosition().add(p.getLookAngle().multiply(.6, 0, .6)).subtract(0, .45, 0), 1 + size * .1f);
                    SlayerClips.play(p, "gourd_burst");
                    p.getCooldowns().addCooldown(Reg.GOURD.get(), 50);
                    grow(p, d);
                    finish(p, d, 600);
                    return;
                }
            }
            case BOULDER -> {
                TrainingBoulder rock = d.drillRock;
                boolean last = grade != MISS && d.drillCount + (grade == PERFECT ? 2 : 1) >= most;
                if (grade != MISS) d.drillCount = Math.min(most, d.drillCount + (grade == PERFECT ? 2 : 1));
                SlayerClips.play(p, last ? "boulder_split" : "boulder_cut");
                d.drillPose = now - POSE[Drill.BOULDER.ordinal()] + (last ? 60 : 24);
                Net.drill(p, d.drill, last ? 101 : 100, most);                       // his own view plays the cut as well
                int count = d.drillCount;
                Timeline.in(5, () -> {
                    if (rock.isRemoved()) return;
                    if (grade == MISS) {
                        Forms.sound(p, Reg.BOULDER_CLANG, .9f, 1f);
                        Net.trainFx(p.serverLevel(), p, rock.face(p, 1.3), 2);
                    } else {
                        rock.cut(count, last);
                        Forms.sound(p, last ? Reg.BOULDER_SPLIT : Reg.BOULDER_CUT, 1f, grade == PERFECT ? .92f : 1.05f);
                        Net.trainFx(p.serverLevel(), p, last ? rock.position() : rock.face(p, 1.3), last ? 4 : 3);
                    }
                    if (last && d.drill == Drill.BOULDER) finish(p, d, 1200);
                });
                if (last) return;
            }
            default -> { }
        }
        if (d.drill != Drill.NONE) Net.drill(p, d.drill, d.drillCount, most);
    }

    /** The next one is bigger. */
    private static void grow(ServerPlayer p, SlayerData d) {
        int size = Drill.size(d.gourds);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Reg.GOURD.get())) p.getInventory().getItem(i).set(Reg.SIZE.get(), size);
    }

    /** One sitting done. Whatever the lesson, it is worth as much Total Concentration as a long fight. */
    private static void finish(ServerPlayer p, SlayerData d, int worth) {
        Drill k = d.drill;
        d.fought += worth;
        d.breath = d.maxBreath();
        d.dirty = true;
        boolean lesson = d.train(k);
        var ask = Drill.of(d.lesson());
        p.displayClientMessage(lesson ? Component.translatable(d.lessonDone(d.style) ? "drill.slayercraft.ready" : "drill.slayercraft.done", k.text(), d.trained(d.style), ask.need()) : Component.translatable("drill.slayercraft.focus"), true);
        d.drill = Drill.NONE;
        d.drillRock = null;
        Net.drill(p, Drill.NONE, 0, 0);
        if (k == Drill.MEDITATE) {
            SlayerClips.play(p, "train_end");
            Forms.sound(p, Reg.LEARN, .5f, 1.2f);
        }
    }

    private Training() {}
}
