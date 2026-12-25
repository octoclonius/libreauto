package io.github.octoclonius.libreauto.projection.calls

import io.github.octoclonius.libreauto.telecom.TestCallState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PhoneCallsTest {

    @Test
    fun theFirstRingingCallIsTheOneToAnswer() {
        assertEquals(
            1,
            ringingCallIndex(
                listOf(TestCallState.ACTIVE, TestCallState.RINGING, TestCallState.SIMULATED_RINGING)
            ),
        )
        assertEquals(
            0,
            ringingCallIndex(listOf(TestCallState.SIMULATED_RINGING, TestCallState.ACTIVE)),
        )
    }

    @Test
    fun withoutARingingCallThereIsNothingToAnswer() {
        assertNull(
            ringingCallIndex(
                listOf(TestCallState.ACTIVE, TestCallState.HOLDING, TestCallState.DIALING)
            )
        )
    }

    @Test
    fun anActiveCallEndsBeforeADialingPullingOrHeldOne() {
        assertEquals(
            2,
            ongoingCallIndex(
                listOf(
                    TestCallState.HOLDING,
                    TestCallState.DIALING,
                    TestCallState.ACTIVE,
                    TestCallState.PULLING_CALL,
                )
            ),
        )
        assertEquals(
            1,
            ongoingCallIndex(
                listOf(TestCallState.HOLDING, TestCallState.DIALING, TestCallState.PULLING_CALL)
            ),
        )
        assertEquals(1, ongoingCallIndex(listOf(TestCallState.HOLDING, TestCallState.PULLING_CALL)))
        assertEquals(
            0,
            ongoingCallIndex(listOf(TestCallState.HOLDING, TestCallState.DISCONNECTING)),
        )
    }

    @Test
    fun callsThatAreNotOngoingAreNotEnded() {
        assertNull(
            ongoingCallIndex(
                listOf(
                    TestCallState.RINGING,
                    TestCallState.CONNECTING,
                    TestCallState.DISCONNECTING,
                    TestCallState.DISCONNECTED,
                )
            )
        )
    }
}
