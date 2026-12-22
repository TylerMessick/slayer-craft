package com.messickmedia.slayercraft.client;

import xaero.map.mods.SupportMods;

/** Xaero's World Map shows the same marks as the minimap; this only tells it that they have changed, in case it is open. Loaded only when that mod is there. */
final class XaeroBigMap {
    static void changed() { if (SupportMods.xaeroMinimap != null) SupportMods.xaeroMinimap.requestWaypointsRefresh(); }

    /** For the test client: what the large map is showing. */
    static String shown() {
        StringBuilder s = new StringBuilder();
        if (SupportMods.xaeroMinimap != null && SupportMods.xaeroMinimap.getWaypoints() != null) for (var w : SupportMods.xaeroMinimap.getWaypoints()) s.append(w.getName()).append(" at ").append(w.getX()).append(' ').append(w.getZ()).append("; ");
        return s.toString();
    }

    private XaeroBigMap() {}
}
