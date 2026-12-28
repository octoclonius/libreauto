package io.github.octoclonius.libreauto.projection.media

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MediaFailureTest {

    private val cause = IllegalStateException("broken")

    @Test
    fun mediaThatNeverWorkedFailedToStart() {
        val failure = mediaFailure(20, hasWorked = false, cause)
        assertTrue(failure is MediaInitializationException)
        assertSame(cause, failure.cause)
    }

    @Test
    fun mediaThatWorkedOnlyFailed() {
        val failure = mediaFailure(20, hasWorked = true, cause)
        assertFalse(failure is MediaInitializationException)
        assertSame(cause, failure.cause)
    }
}
