package com.apocollis.aqtweaks.gear;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class GearMathTest {

    @Test
    void splitKeepsTheTotalAndTheMaterialRatio() {
        int[] diamond = GearMath.split(20, new int[] {3, 8, 6, 3});
        assertArrayEquals(new int[] {3, 8, 6, 3}, diamond);
        int[] scaled = GearMath.split(25, new int[] {3, 8, 6, 3});
        assertEquals(25, scaled[0] + scaled[1] + scaled[2] + scaled[3]);
        assertTrue(scaled[1] > scaled[2] && scaled[2] > scaled[0]);
        for (int total = 0; total <= 40; total++) {
            int[] s = GearMath.split(total, new int[] {2, 7, 5, 2});
            assertEquals(total, s[0] + s[1] + s[2] + s[3], "total " + total);
        }
    }

    @Test
    void splitFallsBackToVanillaWeights() {
        int[] s = GearMath.split(20, new int[] {0, 0, 0, 0});
        assertEquals(20, s[0] + s[1] + s[2] + s[3]);
        assertEquals(8, s[1]);
    }

    @Test
    void pieceDurabilityUsesTheVanillaRatio() {
        assertEquals(528, GearMath.pieceDurability(528, 1));
        assertEquals(363, GearMath.pieceDurability(528, 0));
        assertEquals(495, GearMath.pieceDurability(528, 2));
        assertEquals(429, GearMath.pieceDurability(528, 3));
    }

    @Test
    void factorIsTargetOverCurrentAndSafe() {
        assertEquals(1.5, GearMath.factor(9, 6), 1e-9);
        assertEquals(1.0, GearMath.factor(9, 0), 1e-9);
        assertEquals(1.0, GearMath.factor(Double.NaN, 6), 1e-9);
    }

    @Test
    void targetSumSubtractsThePlayerBase() {
        assertEquals(6.0, GearMath.targetSum(7.0, 1.0), 1e-9);
        assertEquals(-2.4, GearMath.targetSum(1.6, 4.0), 1e-9);
    }

    @Test
    void mapParsesBlanksAsNaNAndSkipsJunk() {
        Map<String, double[]> m = GearStatMap.parse(new String[] {
            "STEELEAF=1500,,8,1.6", "# comment", "bad line", " iron = 1 , 2 ", "x=a,b,c,d", ""}, 4);
        assertEquals(3, m.size());
        double[] s = m.get("STEELEAF");
        assertEquals(1500, s[0], 0);
        assertTrue(Double.isNaN(s[1]));
        assertEquals(8, s[2], 0);
        assertEquals(1.6, s[3], 1e-9);
        double[] iron = m.get("iron");
        assertEquals(1, iron[0], 0);
        assertEquals(2, iron[1], 0);
        assertTrue(Double.isNaN(iron[2]));
        assertTrue(Double.isNaN(m.get("x")[0]));
        assertTrue(!m.containsKey("bad line"));
    }
}
