package com.apocollis.aqtweaks.thaumcraft.praetor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class PraetorDropRollerTest {

    @Test
    void pieceChanceAndConditionSplitOverManyKills() {
        PraetorDropRoller.Params p = new PraetorDropRoller.Params();
        Random r = new Random(7);
        int kills = 20000;
        int pieces = 0;
        int broken = 0;
        int worn = 0;
        int plain = 0;
        for (int i = 0; i < kills; i++) {
            for (PraetorDropRoller.Piece piece : PraetorDropRoller.roll(r, 0, p).pieces) {
                pieces++;
                switch (piece.condition) {
                    case BROKEN: broken++; break;
                    case WORN: worn++; assertTrue(piece.wornFraction >= 0.11D && piece.wornFraction <= 0.25D); break;
                    default: plain++; break;
                }
            }
        }
        assertEquals(0.75D, pieces / (double) (kills * 4), 0.01D);
        assertEquals(0.50D, broken / (double) pieces, 0.01D);
        assertEquals(0.25D, worn / (double) pieces, 0.01D);
        assertEquals(0.25D, plain / (double) pieces, 0.01D);
    }

    @Test
    void lootingRaisesChanceWithACapAndWidensSeeds() {
        PraetorDropRoller.Params p = new PraetorDropRoller.Params();
        Random r = new Random(3);
        int pieces3 = 0;
        int maxSeeds = 0;
        int minSeeds = 99;
        int kills = 20000;
        int grain2 = 0;
        for (int i = 0; i < kills; i++) {
            PraetorDropRoller.Plan plan = PraetorDropRoller.roll(r, 3, p);
            pieces3 += plan.pieces.size();
            maxSeeds = Math.max(maxSeeds, plan.seeds);
            minSeeds = Math.min(minSeeds, plan.seeds);
            if (plan.grain == 2) {
                grain2++;
            }
        }
        assertEquals(0.90D, pieces3 / (double) (kills * 4), 0.01D);
        assertEquals(2, minSeeds);
        assertEquals(7, maxSeeds);
        assertEquals(0.30D, grain2 / (double) kills, 0.02D);
        p.pieceChance = 0.98D;
        PraetorDropRoller.Plan capped = PraetorDropRoller.roll(new Random(1), 10, p);
        assertTrue(capped.pieces.size() <= 4);
    }

    @Test
    void pickDistinctGivesTwoDifferentFociAtRandom() {
        Random r = new Random(11);
        int[] hits = new int[4];
        for (int i = 0; i < 8000; i++) {
            java.util.List<Integer> picks = PraetorDropRoller.pickDistinct(r, 4, 2);
            assertEquals(2, picks.size());
            assertTrue(!picks.get(0).equals(picks.get(1)));
            for (int p : picks) {
                hits[p]++;
            }
        }
        for (int h : hits) {
            assertEquals(0.5D, h / 8000.0D, 0.03D);
        }
        assertEquals(0, PraetorDropRoller.pickDistinct(r, 0, 2).size());
        assertEquals(1, PraetorDropRoller.pickDistinct(r, 1, 2).size());
    }

    @Test
    void lootingZeroIsTheBase() {
        PraetorDropRoller.Params p = new PraetorDropRoller.Params();
        Random r = new Random(5);
        for (int i = 0; i < 500; i++) {
            PraetorDropRoller.Plan plan = PraetorDropRoller.roll(r, 0, p);
            assertEquals(1, plan.grain);
            assertTrue(plan.seeds >= 2 && plan.seeds <= 4);
        }
    }
}
