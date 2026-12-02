package io.github.octoclonius.libreauto.protocol.control

import io.github.octoclonius.libreauto.protocol.message

fun discovery(vararg services: ByteArray) =
    parseServiceDiscoveryResponse(services.map { message(1, it) }.reduce(ByteArray::plus))
