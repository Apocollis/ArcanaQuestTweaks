package com.apocollis.aqtweaks.comfort.home;

/** Runtime values for player homes; filled from {@code aqtweaks_comfort_settings.json} ({@code home_*} keys). */
public final class HomeConfig {

    public static boolean enabled = true;
    /** Report every home to Chunk Steward (API 7) as a stage 2 hotspot and stop its bed guessing. */
    public static boolean registerChunkStewardHotspots = true;
    public static int maxCells = 12000;
    public static int fillCellsPerTick = 400;
    public static int recheckMinutes = 10;
    public static int rebuildCooldownTicks = 100;
    /** A dirty home waits for this many ticks without a block change inside it before it rebuilds. */
    public static int rebuildQuietTicks = 100;
    /** Longest a dirty home waits through constant edits before it rebuilds anyway. */
    public static int rebuildMaxDeferTicks = 1200;
    /** Tell the owner when the home fill ends as a box and where it is open. */
    public static boolean leakMessage = true;
    /** "either" (sheltered or furnished) or "both". */
    public static String qualifyMode = "either";
    /** Comfort pieces (not counting the bed) that make a build a home without shelter. */
    public static int minPieces = 3;
    public static int fallbackRadius = 12;
    public static int fallbackDown = 6;
    public static int fallbackUp = 8;
    /** A player this close (horizontal, plus 16 vertical) to an unbuilt home's bed starts its build. */
    public static int triggerRange = 24;
    public static String nameFormat = HomeNames.DEFAULT_FORMAT;
    public static int doorRayRange = 16;
    public static double doorExteriorFraction = 0.70;
    public static double doorInteriorFraction = 0.30;
    public static int doorProbeCells = 3000;
    public static int maxDoors = 24;

    private HomeConfig() {}

    public static HomeFiller.DoorSettings doorSettings() {
        HomeFiller.DoorSettings s = new HomeFiller.DoorSettings();
        s.rayRange = doorRayRange;
        s.exteriorFraction = doorExteriorFraction;
        s.interiorFraction = doorInteriorFraction;
        s.probeCells = doorProbeCells;
        s.maxDoors = maxDoors;
        return s;
    }

    public static long recheckTicks() {
        return Math.max(1, recheckMinutes) * 1200L;
    }
}
