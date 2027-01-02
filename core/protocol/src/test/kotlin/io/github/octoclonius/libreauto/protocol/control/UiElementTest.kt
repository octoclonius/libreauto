package io.github.octoclonius.libreauto.protocol.control

import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UiElementTest {

    private val old = ProtocolVersion(4, 2)
    private val perScreen = ProtocolVersion(4, 3)
    private val clock = 1
    private val batteryLevel = 2
    private val phoneSignal = 3

    @Test
    fun fromProtocol4Point3TheyAreField5OfTheUiConfig() {
        val config = UiConfig.ADAPTER.decode(varint(5, clock) + varint(5, phoneSignal))
        assertEquals(setOf(clock, phoneSignal), uiElements(config, 7, perScreen))
    }

    @Test
    fun beforeProtocol4Point3TheyAreTheFlagsInField13OfTheServiceDiscovery() {
        val elements =
            mapOf(
                0 to emptySet(),
                1 to setOf(clock),
                2 to setOf(phoneSignal),
                4 to setOf(batteryLevel),
                7 to setOf(clock, phoneSignal, batteryLevel),
            )
        for ((flags, expected) in elements) {
            val response = parseServiceDiscoveryResponse(varint(13, flags))
            val configuration = checkNotNull(response.session_configuration)
            assertEquals(expected, uiElements(UiConfig(), configuration, old))
        }
    }
}
