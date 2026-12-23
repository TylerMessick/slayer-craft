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
 * Puts what the crow knows on Xaero's minimap and world map: the mission, and the village of the next teacher. Only ever loaded when that mod is installed.
 * The marks are kept in the place Xaero has for other mods' marks, apart from the player's own waypoints, and are taken away when they are done.
 */
final class XaeroMarks {
    private static final net.minecraft.resources.ResourceLocation OURS = SlayerCraft.id("crow");

    /** Once a second. Compares with what is there, so it also survives a new session, another world or a cleared list. */
    static boolean tick() {
        Minecraft mc = Minecraft.getInstance();
        MinimapSession s = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (s == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD) return false;
        MinimapWorld w = s.getWorldManager().getAutoWorld();
        if (w == null || w.getDimId() != Level.OVERWORLD) return false;
        ThirdPartyWaypoints marks = w.getContainer().getThirdPartyWaypointManager().get(OURS);
        SlayerData d = ClientState.data;
        boolean six = d.mission != null && d.mission.moon != null;
        boolean changed = mark(marks, "mission", d.mission == null ? null : d.missionAt, d.mission == null ? "" : "mission.slayercraft." + d.mission.id(), six ? String.valueOf(d.mission.moon.upper() ? 13 - d.mission.moon.moon() : 7 - d.mission.moon.moon()) : "!", six ? WaypointColor.RED : WaypointColor.GOLD);
        changed |= mark(marks, "teacher", d.goal, "mark.slayercraft.teacher", "T", WaypointColor.AQUA);
        // the squad: moved only when someone has really gone somewhere, so the maps are not told every second
        java.util.Set<String> still = new java.util.HashSet<>();
        for (var e : Band.MATES.entrySet()) {
            Band.Mate m = e.getValue();
            if (!m.here || !m.dim.equals("minecraft:overworld")) continue;
            String id = "mate_" + e.getKey();
            still.add(id);
            Waypoint now = marks.get(id);
            if (now != null && Math.hypot(now.getX() - m.at.x, now.getZ() - m.at.z) < 6 && now.getName().equals(m.name)) continue;
            changed |= mark(marks, id, BlockPos.containing(m.at), m.name, m.name.substring(0, 1).toUpperCase(java.util.Locale.ROOT), WaypointColor.GREEN);
        }
        for (String id : MATES) if (!still.contains(id)) changed |= mark(marks, id, null, "", "", WaypointColor.GREEN);
        MATES.clear();
        MATES.addAll(still);
        return changed;
    }

    private static final java.util.Set<String> MATES = new java.util.HashSet<>();

    /** Where the space under the minimap begins, if it sits in the top left corner where our own lines go; otherwise 0. */
    static int under(int width, int height, double scale) {
        MinimapSession s = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (s == null || !s.isActive() || s.getHideMinimapUnderF3() && Minecraft.getInstance().getDebugOverlay().showDebugScreen()) return 0;
        int y = s.getEffectiveY(height, scale), end = y + s.getHeight(scale);
        return s.getEffectiveX(width, scale) > 170 || y > 80 || end > height * .55 ? 0 : end + 16;      // its own line of coordinates fits between
    }

    /** True if anything is different now. */
    private static boolean mark(ThirdPartyWaypoints marks, String id, BlockPos at, String name, String symbol, WaypointColor color) {
        Waypoint now = marks.get(id);
        if (at == null) {
            if (now != null) marks.remove(id);
            return now != null;
        }
        String text = Component.translatable(name).getString();
        if (now != null && now.getX() == at.getX() && now.getZ() == at.getZ() && now.getName().equals(text)) return false;
        if (now != null) marks.remove(id);
        marks.add(id, new Waypoint(at.getX(), at.getY(), at.getZ(), text, symbol, color));
        return true;
    }

    /** For the test client. */
    static String shown() {
        MinimapSession s = BuiltInHudModules.MINIMAP.getCurrentSession();
        MinimapWorld w = s == null ? null : s.getWorldManager().getCurrentWorld();
        return w == null ? "no minimap world" : w.getContainer().getThirdPartyWaypointManager().get(OURS).getWaypoints().toString();
    }

    private XaeroMarks() {}
}
