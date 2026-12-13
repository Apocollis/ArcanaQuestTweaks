package com.apocollis.aqtweaks.rarity;

/** Pure formatting of the hotbar name popup (no Minecraft types, unit tested). */
public final class RarityHotbarFormat {
    private RarityHotbarFormat() {}

    public enum Style { OFF, MYTHIC_ONLY, ALL_TIERS }

    /** Parses the config value; unknown or empty gives {@code ALL_TIERS}. */
    public static Style parse(String raw) {
        if (raw == null) return Style.ALL_TIERS;
        String s = raw.trim().toUpperCase(java.util.Locale.ROOT);
        for (Style v : Style.values()) {
            if (v.name().equals(s)) return v;
        }
        return Style.ALL_TIERS;
    }

    /** Removes every section-sign code ({@code section + one character}) from {@code s}. */
    public static String stripCodes(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == RarityColors.SECTION && i + 1 < s.length()) {
                i++;
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * @param name       the popup text, possibly starting with the italic code of a renamed item
     * @param tier       the stack's tier
     * @param tierColor  the tier's color code character
     * @param italic     true when the name starts with the italic code (kept in front)
     * @return the text to draw; {@code name} itself when the style leaves this tier alone
     */
    public static String format(String name, RarityTier tier, char tierColor, Style style, long timeMs, boolean animated) {
        if (name == null || name.isEmpty() || style == Style.OFF || tier == null) return name;
        boolean mythic = tier == RarityTier.MYTHIC;
        if (style == Style.MYTHIC_ONLY && !mythic) return name;
        if (!mythic && tier == RarityTier.COMMON) return name;
        boolean italic = name.startsWith(RarityColors.SECTION + "o");
        String plain = stripCodes(name);
        if (plain.isEmpty()) return name;
        String lead = italic ? RarityColors.SECTION + "o" : "";
        if (mythic) return lead + RarityRainbow.apply(plain, timeMs, animated);
        return RarityColors.SECTION + String.valueOf(tierColor) + lead + plain;
    }
}
