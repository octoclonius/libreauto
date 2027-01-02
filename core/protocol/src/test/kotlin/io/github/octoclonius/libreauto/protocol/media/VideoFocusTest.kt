package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.bytes
import java.io.IOException
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class VideoFocusTest {

    @Test
    fun theProjectedRequestHasTheModeAsField2AndAnUnknownReasonAsField3() {
        assertArrayEquals(bytes(0x10, 0x01, 0x18, 0x00), projectedVideoFocusRequest())
    }

    @Test
    fun theNativeRequestHasTheModeAsField2AndAnUnknownReasonAsField3() {
        assertArrayEquals(bytes(0x10, 0x02, 0x18, 0x00), nativeVideoFocusRequest())
    }

    @Test
    fun theNotificationHasTheModeAsField1AndWhetherItIsUnsolicitedAsField2() {
        val notification = parseVideoFocusNotification(bytes(0x08, 0x01, 0x10, 0x01))
        assertEquals(1, notification.focus)
        assertEquals(true, notification.unsolicited)
    }

    @Test
    fun aNativeNotificationFromTheBuickHasField2False() {
        val notification = parseVideoFocusNotification(bytes(0x08, 0x02, 0x10, 0x00))
        assertEquals(2, notification.focus)
        assertEquals(false, notification.unsolicited)
    }

    @Test
    fun projectedModesAndAMissingModeAreProjected() {
        assertTrue(parseVideoFocusNotification(bytes(0x08, 0x01)).isProjected)
        assertTrue(parseVideoFocusNotification(bytes(0x08, 0x04)).isProjected)
        assertTrue(parseVideoFocusNotification(bytes()).isProjected)
    }

    @Test
    fun nativeModesAreNotProjected() {
        assertFalse(parseVideoFocusNotification(bytes(0x08, 0x02)).isProjected)
        assertFalse(parseVideoFocusNotification(bytes(0x08, 0x03)).isProjected)
    }

    @Test
    fun aTruncatedNotificationIsRefused() {
        assertThrows<IOException> { parseVideoFocusNotification(bytes(0x08, 0x80)) }
    }
}
