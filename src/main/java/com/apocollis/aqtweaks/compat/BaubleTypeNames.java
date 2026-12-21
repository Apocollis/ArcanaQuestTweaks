package com.apocollis.aqtweaks.compat;

import java.util.Locale;

/** Name matching for the BaublesEX legacy-type fallback. Pure, so it can be tested without Baubles on the classpath. */
public final class BaubleTypeNames {

    private BaubleTypeNames() {}

    /** True when {@code name} (any case) equals one of the legacy enum constant names. */
    public static boolean isLegacy(String name, String[] legacyNames) {
        if (name == null) {
            return false;
        }
        String upper = name.toUpperCase(Locale.ROOT);
        for (String legacy : legacyNames) {
            if (legacy.equals(upper)) {
                return true;
            }
        }
        return false;
    }
}
