package com.apocollis.aqtweaks.simpledifficulty;

/** Pure curve behind {@link DynamicModifierWetScaling}: the wet drop for a given dry temperature. */
public final class WetScaling {

    private WetScaling() {}

    /**
     * @return the temperature change from being wet at {@code dryTemp}: {@code neutralValue} inside the neutral band, eased
     *         toward {@code coldValue} at {@code coldThreshold} and below, and toward {@code hotValue} at
     *         {@code hotThreshold} and above (power 1 is linear, 2 quadratic)
     */
    public static double wetValue(double dryTemp, double neutralMin, double neutralMax, double neutralValue,
            double coldThreshold, double coldValue, double coldPower,
            double hotThreshold, double hotValue, double hotPower) {
        if (dryTemp >= neutralMin && dryTemp <= neutralMax) {
            return neutralValue;
        }
        if (dryTemp < neutralMin) {
            double span = neutralMin - coldThreshold;
            double t = span <= 0.0 ? 1.0 : clamp01((neutralMin - dryTemp) / span);
            return lerp(neutralValue, coldValue, Math.pow(t, coldPower));
        }
        double span = hotThreshold - neutralMax;
        double t = span <= 0.0 ? 1.0 : clamp01((dryTemp - neutralMax) / span);
        return lerp(neutralValue, hotValue, Math.pow(t, hotPower));
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
