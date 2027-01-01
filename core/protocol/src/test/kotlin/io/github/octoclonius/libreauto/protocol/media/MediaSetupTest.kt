package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.bytes
import java.io.IOException
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MediaSetupTest {

    @Test
    fun theAudioSetupHasTheCodecAsField1() {
        assertEquals(listOf<Byte>(0x08, 0x01), audioSetup(AudioCodec.Pcm).toList())
        assertEquals(listOf<Byte>(0x08, 0x02), audioSetup(AudioCodec.AacLc).toList())
        assertEquals(listOf<Byte>(0x08, 0x04), audioSetup(AudioCodec.AacLcAdts).toList())
    }

    @Test
    fun theVideoSetupHasTheCodecAsField1() {
        assertArrayEquals(bytes(0x08, 0x03), videoSetup(VideoCodec.H264))
        assertArrayEquals(bytes(0x08, 0x05), videoSetup(VideoCodec.Vp9))
        assertArrayEquals(bytes(0x08, 0x06), videoSetup(VideoCodec.Av1))
        assertArrayEquals(bytes(0x08, 0x07), videoSetup(VideoCodec.H265))
    }

    @Test
    fun theConfigHasTheStatusTheMaxUnackedFramesAndTheConfigurationIndices() {
        val config = parseMediaConfig(bytes(0x08, 0x02, 0x10, 0x04, 0x18, 0x00, 0x18, 0x01))
        assertEquals(2, config.status)
        assertEquals(4, config.max_unacked)
        assertEquals(listOf(0, 1), config.configuration_indices)
    }

    @Test
    fun aConfigWithoutAStatusIsRefused() {
        assertThrows<IOException> { parseMediaConfig(bytes(0x10, 0x04, 0x18, 0x00)) }
    }

    @Test
    fun aTruncatedConfigIsRefused() {
        assertThrows<IOException> { parseMediaConfig(bytes(0x10, 0x80)) }
    }

    @Test
    fun theMaxUnackedFramesAreTheCars() {
        assertEquals(4, maxUnacked(Config(max_unacked = 4)))
    }

    @Test
    fun aConfigThatAllowsNoUnackedFramesIsRefused() {
        assertThrows<IOException> { maxUnacked(Config()) }
        assertThrows<IOException> { maxUnacked(Config(max_unacked = 0)) }
        assertThrows<IOException> { maxUnacked(Config(max_unacked = -1)) }
    }
}
