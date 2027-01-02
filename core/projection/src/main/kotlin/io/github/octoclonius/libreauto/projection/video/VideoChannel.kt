package io.github.octoclonius.libreauto.projection.video

import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.CarScreen
import io.github.octoclonius.libreauto.projection.display.NO_INSETS
import io.github.octoclonius.libreauto.projection.display.appsArea
import io.github.octoclonius.libreauto.projection.display.carGeometry
import io.github.octoclonius.libreauto.projection.display.carLayout
import io.github.octoclonius.libreauto.projection.display.cutoutInsets
import io.github.octoclonius.libreauto.projection.display.isEmpty
import io.github.octoclonius.libreauto.projection.display.maxAppsDensity
import io.github.octoclonius.libreauto.projection.media.MediaInitializationException
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.UiConfig
import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration
import io.github.octoclonius.libreauto.protocol.control.uiElements
import io.github.octoclonius.libreauto.protocol.media.MediaMessageId
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import io.github.octoclonius.libreauto.protocol.media.decoderDepth
import io.github.octoclonius.libreauto.protocol.media.isProjected
import io.github.octoclonius.libreauto.protocol.media.maxUnacked
import io.github.octoclonius.libreauto.protocol.media.nativeVideoFocusRequest
import io.github.octoclonius.libreauto.protocol.media.parseMediaAck
import io.github.octoclonius.libreauto.protocol.media.parseMediaConfig
import io.github.octoclonius.libreauto.protocol.media.parseUpdateUiConfigRequest
import io.github.octoclonius.libreauto.protocol.media.parseVideoFocusNotification
import io.github.octoclonius.libreauto.protocol.media.preferredConfigIndex
import io.github.octoclonius.libreauto.protocol.media.projectedVideoFocusRequest
import io.github.octoclonius.libreauto.protocol.media.uiConfig
import io.github.octoclonius.libreauto.protocol.media.uiConfigInUse
import io.github.octoclonius.libreauto.protocol.media.updateUiConfigReply
import io.github.octoclonius.libreauto.protocol.media.updatedUiConfig
import io.github.octoclonius.libreauto.protocol.media.videoFormat
import io.github.octoclonius.libreauto.protocol.media.videoSetup
import io.github.octoclonius.libreauto.protocol.media.withUiConfig
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first

