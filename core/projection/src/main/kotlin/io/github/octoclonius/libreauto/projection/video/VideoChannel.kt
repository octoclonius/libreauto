package io.github.octoclonius.libreauto.projection.video

import android.util.Log
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.appsArea
import io.github.octoclonius.libreauto.car.api.cutoutInsets
import io.github.octoclonius.libreauto.car.api.isEmpty
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.channel.isChannelOpened
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.CarScreen
import io.github.octoclonius.libreauto.projection.display.carGeometry
import io.github.octoclonius.libreauto.projection.display.carLayout
import io.github.octoclonius.libreauto.projection.display.maxAppsDensity
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.MessageType
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.UiConfig
import io.github.octoclonius.libreauto.protocol.control.VideoConfig
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import io.github.octoclonius.libreauto.protocol.media.decoderDepth
import io.github.octoclonius.libreauto.protocol.media.isProjected
import io.github.octoclonius.libreauto.protocol.media.margins
import io.github.octoclonius.libreauto.protocol.media.parseMediaAck
import io.github.octoclonius.libreauto.protocol.media.parseMediaSetupResponse
import io.github.octoclonius.libreauto.protocol.media.parseUiConfigUpdate
import io.github.octoclonius.libreauto.protocol.media.parseVideoFocusNotification
import io.github.octoclonius.libreauto.protocol.media.preferredConfigIndex
import io.github.octoclonius.libreauto.protocol.media.preferredVideoCodec
import io.github.octoclonius.libreauto.protocol.media.projectedVideoFocusRequest
import io.github.octoclonius.libreauto.protocol.media.uiConfig
import io.github.octoclonius.libreauto.protocol.media.uiConfigInUse
import io.github.octoclonius.libreauto.protocol.media.uiConfigUpdateReply
import io.github.octoclonius.libreauto.protocol.media.updatedUiConfig
import io.github.octoclonius.libreauto.protocol.media.videoFormat
import io.github.octoclonius.libreauto.protocol.media.videoSetupRequest
import io.github.octoclonius.libreauto.protocol.media.withUiConfig
import java.io.IOException
import java.net.ProtocolException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first

