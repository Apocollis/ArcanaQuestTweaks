package com.apocollis.aqtweaks.traders;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.util.math.BlockPos;

/**
 * While {@link TraderScheduler} spawns a trader for a home owner, the Traders Backport spawn is anchored on that home's
 * bed instead of the player's position. Outside that call (the admin spawn command) nothing changes. Server thread only.
 */
public final class TraderHomeAnchor {

    private static BlockPos anchor;

    private TraderHomeAnchor() {}

    static void begin(BlockPos bed) {
        anchor = bed;
    }

    static void end() {
        anchor = null;
    }

    /** The bed to spawn around, or null when the spawn is not one of ours (or home anchoring is off). */
    public static BlockPos active() {
        return ArcanaQuestTweaksConfig.TradersConfig.enableHomeSpawn ? anchor : null;
    }

    /** The spawn-spot search radius: the configured home radius while anchored, else the parent's own. */
    public static int radius(int original) {
        return active() != null ? ArcanaQuestTweaksConfig.TradersConfig.traderHomeRadius : original;
    }
}
