package com.apocollis.aqtweaks.gamestages;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure parser for {@code key=value} config lines (dimension id to stage, registry id to stage). No Minecraft types. */
public final class StageMaps {

    private StageMaps() {}

    /** Lines without {@code =}, or with an empty key or value, are skipped. Keys and values are trimmed. */
    public static Map<String, String> parse(String[] entries) {
        Map<String, String> out = new HashMap<>();
        if (entries == null) {
            return out;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = entry.substring(0, eq).trim();
            String value = entry.substring(eq + 1).trim();
            if (!key.isEmpty() && !value.isEmpty()) {
                out.put(key, value);
            }
        }
        return out;
    }

    /** Dimension ids as ints; non-numeric keys are skipped. */
    public static Map<Integer, String> parseDimensions(String[] entries) {
        Map<Integer, String> out = new HashMap<>();
        for (Map.Entry<String, String> e : parse(entries).entrySet()) {
            try {
                out.put(Integer.parseInt(e.getKey()), e.getValue());
            } catch (NumberFormatException ignored) {
                // bad dimension id: skipped
            }
        }
        return out;
    }

    /**
     * {@code stage=value} lines where one stage may appear on several lines. Blank or malformed lines are skipped;
     * a repeated pair is kept once. Order of first appearance is kept.
     */
    public static Map<String, List<String>> parseMulti(String[] entries) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (entries == null) {
            return out;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = entry.substring(0, eq).trim();
            String value = entry.substring(eq + 1).trim();
            if (key.isEmpty() || value.isEmpty()) {
                continue;
            }
            List<String> values = out.get(key);
            if (values == null) {
                values = new ArrayList<>();
                out.put(key, values);
            }
            if (!values.contains(value)) {
                values.add(value);
            }
        }
        return out;
    }

    /**
     * {@code key=a,b} lines; values are split on commas, trimmed, de-duplicated, and several lines for one key are
     * merged. Blank or malformed lines are skipped.
     */
    public static Map<String, List<String>> parseLists(String[] entries) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (entries == null) {
            return out;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = entry.substring(0, eq).trim();
            if (key.isEmpty()) {
                continue;
            }
            for (String part : entry.substring(eq + 1).split(",")) {
                String value = part.trim();
                if (value.isEmpty()) {
                    continue;
                }
                List<String> values = out.get(key);
                if (values == null) {
                    values = new ArrayList<>();
                    out.put(key, values);
                }
                if (!values.contains(value)) {
                    values.add(value);
                }
            }
        }
        return out;
    }

    /** {@code stage=title|subtitle|chat|sound}; missing parts are empty strings. */
    public static Map<String, String[]> parseAnnouncements(String[] lines) {
        Map<String, String[]> out = new HashMap<>();
        if (lines == null) {
            return out;
        }
        for (String line : lines) {
            if (line == null) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String stage = line.substring(0, eq).trim();
            String[] split = line.substring(eq + 1).split("\\|", -1);
            String[] parts = {"", "", "", ""};
            for (int i = 0; i < 4 && i < split.length; i++) {
                parts[i] = split[i].trim();
            }
            if (!stage.isEmpty()) {
                out.put(stage, parts);
            }
        }
        return out;
    }

    /** {@code stage=number}; non-numeric amounts are skipped. */
    public static Map<String, Double> parseDoubles(String[] lines) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : parse(lines).entrySet()) {
            try {
                out.put(e.getKey(), Double.parseDouble(e.getValue()));
            } catch (NumberFormatException ignored) {
                // bad amount: skipped
            }
        }
        return out;
    }

    /** {@code stage=integer}; non-integer amounts are skipped. */
    public static Map<String, Integer> parseInts(String[] lines) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : parse(lines).entrySet()) {
            try {
                out.put(e.getKey(), Integer.parseInt(e.getValue()));
            } catch (NumberFormatException ignored) {
                // bad amount: skipped
            }
        }
        return out;
    }
}
