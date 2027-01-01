package io.github.octoclonius.libreauto.protocol.media

import java.io.IOException
import java.net.ProtocolException

object ConfigStatus {
    const val WAIT = 1
    const val READY = 2
}

fun audioSetup(codec: AudioCodec): ByteArray = Setup(type = codec.type).encode()

fun videoSetup(codec: VideoCodec): ByteArray = Setup(type = codec.type).encode()

@Throws(IOException::class)
fun parseMediaConfig(body: ByteArray): Config {
    val config = Config.ADAPTER.decode(body)
    if (config.status == null) throw ProtocolException("Media config without a status")
    return config
}

@Throws(ProtocolException::class)
fun maxUnacked(config: Config): Int =
    config.max_unacked?.takeIf { it > 0 }
        ?: throw ProtocolException("The car allows ${config.max_unacked} unacked messages")
