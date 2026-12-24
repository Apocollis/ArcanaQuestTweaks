package com.apocollis.aqtweaks.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Logs a swallowed fallback error once per call site. Several worldgen and environment helpers wrap calls into other
 * mods' blocks and reflection in a catch that falls back silently; this keeps the fallback but leaves one log line (with
 * the stack) the first time a site fails, so a real fault is visible. Safe from any thread.
 */
public final class LogOnce {

    private static final Logger LOGGER = LogManager.getLogger("AQTweaks");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private LogOnce() {}

    /** Logs {@code t} at WARN the first time {@code site} reports, and never again for that site. */
    public static void warn(String site, Throwable t) {
        if (SEEN.add(site)) {
            LOGGER.warn("[{}] fallback used after an error (logged once): {}", site, t.toString(), t);
        }
    }
}
