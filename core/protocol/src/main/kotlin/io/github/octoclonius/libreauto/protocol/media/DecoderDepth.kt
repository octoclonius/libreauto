package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration

private const val DEFAULT_DECODER_DEPTH = 4
private const val FIRST_MAJOR_WITHOUT_DECODER_DEPTH = 6

fun decoderDepth(config: VideoConfiguration, car: ProtocolVersion): Int =
    if (car.major >= FIRST_MAJOR_WITHOUT_DECODER_DEPTH) {
        0
    } else {
        (config.decoder_additional_depth ?: DEFAULT_DECODER_DEPTH).coerceAtLeast(0)
    }