internal class VideoChannel(
    private val sender: ChannelSender,
    configs: List<VideoConfig>,
    private val car: ProtocolVersion,
    private val isDriverOnRight: Boolean,
    private val screen: CarScreen,
    private val profiler: VideoProfiler,
) : CarChannel {

    companion object {
        private const val TAG = "VideoChannel"
    }

    private val focusChanges = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)

    private var state: VideoChannelState? = VideoChannelState.Opening(configs)
        set(value) {
            val wasProjecting = isProjecting(field)
            field = value
            if (isProjecting(value) != wasProjecting) screen.onVideoFocus(isProjecting(value))
        }

    override val channel: Int
        get() = sender.channel

    val layout: CarLayout?
        get() = (state as? VideoChannelState.Started)?.layout

    val isProjected: Boolean
        get() = state?.isProjected == true

    override fun open() {
        Log.i(TAG, "Opening the video channel $channel")
        sender.sendOpenRequest()
    }

    override fun onMessage(message: ChannelMessage): Boolean {
        val current = state
        when {
            current is VideoChannelState.Opening &&
                message.type == MessageType.CHANNEL_OPEN_RESPONSE ->
                state =
                    if (isChannelOpened(TAG, message, "video")) {
                        setUp(current.configs)
                    } else {
                        null
                    }
            current is VideoChannelState.SettingUp &&
                message.type == MediaMessageType.SETUP_RESPONSE ->
                state = onSetupResponse(current, message)
            current != null &&
                current !is VideoChannelState.Opening &&
                message.type == MediaMessageType.VIDEO_FOCUS_NOTIFICATION ->
                state = onFocus(current, message)
            current != null &&
                current !is VideoChannelState.Opening &&
                message.type == MediaMessageType.UPDATE_UI_CONFIG_REQUEST ->
                state = onUiConfigUpdate(current, message)
            current is VideoChannelState.Started && message.type == MediaMessageType.ACK -> {
                val ack = parseMediaAck(message.body)
                current.stream.acknowledge(ack.session, ack.count)
            }
            else -> return false
        }
        return true
    }

    override fun close() {
        (state as? VideoChannelState.Started)?.stream?.close()
        state = null
        screen.onCarDensity(null)
    }

    private fun setUp(configs: List<VideoConfig>): VideoChannelState.SettingUp {
        val codec =
            preferredVideoCodec(configs, EncoderSettings::encoderKind)
                ?: throw IOException(
                    "The phone can't encode any of the video configs $configs " +
                        "the car offered on channel $channel"
                )
        sender.send(MediaMessageType.SETUP_REQUEST, videoSetupRequest(codec))
        Log.i(TAG, "Requested the video setup on channel $channel in $codec")
        return VideoChannelState.SettingUp(configs, codec)
    }

    private fun onSetupResponse(
        current: VideoChannelState.SettingUp,
        message: ChannelMessage,
    ): VideoChannelState {
        val response = parseMediaSetupResponse(message.body)
        Log.i(
            TAG,
            "The car set up the video channel $channel: " +
                "status ${response.status}, " +
                "up to ${response.max_unacked} unacked frames, " +
                "configs ${response.config_indexes}",
        )
        val maxUnacked = response.max_unacked
        if (maxUnacked == null || maxUnacked <= 0) {
            throw ProtocolException(
                "The car allows $maxUnacked unacked frames on the video channel $channel"
            )
        }
        val configIndex =
            preferredConfigIndex(
                current.configs,
                response.config_indexes,
                current.codec,
                EncoderSettings::encoderKind,
            )
                ?: throw IOException(
                    "The phone can't encode any of the video configs " +
                        "${response.config_indexes} the car accepted on channel $channel " +
                        "with ${current.codec}"
                )
        val config = current.configs[configIndex]
        val decoderDepth = decoderDepth(config, car)
        Log.i(
            TAG,
            "Video config $configIndex has density ${config.density}, decoder depth $decoderDepth",
        )
        var format = videoFormat(config)
        screen.onCarDensity(format.density)
        logUnused(format, "video config $configIndex")
        var uiConfig = uiConfig(config)
        for (update in current.pendingUiConfigs) {
            val (updatedFormat, updatedUiConfig) = updated(format, uiConfig, update)
            format = updatedFormat
            uiConfig = updatedUiConfig
            reply(uiConfig)
        }
        val ready =
            VideoChannelState.Ready(
                configIndex,
                current.codec,
                format,
                uiConfig,
                decoderDepth,
                maxUnacked,
            )
        if (current.isProjected) return start(ready)
        if (!screen.requestsVideoFocus) return ready
        requestProjectedFocus()
        return ready
    }

    private fun requestProjectedFocus() {
        sender.send(MediaMessageType.VIDEO_FOCUS_REQUEST, projectedVideoFocusRequest())
        Log.i(TAG, "Requested projected video focus on channel $channel")
    }

    private fun onUiConfigUpdate(
        current: VideoChannelState,
        message: ChannelMessage,
    ): VideoChannelState {
        val update = parseUiConfigUpdate(message.body)
        Log.i(TAG, "The car updated its UI config on channel $channel: $update")
        return when (current) {
            is VideoChannelState.SettingUp ->
                current.copy(pendingUiConfigs = current.pendingUiConfigs + update)
            is VideoChannelState.Ready -> {
                val (format, uiConfig) = updated(current.format, current.uiConfig, update)
                reply(uiConfig)
                current.copy(format = format, uiConfig = uiConfig)
            }
            is VideoChannelState.Started -> {
                val (format, uiConfig) =
                    current.pendingUpdates.lastOrNull()
                        ?: (current.layout.format to current.uiConfig)
                applyUpdates(
                    current.copy(
                        pendingUpdates = current.pendingUpdates + updated(format, uiConfig, update)
                    )
                )
            }
            else -> current
        }
    }

    suspend fun requestFocus(): Boolean {
        val current = state ?: return false
        if (current.isProjected) return true
        if (current is VideoChannelState.Ready || current is VideoChannelState.Started) {
            requestProjectedFocus()
        }
        return focusChanges.first()
    }

    fun relayout() {
        state =
            when (val current = state) {
                is VideoChannelState.Ready -> if (current.isProjected) start(current) else current
                is VideoChannelState.Started ->
                    if (current.pendingUpdates.isEmpty()) relayout(current)
                    else applyUpdates(current)
                else -> current
            }
    }

    private fun relayout(current: VideoChannelState.Started): VideoChannelState.Started {
        val previous = current.layout
        val layout = layout(previous.format, previous.appsDensity) ?: return current
        if (layout == previous) return current
        Log.i(TAG, "Laid out the screen again for the car system UI: apps ${layout.apps}")
        current.stream.updateLayout(layout) {}
        return current.copy(layout = layout)
    }

    private fun applyUpdates(current: VideoChannelState.Started): VideoChannelState.Started {
        val updates = current.pendingUpdates
        val (format, uiConfig) = updates.last()
        val previous = current.layout
        val layout = layout(format, maxAppsDensity(previous, format))
        if (layout == null) {
            Log.i(TAG, "Holding the UI config reply on channel $channel for the car system UI")
            return current
        }
        if (layout.appsDensity < previous.appsDensity) {
            Log.i(
                TAG,
                "Lowered the apps density from ${previous.appsDensity} to " +
                    "${layout.appsDensity} dpi to keep the tablet layout",
            )
        }
        val replyAll = { updates.forEach { (_, uiConfig) -> reply(uiConfig) } }
        if (layout == previous) replyAll() else current.stream.updateLayout(layout, replyAll)
        return current.copy(layout = layout, uiConfig = uiConfig, pendingUpdates = emptyList())
    }

    private fun layout(format: VideoFormat, maxAppsDensity: Int): CarLayout? {
        val geometry = carGeometry(format, isDriverOnRight)
        val providedInsets = screen.getProvidedInsets(geometry) ?: return null
        val apps = geometry.appsArea(providedInsets)
        if (apps.isEmpty) {
            Log.e(TAG, "The provided insets $providedInsets leave no apps area in $geometry")
            return null
        }
        return carLayout(format, geometry, apps, maxAppsDensity, screen.forcesTabletLayout)
    }

    private fun updated(
        format: VideoFormat,
        uiConfig: UiConfig,
        update: UiConfig,
    ): Pair<VideoFormat, UiConfig> {
        val next = updatedUiConfig(uiConfig, update, car)
        val nextFormat = format.withUiConfig(next)
        if (nextFormat.margins != margins(next)) {
            Log.w(
                TAG,
                "Kept the margins ${format.margins}: the car's new margins ${next.margins} " +
                    "leave no visible area",
            )
        }
        logUnused(nextFormat, "the UI config update")
        return nextFormat to uiConfigInUse(nextFormat, next)
    }

    private fun reply(uiConfig: UiConfig) {
        if (sender.send(MediaMessageType.UPDATE_UI_CONFIG_REPLY, uiConfigUpdateReply(uiConfig))) {
            Log.i(TAG, "Replied to the UI config update on channel $channel with $uiConfig")
        }
    }

    private fun logUnused(format: VideoFormat, source: String) {
        if (!format.areContentInsetsUsable) {
            Log.w(
                TAG,
                "Ignored the content insets ${format.contentInsets} of $source: " +
                    "they leave no content area in the visible " +
                    "${format.visibleWidth}x${format.visibleHeight}",
            )
        }
        if (!format.areStableInsetsUsable) {
            Log.w(
                TAG,
                "Ignored the stable insets ${format.stableInsets} of $source: " +
                    "they leave no content area in the visible " +
                    "${format.visibleWidth}x${format.visibleHeight}",
            )
        }
        if (format.cutouts.size > 1) {
            Log.w(
                TAG,
                "Only the first of the cutouts ${format.cutouts} of $source " +
                    "is kept out of the layout",
            )
        }
        if (
            format.cutouts.isNotEmpty() &&
                carGeometry(format, isDriverOnRight).cutoutInsets == NO_INSETS
        ) {
            Log.w(
                TAG,
                "Ignored the cutout ${format.cutouts.first()} of $source: " +
                    "it leaves no content area in the visible " +
                    "${format.visibleWidth}x${format.visibleHeight}",
            )
        }
    }

    private fun onFocus(current: VideoChannelState, message: ChannelMessage): VideoChannelState {
        val notification = parseVideoFocusNotification(message.body)
        Log.i(
            TAG,
            "Video focus on channel $channel: mode ${notification.mode}, " +
                "unsolicited ${notification.unsolicited}",
        )
        focusChanges.tryEmit(notification.isProjected)
        return when (current) {
            is VideoChannelState.SettingUp -> current.copy(isProjected = notification.isProjected)
            is VideoChannelState.Ready ->
                if (notification.isProjected) start(current) else current.copy(isProjected = false)
            is VideoChannelState.Started -> onFocusChanged(current, notification.isProjected)
            else -> current
        }
    }

    private fun onFocusChanged(
        current: VideoChannelState.Started,
        isProjected: Boolean,
    ): VideoChannelState.Started {
        if (isProjected == current.isProjected) return current
        if (isProjected) current.stream.resume() else current.stream.pause()
        return current.copy(isProjected = isProjected)
    }

    private fun start(ready: VideoChannelState.Ready): VideoChannelState {
        val layout = layout(ready.format, ready.format.density)
        if (layout == null) {
            Log.i(TAG, "Waiting for the car system UI to start video on channel $channel")
            return ready.copy(isProjected = true)
        }
        Log.i(
            TAG,
            "Starting video on channel $channel with config ${ready.configIndex} in ${ready.codec}",
        )
        val stream =
            VideoStream(
                channel,
                layout,
                ready.configIndex,
                ready.codec,
                ready.decoderDepth,
                ready.maxUnacked,
                sender::send,
                screen,
                profiler,
            )
        stream.start()
        return VideoChannelState.Started(layout, ready.uiConfig, stream, isProjected = true)
    }
}

private fun isProjecting(state: VideoChannelState?): Boolean =
    state is VideoChannelState.Started && state.isProjected

private sealed interface VideoChannelState {

    val isProjected: Boolean

    data class Opening(val configs: List<VideoConfig>) : VideoChannelState {
        override val isProjected = false
    }

    data class SettingUp(
        val configs: List<VideoConfig>,
        val codec: VideoCodec,
        override val isProjected: Boolean = false,
        val pendingUiConfigs: List<UiConfig> = emptyList(),
    ) : VideoChannelState

    data class Ready(
        val configIndex: Int,
        val codec: VideoCodec,
        val format: VideoFormat,
        val uiConfig: UiConfig,
        val decoderDepth: Int,
        val maxUnacked: Int,
        override val isProjected: Boolean = false,
    ) : VideoChannelState

    data class Started(
        val layout: CarLayout,
        val uiConfig: UiConfig,
        val stream: VideoStream,
        override val isProjected: Boolean,
        val pendingUpdates: List<Pair<VideoFormat, UiConfig>> = emptyList(),
    ) : VideoChannelState
}
