package io.github.octoclonius.libreauto.systemui.calls

import io.github.octoclonius.libreauto.systemui.call
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PopUpCallTest {

    @Test
    fun aRingingCallIsIncoming() {
        val ringing = call(1, CallStatus.Ringing)
        assertEquals(ringing, popUpCall(listOf(call(0, CallStatus.Active), ringing), emptySet()))
    }

    @Test
    fun callsThatDoNotRingAreNotIncoming() {
        val calls =
            listOf(
                call(0, CallStatus.Dialing),
                call(1, CallStatus.Active),
                call(2, CallStatus.Holding),
            )
        assertNull(popUpCall(calls, emptySet()))
    }

    @Test
    fun aHiddenCallStaysHiddenWhileItRings() {
        assertNull(popUpCall(listOf(call(0, CallStatus.Ringing)), setOf(0)))
    }

    @Test
    fun anotherRingingCallShowsDespiteAHiddenOne() {
        val second = call(1, CallStatus.Ringing)
        assertEquals(second, popUpCall(listOf(call(0, CallStatus.Ringing), second), setOf(0)))
    }
}
