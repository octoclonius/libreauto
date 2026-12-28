package io.github.octoclonius.libreauto.protocol.media

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PcmConfigTest {

    @Test
    fun aFrameIsTheSamplesTimesTheChannelsTimesTwoBytes() {
        assertEquals(8192, pcmFrameBytes(PcmConfig(0, 48000, 2), 2048))
        assertEquals(2048, pcmFrameBytes(PcmConfig(0, 16000, 1), 1024))
    }
}
