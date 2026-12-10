package io.github.octoclonius.libreauto.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StableAidlTest {

    @Test
    fun `the newest frozen version is the highest numbered directory`() {
        assertEquals(10, latestAidlApiVersion(listOf("1", "2", "10", ".DS_Store")))
    }

    @Test
    fun `nothing is frozen without a numbered directory`() {
        assertNull(latestAidlApiVersion(listOf(".DS_Store")))
        assertNull(latestAidlApiVersion(emptyList()))
    }
}
