package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.DEFAULT_DISPLAY_ID
import io.github.octoclonius.libreauto.protocol.control.DisplayType
import io.github.octoclonius.libreauto.protocol.control.MediaSinkService
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration
import io.github.octoclonius.libreauto.protocol.control.channel

class VideoSink(val channel: Int, val displayId: Int, val configs: List<VideoConfiguration>)

fun videoSink(response: ServiceDiscoveryResponse, displayType: Int): VideoSink? =
    response.services.firstNotNullOfOrNull { service ->
        service.media_sink_service
            ?.takeIf { it.isVideoFor(displayType) }
            ?.let {
                VideoSink(service.channel, it.display_id ?: DEFAULT_DISPLAY_ID, it.video_configs)
            }
    }

private fun MediaSinkService.isVideoFor(displayType: Int): Boolean =
    video_configs.isNotEmpty() && (display_type ?: DisplayType.MAIN) == displayType
