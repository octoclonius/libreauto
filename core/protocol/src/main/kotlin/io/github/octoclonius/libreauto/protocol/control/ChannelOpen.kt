package io.github.octoclonius.libreauto.protocol.control

import java.io.IOException

private const val PRIORITY = 0

fun channelOpenRequest(channel: Int): ByteArray =
    ChannelOpenRequest(priority = PRIORITY, service_id = channel).encode()

@Throws(IOException::class)
fun parseChannelOpenResponse(body: ByteArray): Int? =
    ChannelOpenResponse.ADAPTER.decode(body).status
