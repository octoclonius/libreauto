package io.github.octoclonius.libreauto.protocol.control

import java.io.IOException

@Throws(IOException::class)
fun parsePingRequest(body: ByteArray): Long? = PingRequest.ADAPTER.decode(body).timestamp

fun pingRequest(timestamp: Long): ByteArray = PingRequest(timestamp = timestamp).encode()

fun pingResponse(timestamp: Long?): ByteArray = PingResponse(timestamp = timestamp).encode()
