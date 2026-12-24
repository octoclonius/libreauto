package io.github.octoclonius.libreauto.protocol.control

import io.github.octoclonius.libreauto.protocol.bytes
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test

class VoiceSessionTest {

    @Test
    fun theNotificationHasItsStatusAsField1() {
        assertArrayEquals(bytes(0x08, 0x01), voiceSessionNotification(1))
        assertArrayEquals(bytes(0x08, 0x02), voiceSessionNotification(2))
    }
}
