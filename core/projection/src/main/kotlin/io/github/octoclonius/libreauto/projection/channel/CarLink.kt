package io.github.octoclonius.libreauto.projection.channel

import android.os.Process
import io.github.octoclonius.libreauto.projection.CarTransport
import io.github.octoclonius.libreauto.projection.runCancellable
import io.github.octoclonius.libreauto.protocol.FrameWriter
import io.github.octoclonius.libreauto.protocol.OutgoingMessage
import io.github.octoclonius.libreauto.protocol.SendPriority
import io.github.octoclonius.libreauto.protocol.SendQueue

internal class CarLink(private val transport: CarTransport, private val writer: FrameWriter) {

    private val queue = SendQueue()

    fun sender(channel: Int, priority: SendPriority): ChannelSender {
        queue.addChannel(channel, priority)
        return ChannelSender(this, channel)
    }

    fun send(message: OutgoingMessage): Boolean = queue.offer(message)

    fun sendLast(message: OutgoingMessage) {
        queue.endWith(message)
    }

    suspend fun writeFrames() {
        runCancellable(::cancelWriting) {
            val priority = Process.getThreadPriority(Process.myTid())
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            try {
                while (true) writer.write(queue.take() ?: break)
            } finally {
                Process.setThreadPriority(priority)
            }
        }
    }

    private fun cancelWriting() {
        queue.end()
        transport.close()
    }
}
