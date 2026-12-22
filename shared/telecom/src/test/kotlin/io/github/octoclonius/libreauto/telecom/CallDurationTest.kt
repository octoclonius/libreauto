package io.github.octoclonius.libreauto.telecom

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CallDurationTest {

    @Test
    fun aCallNotConnectedYetHasNoDuration() {
        assertEquals(0, callDurationSeconds(0, 60_000))
    }

    @Test
    fun theDurationCountsWholeSecondsFromTheConnect() {
        assertEquals(0, callDurationSeconds(1_000, 1_999))
        assertEquals(75, callDurationSeconds(1_000, 76_900))
    }

    @Test
    fun aClockSetBackGivesNoNegativeDuration() {
        assertEquals(0, callDurationSeconds(76_000, 1_000))
    }
}
