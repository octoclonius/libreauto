package io.github.octoclonius.libreauto.protocol.media

import java.io.IOException
import java.net.ProtocolException

fun audioSetupRequest(codec: AudioCodec): ByteArray = MediaSetupRequest(codec = codec.type).encode()

fun videoSetupRequest(codec: VideoCodec): ByteArray = MediaSetupRequest(codec = codec.type).encode()

@Throws(IOException::class)
fun parseMediaSetupResponse(body: ByteArray): MediaSetupResponse {
    val response = MediaSetupResponse.ADAPTER.decode(body)
    if (response.status == null) throw ProtocolException("Media setup response without a status")
    return response
}
