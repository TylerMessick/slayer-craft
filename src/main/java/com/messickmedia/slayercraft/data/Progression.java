package com.messickmedia.slayercraft.data;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** Ranks, form requirements and style requirements. Shared by server logic and the client Codex. */
public final class Progression {
    public static final String[] RANKS = {"Mizunoto", "Mizunoe", "Kanoto", "Kanoe", "Tsuchinoto", "Tsuchinoe",
            "Hinoto", "Hinoe", "Kinoto", "Kinoe", "Hashira"};
    public static final int[] XP_FOR_RANK = {0, 100, 260, 500, 850, 1300, 1900, 2700, 3700, 5000, 6800};
    public static final int HASHIRA = 10;
    public static final int CONSTANT_TICKS = 12000;
    public static final int CONSTANT_RANK = 3;

    public static String rankName(int r) {
        return RANKS[Math.max(0, Math.min(RANKS.length - 1, r))];
    }

    /** Rank a form needs: explicit, or spread across the style's ranks by its position. */
    public static int requiredRank(Style style, int idx) {
        Form f = style.forms().get(idx);
        if (f.rank() >= 0) return f.rank();
        int n = style.forms().size();
        if (n <= 1) return 0;
        return Math.min(9, Math.round(idx * 9f / (n - 1)));
    }

    /** How many times the previous form must be used. */
    public static int requiredPrevUses(int idx) {
        return idx == 0 ? 0 : 3 + 2 * idx;
    }

    /** Null when usable, otherwise a short line explaining what is missing. */
    public static String formLock(SlayerData d, Style style, int idx) {
        List<Form> forms = style.forms();
        if (idx < 0 || idx >= forms.size()) return "No such form";
        int rank = requiredRank(style, idx);
        if (d.rank < rank) return "Requires rank " + rankName(rank);
        int need = requiredPrevUses(idx);
        if (need > 0 && d.uses(style, idx - 1) < need) {
            return "Use " + forms.get(idx - 1).name() + " " + need + " times (" + d.uses(style, idx - 1) + "/" + need + ")";
        }
        String sp = forms.get(idx).special();
        if (sp != null) {
            switch (sp) {
                case "tc_constant" -> { if (!d.constant) return "Requires Total Concentration: Constant"; }
                case "mark" -> { if (!d.mark) return "Requires an awakened Slayer Mark"; }
                case "sun13" -> {
                    for (int i = 0; i < 12; i++) {
                        if (d.uses(style, i) < 10) return "Use every one of the twelve dances 10 times";
                    }
                }
                default -> { }
            }
        }
        return null;
    }

    public static boolean formUnlocked(SlayerData d, Style s, int idx) {
        return formLock(d, s, idx) == null;
    }

    public static int unlockedCount(SlayerData d, Style s) {
        int n = 0;
        for (int i = 0; i < s.forms().size(); i++) if (formUnlocked(d, s, i)) n++;
        return n;
    }

    /** Null when this style may be forged, otherwise why not. */
    public static String styleLock(SlayerData d, Style s) {
        return switch (s.kind) {
            case BASE -> null;
            case DERIVED -> {
                if (d.rank < 3) yield "Requires rank " + rankName(3);
                if (unlockedCount(d, s.parent) < 3) yield "Unlock 3 forms of " + s.parent.title();
                yield null;
            }
            case SELF_TAUGHT -> d.rank < 2 ? "Requires rank " + rankName(2) : null;
            case SUN -> d.mark ? null : "Requires an awakened Slayer Mark";
            case MOON -> d.hasDefeated(11) ? null : "Defeat Upper Moon One";
        };
    }

    public static boolean hasMoonKill(SlayerData d) {
        return (d.defeated & 0xFFF) != 0;
    }

    /** Adds Slayer XP and handles any rank-ups. */
    public static void addXp(ServerPlayer p, SlayerData d, int amount) {
        d.xp += amount;
        d.markDirty();
        checkRank(p, d);
    }

    public static void checkRank(ServerPlayer p, SlayerData d) {
        boolean up = false;
        while (d.rank < HASHIRA - 1 && d.xp >= XP_FOR_RANK[d.rank + 1]) {
            d.rank++;
            up = true;
        }
        if (d.rank == HASHIRA - 1 && d.xp >= XP_FOR_RANK[HASHIRA] && hasMoonKill(d)) {
            d.rank = HASHIRA;
            up = true;
        }
        if (up) {
            d.markDirty();
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(rankName(d.rank)).withStyle(ChatFormatting.GOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(d.rank == HASHIRA
                    ? "You stand among the Hashira" : "Your rank in the Corps has risen")));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.8f);
        } else if (d.rank == HASHIRA - 1 && d.xp >= XP_FOR_RANK[HASHIRA] && !hasMoonKill(d)) {
            p.displayClientMessage(Component.literal("To become a Hashira you must slay one of the Twelve Moons.").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private Progression() {}
}
