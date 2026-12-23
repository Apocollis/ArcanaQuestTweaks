package com.apocollis.aqtweaks.embers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LiveSparkChargeMathTest {

    @Test
    void speedOneAddsNothing() {
        for (int n = 0; n < 50; n++) assertEquals(0, LiveSparkChargeMath.extraTicks(n, 1.0D));
    }

    @Test
    void speedOnePointThreeAddsAboutThreeEveryTenTicks() {
        int total = 0;
        for (int n = 0; n < 100; n++) total += LiveSparkChargeMath.extraTicks(n, 1.3D);
        assertEquals(30, total);
    }

    @Test
    void neverAddsMoreThanOneTickAtSpeedsBelowTwo() {
        for (int n = 0; n < 200; n++) {
            int e = LiveSparkChargeMath.extraTicks(n, 1.9D);
            assertEquals(true, e == 0 || e == 1);
        }
    }

    @Test
    void doubleSpeedAddsOneEveryTick() {
        for (int n = 0; n < 20; n++) assertEquals(1, LiveSparkChargeMath.extraTicks(n, 2.0D));
    }
}
