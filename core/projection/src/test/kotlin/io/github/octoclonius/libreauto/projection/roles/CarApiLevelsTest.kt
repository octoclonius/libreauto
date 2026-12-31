package io.github.octoclonius.libreauto.projection.roles

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CarApiLevelsTest {

    private val first = CarApiLevels(min = 1, latest = 1)

    @Test
    fun theSameLevelsFit() {
        assertFalse(first.isTooOldFor(first))
    }

    @Test
    fun aNewerPeerThatStillAcceptsTheOldLevelFits() {
        val newer = CarApiLevels(min = 1, latest = 3)
        assertFalse(first.isTooOldFor(newer))
        assertFalse(newer.isTooOldFor(first))
    }

    @Test
    fun onlyTheOlderSideIsTooOldForAPeerThatDroppedItsLevel() {
        val newer = CarApiLevels(min = 2, latest = 3)
        assertTrue(first.isTooOldFor(newer))
        assertFalse(newer.isTooOldFor(first))
    }

    @Test
    fun theOldestAcceptedLevelStillFits() {
        val older = CarApiLevels(min = 1, latest = 2)
        val newer = CarApiLevels(min = 2, latest = 3)
        assertFalse(older.isTooOldFor(newer))
        assertFalse(newer.isTooOldFor(older))
    }
}
