package io.github.octoclonius.libreauto.projection.media

import java.io.IOException

internal class MediaInitializationException(message: String, cause: Exception? = null) :
    IOException(message, cause)

internal fun mediaFailure(channel: Int, hasWorked: Boolean, cause: Exception): IOException =
    if (hasWorked) IOException("The media on channel $channel failed", cause)
    else MediaInitializationException("The media on channel $channel failed to start", cause)
