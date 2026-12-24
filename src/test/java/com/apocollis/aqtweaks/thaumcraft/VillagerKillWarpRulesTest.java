package com.apocollis.aqtweaks.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VillagerKillWarpRulesTest {

    private static final String[] VICTIMS = {"minecraft:villager", "traders:wandering_trader"};

    @Test
    void listedEntitiesAreVictimsAndOthersAreNot() {
        assertTrue(VillagerKillWarpRules.isVictim("minecraft:villager", false, true, VICTIMS));
        assertTrue(VillagerKillWarpRules.isVictim("traders:wandering_trader", false, true, VICTIMS));
        assertTrue(VillagerKillWarpRules.isVictim("MINECRAFT:VILLAGER", false, true, VICTIMS));
        assertFalse(VillagerKillWarpRules.isVictim("minecraft:villager_golem", false, true, VICTIMS));
        assertFalse(VillagerKillWarpRules.isVictim("minecraft:zombie_villager", false, true, VICTIMS));
        assertFalse(VillagerKillWarpRules.isVictim(null, false, true, VICTIMS));
        assertFalse(VillagerKillWarpRules.isVictim("minecraft:villager", false, true, null));
    }

    @Test
    void babiesFollowTheOption() {
        assertTrue(VillagerKillWarpRules.isVictim("minecraft:villager", true, true, VICTIMS));
        assertFalse(VillagerKillWarpRules.isVictim("minecraft:villager", true, false, VICTIMS));
        assertTrue(VillagerKillWarpRules.isVictim("minecraft:villager", false, false, VICTIMS));
    }

    @Test
    void messageRepeatsOnlyAfterTheCooldown() {
        assertTrue(VillagerKillWarpRules.messageDue(null, 100L, 600));
        assertFalse(VillagerKillWarpRules.messageDue(100L, 400L, 600));
        assertTrue(VillagerKillWarpRules.messageDue(100L, 700L, 600));
        assertTrue(VillagerKillWarpRules.messageDue(100L, 101L, 0));
    }

    @Test
    void awardNeedsSomeWarp() {
        assertTrue(VillagerKillWarpRules.hasWarp(1, 0, 0));
        assertTrue(VillagerKillWarpRules.hasWarp(0, 2, 0));
        assertTrue(VillagerKillWarpRules.hasWarp(0, 0, 3));
        assertFalse(VillagerKillWarpRules.hasWarp(0, 0, 0));
    }
}
