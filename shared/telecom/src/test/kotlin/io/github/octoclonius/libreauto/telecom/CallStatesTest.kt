package io.github.octoclonius.libreauto.telecom

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CallStatesTest {

    @Test
    fun ringingAndSimulatedRingingCallsRing() {
        assertTrue(isRinging(TestCallState.RINGING))
        assertTrue(isRinging(TestCallState.SIMULATED_RINGING))
        assertFalse(isRinging(TestCallState.ACTIVE))
    }

    @Test
    fun ringingDialingPullingActiveAndHeldCallsAreInACall() {
        for (state in
            listOf(
                TestCallState.RINGING,
                TestCallState.SIMULATED_RINGING,
                TestCallState.DIALING,
                TestCallState.PULLING_CALL,
                TestCallState.ACTIVE,
                TestCallState.HOLDING,
            )) {
            assertTrue(isInCall(state))
        }
    }

    @Test
    fun callsTelecomDoesNotCountAreNotInACall() {
        for (state in
            listOf(
                TestCallState.NEW,
                TestCallState.SELECT_PHONE_ACCOUNT,
                TestCallState.CONNECTING,
                TestCallState.AUDIO_PROCESSING,
                TestCallState.DISCONNECTING,
                TestCallState.DISCONNECTED,
            )) {
            assertFalse(isInCall(state))
        }
    }
}
