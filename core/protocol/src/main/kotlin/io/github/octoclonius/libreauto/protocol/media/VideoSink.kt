package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.DEFAULT_DISPLAY_ID
import io.github.octoclonius.libreauto.protocol.control.DisplayType
import io.github.octoclonius.libreauto.protocol.control.MediaSinkService
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.VideoConfig

class VideoSink(val channel: Int, val displayId: Int, val configs: List<VideoConfig>)

fun videoSink(response: ServiceDiscoveryResponse, displayType: Int): VideoSink? {
    val service =
        response.services.firstOrNull { it.media_sink_service?.isVideoFor(displayType) == true }
            ?: return null
    val channel = service.id ?: return null
    val sink = service.media_sink_service ?: return null
    return VideoSink(channel, sink.display_id ?: DEFAULT_DISPLAY_ID, sink.video_configs)
}

private fun MediaSinkService.isVideoFor(displayType: Int): Boolean =
    video_configs.isNotEmpty() && (display_type ?: DisplayType.MAIN) == displayType
