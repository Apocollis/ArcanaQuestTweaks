package com.apocollis.aqtweaks.gear;

/** Pure maths for the gear stat overrides (see docs/gear-stats.md). Slot index order: head 0, chest 1, legs 2, feet 3. */
public final class GearMath {
    /** Vanilla armor durability multipliers by slot index; the chestplate (16) is the reference. */
    private static final int[] SLOT_DURABILITY = {11, 16, 15, 13};
    private static final int[] VANILLA_WEIGHTS = {3, 8, 6, 3};

    private GearMath() {}

    /** Splits a set total over the four slots in the ratio of {@code weights}; the rounding remainder goes to the chestplate. */
    public static int[] split(int total, int[] weights) {
        int sum = 0;
        for (int w : weights) sum += Math.max(0, w);
        int[] w = sum > 0 ? weights : VANILLA_WEIGHTS;
        sum = 0;
        for (int v : w) sum += Math.max(0, v);
        int[] out = new int[4];
        int assigned = 0;
        for (int i = 0; i < 4; i++) {
            out[i] = (int) Math.round((double) total * Math.max(0, w[i]) / sum);
            assigned += out[i];
        }
        out[1] += total - assigned;
        if (out[1] < 0) out[1] = 0;
        return out;
    }

    /** Max durability of one armor slot from the chestplate value (vanilla ratio 11:16:15:13). */
    public static int pieceDurability(int chestDurability, int slotIndex) {
        return (int) Math.round((double) chestDurability * SLOT_DURABILITY[slotIndex] / SLOT_DURABILITY[1]);
    }

    /** Multiplier that takes {@code current} to {@code target}; 1 when either is not usable. */
    public static double factor(double target, double current) {
        if (!(current > 0) || !(target > 0) || Double.isNaN(target) || Double.isNaN(current)) return 1.0;
        return target / current;
    }

    /**
     * New flat (operation 0) sum for an attribute whose displayed value is {@code base + sum}: for a target shown value
     * {@code shown}, the modifiers must add up to {@code shown - base}.
     */
    public static double targetSum(double shown, double base) {
        return shown - base;
    }
}
