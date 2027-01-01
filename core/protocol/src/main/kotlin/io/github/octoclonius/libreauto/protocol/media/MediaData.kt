package io.github.octoclonius.libreauto.protocol.media

import java.io.IOException
import java.net.ProtocolException
import java.nio.ByteBuffer

private const val TIMESTAMP_SIZE = 8

fun mediaData(timestampUs: Long, data: ByteArray): ByteArray =
    ByteBuffer.allocate(TIMESTAMP_SIZE + data.size).putLong(timestampUs).put(data).array()

@Throws(ProtocolException::class)
fun mediaDataPayload(body: ByteArray): ByteArray {
    if (body.size < TIMESTAMP_SIZE) throw ProtocolException("Media data of ${body.size} bytes")
    return body.copyOfRange(TIMESTAMP_SIZE, body.size)
}

fun mediaAck(session: Int, count: Int): ByteArray = Ack(session_id = session, ack = count).encode()

class MediaAcknowledgment(val session: Int?, val count: Int)

@Throws(IOException::class)
fun parseMediaAck(body: ByteArray): MediaAcknowledgment {
    val ack = Ack.ADAPTER.decode(body)
    val count = ack.ack
    if (count == null || count < 1) throw ProtocolException("Ack of $count frames")
    return MediaAcknowledgment(ack.session_id, count)
}
