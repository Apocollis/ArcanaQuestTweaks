package com.apocollis.aqtweaks.dualwield;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DualWieldConfig;

/** Pure dual wield rules (plan 20261222-1700): who may pair, the speed table and the offhand cooldown. */
public final class OffhandRules {

    /** Weapon category; NONE is an empty hand or an item that is not a weapon. */
    public enum Cat {
        NONE, LIGHT, MEDIUM, HEAVY
    }

    /** Attack speed factors of a pair: the main hand and the offhand. */
    public static final class Speed {
        public final double main;
        public final double off;

        public Speed(double main, double off) {
            this.main = main;
            this.off = off;
        }
    }

    private OffhandRules() {}

    public static Cat parseCat(String name, Cat fallback) {
        if (name == null) return fallback;
        try {
            return Cat.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /**
     * May this pair dual wield? The offhand weapon is light, or medium with the Twin Blades perk (or when it is not
     * needed); heavy is never allowed. The main hand holds a weapon no heavier than {@code maxMain}.
     */
    public static boolean pairAllowed(Cat main, Cat off, boolean twinBlades, boolean mediumNeedsPerk, Cat maxMain) {
        return denyReason(main, off, twinBlades, mediumNeedsPerk, maxMain) == Deny.NONE;
    }

    /** Why a pair may not dual wield (the refusal notice). NONE means the pair is allowed. */
    public enum Deny {
        NONE, NOT_A_PAIR, HEAVY_OFFHAND, MAIN_TOO_HEAVY, MEDIUM_NEEDS_PERK
    }

    /**
     * The one rule behind {@link #pairAllowed}: NOT_A_PAIR when either hand holds no weapon (nothing to explain), then a
     * heavy offhand, a main hand that is heavy or above {@code maxMain}, and a medium offhand that needs the perk.
     */
    public static Deny denyReason(Cat main, Cat off, boolean twinBlades, boolean mediumNeedsPerk, Cat maxMain) {
        if (main == Cat.NONE || off == Cat.NONE) return Deny.NOT_A_PAIR;
        if (off == Cat.HEAVY) return Deny.HEAVY_OFFHAND;
        if (main == Cat.HEAVY || main.ordinal() > maxMain.ordinal()) return Deny.MAIN_TOO_HEAVY;
        if (off == Cat.MEDIUM && mediumNeedsPerk && !twinBlades) return Deny.MEDIUM_NEEDS_PERK;
        return Deny.NONE;
    }

    /** Speed factors of a pair from the six configured values (main medium and offhand light, and so on). */
    public static Speed speed(Cat main, Cat off, double mlMain, double mlOff, double lmMain, double lmOff,
            double mmMain, double mmOff) {
        if (main == Cat.MEDIUM && off == Cat.LIGHT) return new Speed(mlMain, mlOff);
        if (main == Cat.LIGHT && off == Cat.MEDIUM) return new Speed(lmMain, lmOff);
        if (main == Cat.MEDIUM && off == Cat.MEDIUM) return new Speed(mmMain, mmOff);
        return new Speed(1.0D, 1.0D);
    }

    /** The configured speed factors of a pair. */
    public static Speed speed(Cat main, Cat off) {
        return speed(main, off, DualWieldConfig.speedMainMediumOffLightMain,
                DualWieldConfig.speedMainMediumOffLightOff, DualWieldConfig.speedMainLightOffMediumMain,
                DualWieldConfig.speedMainLightOffMediumOff, DualWieldConfig.speedMediumMediumMain,
                DualWieldConfig.speedMediumMediumOff);
    }

    /** Ticks between offhand swings: {@code 20 / (weapon attack speed x pair factor)}, rounded up, at least the floor. */
    public static int cooldownTicks(double weaponAttackSpeed, double pairFactor, int floorTicks) {
        double speed = Math.max(0.1D, weaponAttackSpeed * pairFactor);
        int ticks = (int) Math.ceil(20.0D / speed);
        return Math.max(Math.max(1, floorTicks), Math.min(200, ticks));
    }

    /** Attack speed of an item from its main-hand modifiers on the player's base of 4: add, then multiply. */
    public static double attackSpeed(double add, double multiplyBase, double multiplyTotalProduct) {
        return (4.0D + add) * (1.0D + multiplyBase) * multiplyTotalProduct;
    }
}
