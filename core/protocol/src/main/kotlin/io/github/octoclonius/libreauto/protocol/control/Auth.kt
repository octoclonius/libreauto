package io.github.octoclonius.libreauto.protocol.control

import java.io.IOException
import java.net.ProtocolException

@Throws(IOException::class)
internal fun parseAuthComplete(body: ByteArray): Int =
    AuthComplete.ADAPTER.decode(body).status
        ?: throw ProtocolException("Auth complete without a status")
