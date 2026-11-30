package com.apocollis.aqtweaks.thaumcraft.praetor;

/**
 * The Crimson Praetor's decision, pure: what it does this check, given what it can see. One teleport or heal action per
 * check, plus an independent ranged shot, so it can fire at a player in the cast band while it is also in melee.
 */
public final class PraetorPlanner {

    public enum Move { NONE, HEAL, ESCAPE_BLINK, STRIKE_BLINK, REPOSITION_BLINK }

    /** Tuning read once per check. */
    public static final class Tuning {
        public double castMin = 8.0D;
        public double castMax = 24.0D;
        public double meleeReach = 3.5D;
        public double healFraction = 0.65D;
        public double escapeFraction = 0.30D;
        public double strikeChance = 0.35D;
    }

    /** What the Praetor sees. {@code castDist} is NaN when there is no player to shoot at. */
    public static final class Input {
        public double dist;
        public boolean los;
        public double healthFraction = 1.0D;
        public boolean shieldUp;
        public boolean blinkReady;
        public boolean repositionDue;
        public int healCharges;
        public boolean stunned;
        /** A uniform 0..1 roll for the strike blink. */
        public double roll = 1.0D;
        public double castDist = Double.NaN;
        public boolean castLos;
        public boolean castReady;
    }

    public static final class Plan {
        public final Move move;
        public final boolean cast;

        Plan(Move move, boolean cast) {
            this.move = move;
            this.cast = cast;
        }
    }

    private PraetorPlanner() {}

    public static Plan decide(Input in, Tuning t) {
        if (in.stunned) {
            return new Plan(Move.NONE, false);
        }
        Move move = Move.NONE;
        if (in.healthFraction <= t.healFraction && in.healCharges > 0) {
            move = Move.HEAL;
        } else if (in.healthFraction <= t.escapeFraction && !in.shieldUp && in.blinkReady && in.dist < t.castMin) {
            move = Move.ESCAPE_BLINK;
        } else if (in.blinkReady && in.los && in.dist > t.meleeReach && in.dist < t.castMin && in.roll < t.strikeChance) {
            move = Move.STRIKE_BLINK;
        } else if (in.blinkReady && in.repositionDue && in.dist > t.castMax) {
            move = Move.REPOSITION_BLINK;
        }
        boolean cast = move != Move.HEAL && in.castReady && in.castLos && !Double.isNaN(in.castDist)
                && in.castDist >= t.castMin && in.castDist <= t.castMax;
        return new Plan(move, cast);
    }
}
