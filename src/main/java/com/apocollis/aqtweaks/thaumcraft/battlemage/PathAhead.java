package com.apocollis.aqtweaks.thaumcraft.battlemage;

/**
 * The pure look-ahead rule behind the bypass blink: given the kind of each column along a heading (nearest first), is
 * there a hazard or obstacle close enough to matter, and where is the first standable column beyond it? No Minecraft types,
 * so it is unit tested without a world.
 */
public final class PathAhead {

    /** What one column along the heading is like. */
    public enum Cell {
        /** Solid ground with room to stand (up to a one block step). */
        WALKABLE,
        /** Lava, fire, magma, cactus or a non-water liquid: harmful to stand in or on. */
        HAZARD,
        /** Plain water. */
        LIQUID,
        /** No ground within the drop limit below: a pit or gap. */
        DROP,
        /** Blocked at the feet and head, too tall to step onto. */
        WALL
    }

    public enum Verdict { CLEAR, HAZARD, OBSTACLE }

    /** The answer: what is ahead, how many columns it spans and the index of the first standable column beyond it. */
    public static final class Result {
        public final Verdict verdict;
        /** Index (0 = one block ahead) of the first bad column; -1 when clear. */
        public final int start;
        public final int run;
        /** Index of the first {@link Cell#WALKABLE} column after the run, or -1 when none within reach or the run is too big. */
        public final int landing;

        Result(Verdict verdict, int start, int run, int landing) {
            this.verdict = verdict;
            this.start = start;
            this.run = run;
            this.landing = landing;
        }
    }

    static final Result CLEAR = new Result(Verdict.CLEAR, -1, 0, -1);

    private PathAhead() {}

    /**
     * @param cells     column kinds along the heading, index 0 one block ahead
     * @param lookAhead only a bad column starting within this many columns counts
     * @param maxWall   most {@link Cell#WALL} columns in a run that is still blinked past
     * @param maxGap    longest run of non-walkable columns that is still blinked past
     */
    public static Result analyze(Cell[] cells, int lookAhead, int maxWall, int maxGap) {
        int limit = Math.min(lookAhead, cells.length);
        for (int i = 0; i < limit; i++) {
            if (cells[i] == Cell.WALKABLE) {
                continue;
            }
            int j = i;
            int walls = 0;
            boolean hazard = false;
            boolean onlyLiquid = true;
            while (j < cells.length && cells[j] != Cell.WALKABLE) {
                if (cells[j] == Cell.WALL) {
                    walls++;
                }
                if (cells[j] == Cell.HAZARD) {
                    hazard = true;
                }
                if (cells[j] != Cell.LIQUID) {
                    onlyLiquid = false;
                }
                j++;
            }
            int run = j - i;
            if (onlyLiquid && run == 1) {
                i = j - 1; // one block of shallow water is walked through
                continue;
            }
            boolean fits = run <= maxGap && walls <= maxWall;
            int landing = j < cells.length && fits ? j : -1;
            return new Result(hazard ? Verdict.HAZARD : Verdict.OBSTACLE, i, run, landing);
        }
        return CLEAR;
    }
}
