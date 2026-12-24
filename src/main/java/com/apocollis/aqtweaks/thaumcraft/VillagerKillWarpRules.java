package com.apocollis.aqtweaks.thaumcraft;

/** Pure rules for the villager kill warp (plan 20261224-0930): who is a victim, and when the message may repeat. */
public final class VillagerKillWarpRules {

    private VillagerKillWarpRules() {
    }

    /** True when {@code entityId} is on the victim list and a baby is allowed (or the victim is an adult). */
    public static boolean isVictim(String entityId, boolean child, boolean countBabies, String[] victims) {
        if (entityId == null || victims == null) return false;
        if (child && !countBabies) return false;
        for (String v : victims) {
            if (v != null && entityId.equalsIgnoreCase(v.trim())) return true;
        }
        return false;
    }

    /** True when the sound and chat line may play: never played before, or the cooldown has passed. */
    public static boolean messageDue(Long lastTick, long nowTick, int cooldownTicks) {
        return lastTick == null || cooldownTicks <= 0 || nowTick - lastTick >= cooldownTicks;
    }

    /** True when the award has any warp in it. */
    public static boolean hasWarp(int permanent, int normal, int temporary) {
        return permanent > 0 || normal > 0 || temporary > 0;
    }
}
