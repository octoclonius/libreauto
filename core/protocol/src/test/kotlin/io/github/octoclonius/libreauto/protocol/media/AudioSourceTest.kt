package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.bytes
import io.github.octoclonius.libreauto.protocol.control.discovery
import io.github.octoclonius.libreauto.protocol.message
import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AudioSourceTest {

    private val pcm = 1

    @Test
    fun theAudioSourceIsTheMediaSourceServiceWithItsConfig() {
        val source = audioSource(discovery(source(7, varint(1, pcm), config(16000, 16, 1))))
        assertEquals(7, source?.channel)
        assertEquals(0, source?.config?.index)
        assertEquals(16000, source?.config?.sampleRate)
        assertEquals(1, source?.config?.channelCount)
    }

    @Test
    fun aCarWithoutAMediaSourceHasNoAudioSource() {
        assertNull(audioSource(discovery(varint(1, 5) + message(3, varint(2, 3)))))
    }

    @Test
    fun aMissingCodecIsPcm() {
        assertEquals(7, audioSource(discovery(source(7, config(16000, 16, 1))))?.channel)
    }

    @Test
    fun anotherCodecIsSkipped() {
        assertNull(audioSource(discovery(source(7, varint(1, 2), config(16000, 16, 1)))))
        assertNull(audioSource(discovery(source(7, varint(1, 99), config(16000, 16, 1)))))
    }

    @Test
    fun aConfigThatIsntSixteenBitIsSkipped() {
        assertNull(audioSource(discovery(source(7, config(16000, 8, 1)))))
    }

    @Test
    fun aSourceWithoutAConfigIsSkipped() {
        assertNull(audioSource(discovery(source(7, varint(1, pcm)))))
    }

    @Test
    fun theOpenRequestHasOpenNoProcessingAndTheMaxUnacked() {
        assertArrayEquals(
            bytes(0x08, 0x01, 0x10, 0x00, 0x18, 0x00, 0x20, 0x02),
            microphoneRequest(isOpen = true, maxUnacked = 2),
        )
    }

    @Test
    fun theCloseRequestHasOnlyOpenFalse() {
        assertArrayEquals(bytes(0x08, 0x00), microphoneRequest(isOpen = false, maxUnacked = 2))
    }

    @Test
    fun theResponseHasTheStatusAsField1AndTheSessionAsField2() {
        val response = parseMicrophoneResponse(bytes(0x08, 0x00, 0x10, 0x03))
        assertEquals(0, response.status)
        assertEquals(3, response.session_id)
    }

    private fun source(channel: Int, vararg fields: ByteArray) =
        varint(1, channel) + message(5, *fields)

    private fun config(sampleRate: Int, bitDepth: Int, channels: Int) =
        message(2, varint(1, sampleRate), varint(2, bitDepth), varint(3, channels))
}
