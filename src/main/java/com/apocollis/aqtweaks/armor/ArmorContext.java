package com.apocollis.aqtweaks.armor;

/** Per-hit state handed from the EntityLivingBase mixin to the CombatRules mixin (one hit at a time per thread). */
public final class ArmorContext {
    public static final int NONE = 0, ARMOR_SCALED = 1, BYPASS = 2, VANILLA = 3;

    public static final class State {
        public double bonusArmor;
        public int enchantMode = NONE;
    }

    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private ArmorContext() {}

    public static State get() { return STATE.get(); }

    public static void clear() {
        State s = STATE.get();
        s.bonusArmor = 0;
        s.enchantMode = NONE;
    }
}
