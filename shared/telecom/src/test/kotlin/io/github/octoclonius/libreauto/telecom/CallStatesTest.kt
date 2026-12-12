package io.github.octoclonius.libreauto.telecom

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CallStatesTest {

    private val stateNew = 0
    private val stateDialing = 1
    private val stateRinging = 2
    private val stateHolding = 3
    private val stateActive = 4
    private val stateDisconnected = 7
    private val stateSelectPhoneAccount = 8
    private val stateConnecting = 9
    private val stateDisconnecting = 10
    private val statePulling = 11
    private val stateAudioProcessing = 12
    private val stateSimulatedRinging = 13

    @Test
    fun ringingAndSimulatedRingingCallsRing() {
        assertTrue(isRinging(stateRinging))
        assertTrue(isRinging(stateSimulatedRinging))
        assertFalse(isRinging(stateActive))
    }

    @Test
    fun ringingDialingPullingActiveAndHeldCallsAreInACall() {
        for (state in
            listOf(
                stateRinging,
                stateSimulatedRinging,
                stateDialing,
                statePulling,
                stateActive,
                stateHolding,
            )) {
            assertTrue(isInCall(state))
        }
    }

    @Test
    fun callsTelecomDoesNotCountAreNotInACall() {
        for (state in
            listOf(
                stateNew,
                stateSelectPhoneAccount,
                stateConnecting,
                stateAudioProcessing,
                stateDisconnecting,
                stateDisconnected,
            )) {
            assertFalse(isInCall(state))
        }
    }
}
