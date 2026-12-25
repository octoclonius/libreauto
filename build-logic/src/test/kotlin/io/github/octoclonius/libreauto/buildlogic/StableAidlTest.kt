package io.github.octoclonius.libreauto.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StableAidlTest {

    @Test
    fun theNewestFrozenVersionIsTheHighestNumberedDirectory() {
        assertEquals(10, latestAidlApiVersion(listOf("1", "2", "10", ".DS_Store")))
    }

    @Test
    fun nothingIsFrozenWithoutANumberedDirectory() {
        assertNull(latestAidlApiVersion(listOf(".DS_Store")))
        assertNull(latestAidlApiVersion(emptyList()))
    }
}
