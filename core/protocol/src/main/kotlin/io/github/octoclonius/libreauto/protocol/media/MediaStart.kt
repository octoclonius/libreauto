package io.github.octoclonius.libreauto.protocol.media

fun mediaStart(session: Int, configIndex: Int): ByteArray =
    Start(session_id = session, configuration_index = configIndex).encode()
