package io.github.octoclonius.libreauto.projection.calls

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PhoneCallsTest {

    private val stateDialing = 1
    private val stateRinging = 2
    private val stateHolding = 3
    private val stateActive = 4
    private val stateDisconnected = 7
    private val stateConnecting = 9
    private val stateDisconnecting = 10
    private val statePulling = 11
    private val stateSimulatedRinging = 13

    @Test
    fun theFirstRingingCallIsTheOneToAnswer() {
        assertEquals(1, ringingCallIndex(listOf(stateActive, stateRinging, stateSimulatedRinging)))
        assertEquals(0, ringingCallIndex(listOf(stateSimulatedRinging, stateActive)))
    }

    @Test
    fun withoutARingingCallThereIsNothingToAnswer() {
        assertNull(ringingCallIndex(listOf(stateActive, stateHolding, stateDialing)))
    }

    @Test
    fun anActiveCallEndsBeforeADialingPullingOrHeldOne() {
        assertEquals(
            2,
            ongoingCallIndex(listOf(stateHolding, stateDialing, stateActive, statePulling)),
        )
        assertEquals(1, ongoingCallIndex(listOf(stateHolding, stateDialing, statePulling)))
        assertEquals(1, ongoingCallIndex(listOf(stateHolding, statePulling)))
        assertEquals(0, ongoingCallIndex(listOf(stateHolding, stateDisconnecting)))
    }

    @Test
    fun callsThatAreNotOngoingAreNotEnded() {
        assertNull(
            ongoingCallIndex(
                listOf(stateRinging, stateConnecting, stateDisconnecting, stateDisconnected)
            )
        )
    }
}
