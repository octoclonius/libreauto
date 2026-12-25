package io.github.octoclonius.libreauto.telecom

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DoNotDisturbTest {

    private val effectFullScreenIntent = 4
    private val effectPeek = 16
    private val effectStatusBar = 32
    private val hiddenVisuals = effectPeek or effectFullScreenIntent

    private fun isSilenced(
        isSuppressedByDoNotDisturb: Boolean = true,
        suppressedVisualEffects: Int = hiddenVisuals,
        isSelfManaged: Boolean = false,
        otherCallStates: List<Int> = emptyList(),
    ) =
        isSilencedByDoNotDisturb(
            isSuppressedByDoNotDisturb,
            suppressedVisualEffects,
            isSelfManaged,
            otherCallStates,
        )

    @Test
    fun aCallTelecomMarkedIsSilencedWhileDoNotDisturbHidesPeekingAndFullScreen() {
        assertTrue(isSilenced())
        assertTrue(isSilenced(suppressedVisualEffects = hiddenVisuals or effectStatusBar))
        assertFalse(isSilenced(isSuppressedByDoNotDisturb = false))
    }

    @Test
    fun aCallThatWouldStillPopUpOnThePhoneIsNotSilenced() {
        assertFalse(isSilenced(suppressedVisualEffects = effectPeek))
        assertFalse(isSilenced(suppressedVisualEffects = effectFullScreenIntent))
        assertFalse(isSilenced(suppressedVisualEffects = 0))
    }

    @Test
    fun selfManagedCallsAndCallsWaitingOnAnActiveOrHeldCallAreNotSilenced() {
        assertFalse(isSilenced(isSelfManaged = true))
        assertFalse(isSilenced(otherCallStates = listOf(TestCallState.ACTIVE)))
        assertFalse(isSilenced(otherCallStates = listOf(TestCallState.HOLDING)))
        assertTrue(
            isSilenced(
                otherCallStates =
                    listOf(
                        TestCallState.RINGING,
                        TestCallState.DIALING,
                        TestCallState.DISCONNECTING,
                        TestCallState.DISCONNECTED,
                    )
            )
        )
    }

    @Test
    fun theVerdictIsDecidedWhileRingingAndKeptWhileItRingsOrEnds() {
        val calls = DoNotDisturbVerdicts<String>()
        var asked = 0
        val silenced = {
            asked++
            true
        }
        assertTrue(calls.isHidden("a", TestCallState.RINGING, silenced))
        assertTrue(calls.isHidden("a", TestCallState.RINGING) { false })
        assertTrue(calls.isHidden("a", TestCallState.DISCONNECTING) { false })
        assertTrue(calls.isHidden("a", TestCallState.DISCONNECTED) { false })
        assertEquals(1, asked)
    }

    @Test
    fun aCallAnsweredOnThePhoneShowsAndStaysShown() {
        val calls = DoNotDisturbVerdicts<String>()
        assertTrue(calls.isHidden("a", TestCallState.RINGING) { true })
        assertFalse(calls.isHidden("a", TestCallState.ACTIVE) { true })
        assertFalse(calls.isHidden("a", TestCallState.DISCONNECTED) { true })
    }

    @Test
    fun onlyRingingCallsAreDecidedAndAShownCallStaysShown() {
        val calls = DoNotDisturbVerdicts<String>()
        assertFalse(calls.isHidden("a", TestCallState.RINGING) { false })
        assertFalse(calls.isHidden("a", TestCallState.RINGING) { true })
        assertFalse(calls.isHidden("b", TestCallState.SIMULATED_RINGING) { true })
        assertFalse(calls.isHidden("c", TestCallState.DISCONNECTING) { true })
    }

    @Test
    fun anActiveOrHeldCallArrivingLateHasTheRingingCallDecidedAgain() {
        val calls = DoNotDisturbVerdicts<String>()
        assertTrue(calls.isHidden("ringing", TestCallState.RINGING) { true })
        calls.onCallAdded(TestCallState.RINGING)
        assertTrue(calls.isHidden("ringing", TestCallState.RINGING) { false })
        calls.onCallAdded(TestCallState.ACTIVE)
        assertFalse(calls.isHidden("ringing", TestCallState.RINGING) { false })
    }

    @Test
    fun forgetsCallsThatAreGone() {
        val calls = DoNotDisturbVerdicts<String>()
        calls.isHidden("a", TestCallState.RINGING) { true }
        calls.isHidden("b", TestCallState.RINGING) { true }
        calls.retainAll(listOf("b"))
        assertFalse(calls.isHidden("a", TestCallState.DISCONNECTED) { true })
        assertTrue(calls.isHidden("b", TestCallState.DISCONNECTED) { false })
    }
}
