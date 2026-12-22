package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.data.Mission;
import com.messickmedia.slayercraft.data.SlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypoints;
import xaero.hud.minimap.world.MinimapWorld;

/**
 * Puts what the crow knows on Xaero's minimap: the mission, and the village of the next teacher. Only ever loaded when that mod is installed.
 * The marks are kept in the place Xaero has for other mods' marks, apart from the player's own waypoints, and are taken away when they are done.
 */
final class XaeroMarks {
    private static final net.minecraft.resources.ResourceLocation OURS = SlayerCraft.id("crow");

    /** Once a second. Compares with what is there, so it also survives a new session, another world or a cleared list. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        MinimapSession s = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (s == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD) return;
        MinimapWorld w = s.getWorldManager().getAutoWorld();
        if (w == null || w.getDimId() != Level.OVERWORLD) return;
        ThirdPartyWaypoints marks = w.getContainer().getThirdPartyWaypointManager().get(OURS);
        SlayerData d = ClientState.data;
        boolean six = d.mission == Mission.LOWER_SIX;
        mark(marks, "mission", d.mission == null ? null : d.missionAt, d.mission == null ? "" : "mission.slayercraft." + d.mission.id(), six ? "6" : "!", six ? WaypointColor.RED : WaypointColor.GOLD);
        mark(marks, "teacher", d.goal, "mark.slayercraft.teacher", "T", WaypointColor.AQUA);
    }

    private static void mark(ThirdPartyWaypoints marks, String id, BlockPos at, String name, String symbol, WaypointColor color) {
        Waypoint now = marks.get(id);
        if (at == null) {
            if (now != null) marks.remove(id);
            return;
        }
        String text = Component.translatable(name).getString();
        if (now != null && now.getX() == at.getX() && now.getZ() == at.getZ() && now.getName().equals(text)) return;
        if (now != null) marks.remove(id);
        marks.add(id, new Waypoint(at.getX(), at.getY(), at.getZ(), text, symbol, color));
    }

    /** For the test client. */
    static String shown() {
        MinimapSession s = BuiltInHudModules.MINIMAP.getCurrentSession();
        MinimapWorld w = s == null ? null : s.getWorldManager().getCurrentWorld();
        return w == null ? "no minimap world" : w.getContainer().getThirdPartyWaypointManager().get(OURS).getWaypoints().toString();
    }

    private XaeroMarks() {}
}
