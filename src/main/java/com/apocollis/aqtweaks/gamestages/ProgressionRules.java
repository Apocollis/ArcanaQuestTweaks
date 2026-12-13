package com.apocollis.aqtweaks.gamestages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Parsed progression tables. Pure (no Minecraft types), so the parsing is unit tested. */
public final class ProgressionRules {

    /** {@code stage=all(a,b)} or {@code stage=any(a,b)}. */
    public static final class Composite {
        public final String stage;
        public final boolean all;
        public final List<String> inputs;

        Composite(String stage, boolean all, List<String> inputs) {
            this.stage = stage;
            this.all = all;
            this.inputs = inputs;
        }

        public boolean satisfied(Predicate<String> has) {
            if (inputs.isEmpty()) {
                return false;
            }
            for (String input : inputs) {
                boolean held = has.test(input);
                if (all && !held) {
                    return false;
                }
                if (!all && held) {
                    return true;
                }
            }
            return all;
        }
    }

    public final Map<String, List<String>> kills;
    public final Map<String, List<String>> obtains;
    public final Map<String, List<String>> consumes;
    public final Map<String, List<String>> events;
    public final Map<String, List<String>> biomes;
    public final Map<String, List<String>> prerequisites;
    public final Map<String, List<String>> advancements;
    public final Map<String, List<String>> research;
    public final List<Composite> composites;

    public ProgressionRules(String[] kill, String[] obtain, String[] consume, String[] event, String[] biome,
                            String[] composite, String[] prerequisite, String[] advancement, String[] researchTriggers) {
        this.kills = StageMaps.parseLists(kill);
        this.obtains = StageMaps.parseLists(obtain);
        this.consumes = StageMaps.parseLists(consume);
        this.events = StageMaps.parseLists(event);
        this.biomes = StageMaps.parseLists(biome);
        this.prerequisites = StageMaps.parseLists(prerequisite);
        this.advancements = StageMaps.parseLists(advancement);
        this.research = StageMaps.parseLists(researchTriggers);
        this.composites = parseComposites(composite);
    }

    public static List<Composite> parseComposites(String[] lines) {
        List<Composite> out = new ArrayList<>();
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
            String rule = line.substring(eq + 1).trim();
            boolean all;
            if (rule.startsWith("all(")) {
                all = true;
            } else if (rule.startsWith("any(")) {
                all = false;
            } else {
                continue;
            }
            int close = rule.lastIndexOf(')');
            if (stage.isEmpty() || close < 4) {
                continue;
            }
            List<String> inputs = new ArrayList<>();
            for (String part : rule.substring(4, close).split(",")) {
                String value = part.trim();
                if (!value.isEmpty() && !inputs.contains(value)) {
                    inputs.add(value);
                }
            }
            if (!inputs.isEmpty()) {
                out.add(new Composite(stage, all, Collections.unmodifiableList(inputs)));
            }
        }
        return out;
    }

    /** Stages listed for {@code key}, or an empty list. */
    public static List<String> get(Map<String, List<String>> map, String key) {
        List<String> value = key == null ? null : map.get(key);
        return value == null ? Collections.<String>emptyList() : value;
    }
}
