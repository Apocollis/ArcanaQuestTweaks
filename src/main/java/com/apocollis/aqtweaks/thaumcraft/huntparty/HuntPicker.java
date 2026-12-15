package com.apocollis.aqtweaks.thaumcraft.huntparty;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The pure rules of the Cultist Hunt: the party lists, which party arrives, how far away and whether the area is full. */
public final class HuntPicker {
    private HuntPicker() {}

    /** Parses {@code entityRegistryId=count} lines into one id per member, in list order; malformed lines are skipped. */
    public static List<String> expand(String[] lines) {
        List<String> out = new ArrayList<>();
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
            String id = line.substring(0, eq).trim();
            if (!id.matches("[a-z0-9_]+:[a-z0-9_]+")) {
                continue;
            }
            int count;
            try {
                count = Integer.parseInt(line.substring(eq + 1).trim());
            } catch (NumberFormatException e) {
                continue;
            }
            for (int i = 0; i < Math.max(0, Math.min(count, 32)); i++) {
                out.add(id);
            }
        }
        return out;
    }

    /**
     * The members that arrive: the hunted list before {@code empowered}; from then on the empowered list, except that with
     * probability {@code battlemageChance} the whole party is the single battlemage. The roll is made once, here.
     */
    public static List<String> party(Random rnd, boolean empowered, List<String> hunted, List<String> empoweredList,
            String battlemage, double battlemageChance) {
        if (!empowered) {
            return new ArrayList<>(hunted);
        }
        if (battlemage != null && !battlemage.isEmpty() && battlemageChance > 0.0D && rnd.nextDouble() < battlemageChance) {
            List<String> mage = new ArrayList<>();
            mage.add(battlemage);
            return mage;
        }
        return new ArrayList<>(empoweredList);
    }

    /** A portal distance between {@code min} and {@code max} blocks (swapped if given the wrong way round). */
    public static double distance(Random rnd, double min, double max) {
        double lo = Math.min(min, max);
        double hi = Math.max(min, max);
        return lo + rnd.nextDouble() * (hi - lo);
    }

    /** True when {@code near} cult mobs already stand around the player, so no new party opens. */
    public static boolean capReached(int near, int cap) {
        return near >= Math.max(1, cap);
    }
}
