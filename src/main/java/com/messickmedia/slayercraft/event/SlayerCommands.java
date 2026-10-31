package com.messickmedia.slayercraft.event;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.Progression;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/** /slayer ... for testing (op level 2). */
public final class SlayerCommands {

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("slayer").requires(s -> s.hasPermission(2))
                .then(Commands.literal("rank").then(Commands.argument("rank", IntegerArgumentType.integer(0, 10)).executes(c -> {
                    SlayerData data = data(c);
                    data.rank = IntegerArgumentType.getInteger(c, "rank");
                    data.xp = Math.max(data.xp, Progression.XP_FOR_RANK[data.rank]);
                    data.markDirty();
                    return ok(c, "Rank set to " + Progression.rankName(data.rank));
                })))
                .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(0)).executes(c -> {
                    Progression.addXp(c.getSource().getPlayerOrException(), data(c), IntegerArgumentType.getInteger(c, "amount"));
                    return ok(c, "XP added");
                })))
                .then(Commands.literal("unlockall").executes(c -> {
                    SlayerData data = data(c);
                    data.rank = Progression.HASHIRA;
                    data.xp = Math.max(data.xp, Progression.XP_FOR_RANK[Progression.HASHIRA]);
                    data.constant = true;
                    data.mark = true;
                    data.defeated |= 0xFFF;
                    for (Style s : Style.values()) Arrays.fill(data.uses[s.ordinal()], 99);
                    data.markDirty();
                    return ok(c, "Every style, form and requirement unlocked");
                }))
                .then(Commands.literal("reset").executes(c -> {
                    SlayerData data = data(c);
                    data.rank = 0;
                    data.xp = 0;
                    data.constant = false;
                    data.mark = false;
                    data.concentrationTicks = 0;
                    data.defeated = 0;
                    data.missionMoon = -1;
                    data.missionEntity = null;
                    for (Style s : Style.values()) Arrays.fill(data.uses[s.ordinal()], 0);
                    Arrays.fill(data.selected, 0);
                    data.markDirty();
                    return ok(c, "Slayer progress reset");
                }))
                .then(Commands.literal("mission").executes(c -> {
                    SlayerData data = data(c);
                    data.nextMission = 0;
                    data.missionMoon = -1;
                    data.missionEntity = null;
                    return ok(c, "Your crow will look for a mission (at night, within a few seconds)");
                }))
                .then(Commands.literal("crow").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Missions.assignCrow(p, data(c));
                    return ok(c, "A new crow has been assigned");
                })));
    }

    private static SlayerData data(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return ModAttachments.get(c.getSource().getPlayerOrException());
    }

    private static int ok(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private SlayerCommands() {}
}
