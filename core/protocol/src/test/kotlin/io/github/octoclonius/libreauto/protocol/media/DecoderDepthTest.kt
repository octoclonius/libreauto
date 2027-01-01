package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DecoderDepthTest {

    @Test
    fun theDecoderDepthIsField6() {
        assertEquals(2, depth(ProtocolVersion(1, 7), varint(1, 1), varint(6, 2)))
        assertEquals(0, depth(ProtocolVersion(1, 7), varint(1, 1), varint(6, 0)))
    }

    @Test
    fun aCarWithoutADecoderDepthHasADepthOf4() {
        assertEquals(4, depth(ProtocolVersion(1, 7), varint(1, 1)))
    }

    @Test
    fun aNegativeDecoderDepthIsNone() {
        assertEquals(0, depth(ProtocolVersion(1, 7), varint(1, 1), varint(6, -1)))
    }

    @Test
    fun carsFromProtocol6HaveNoDecoderDepth() {
        assertEquals(3, depth(ProtocolVersion(5, 9), varint(1, 1), varint(6, 3)))
        assertEquals(0, depth(ProtocolVersion(6, 0), varint(1, 1), varint(6, 3)))
        assertEquals(0, depth(ProtocolVersion(6, 1), varint(1, 1)))
    }

    private fun depth(car: ProtocolVersion, vararg fields: ByteArray): Int =
        decoderDepth(videoConfiguration(*fields), car)
}
