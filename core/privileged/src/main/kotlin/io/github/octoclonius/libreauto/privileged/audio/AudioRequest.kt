package io.github.octoclonius.libreauto.privileged.audio

import android.media.AudioAttributes
import io.github.octoclonius.libreauto.privileged.api.AudioOutput

private val USAGES =
    setOf(
        AudioAttributes.USAGE_MEDIA,
        AudioAttributes.USAGE_GAME,
        AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE,
        AudioAttributes.USAGE_ASSISTANT,
    )

internal fun audioRequestError(outputs: List<AudioOutput>): String? =
    outputs.firstNotNullOfOrNull { output ->
        when {
            output.usages.isEmpty() -> "An audio output has no usages"
            output.usages.any { it !in USAGES } ->
                "The usages ${output.usages.toList()} aren't ones that may be diverted"
            else -> null
        }
    }
