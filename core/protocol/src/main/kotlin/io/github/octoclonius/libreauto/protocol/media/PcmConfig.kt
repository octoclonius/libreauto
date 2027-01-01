package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.AudioConfiguration

private const val BIT_DEPTH_16 = 16
private const val MAX_CHANNELS = 2

class PcmConfig(val index: Int, val sampleRate: Int, val channelCount: Int)

internal fun pcmConfig(index: Int, config: AudioConfiguration): PcmConfig? {
    val sampleRate = config.sampling_rate ?: return null
    val channelCount = config.number_of_channels ?: return null
    if (sampleRate <= 0 || config.number_of_bits != BIT_DEPTH_16) return null
    if (channelCount !in 1..MAX_CHANNELS) return null
    return PcmConfig(index, sampleRate, channelCount)
}

fun pcmFrameBytes(config: PcmConfig, frameSamples: Int): Int =
    frameSamples * config.channelCount * BIT_DEPTH_16 / Byte.SIZE_BITS
