package io.github.octoclonius.libreauto.protocol.control

object VoiceSessionStatus {
    const val START = 1
    const val END = 2
}

fun voiceSessionNotification(status: Int): ByteArray =
    VoiceSessionNotification(status = status).encode()
