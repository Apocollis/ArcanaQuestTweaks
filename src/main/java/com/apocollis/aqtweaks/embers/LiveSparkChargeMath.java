package com.apocollis.aqtweaks.embers;

/** Pure rule of Live Spark's charge speed (plan 20261222-2300). */
public final class LiveSparkChargeMath {

    private LiveSparkChargeMath() {}

    /**
     * Extra use ticks to add on the {@code n}th tick (0 based) of a charge at {@code speed} (1.3 = 30% faster): the
     * whole-number steps of {@code n x (speed - 1)}, so client and server agree and the total over a charge is exact.
     */
    public static int extraTicks(int n, double speed) {
        double f = Math.max(0.0D, speed - 1.0D);
        if (f <= 0.0D || n < 0) return 0;
        return (int) (Math.floor((n + 1) * f + 1e-9) - Math.floor(n * f + 1e-9));
    }
}
