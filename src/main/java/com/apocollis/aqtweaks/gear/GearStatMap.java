package com.apocollis.aqtweaks.gear;

import java.util.HashMap;
import java.util.Map;

/**
 * Parses {@code key=v1,v2,...} config lines into numbers. A blank or unparsable field is {@code NaN} (keep the item's own
 * value). Lines without an {@code =} and lines starting with {@code #} are skipped. Pure and unit tested.
 */
public final class GearStatMap {
    private GearStatMap() {}

    public static Map<String, double[]> parse(String[] entries, int fields) {
        Map<String, double[]> map = new HashMap<>();
        if (entries == null) return map;
        for (String line : entries) {
            if (line == null) continue;
            String s = line.trim();
            if (s.isEmpty() || s.startsWith("#")) continue;
            int eq = s.indexOf('=');
            if (eq <= 0) continue;
            String key = s.substring(0, eq).trim();
            String[] parts = s.substring(eq + 1).split(",", -1);
            double[] values = new double[fields];
            for (int i = 0; i < fields; i++) {
                values[i] = i < parts.length ? number(parts[i]) : Double.NaN;
            }
            map.put(key, values);
        }
        return map;
    }

    private static double number(String text) {
        String t = text.trim();
        if (t.isEmpty()) return Double.NaN;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
