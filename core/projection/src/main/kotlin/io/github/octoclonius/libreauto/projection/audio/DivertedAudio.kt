package io.github.octoclonius.libreauto.projection.audio

import android.media.AudioAttributes
import io.github.octoclonius.libreauto.protocol.media.AudioType

internal enum class DivertedAudio(
    val audioType: Int,
    val frameSamples: Int,
    vararg val usages: Int,
) {
    Media(AudioType.MEDIA, 2048, AudioAttributes.USAGE_MEDIA, AudioAttributes.USAGE_GAME),
    Guidance(
        AudioType.GUIDANCE,
        1024,
        AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
        AudioAttributes.USAGE_ASSISTANT,
    ),
}
