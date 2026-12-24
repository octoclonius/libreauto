package io.github.octoclonius.libreauto.projection

import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.projection.audio.AudioChannel
import io.github.octoclonius.libreauto.projection.audio.CarAudio
import io.github.octoclonius.libreauto.projection.audio.MicrophoneChannel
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
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.phone.PhoneStatusChannel
import io.github.octoclonius.libreauto.projection.playback.MediaPlaybackStatusChannel
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarComponents
import io.github.octoclonius.libreauto.projection.roles.CarLauncherConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiSession
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.tasks.SavedTasksRepository
import io.github.octoclonius.libreauto.projection.video.EncoderSettings
import io.github.octoclonius.libreauto.projection.video.NoVideoProfiler
import io.github.octoclonius.libreauto.projection.video.VideoChannel
import io.github.octoclonius.libreauto.projection.video.VideoProfiler
import io.github.octoclonius.libreauto.protocol.CONTROL_CHANNEL
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.SendPriority
import io.github.octoclonius.libreauto.protocol.bluetooth.carBluetooth
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.DisplayType
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.input.inputSource
import io.github.octoclonius.libreauto.protocol.media.AudioType
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoSink
import io.github.octoclonius.libreauto.protocol.media.audioSink
import io.github.octoclonius.libreauto.protocol.media.audioSource
import io.github.octoclonius.libreauto.protocol.media.preferredVideoCodec
import io.github.octoclonius.libreauto.protocol.media.videoSink
import io.github.octoclonius.libreauto.protocol.phone.phoneStatusChannel
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackStatusChannel
import java.io.Closeable
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking

internal class CarSession(
    private val context: Context,
    private val link: CarLink,
    private val control: ChannelSender,
    private val version: ProtocolVersion,
    private val car: CarInfo,
    private val calls: PhoneCalls,
    private val privileged: PrivilegedServiceConnection,
    private val permissions: PermissionsRepository,
    components: CarComponents,
    savedTasks: SavedTasksRepository,
    private val mediaResumption: MediaResumption,
    private val videoProfiler: VideoProfiler,
    private val dispatcher: CoroutineDispatcher,
) : Closeable {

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
    private val systemUi =
        CarSystemUiConnection(
            context,
            components.systemUi,
            CarSystemUiSession(displays, tasks, privileged, components.systemUi),
            displays,
            tasks,
            car.statusBar,
            ::relayoutVideo,
        )
    private val launcherConnection =
        CarLauncherConnection(context, components.launcher, displays.car.carDensity)

    private val inbox = SessionInbox(scope, ::handle)
    private val channels = LinkedHashMap<Int, CarChannel>()
    private var audio: CarAudio? = null

    val failure: IOException?
        get() = inbox.failure

    fun start(services: ServiceDiscoveryResponse) {
        launcherConnection.start(scope)
        systemUi.start(scope)
        inbox.start {
            startVideo(services)
            startCluster(services)
            startAudio(services)
            startBluetooth(services)
            startMediaPlaybackStatus(services)
            startPhoneStatus(services)
        }
    }

    fun onMessage(message: ChannelMessage) {
        inbox.send(message)
    }

    override fun close() {
        closeAll(TAG) {
            step("Stopping the messages from the car") { inbox.close() }
            step("Closing the channels") { runBlocking(dispatcher) { closeChannels() } }
            step("Ending the car system UI's session") { systemUi.close() }
            step("Disconnecting the car launcher") { launcherConnection.close() }
            step("Canceling the session's work") { scope.cancel() }
        }
    }

    private suspend fun closeChannels() {
        closeAll(TAG) {
            step("Moving the car's tasks to the phone") { tasks.moveToPhone() }
            step("Closing the car audio") { audio?.close() }
            for (channel in channels.values) {
                step("Closing the channel ${channel.channel}") { channel.close() }
            }
        }
    }

    private fun handle(message: ChannelMessage) {
        val isHandled =
            if (message.channel == CONTROL_CHANNEL) {
                message.type == ControlMessageType.AUDIO_FOCUS_NOTIFICATION && onAudioFocus(message)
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
                ?: throw IOException(
                    "The phone can't encode any of the video configs ${sink.configs} the car " +
                        "offered on channel ${sink.channel}"
                )
        val screen = MainScreen(displays, tasks, privileged, systemUi::getProvidedInsets)
        val video = videoChannel(sink, codec, screen, videoProfiler)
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
        val screen =
            ClusterScreen(displays, tasks, scope, ClusterBlankActivity.pendingIntent(context))
        open(videoChannel(sink, codec, screen, NoVideoProfiler))
    }

    private fun videoChannel(
        sink: VideoSink,
        codec: VideoCodec,
        screen: CarScreen,
        profiler: VideoProfiler,
    ): VideoChannel =
        VideoChannel(
            link.sender(sink.channel, SendPriority.Video),
            sink.configs,
            codec,
            version,
            car.isDriverOnRight,
            screen,
            profiler,
        )

    private fun startAudio(services: ServiceDiscoveryResponse) {
        val sinks =
            listOf(AudioType.MEDIA, AudioType.GUIDANCE).mapNotNull { type ->
                audioSink(services, type, ::isEncodable)?.let { type to it }
            }
        if (sinks.isEmpty()) {
            Log.w(TAG, "The car has no media or guidance audio channel LibreAuto can use")
        }
        val source = audioSource(services)
        if (source == null) Log.w(TAG, "The car has no microphone LibreAuto can use")
        if (sinks.isEmpty() && source == null) return
        val carAudio = CarAudio(context, control, calls, privileged, mediaResumption, scope)
        audio = carAudio
        val audioChannels = sinks.map { (type, sink) ->
            AudioChannel(
                type,
                link.sender(sink.channel, SendPriority.Audio),
                sink.codec,
                sink.configs,
                carAudio::onChannelSettled,
                carAudio::onStreamStartedOrStopped,
            )
        }
        val microphone = source?.let {
            MicrophoneChannel(
                link.sender(it.channel, SendPriority.Default),
                it.config,
                carAudio::onChannelSettled,
            )
        }
        val all = audioChannels + listOfNotNull(microphone)
        all.forEach { channels[it.channel] = it }
        carAudio.start(audioChannels, microphone)
        all.forEach(CarChannel::open)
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

    private fun relayoutVideo() {
        channels.values.filterIsInstance<VideoChannel>().forEach(VideoChannel::relayout)
    }
}
