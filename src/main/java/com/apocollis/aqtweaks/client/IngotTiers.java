package com.apocollis.aqtweaks.client;

import java.util.HashMap;
import java.util.Map;

/** Pure parser for the {@code Ingot Tiers} config lines ({@code name=tier}); no Minecraft types. */
public final class IngotTiers {

    public static final int MIN_TIER = 0;
    public static final int MAX_TIER = 7;

    private IngotTiers() {}

    /** Entries without an {@code =}, with an empty name or a non-numeric tier are skipped; tiers are clamped to 0..7. */
    public static Map<String, Integer> parse(String[] entries) {
        Map<String, Integer> out = new HashMap<>();
        if (entries == null) {
            return out;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            int eq = entry.lastIndexOf('=');
            if (eq <= 0) {
                continue;
            }
            String name = entry.substring(0, eq).trim();
            if (name.isEmpty()) {
                continue;
            }
            try {
                int tier = Integer.parseInt(entry.substring(eq + 1).trim());
                out.put(name, Math.max(MIN_TIER, Math.min(MAX_TIER, tier)));
            } catch (NumberFormatException ignored) {
                // bad line: skipped
            }
        }
        return out;
    }
}
