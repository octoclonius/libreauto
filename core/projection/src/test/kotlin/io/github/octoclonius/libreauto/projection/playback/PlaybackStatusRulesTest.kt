package io.github.octoclonius.libreauto.projection.playback

import android.media.session.PlaybackState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlaybackStatusRulesTest {

    private val stopped = 1
    private val playing = 2
    private val paused = 3

    @Test
    fun playingAndPausedKeepTheirMeaning() {
        assertEquals(playing, mediaPlaybackState(PlaybackState.STATE_PLAYING))
        assertEquals(paused, mediaPlaybackState(PlaybackState.STATE_PAUSED))
    }

    @Test
    fun everyOtherStateIsStopped() {
        for (state in
            listOf(
                PlaybackState.STATE_NONE,
                PlaybackState.STATE_STOPPED,
                PlaybackState.STATE_BUFFERING,
                PlaybackState.STATE_CONNECTING,
                PlaybackState.STATE_ERROR,
                PlaybackState.STATE_FAST_FORWARDING,
                PlaybackState.STATE_REWINDING,
                PlaybackState.STATE_SKIPPING_TO_NEXT,
            )) {
            assertEquals(stopped, mediaPlaybackState(state))
        }
    }

    @Test
    fun aPlayingPositionAdvancesWithTimeAndSpeed() {
        assertEquals(75, playbackSeconds(70_000, 1_000, 1f, isPlaying = true, now = 6_000))
        assertEquals(80, playbackSeconds(70_000, 1_000, 2f, isPlaying = true, now = 6_000))
    }

    @Test
    fun aPausedPositionStays() {
        assertEquals(70, playbackSeconds(70_999, 1_000, 1f, isPlaying = false, now = 60_000))
    }

    @Test
    fun anUnknownPositionIsZero() {
        assertEquals(
            0,
            playbackSeconds(
                PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                1_000,
                1f,
                isPlaying = true,
                now = 6_000,
            ),
        )
    }

    @Test
    fun aPositionWithoutAnUpdateTimeDoesNotAdvance() {
        assertEquals(70, playbackSeconds(70_000, 0, 1f, isPlaying = true, now = 6_000))
    }

    @Test
    fun aPositionUpdatedInTheFutureDoesNotAdvance() {
        assertEquals(70, playbackSeconds(70_000, 9_000, 1f, isPlaying = true, now = 6_000))
    }

    @Test
    fun rewindingNeverGoesBelowZero() {
        assertEquals(0, playbackSeconds(2_000, 1_000, -1f, isPlaying = true, now = 6_000))
    }

    @Test
    fun aTrackNeedsATitleOrASubtitle() {
        assertTrue(Track("Song", null, null, 0, null).isReportable)
        assertTrue(Track(null, "Artist", null, 0, null).isReportable)
        assertFalse(Track("", "", "Album", 0, null).isReportable)
        assertFalse(Track(null, null, "Album", 0, null).isReportable)
    }

    @Test
    fun theDurationIsInWholeSecondsAndNeverNegative() {
        assertEquals(215, Track("Song", null, null, 215_900, null).durationSeconds)
        assertEquals(0, Track("Song", null, null, -1, null).durationSeconds)
    }
}
