package com.apocollis.aqtweaks.rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RarityHotbarFormatTest {
    private static final String S = String.valueOf(RarityColors.SECTION);

    @Test
    void tierColorReplacesCodesInTheName() {
        String out = RarityHotbarFormat.format(S + "dMythic Loot Chest", RarityTier.RARE, '3', RarityHotbarFormat.Style.ALL_TIERS, 0, true);
        assertEquals(S + "3Mythic Loot Chest", out);
    }

    @Test
    void commonStaysUnchanged() {
        assertEquals("Stick", RarityHotbarFormat.format("Stick", RarityTier.COMMON, 'f', RarityHotbarFormat.Style.ALL_TIERS, 0, true));
    }

    @Test
    void italicIsKeptForRenamedItems() {
        String out = RarityHotbarFormat.format(S + "oBob", RarityTier.EPIC, 'd', RarityHotbarFormat.Style.ALL_TIERS, 0, true);
        assertEquals(S + "d" + S + "oBob", out);
    }

    @Test
    void mythicIsARainbowAndOnlyMythicInMythicOnly() {
        String r = RarityHotbarFormat.format("Ring", RarityTier.MYTHIC, '6', RarityHotbarFormat.Style.MYTHIC_ONLY, 0, false);
        assertEquals(RarityRainbow.apply("Ring", 0, false), r);
        assertEquals("Sword", RarityHotbarFormat.format("Sword", RarityTier.LEGENDARY, '6', RarityHotbarFormat.Style.MYTHIC_ONLY, 0, false));
    }

    @Test
    void offAndBadValues() {
        assertEquals("X", RarityHotbarFormat.format("X", RarityTier.MYTHIC, '6', RarityHotbarFormat.Style.OFF, 0, false));
        assertTrue(RarityHotbarFormat.parse("nonsense") == RarityHotbarFormat.Style.ALL_TIERS);
        assertTrue(RarityHotbarFormat.parse(" off ") == RarityHotbarFormat.Style.OFF);
    }
}
