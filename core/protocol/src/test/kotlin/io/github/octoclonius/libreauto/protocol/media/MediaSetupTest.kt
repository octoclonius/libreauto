package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.bytes
import java.io.IOException
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MediaSetupTest {

    @Test
    fun theAudioRequestHasTheCodecAsField1() {
        assertEquals(listOf<Byte>(0x08, 0x01), audioSetupRequest(AudioCodec.Pcm).toList())
        assertEquals(listOf<Byte>(0x08, 0x02), audioSetupRequest(AudioCodec.AacLc).toList())
        assertEquals(listOf<Byte>(0x08, 0x04), audioSetupRequest(AudioCodec.AacLcAdts).toList())
    }

    @Test
    fun theVideoRequestHasTheCodecAsField1() {
        assertArrayEquals(bytes(0x08, 0x03), videoSetupRequest(VideoCodec.H264))
        assertArrayEquals(bytes(0x08, 0x05), videoSetupRequest(VideoCodec.Vp9))
        assertArrayEquals(bytes(0x08, 0x06), videoSetupRequest(VideoCodec.Av1))
        assertArrayEquals(bytes(0x08, 0x07), videoSetupRequest(VideoCodec.H265))
    }

    @Test
    fun theResponseHasTheStatusTheMaxUnackedFramesAndTheConfigIndexes() {
        val response =
            parseMediaSetupResponse(bytes(0x08, 0x02, 0x10, 0x04, 0x18, 0x00, 0x18, 0x01))
        assertEquals(2, response.status)
        assertEquals(4, response.max_unacked)
        assertEquals(listOf(0, 1), response.config_indexes)
    }

    @Test
    fun aResponseWithoutAStatusIsRefused() {
        assertThrows<IOException> { parseMediaSetupResponse(bytes(0x10, 0x04, 0x18, 0x00)) }
    }

    @Test
    fun aTruncatedResponseIsRefused() {
        assertThrows<IOException> { parseMediaSetupResponse(bytes(0x10, 0x80)) }
    }

    @Test
    fun theMaxUnackedFramesAreTheCars() {
        assertEquals(4, maxUnacked(MediaSetupResponse(max_unacked = 4)))
    }

    @Test
    fun aResponseThatAllowsNoUnackedFramesIsRefused() {
        assertThrows<IOException> { maxUnacked(MediaSetupResponse()) }
        assertThrows<IOException> { maxUnacked(MediaSetupResponse(max_unacked = 0)) }
        assertThrows<IOException> { maxUnacked(MediaSetupResponse(max_unacked = -1)) }
    }
}
