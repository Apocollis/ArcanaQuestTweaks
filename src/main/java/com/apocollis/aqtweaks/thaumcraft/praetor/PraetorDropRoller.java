package com.apocollis.aqtweaks.thaumcraft.praetor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Rolls the Praetor's extra drops, pure (no items): which armor pieces, in what condition, and the counts. */
public final class PraetorDropRoller {

    public enum Condition { BROKEN, WORN, PLAIN }

    public static final class Piece {
        public final int slot;
        public final Condition condition;
        /** For WORN: the remaining durability fraction in the worn range. */
        public final double wornFraction;

        Piece(int slot, Condition condition, double wornFraction) {
            this.slot = slot;
            this.condition = condition;
            this.wornFraction = wornFraction;
        }
    }

    public static final class Params {
        public int pieces = 4;
        public double pieceChance = 0.75D;
        public double lootingPieceBonus = 0.05D;
        public double brokenShare = 0.50D;
        public double wornShare = 0.25D;
        public int wornMinPercent = 11;
        public int wornMaxPercent = 25;
        public int seedMin = 2;
        public int seedMax = 4;
        public int lootingSeedMaxBonus = 1;
        public int grainCount = 1;
        public double lootingGrainChance = 0.10D;
    }

    public static final class Plan {
        public final List<Piece> pieces = new ArrayList<>();
        public int grain;
        public int seeds;
    }

    private PraetorDropRoller() {}

    /** {@code n} distinct indexes out of {@code size}, uniformly (the foci to drop; no Looting). */
    public static List<Integer> pickDistinct(Random rand, int size, int n) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            all.add(i);
        }
        java.util.Collections.shuffle(all, rand);
        return new ArrayList<>(all.subList(0, Math.max(0, Math.min(n, size))));
    }

    public static Plan roll(Random rand, int looting, Params p) {
        int level = Math.max(0, looting);
        Plan plan = new Plan();
        double chance = Math.min(1.0D, p.pieceChance + p.lootingPieceBonus * level);
        for (int slot = 0; slot < p.pieces; slot++) {
            if (rand.nextDouble() >= chance) {
                continue;
            }
            double x = rand.nextDouble();
            Condition c = x < p.brokenShare ? Condition.BROKEN : x < p.brokenShare + p.wornShare ? Condition.WORN : Condition.PLAIN;
            double worn = 0.0D;
            if (c == Condition.WORN) {
                int lo = Math.min(p.wornMinPercent, p.wornMaxPercent);
                int hi = Math.max(p.wornMinPercent, p.wornMaxPercent);
                worn = (lo + rand.nextInt(hi - lo + 1)) / 100.0D;
            }
            plan.pieces.add(new Piece(slot, c, worn));
        }
        int grain = p.grainCount;
        double extra = Math.min(1.0D, p.lootingGrainChance * level);
        if (extra > 0.0D && rand.nextDouble() < extra) {
            grain++;
        }
        plan.grain = grain;
        int max = Math.max(p.seedMin, p.seedMax + p.lootingSeedMaxBonus * level);
        plan.seeds = p.seedMin + rand.nextInt(max - p.seedMin + 1);
        return plan;
    }
}