internal class VideoChannel(
    sender: ChannelSender,
    private val configs: List<VideoConfiguration>,
    private val codec: VideoCodec,
    private val car: ProtocolVersion,
    private val isDriverOnRight: Boolean,
    private val sessionConfiguration: Int,
    private val screen: CarScreen,
    private val scope: CoroutineScope,
    private val onFailed: (IOException) -> Unit,
) : CarChannel(sender, "video") {

    companion object {
        private const val TAG = "VideoChannel"
    }

    private val focusChanges = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)

    private var state: VideoChannelState? = VideoChannelState.SettingUp()
        set(value) {
            val wasProjecting = isProjecting(field)
            field = value
            if (isProjecting(value) != wasProjecting) screen.onVideoFocus(isProjecting(value))
        }

    val layout: CarLayout?
        get() = (state as? VideoChannelState.Started)?.layout

    val isProjected: Boolean
        get() = state?.isProjected == true

    override fun onOpened() {
        sender.send(MediaMessageId.SETUP, videoSetup(codec))
        Log.i(TAG, "Requested the video setup on channel $channel in $codec")
    }

    override fun onRefused() {
        state = null
    }

    override fun handle(message: ChannelMessage): Boolean {
        val current = state ?: return false
        when {
            current is VideoChannelState.SettingUp && message.type == MediaMessageId.CONFIG ->
                state = onConfig(current, message)
            message.type == MediaMessageId.VIDEO_FOCUS_NOTIFICATION ->
                state = onFocus(current, message)
            message.type == MediaMessageId.UPDATE_UI_CONFIG_REQUEST ->
                state = onUpdateUiConfigRequest(current, message)
            current is VideoChannelState.Started && message.type == MediaMessageId.ACK -> {
                val ack = parseMediaAck(message.body)
                current.stream.onAck(ack.session, ack.count)
            }
            else -> return false
        }
        return true
    }

    override fun close() {
        (state as? VideoChannelState.Started)?.stream?.close()
        state = null
    }

    private fun onConfig(
        current: VideoChannelState.SettingUp,
        message: ChannelMessage,
    ): VideoChannelState {
        val response = parseMediaConfig(message.body)
        Log.i(
            TAG,
            "The car answered the setup of the video channel $channel: " +
                "status ${response.status}, " +
                "up to ${response.max_unacked} unacked frames, " +
                "configs ${response.configuration_indices}",
        )
        val maxUnacked = maxUnacked(response)
        val configIndex =
            preferredConfigIndex(
                configs,
                response.configuration_indices,
                codec,
                EncoderSettings::encoderKind,
            )
                ?: throw MediaInitializationException(
                    "The phone can't encode any of the video configs " +
                        "${response.configuration_indices} the car accepted on channel $channel " +
                        "with $codec"
                )
        val config = configs[configIndex]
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
        sender.send(MediaMessageId.VIDEO_FOCUS_REQUEST, projectedVideoFocusRequest())
        Log.i(TAG, "Requested projected video focus on channel $channel")
    }

    private fun onUpdateUiConfigRequest(
        current: VideoChannelState,
        message: ChannelMessage,
    ): VideoChannelState {
        val update = parseUpdateUiConfigRequest(message.body)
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
        }
    }

    suspend fun requestFocus(): Boolean {
        val current = state ?: return false
        if (current.isProjected) return true
        if (current !is VideoChannelState.SettingUp) requestProjectedFocus()
        return focusChanges.first()
    }

    fun requestNativeFocus() {
        sender.send(MediaMessageId.VIDEO_FOCUS_REQUEST, nativeVideoFocusRequest())
        Log.i(TAG, "Requested native video focus on channel $channel")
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
        val layout =
            layout(previous.format, current.uiConfig, previous.appsDensity) ?: return current
        if (layout == previous) return current
        Log.i(TAG, "Laid out the screen again for the car system UI: apps ${layout.apps}")
        current.stream.updateLayout(layout) {}
        return current.copy(layout = layout)
    }

    private fun applyUpdates(current: VideoChannelState.Started): VideoChannelState.Started {
        val updates = current.pendingUpdates
        val (format, uiConfig) = updates.last()
        val previous = current.layout
        val layout = layout(format, uiConfig, maxAppsDensity(previous, format))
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

    private fun layout(format: VideoFormat, uiConfig: UiConfig, maxAppsDensity: Int): CarLayout? {
        val uiElements = uiElements(uiConfig, sessionConfiguration, car)
        val geometry = carGeometry(format, isDriverOnRight, uiElements)
        val providedInsets = screen.getProvidedInsets(geometry) ?: return null
        val apps = geometry.appsArea(providedInsets)
        if (apps.isEmpty) {
            Log.e(TAG, "No apps area is left in $geometry with the provided insets $providedInsets")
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
        logUnused(nextFormat, "the UI config update")
        return nextFormat to uiConfigInUse(nextFormat, next)
    }

    private fun reply(uiConfig: UiConfig) {
        if (sender.send(MediaMessageId.UPDATE_UI_CONFIG_REPLY, updateUiConfigReply(uiConfig))) {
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
        if (format.cutouts.isNotEmpty() && cutoutInsets(format) == NO_INSETS) {
            Log.w(
                TAG,
                "Ignored the cutout ${format.cutouts.first()} of $source: " +
                    "it's empty or spans the width of the visible " +
                    "${format.visibleWidth}x${format.visibleHeight}",
            )
        }
    }

    private fun onFocus(current: VideoChannelState, message: ChannelMessage): VideoChannelState {
        val notification = parseVideoFocusNotification(message.body)
        Log.i(
            TAG,
            "Video focus on channel $channel: mode ${notification.focus}, " +
                "unsolicited ${notification.unsolicited}",
        )
        focusChanges.tryEmit(notification.isProjected)
        return when (current) {
            is VideoChannelState.SettingUp -> current.copy(isProjected = notification.isProjected)
            is VideoChannelState.Ready ->
                if (notification.isProjected) start(current) else current.copy(isProjected = false)
            is VideoChannelState.Started -> onFocusChanged(current, notification.isProjected)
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
        val layout = layout(ready.format, ready.uiConfig, ready.format.density)
        if (layout == null) {
            Log.i(TAG, "The video on channel $channel waits for the car system UI's insets")
            return ready.copy(isProjected = true)
        }
        val stream =
            VideoStream(
                channel,
                layout,
                ready.configIndex,
                codec,
                ready.decoderDepth,
                ready.maxUnacked,
                sender::send,
                screen,
                scope,
                onFailed,
            )
        stream.start()
        return VideoChannelState.Started(layout, ready.uiConfig, stream, isProjected = true)
    }
}

private fun isProjecting(state: VideoChannelState?): Boolean =
    state is VideoChannelState.Started && state.isProjected

private sealed interface VideoChannelState {

    val isProjected: Boolean

    data class SettingUp(
        override val isProjected: Boolean = false,
        val pendingUiConfigs: List<UiConfig> = emptyList(),
    ) : VideoChannelState

    data class Ready(
        val configIndex: Int,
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
