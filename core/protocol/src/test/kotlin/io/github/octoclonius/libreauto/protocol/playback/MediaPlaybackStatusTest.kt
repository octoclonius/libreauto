package io.github.octoclonius.libreauto.protocol.playback

import io.github.octoclonius.libreauto.protocol.bytes
import io.github.octoclonius.libreauto.protocol.control.discovery
import io.github.octoclonius.libreauto.protocol.message
import io.github.octoclonius.libreauto.protocol.string
import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MediaPlaybackStatusTest {

    private val playing = 2

    @Test
    fun theChannelIsTheMediaPlaybackStatusServices() {
        val response =
            discovery(varint(1, 3) + message(3, varint(2, 3)), varint(1, 10) + message(9))
        assertEquals(10, mediaPlaybackStatusChannel(response))
    }

    @Test
    fun aCarWithoutTheServiceHasNoChannel() {
        assertNull(mediaPlaybackStatusChannel(discovery(varint(1, 3) + message(3, varint(2, 3)))))
    }

    @Test
    fun theStatusHasStateSourceSecondsShuffleRepeatAndRepeatOne() {
        assertArrayEquals(
            varint(1, playing) +
                string(2, "VLC") +
                varint(3, 75) +
                varint(4, 1) +
                varint(5, 0) +
                varint(6, 0),
            mediaPlaybackStatus(playing, "VLC", 75, isShuffle = true),
        )
    }

    @Test
    fun theMetadataHasSongArtistAlbumArtDurationAndRating() {
        assertArrayEquals(
            string(1, "Song") +
                string(2, "Artist") +
                string(3, "Album") +
                bytes(0x22, 0x02, 0x89, 0x50) +
                varint(6, 215) +
                varint(7, 0),
            mediaPlaybackMetadata("Song", "Artist", "Album", bytes(0x89, 0x50), 215),
        )
    }

    @Test
    fun missingMetadataFieldsAreLeftOut() {
        assertArrayEquals(
            string(1, "Song") + varint(6, 0) + varint(7, 0),
            mediaPlaybackMetadata("Song", null, null, null, 0),
        )
    }
}
