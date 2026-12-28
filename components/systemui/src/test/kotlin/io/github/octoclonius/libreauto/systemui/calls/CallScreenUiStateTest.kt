package io.github.octoclonius.libreauto.systemui.calls

import io.github.octoclonius.libreauto.systemui.call
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CallScreenUiStateTest {

    @Test
    fun theRingingViewOffersToEndTheActiveCall() {
        val states = uiStates(call(0, CallStatus.Active), call(1, CallStatus.Ringing))
        assertEquals(RingingUiState(states[1], true), ringingUiState(states, null, null))
    }

    @Test
    fun aHeldCallIsNotEndedToAnswer() {
        val states = uiStates(call(0, CallStatus.Holding), call(1, CallStatus.Ringing))
        assertEquals(RingingUiState(states[1], false), ringingUiState(states, null, null))
    }

    @Test
    fun theCallScreenShowsTheCallsInOrder() {
        val active = call(0, CallStatus.Active)
        val screen = inCallScreen(listOf(call(1, CallStatus.Ringing), active), Keypad())
        assertEquals(active, screen.call.call)
        assertNull(screen.heldCaller)
        assertNull(screen.keypad)
        assertNull(screen.audioOutputs)
    }

    @Test
    fun anOpenKeypadReplacesTheCallerWithItsDigits() {
        val screen = inCallScreen(listOf(call(0, CallStatus.Active)), Keypad(true, "12"))
        assertEquals(CallScreenKeypad("12", 0), screen.keypad)
    }

    @Test
    fun aClosedKeypadIsNotShown() {
        val view = inCallScreen(listOf(call(0, CallStatus.Active)), Keypad(false, "12"))
        assertNull(view.keypad)
    }

    @Test
    fun anEndingCallShowsItsEndInsteadOfTheKeypad() {
        for (status in listOf(CallStatus.Disconnecting, CallStatus.Disconnected)) {
            val view =
                inCallScreen(
                    listOf(call(0, status), call(1, CallStatus.Holding)),
                    Keypad(isShown = true),
                )
            assertNull(view.keypad)
        }
    }

    @Test
    fun tonesGoToTheDialingCallFirst() {
        val calls = listOf(call(0, CallStatus.Active), call(1, CallStatus.Dialing))
        assertEquals(1, shownKeypad(calls)?.toneCallId)
    }

    @Test
    fun tonesGoToTheActiveCallWhenNoneIsDialing() {
        val calls =
            listOf(
                call(0, CallStatus.Holding),
                call(1, CallStatus.Active),
                call(2, CallStatus.Ringing),
            )
        assertEquals(1, shownKeypad(calls)?.toneCallId)
    }

    @Test
    fun aHeldCallAloneGetsNoTones() {
        val keypad = shownKeypad(listOf(call(0, CallStatus.Holding)))
        assertEquals(CallScreenKeypad("", toneCallId = null), keypad)
    }

    @Test
    fun theOutputsShowOnlyForALiveCall() {
        val shown = { status: CallStatus ->
            inCallScreen(listOf(call(0, status)), Keypad(), isAudioOutputsShown = true)
                .audioOutputs != null
        }
        assertTrue(shown(CallStatus.Active))
        assertFalse(shown(CallStatus.Disconnected))
    }

    private fun shownKeypad(calls: List<PhoneCall>): CallScreenKeypad? =
        inCallScreen(calls, Keypad(isShown = true)).keypad

    private fun inCallScreen(
        calls: List<PhoneCall>,
        keypad: Keypad,
        isAudioOutputsShown: Boolean = false,
    ): InCallUiState =
        checkNotNull(
            inCallUiState(
                uiStates(*calls.toTypedArray()),
                keypad,
                isAudioOutputsShown,
                CallAudio(isMuted = false, output = null, outputs = emptyList()),
            )
        )

    private fun uiStates(vararg calls: PhoneCall): List<CallUiState> = calls.map {
        CallUiState(it, subtitle = null, appIcon = null, photo = null)
    }
}
