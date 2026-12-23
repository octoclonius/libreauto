package io.github.octoclonius.libreauto.privileged.audio

import io.github.octoclonius.libreauto.privileged.api.AudioOutput
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AudioRequestTest {

    private val media = 1
    private val game = 14
    private val navigation = 12
    private val assistant = 16
    private val notification = 5

    @Test
    fun mediaAndGuidanceOutputsAreAccepted() {
        assertNull(
            audioRequestError(
                listOf(
                    AudioOutput(intArrayOf(media, game), 48000, 2),
                    AudioOutput(intArrayOf(navigation, assistant), 16000, 1),
                )
            )
        )
    }

    @Test
    fun noOutputsAreAccepted() {
        assertNull(audioRequestError(emptyList()))
    }

    @Test
    fun anOutputWithoutUsagesIsRefused() {
        assertNotNull(audioRequestError(listOf(AudioOutput(intArrayOf(), 48000, 2))))
    }

    @Test
    fun usagesThatStayOnThePhoneAreRefused() {
        assertNotNull(audioRequestError(listOf(AudioOutput(intArrayOf(notification), 48000, 2))))
        assertNotNull(
            audioRequestError(
                listOf(
                    AudioOutput(intArrayOf(media), 48000, 2),
                    AudioOutput(intArrayOf(navigation, notification), 16000, 1),
                )
            )
        )
    }
}
