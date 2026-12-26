package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.AudioConfig
import io.github.octoclonius.libreauto.protocol.control.Service
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.channel

private const val BIT_DEPTH_16 = 16
private const val MAX_CHANNELS = 2

object AudioType {
    const val GUIDANCE = 1
    const val SYSTEM = 2
    const val MEDIA = 3
}

class PcmConfig(val index: Int, val sampleRate: Int, val channelCount: Int)

class AudioSink(
    val channel: Int,
    val audioType: Int,
    val codec: AudioCodec,
    val configs: List<PcmConfig>,
)

private class AudioCandidate(val sink: AudioSink, val config: PcmConfig)

private val BEST_CONFIG_FIRST: Comparator<PcmConfig> =
    compareByDescending<PcmConfig> { it.sampleRate }.thenByDescending { it.channelCount }

private val BEST_FIRST: Comparator<AudioCandidate> =
    compareByDescending<AudioCandidate> { it.sink.codec == AudioCodec.Pcm }
        .thenBy(BEST_CONFIG_FIRST) { it.config }

fun audioSink(
    response: ServiceDiscoveryResponse,
    type: Int,
    isEncodable: (AudioCodec, PcmConfig) -> Boolean,
): AudioSink? =
    response.services
        .mapNotNull { service -> audioSinkOf(service, type, isEncodable) }
        .flatMap { sink -> sink.configs.map { AudioCandidate(sink, it) } }
        .minWithOrNull(BEST_FIRST)
        ?.sink

fun preferredAudioConfig(configs: List<PcmConfig>, accepted: List<Int>): PcmConfig? =
    configs.filter { it.index in accepted }.minWithOrNull(BEST_CONFIG_FIRST)

private fun audioSinkOf(
    service: Service,
    type: Int,
    isEncodable: (AudioCodec, PcmConfig) -> Boolean,
): AudioSink? {
    val sink = service.media_sink_service ?: return null
    if (sink.audio_type != type) return null
    val codec = audioCodec(sink.codec) ?: return null
    val configs =
        sink.audio_configs.mapIndexedNotNull { index, config ->
            pcmConfig(index, config)?.takeIf { isEncodable(codec, it) }
        }
    return if (configs.isEmpty()) null else AudioSink(service.channel, type, codec, configs)
}

internal fun pcmConfig(index: Int, config: AudioConfig): PcmConfig? {
    val sampleRate = config.sample_rate ?: return null
    val channelCount = config.channel_count ?: return null
    if (sampleRate <= 0 || config.bit_depth != BIT_DEPTH_16) return null
    if (channelCount !in 1..MAX_CHANNELS) return null
    return PcmConfig(index, sampleRate, channelCount)
}

fun pcmFrameBytes(config: PcmConfig, frameSamples: Int): Int =
    frameSamples * config.channelCount * BIT_DEPTH_16 / Byte.SIZE_BITS
