package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.VideoConfig

fun videoConfig(vararg fields: ByteArray): VideoConfig =
    VideoConfig.ADAPTER.decode(fields.reduce(ByteArray::plus))
