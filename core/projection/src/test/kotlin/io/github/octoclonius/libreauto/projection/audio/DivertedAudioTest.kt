package io.github.octoclonius.libreauto.projection.audio

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DivertedAudioTest {

    private val media = 1
    private val game = 14
    private val navigation = 12
    private val assistant = 16

    @Test
    fun mediaTakesMediaAndGames() {
        assertEquals(3, DivertedAudio.Media.audioType)
        assertArrayEquals(intArrayOf(media, game), DivertedAudio.Media.usages)
    }

    @Test
    fun guidanceTakesNavigationAndTheAssistant() {
        assertEquals(1, DivertedAudio.Guidance.audioType)
        assertArrayEquals(intArrayOf(navigation, assistant), DivertedAudio.Guidance.usages)
    }
}
