package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.channel
import java.io.IOException

class AudioSource(val channel: Int, val config: PcmConfig)

fun audioSource(response: ServiceDiscoveryResponse): AudioSource? =
    response.services.firstNotNullOfOrNull { service ->
        service.media_source_service
            ?.takeIf { audioCodec(it.available_type) == AudioCodec.Pcm }
            ?.audio_config
            ?.let { pcmConfig(0, it) }
            ?.let { AudioSource(service.channel, it) }
    }

fun microphoneRequest(isOpen: Boolean, maxUnacked: Int): ByteArray =
    if (isOpen) {
        MicrophoneRequest(
                open_ = true,
                anc_enabled = false,
                ec_enabled = false,
                max_unacked = maxUnacked,
            )
            .encode()
    } else {
        MicrophoneRequest(open_ = false).encode()
    }

@Throws(IOException::class)
fun parseMicrophoneResponse(body: ByteArray): MicrophoneResponse =
    MicrophoneResponse.ADAPTER.decode(body)
