package com.apocollis.aqtweaks.harvest;

import java.util.HashMap;
import java.util.Map;

/** Pure parser for {@code name=level} lines (tool material name or item registry id to harvest level). No Minecraft types. */
public final class LevelMap {

    public static final int MIN_LEVEL = 0;
    public static final int MAX_LEVEL = 10;

    private LevelMap() {}

    /** Lines without {@code =}, with an empty name or a non-numeric level are skipped; levels are clamped to 0..10. */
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
                int level = Integer.parseInt(entry.substring(eq + 1).trim());
                out.put(name, Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level)));
            } catch (NumberFormatException ignored) {
                // bad line: skipped
            }
        }
        return out;
    }
}
