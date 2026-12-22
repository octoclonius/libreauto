package io.github.octoclonius.libreauto.telecom

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DoNotDisturbTest {

    private val stateDialing = 1
    private val stateRinging = 2
    private val stateHolding = 3
    private val stateActive = 4
    private val stateDisconnected = 7
    private val stateDisconnecting = 10
    private val stateSimulatedRinging = 13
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
        assertFalse(isSilenced(otherCallStates = listOf(stateActive)))
        assertFalse(isSilenced(otherCallStates = listOf(stateHolding)))
        assertTrue(
            isSilenced(
                otherCallStates =
                    listOf(stateRinging, stateDialing, stateDisconnecting, stateDisconnected)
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
        assertTrue(calls.isHidden("a", stateRinging, silenced))
        assertTrue(calls.isHidden("a", stateRinging) { false })
        assertTrue(calls.isHidden("a", stateDisconnecting) { false })
        assertTrue(calls.isHidden("a", stateDisconnected) { false })
        assertEquals(1, asked)
    }

    @Test
    fun aCallAnsweredOnThePhoneShowsAndStaysShown() {
        val calls = DoNotDisturbVerdicts<String>()
        assertTrue(calls.isHidden("a", stateRinging) { true })
        assertFalse(calls.isHidden("a", stateActive) { true })
        assertFalse(calls.isHidden("a", stateDisconnected) { true })
    }

    @Test
    fun onlyRingingCallsAreDecidedAndAShownCallStaysShown() {
        val calls = DoNotDisturbVerdicts<String>()
        assertFalse(calls.isHidden("a", stateRinging) { false })
        assertFalse(calls.isHidden("a", stateRinging) { true })
        assertFalse(calls.isHidden("b", stateSimulatedRinging) { true })
        assertFalse(calls.isHidden("c", stateDisconnecting) { true })
    }

    @Test
    fun anActiveOrHeldCallArrivingLateHasTheRingingCallDecidedAgain() {
        val calls = DoNotDisturbVerdicts<String>()
        assertTrue(calls.isHidden("ringing", stateRinging) { true })
        calls.onCallAdded(stateRinging)
        assertTrue(calls.isHidden("ringing", stateRinging) { false })
        calls.onCallAdded(stateActive)
        assertFalse(calls.isHidden("ringing", stateRinging) { false })
    }

    @Test
    fun forgetsCallsThatAreGone() {
        val calls = DoNotDisturbVerdicts<String>()
        calls.isHidden("a", stateRinging) { true }
        calls.isHidden("b", stateRinging) { true }
        calls.retainAll(listOf("b"))
        assertFalse(calls.isHidden("a", stateDisconnected) { true })
        assertTrue(calls.isHidden("b", stateDisconnected) { false })
    }
}
