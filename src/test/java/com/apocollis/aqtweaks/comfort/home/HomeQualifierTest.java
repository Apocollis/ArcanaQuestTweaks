package com.apocollis.aqtweaks.comfort.home;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HomeQualifierTest {

    @Test
    void eitherQualifiesOnShelterAlone() {
        assertTrue(HomeQualifier.qualifies("either", true, 0, 3));
    }

    @Test
    void eitherQualifiesOnFurnishingsAlone() {
        assertTrue(HomeQualifier.qualifies("either", false, 3, 3));
        assertTrue(HomeQualifier.qualifies("either", false, 5, 3));
    }

    @Test
    void eitherFailsWithNeitherShelterNorEnoughPieces() {
        assertFalse(HomeQualifier.qualifies("either", false, 2, 3));
        assertFalse(HomeQualifier.qualifies("either", false, 0, 3));
    }

    @Test
    void bothNeedsShelterAndPieces() {
        assertTrue(HomeQualifier.qualifies("both", true, 3, 3));
        assertFalse(HomeQualifier.qualifies("both", true, 2, 3));
        assertFalse(HomeQualifier.qualifies("both", false, 9, 3));
    }

    @Test
    void piecesAreOnlyCountedWhenTheyDecideTheAnswer() {
        assertFalse(HomeQualifier.needsPieces("either", true));
        assertTrue(HomeQualifier.needsPieces("either", false));
        assertTrue(HomeQualifier.needsPieces("both", true));
        assertFalse(HomeQualifier.needsPieces("both", false));
    }

    @Test
    void unknownModeIsEither() {
        assertTrue(HomeQualifier.qualifies("nonsense", true, 0, 3));
        assertFalse(HomeQualifier.isBoth("nonsense"));
    }
}
