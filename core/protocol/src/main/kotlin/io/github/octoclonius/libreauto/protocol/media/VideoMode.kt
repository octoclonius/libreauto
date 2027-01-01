package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration
import java.net.ProtocolException

data class VideoMode(
    val codec: VideoCodec,
    val width: Int,
    val height: Int,
    val framesPerSecond: Int,
)

enum class EncoderKind {
    Software,
    Hardware,
}

private class Candidate(val index: Int, val mode: VideoMode, val encoder: EncoderKind)

private val BEST_FIRST: Comparator<Candidate> =
    compareByDescending<Candidate> { it.encoder == EncoderKind.Hardware }
        .thenByDescending { it.mode.width.toLong() * it.mode.height }
        .thenByDescending { it.mode.codec }
        .thenByDescending { it.mode.framesPerSecond }

private fun candidate(
    index: Int,
    config: VideoConfiguration,
    encoderKind: (VideoMode) -> EncoderKind?,
): Candidate? {
    val mode = videoMode(config) ?: return null
    return encoderKind(mode)?.let { Candidate(index, mode, it) }
}

internal fun videoMode(config: VideoConfiguration): VideoMode? {
    val codec = videoCodec(config.video_codec_type) ?: return null
    val (width, height) = frameSize(config)
    return VideoMode(codec, width, height, framesPerSecond(config))
}

fun preferredVideoCodec(
    configs: List<VideoConfiguration>,
    encoderKind: (VideoMode) -> EncoderKind?,
): VideoCodec? =
    configs
        .mapIndexedNotNull { index, config -> candidate(index, config, encoderKind) }
        .minWithOrNull(BEST_FIRST)
        ?.mode
        ?.codec

@Throws(ProtocolException::class)
fun preferredConfigIndex(
    configs: List<VideoConfiguration>,
    accepted: List<Int>,
    codec: VideoCodec,
    encoderKind: (VideoMode) -> EncoderKind?,
): Int? {
    if (accepted.isEmpty()) throw ProtocolException("The car accepted no video config")
    accepted
        .firstOrNull { it !in configs.indices }
        ?.let { throw ProtocolException("The car accepted video config $it of ${configs.size}") }
    return accepted
        .mapNotNull { index -> candidate(index, configs[index], encoderKind) }
        .filter { it.mode.codec == codec }
        .minWithOrNull(BEST_FIRST)
        ?.index
}
