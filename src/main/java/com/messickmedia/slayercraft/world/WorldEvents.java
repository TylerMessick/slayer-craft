package com.messickmedia.slayercraft.world;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.data.Stage;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The overworld belongs to demons: every vanilla hostile mob there is gone. The Nether and the End are left as they are. */
public final class WorldEvents {

    public static void init(IEventBus bus) {
        bus.addListener(WorldEvents::join);
        bus.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 7 && p.level().dimension() == Level.OVERWORLD) {
                Teachers.visit(p, p.tickCount % 200 == 7);
                Missions.tick(p);
                com.messickmedia.slayercraft.entity.BreathTeacher.catchUp(p, Reg.data(p));
                SlayerData d = Reg.data(p);
                if (d.stage == Stage.SEEK) p.level().getEntitiesOfClass(com.messickmedia.slayercraft.entity.BreathTeacher.class, p.getBoundingBox().inflate(72, 24, 72)).stream()
                        .min(java.util.Comparator.comparingDouble(p::distanceToSqr)).ifPresent(t -> {
                            if (t.blockPosition().equals(d.goal)) return;
                            d.goal = t.blockPosition();          // close now: the marker follows the man himself
                            d.dirty = true;
                        });
                if (d.stage == Stage.SEEK && d.goal == null && p.tickCount % 3600 == 7) Teachers.pointToVillage(p);
            }
        });
        bus.addListener(WorldEvents::commands);
        bus.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> { Squads.tick(e.getServer()); Teachers.tick(); });
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Squads.left(p); });
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { Squads.clear(); Teachers.clear(); });
    }

    public static boolean vanillaHostile(Entity e) {
        return e instanceof Enemy && e instanceof Mob && !(e instanceof net.minecraft.world.entity.boss.wither.WitherBoss) && "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace());
    }

    /**
     * Natural spawns are already removed by the biome modifiers; this catches the rest (spawners, patrols, sieges, phantoms, old worlds).
     * One in four leaves a demon in its place, so a spawner stays dangerous without becoming a horde. Named mobs are kept.
     */
    private static void join(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD || !vanillaHostile(e.getEntity())) return;
        Mob m = (Mob) e.getEntity();
        if (m.hasCustomName() || m.getSpawnType() == MobSpawnType.COMMAND || m.getSpawnType() == MobSpawnType.SPAWN_EGG) return;
        if (m instanceof net.minecraft.world.entity.raid.Raider r && r.getCurrentRaid() != null) r.getCurrentRaid().stop();
        e.setCanceled(true);
        if (e.loadedFromDisk() || l.random.nextInt(4) != 0) return;
        if (l.getEntitiesOfClass(StrayDemon.class, m.getBoundingBox().inflate(32, 16, 32)).size() >= 4) return;
        double x = m.getX(), y = m.getY(), z = m.getZ();
        if (StrayDemon.moonNear(l, x, z, com.messickmedia.slayercraft.entity.Moon.REALM + 16)) return;
        l.getServer().tell(new net.minecraft.server.TickTask(l.getServer().getTickCount() + 1, () -> {
            StrayDemon d = Reg.DEMON.get().create(l);
            if (d == null) return;
            d.moveTo(x, y, z, l.random.nextFloat() * 360, 0);
            d.setKind(com.messickmedia.slayercraft.entity.DemonKind.roll(l.random));
            if (l.noCollision(d)) l.addFreshEntity(d);
        }));
    }

    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("slayer").requires(s -> s.hasPermission(2))
                .then(Commands.literal("forms").then(Commands.argument("count", IntegerArgumentType.integer(0, 7)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    SlayerData d = Reg.data(p);
                    d.stage = Stage.LEARN;
                    d.forms(d.style, IntegerArgumentType.getInteger(c, "count"));
                    d.goal = null;
                    d.breath = d.maxBreath();
                    d.dirty = true;
                    com.messickmedia.slayercraft.anim.Ef.grantSkills(p);
                    return 1;
                })))
                .then(Commands.literal("lesson").executes(c -> {
                    SlayerData d = Reg.data(c.getSource().getPlayerOrException());
                    Form f = d.lesson();
                    if (f == null) return 0;
                    d.practice(f.task, f.need);
                    while (d.train(com.messickmedia.slayercraft.data.Drill.of(f).drill())) { }
                    d.dirty = true;
                    return 1;
                }))
                .then(Commands.literal("human").executes(c -> { com.messickmedia.slayercraft.combat.Kin.revert(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("demon").executes(c -> { com.messickmedia.slayercraft.combat.Kin.drink(c.getSource().getPlayerOrException()); return 1; })
                        .then(Commands.literal("dark").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); SlayerData d = Reg.data(p); if (d.style.art()) d.use(Style.WATER); if (d.forms(d.style) == 0) d.forms(d.style, 1); com.messickmedia.slayercraft.combat.Kin.become(p, SlayerData.DARK, d.style); return 1; }))
                        .then(Commands.literal("thorn").executes(c -> { com.messickmedia.slayercraft.combat.Kin.become(c.getSource().getPlayerOrException(), SlayerData.THORN, null); return 1; }))
                        .then(Commands.literal("shadow").executes(c -> { com.messickmedia.slayercraft.combat.Kin.become(c.getSource().getPlayerOrException(), SlayerData.SHADOW, null); return 1; })))
                .then(Commands.literal("blood").then(Commands.argument("amount", IntegerArgumentType.integer(0, 9999)).executes(c -> {
                    SlayerData d = Reg.data(c.getSource().getPlayerOrException());
                    d.blood += IntegerArgumentType.getInteger(c, "amount");
                    d.dirty = true;
                    com.messickmedia.slayercraft.combat.Kin.check(c.getSource().getPlayerOrException());
                    return 1;
                })))
                .then(Commands.literal("breath").executes(c -> {
                    SlayerData d = Reg.data(c.getSource().getPlayerOrException());
                    d.breath = d.maxBreath();
                    d.dirty = true;
                    return 1;
                }))
                .then(Commands.literal("break").then(Commands.argument("demon", EntityArgument.entity()).executes(c -> {
                    if (!(EntityArgument.getEntity(c, "demon") instanceof StrayDemon d)) return 0;
                    d.breakStance(c.getSource().getEntity() instanceof LivingEntity by ? by : null, StrayDemon.BROKEN);
                    return 1;
                })))
                .then(styles("teacher", (p, s) -> Teachers.place(p.serverLevel(), p.blockPosition(), s)))
                .then(styles("style", (p, s) -> {
                    SlayerData d = Reg.data(p);
                    if (!d.slayer()) d.stage = Stage.LEARN;
                    com.messickmedia.slayercraft.combat.Path.use(p, s);
                }))
                .then(Commands.literal("mission").then(Commands.literal("hunt").executes(c -> mission(c, com.messickmedia.slayercraft.data.Mission.HUNT)))
                        .then(Commands.literal("moon").executes(c -> {
                            SlayerData d = Reg.data(c.getSource().getPlayerOrException());
                            return mission(c, com.messickmedia.slayercraft.data.Mission.of(d.nextMoon()));
                        }))
                        .then(Commands.literal("lower_six").executes(c -> mission(c, com.messickmedia.slayercraft.data.Mission.LOWER_SIX))))
                .then(Commands.literal("merit").then(Commands.argument("amount", IntegerArgumentType.integer(0, 9999)).executes(c -> {
                    com.messickmedia.slayercraft.combat.Ranks.merit(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "amount"));
                    return 1;
                })))
                .then(Commands.literal("concentration").then(Commands.argument("level", IntegerArgumentType.integer(0, 5)).executes(c -> {
                    Reg.data(c.getSource().getPlayerOrException()).focus(IntegerArgumentType.getInteger(c, "level"));
                    return 1;
                })))
                .then(Commands.literal("reset").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.setData(Reg.SLAYER, new SlayerData());
                    return 1;
                })));
    }

    /** Puts a mission right here, for trying things out. */
    private static int mission(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, com.messickmedia.slayercraft.data.Mission m) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Missions.drop(p);
        Missions.give(p, m, net.minecraft.core.BlockPos.containing(p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(12))));
        return 1;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> styles(String name, java.util.function.BiConsumer<ServerPlayer, Style> run) {
        var root = Commands.literal(name);
        for (Style s : Style.breathings()) root.then(Commands.literal(s.id()).executes(c -> {
            run.accept(c.getSource().getPlayerOrException(), s);
            return 1;
        }));
        return root;
    }

    private WorldEvents() {}
}
