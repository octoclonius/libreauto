package io.github.octoclonius.libreauto.projection

import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CarInfo
import io.github.octoclonius.libreauto.projection.audio.CarAudio
import io.github.octoclonius.libreauto.projection.audio.DivertedAudio
import io.github.octoclonius.libreauto.projection.audio.isEncodable
import io.github.octoclonius.libreauto.projection.bluetooth.BluetoothChannel
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.CarLink
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.channel.logUnhandled
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.display.CarHome
import io.github.octoclonius.libreauto.projection.display.CarScreen
import io.github.octoclonius.libreauto.projection.display.ClusterBlankActivity
import io.github.octoclonius.libreauto.projection.display.ClusterScreen
import io.github.octoclonius.libreauto.projection.display.MainScreen
import io.github.octoclonius.libreauto.projection.input.CarButtons
import io.github.octoclonius.libreauto.projection.input.InputChannel
import io.github.octoclonius.libreauto.projection.media.MediaInitializationException
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.phone.PhoneStatusChannel
import io.github.octoclonius.libreauto.projection.playback.MediaPlaybackStatusChannel
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarComponents
import io.github.octoclonius.libreauto.projection.roles.CarLauncherConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.tasks.SavedTasksRepository
import io.github.octoclonius.libreauto.projection.video.EncoderSettings
import io.github.octoclonius.libreauto.projection.video.VideoChannel
import io.github.octoclonius.libreauto.protocol.CONTROL_CHANNEL
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.SendPriority
import io.github.octoclonius.libreauto.protocol.bluetooth.carBluetooth
import io.github.octoclonius.libreauto.protocol.control.DisplayType
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.input.inputSource
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoSink
import io.github.octoclonius.libreauto.protocol.media.audioSink
import io.github.octoclonius.libreauto.protocol.media.audioSource
import io.github.octoclonius.libreauto.protocol.media.preferredVideoCodec
import io.github.octoclonius.libreauto.protocol.media.videoSink
import io.github.octoclonius.libreauto.protocol.phone.phoneStatusChannel
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackStatusChannel
import io.github.octoclonius.libreauto.teardown.closeAll
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class CarSession(
    private val context: Context,
    private val link: CarLink,
    private val control: ChannelSender,
    private val version: ProtocolVersion,
    car: CarInfo,
    private val calls: PhoneCalls,
    private val privileged: PrivilegedServiceConnection,
    private val permissions: PermissionsRepository,
    components: CarComponents,
    savedTasks: SavedTasksRepository,
    private val mediaResumption: MediaResumption,
    private val dispatcher: CoroutineDispatcher,
) {

    companion object {
        private const val TAG = "CarSession"
    }

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val displays = CarDisplays(CarHome(context, components.launcher.home))
    private val tasks =
        CarTasks(
            displays.car,
            scope,
            savedTasks,
            components.systemUi.service.packageName,
        )
    private val launcher =
        CarLauncherConnection(
            context,
            components.launcher,
            car,
            displays,
            ::showCarScreen,
        )
    private val systemUi =
        CarSystemUiConnection(
            context,
            components.systemUi,
            car,
            displays,
            tasks,
            launcher,
            privileged,
            ::showCarScreen,
            ::relayoutVideo,
        )

    private val messages = Channel<ChannelMessage>(Channel.UNLIMITED)
    private val channels = LinkedHashMap<Int, CarChannel>()
    private var mainVideo: VideoChannel? = null
    private var audio: CarAudio? = null

    fun start(connection: CoroutineScope, services: ServiceDiscoveryResponse) {
        launcher.start(scope)
        systemUi.start(scope)
        connection.launch(dispatcher) {
            startVideo(services)
            startCluster(services)
            startAudio(services)
            startBluetooth(services)
            startMediaPlaybackStatus(services)
            startPhoneStatus(services)
            for (message in messages) handle(message)
        }
    }

    fun onMessage(message: ChannelMessage) {
        messages.trySend(message)
    }

    suspend fun close() {
        withContext(dispatcher) {
            closeAll(TAG) {
                step("Moving the car's tasks to the phone") { tasks.moveToPhone() }
                step("Closing the car audio") { audio?.close() }
                for (channel in channels.values) {
                    step("Closing the channel ${channel.channel}") { channel.close() }
                }
                step("Refusing the car system UI's calls") { systemUi.close() }
                step("Canceling the session's work") { scope.cancel() }
            }
        }
    }

    private fun onMediaFailed(cause: IOException) {
        messages.close(cause)
    }

    private fun handle(message: ChannelMessage) {
        val isHandled =
            if (message.channel == CONTROL_CHANNEL) {
                onAudioFocus(message)
            } else {
                channels[message.channel]?.onMessage(message) == true
            }
        if (!isHandled) logUnhandled(TAG, message)
    }

    private fun onAudioFocus(message: ChannelMessage): Boolean {
        val current = audio ?: return false
        current.onFocusNotification(message)
        return true
    }

    private fun startVideo(services: ServiceDiscoveryResponse) {
        val sink = videoSink(services, DisplayType.MAIN)
        if (sink == null) {
            Log.w(TAG, "The car has no video channel for its main display")
            return
        }
        val codec =
            preferredVideoCodec(sink.configs, EncoderSettings::encoderKind)
                ?: throw MediaInitializationException(
                    "The phone can't encode any of the video configs ${sink.configs} the car " +
                        "offered on channel ${sink.channel}"
                )
        val screen = MainScreen(displays, tasks, privileged)
        val video = videoChannel(services, sink, codec, screen)
        mainVideo = video
        open(video)
        val source = inputSource(services, sink.displayId)
        if (source == null) {
            Log.w(TAG, "The car has no input channel for display ${sink.displayId}")
            return
        }
        val buttons =
            CarButtons(
                context,
                calls,
                displays.car,
                tasks,
                systemUi,
                privileged,
                scope,
                video,
            )
        open(
            InputChannel(
                link.sender(source.channel, SendPriority.Default),
                source.keycodes,
                video::layout,
                buttons,
                displays,
                systemUi::onTouchEvent,
            )
        )
    }

    private fun startCluster(services: ServiceDiscoveryResponse) {
        val sink = videoSink(services, DisplayType.CLUSTER)
        if (sink == null) {
            Log.i(TAG, "The car has no video channel for its cluster")
            return
        }
        val codec = preferredVideoCodec(sink.configs, EncoderSettings::encoderKind)
        if (codec == null) {
            Log.w(TAG, "The phone can't encode any of the cluster's video configs ${sink.configs}")
            return
        }
        val screen = ClusterScreen(displays, tasks, ClusterBlankActivity.pendingIntent(context))
        open(videoChannel(services, sink, codec, screen))
    }

    private fun videoChannel(
        services: ServiceDiscoveryResponse,
        sink: VideoSink,
        codec: VideoCodec,
        screen: CarScreen,
    ): VideoChannel =
        VideoChannel(
            link.sender(sink.channel, SendPriority.Video),
            sink.configs,
            codec,
            version,
            services.session_configuration ?: 0,
            screen,
            scope,
            ::onMediaFailed,
        )

    private fun startAudio(services: ServiceDiscoveryResponse) {
        val sinks =
            DivertedAudio.entries.mapNotNull { audioSink(services, it.audioType, ::isEncodable) }
        if (sinks.isEmpty()) {
            Log.w(TAG, "The car has no media or guidance audio channel LibreAuto can use")
        }
        val source = audioSource(services)
        if (source == null) Log.w(TAG, "The car has no microphone LibreAuto can use")
        if (sinks.isEmpty() && source == null) return
        val carAudio =
            CarAudio(
                context,
                link,
                sinks,
                source,
                control,
                calls,
                privileged,
                mediaResumption,
                scope,
                ::onMediaFailed,
            )
        audio = carAudio
        carAudio.channels.forEach(::open)
    }

    private fun startBluetooth(services: ServiceDiscoveryResponse) {
        val bluetooth = carBluetooth(services)
        if (bluetooth == null) {
            Log.w(TAG, "The car has no Bluetooth service LibreAuto can pair with")
            return
        }
        open(
            BluetoothChannel(
                context,
                link.sender(bluetooth.channel, SendPriority.Default),
                bluetooth,
                version,
                privileged,
                permissions,
                scope,
            )
        )
    }

    private fun startMediaPlaybackStatus(services: ServiceDiscoveryResponse) {
        val channel = mediaPlaybackStatusChannel(services)
        if (channel == null) {
            Log.i(TAG, "The car has no media playback status channel")
            return
        }
        open(
            MediaPlaybackStatusChannel(
                context,
                link.sender(channel, SendPriority.Default),
                privileged,
                scope,
            )
        )
    }

    private fun startPhoneStatus(services: ServiceDiscoveryResponse) {
        val channel = phoneStatusChannel(services)
        if (channel == null) {
            Log.i(TAG, "The car has no phone status channel")
            return
        }
        open(
            PhoneStatusChannel(
                context,
                link.sender(channel, SendPriority.Default),
                calls,
                permissions,
                scope,
            )
        )
    }

    private fun open(channel: CarChannel) {
        channels[channel.channel] = channel
        channel.open()
    }

    private fun showCarScreen() {
        scope.launch { mainVideo?.requestNativeFocus() }
    }

    private fun relayoutVideo() {
        channels.values.filterIsInstance<VideoChannel>().forEach(VideoChannel::relayout)
    }
}
