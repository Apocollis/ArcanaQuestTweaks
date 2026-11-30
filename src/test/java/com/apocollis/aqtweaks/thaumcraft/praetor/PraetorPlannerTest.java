package com.apocollis.aqtweaks.thaumcraft.praetor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PraetorPlannerTest {

    private final PraetorPlanner.Tuning t = new PraetorPlanner.Tuning();

    private PraetorPlanner.Input base() {
        PraetorPlanner.Input in = new PraetorPlanner.Input();
        in.dist = 12.0D;
        in.los = true;
        in.blinkReady = false;
        in.castDist = 12.0D;
        in.castLos = true;
        in.castReady = true;
        return in;
    }

    @Test
    void castsInsideTheBandOnly() {
        PraetorPlanner.Input in = base();
        assertTrue(PraetorPlanner.decide(in, t).cast);
        in.castDist = 7.9D;
        assertFalse(PraetorPlanner.decide(in, t).cast);
        in.castDist = 24.1D;
        assertFalse(PraetorPlanner.decide(in, t).cast);
        in.castDist = Double.NaN;
        assertFalse(PraetorPlanner.decide(in, t).cast);
    }

    @Test
    void castsWhileMeleeingAnotherPlayerInTheBand() {
        PraetorPlanner.Input in = base();
        in.dist = 2.0D;
        in.castDist = 15.0D;
        assertTrue(PraetorPlanner.decide(in, t).cast);
    }

    @Test
    void healFirstAndNoCastThatTick() {
        PraetorPlanner.Input in = base();
        in.healthFraction = 0.6D;
        in.healCharges = 1;
        PraetorPlanner.Plan plan = PraetorPlanner.decide(in, t);
        assertEquals(PraetorPlanner.Move.HEAL, plan.move);
        assertFalse(plan.cast);
        in.healCharges = 0;
        assertEquals(PraetorPlanner.Move.NONE, PraetorPlanner.decide(in, t).move);
    }

    @Test
    void escapeBlinkOnlyWithShieldDownAndAnEnemyClose() {
        PraetorPlanner.Input in = base();
        in.healthFraction = 0.25D;
        in.dist = 5.0D;
        in.blinkReady = true;
        in.shieldUp = true;
        assertFalse(PraetorPlanner.decide(in, t).move == PraetorPlanner.Move.ESCAPE_BLINK);
        in.shieldUp = false;
        assertEquals(PraetorPlanner.Move.ESCAPE_BLINK, PraetorPlanner.decide(in, t).move);
        in.dist = 12.0D;
        assertFalse(PraetorPlanner.decide(in, t).move == PraetorPlanner.Move.ESCAPE_BLINK);
    }

    @Test
    void strikeBlinkBetweenMeleeReachAndCastMin() {
        PraetorPlanner.Input in = base();
        in.blinkReady = true;
        in.dist = 6.0D;
        in.roll = 0.1D;
        assertEquals(PraetorPlanner.Move.STRIKE_BLINK, PraetorPlanner.decide(in, t).move);
        in.roll = 0.9D;
        assertEquals(PraetorPlanner.Move.NONE, PraetorPlanner.decide(in, t).move);
        in.roll = 0.1D;
        in.dist = 3.0D;
        assertEquals(PraetorPlanner.Move.NONE, PraetorPlanner.decide(in, t).move);
        in.dist = 9.0D;
        assertEquals(PraetorPlanner.Move.NONE, PraetorPlanner.decide(in, t).move);
    }

    @Test
    void repositionOnlyBeyondCastMaxAndDue() {
        PraetorPlanner.Input in = base();
        in.blinkReady = true;
        in.dist = 30.0D;
        in.repositionDue = true;
        assertEquals(PraetorPlanner.Move.REPOSITION_BLINK, PraetorPlanner.decide(in, t).move);
        in.repositionDue = false;
        assertEquals(PraetorPlanner.Move.NONE, PraetorPlanner.decide(in, t).move);
    }

    @Test
    void stunnedDoesNothing() {
        PraetorPlanner.Input in = base();
        in.stunned = true;
        in.healthFraction = 0.1D;
        in.healCharges = 2;
        PraetorPlanner.Plan plan = PraetorPlanner.decide(in, t);
        assertEquals(PraetorPlanner.Move.NONE, plan.move);
        assertFalse(plan.cast);
    }
}
