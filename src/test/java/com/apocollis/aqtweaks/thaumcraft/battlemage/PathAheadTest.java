package com.apocollis.aqtweaks.thaumcraft.battlemage;

import static com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell.DROP;
import static com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell.HAZARD;
import static com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell.LIQUID;
import static com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell.WALKABLE;
import static com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell.WALL;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell;
import com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Result;
import com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Verdict;
import org.junit.jupiter.api.Test;

class PathAheadTest {

    private static Result run(int lookAhead, Cell... c) {
        return PathAhead.analyze(c, lookAhead, 3, 8);
    }

    @Test
    void clearGroundIsClear() {
        assertEquals(Verdict.CLEAR, run(4, WALKABLE, WALKABLE, WALKABLE, WALKABLE, WALKABLE).verdict);
    }

    @Test
    void lavaAheadWithLandingBeyond() {
        Result r = run(4, WALKABLE, HAZARD, HAZARD, WALKABLE, WALKABLE);
        assertEquals(Verdict.HAZARD, r.verdict);
        assertEquals(1, r.start);
        assertEquals(2, r.run);
        assertEquals(3, r.landing);
    }

    @Test
    void hazardBeyondTheLookAheadIsIgnored() {
        assertEquals(Verdict.CLEAR, run(2, WALKABLE, WALKABLE, HAZARD, WALKABLE).verdict);
    }

    @Test
    void gapWithLandingIsAnObstacle() {
        Result r = run(4, WALKABLE, DROP, DROP, DROP, WALKABLE);
        assertEquals(Verdict.OBSTACLE, r.verdict);
        assertEquals(4, r.landing);
    }

    @Test
    void shortWallIsBypassedThickWallIsNot() {
        assertEquals(3, run(4, WALKABLE, WALL, WALL, WALL, WALKABLE, WALKABLE).run);
        assertEquals(4, run(4, WALKABLE, WALL, WALL, WALL, WALKABLE).landing);
        assertEquals(-1, run(4, WALKABLE, WALL, WALL, WALL, WALL, WALKABLE).landing);
    }

    @Test
    void oneBlockOfShallowWaterIsWalkedThrough() {
        assertEquals(Verdict.CLEAR, run(4, WALKABLE, LIQUID, WALKABLE, WALKABLE).verdict);
    }

    @Test
    void twoBlocksOfWaterIsAnObstacle() {
        Result r = run(4, WALKABLE, LIQUID, LIQUID, WALKABLE);
        assertEquals(Verdict.OBSTACLE, r.verdict);
        assertEquals(3, r.landing);
    }

    @Test
    void oneBlockOfLavaIsStillAHazard() {
        assertEquals(Verdict.HAZARD, run(4, WALKABLE, HAZARD, WALKABLE).verdict);
    }

    @Test
    void noLandingWhenTheRunReachesTheEndOrIsTooWide() {
        assertEquals(-1, run(4, WALKABLE, DROP, DROP, DROP).landing);
        assertEquals(-1, PathAhead.analyze(new Cell[] {DROP, DROP, DROP, DROP, DROP, DROP, DROP, DROP, DROP, WALKABLE}, 4, 3, 8).landing);
    }

    @Test
    void hazardBehindThePlayerIsNotConsidered() {
        assertEquals(Verdict.CLEAR, run(4, WALKABLE, WALKABLE, WALKABLE, WALKABLE).verdict);
    }
}
