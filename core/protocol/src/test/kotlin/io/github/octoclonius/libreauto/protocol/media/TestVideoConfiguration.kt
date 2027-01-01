package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration

fun videoConfiguration(vararg fields: ByteArray): VideoConfiguration =
    VideoConfiguration.ADAPTER.decode(fields.reduce(ByteArray::plus))
