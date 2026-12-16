package com.apocollis.aqtweaks.questing;

import java.util.Locale;

/** Pure helper for the Game Stage quest task: Game Stages names are lowercase, so the task trims and lowercases. */
public final class StageNames {

    private StageNames() {}

    public static String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }
}
