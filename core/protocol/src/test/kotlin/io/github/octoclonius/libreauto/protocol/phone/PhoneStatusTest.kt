package io.github.octoclonius.libreauto.protocol.phone

import io.github.octoclonius.libreauto.protocol.bytes
import io.github.octoclonius.libreauto.protocol.control.discovery
import io.github.octoclonius.libreauto.protocol.message
import io.github.octoclonius.libreauto.protocol.string
import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PhoneStatusTest {

    private val inCall = 1
    private val incoming = 4

    @Test
    fun theChannelIsThePhoneStatusServices() {
        val response =
            discovery(varint(1, 3) + message(3, varint(2, 3)), varint(1, 11) + message(10))
        assertEquals(11, phoneStatusChannel(response))
    }

    @Test
    fun aCarWithoutTheServiceHasNoChannel() {
        assertNull(phoneStatusChannel(discovery(varint(1, 3) + message(3, varint(2, 3)))))
    }

    @Test
    fun aCallHasStateDurationNumberCallerIdAndNumberType() {
        assertArrayEquals(
            message(
                1,
                varint(1, inCall),
                varint(2, 75),
                string(3, "(555) 123-4567"),
                string(4, "Mom"),
                string(5, "Mobile"),
            ) + varint(2, 0),
            phoneStatus(
                listOf(phoneStatusCall(inCall, 75, "(555) 123-4567", "Mom", "Mobile", null))
            ),
        )
    }

    @Test
    fun aPhotoIsSentAsItsBytes() {
        assertArrayEquals(
            message(
                1,
                varint(1, incoming),
                varint(2, 0),
                string(3, ""),
                string(4, "Unknown"),
                string(5, ""),
                message(6, bytes(1, 2, 3)),
            ) + varint(2, 0),
            phoneStatus(listOf(phoneStatusCall(incoming, 0, "", "Unknown", "", bytes(1, 2, 3)))),
        )
    }

    @Test
    fun callsKeepTheirOrder() {
        assertArrayEquals(
            message(
                1,
                varint(1, inCall),
                varint(2, 75),
                string(3, ""),
                string(4, "A"),
                string(5, ""),
            ) +
                message(
                    1,
                    varint(1, incoming),
                    varint(2, 0),
                    string(3, ""),
                    string(4, "B"),
                    string(5, ""),
                ) +
                varint(2, 0),
            phoneStatus(
                listOf(
                    phoneStatusCall(inCall, 75, "", "A", "", null),
                    phoneStatusCall(incoming, 0, "", "B", "", null),
                )
            ),
        )
    }

    @Test
    fun theSignalStrengthIsAlwaysZero() {
        assertArrayEquals(varint(2, 0), phoneStatus(emptyList()))
    }
}
