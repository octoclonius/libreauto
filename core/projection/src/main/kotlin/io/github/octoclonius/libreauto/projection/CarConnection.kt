package io.github.octoclonius.libreauto.projection

import android.os.Build
import android.os.SystemClock
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository.FetchResult
import io.github.octoclonius.libreauto.projection.channel.CarLink
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.channel.logUnhandled
import io.github.octoclonius.libreauto.projection.media.MediaInitializationException
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository.Holder.State.Usable
import io.github.octoclonius.libreauto.projection.roles.CarComponents
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import io.github.octoclonius.libreauto.protocol.CONTROL_CHANNEL
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.FrameReader
import io.github.octoclonius.libreauto.protocol.FrameWriter
import io.github.octoclonius.libreauto.protocol.SendPriority
import io.github.octoclonius.libreauto.protocol.TlsServer
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.Handshake
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.byeByeResponse
import io.github.octoclonius.libreauto.protocol.control.carName
import io.github.octoclonius.libreauto.protocol.control.isBatteryOnCar
import io.github.octoclonius.libreauto.protocol.control.isDriverOnRight
import io.github.octoclonius.libreauto.protocol.control.isPhoneSignalOnCar
import io.github.octoclonius.libreauto.protocol.control.parseByeByeRequest
import io.github.octoclonius.libreauto.protocol.control.parsePingRequest
import io.github.octoclonius.libreauto.protocol.control.parseServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.pingResponse
import io.github.octoclonius.libreauto.protocol.control.serviceDiscoveryRequest
import java.io.EOFException
import java.io.IOException
import java.net.ProtocolException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CarConnection
internal constructor(
    private val certificates: CertificateRepository,
    launchers: CarLauncherRepository,
    systemUis: CarSystemUiRepository,
    private val newSession:
        (CarLink, ChannelSender, ProtocolVersion, CarInfo, CarComponents) -> CarSession,
) {

    companion object {
        private const val TAG = "CarConnection"
    }

    private val _state = MutableStateFlow<CarConnectionState>(CarConnectionState.Disconnected)
    val state: StateFlow<CarConnectionState> = _state.asStateFlow()

    private val components: Flow<CarComponents?> =
        combine(launchers.holder, systemUis.holder) { launcher, systemUi ->
            val launcherState = launcher?.state
            val systemUiState = systemUi?.state
            if (launcherState is Usable && systemUiState is Usable) {
                CarComponents(launcherState.component, systemUiState.component)
            } else {
                null
            }
        }

    internal suspend fun run(transport: CarTransport): Boolean {
        _state.value = CarConnectionState.Connecting
        var session: CarSession? = null
        try {
            val components = components.first()
            if (components == null) {
                Log.w(TAG, "No session without a car launcher and a car system UI that can be used")
                return false
            }
            withContext(Dispatchers.IO) {
                launch { awaitChange(components) }
                credentials()?.let {
                    val tls = TlsServer(it.certificate, it.key)
                    connect(this, transport, components, tls) { started -> session = started }
                }
                coroutineContext.cancelChildren()
            }
            return false
        } catch (e: EOFException) {
            Log.i(TAG, "The connection or a message from the car ended early", e)
            return true
        } catch (e: ProtocolException) {
            Log.w(TAG, "The car broke the protocol", e)
            return false
        } catch (e: SSLException) {
            Log.w(TAG, "The TLS connection to the car failed", e)
            return false
        } catch (e: MediaInitializationException) {
            Log.w(TAG, "The phone can't start the car's media", e)
            return false
        } catch (e: IOException) {
            Log.w(TAG, "Connection to the car failed", e)
            return true
        } finally {
            withContext(NonCancellable) { session?.close() }
            _state.update {
                if (it is CarConnectionState.Connected) CarConnectionState.Disconnected
                else CarConnectionState.Failed
            }
            transport.close()
        }
    }

    private suspend fun connect(
        connection: CoroutineScope,
        transport: CarTransport,
        components: CarComponents,
        tls: TlsServer,
        onSession: (CarSession) -> Unit,
    ) {
        val ping = CarPing(SystemClock::uptimeMillis)
        connection.launch { ping.awaitSilence() }
        val reader = FrameReader(transport.input, tls::decrypt, SystemClock::uptimeNanos)
        val readMessage = { reader.readMessage().also { ping.onHeard() } }
        val version =
            runCancellable(transport::close) {
                Handshake(readMessage, FrameWriter(transport.output), tls).run()
            }
        Log.i(TAG, "Handshake done with a car on protocol $version")
        val link = CarLink(transport, FrameWriter(transport.output, tls::encrypt))
        val writeJob = connection.launch { link.writeFrames() }
        val control = link.sender(CONTROL_CHANNEL, SendPriority.Default)
        control.send(
            ControlMessageType.SERVICE_DISCOVERY_REQUEST,
            serviceDiscoveryRequest("${Build.MANUFACTURER} ${Build.MODEL}"),
        )
        connection.launch { ping.sendPings(control) }
        runCancellable(transport::close) {
            serve(readMessage, control) { services ->
                val car = carInfo(services)
                val session = newSession(link, control, version, car, components)
                onSession(session)
                _state.value = CarConnectionState.Connected(car)
                session.start(connection, services)
                session
            }
        }
        writeJob.join()
    }

    private fun serve(
        readMessage: () -> ChannelMessage,
        control: ChannelSender,
        startSession: (ServiceDiscoveryResponse) -> CarSession,
    ) {
        var session: CarSession? = null
        while (true) {
            val message = readMessage()
            if (!message.isEncrypted) {
                throw ProtocolException(
                    "Plaintext message 0x%04x on channel %d after the handshake"
                        .format(message.type, message.channel)
                )
            }
            if (message.channel != CONTROL_CHANNEL) {
                route(session, message)
                continue
            }
            when (message.type) {
                ControlMessageType.SERVICE_DISCOVERY_RESPONSE ->
                    if (session == null) {
                        session = startSession(parseServiceDiscoveryResponse(message.body))
                    } else {
                        Log.w(TAG, "Ignored another service discovery response")
                    }
                ControlMessageType.AUDIO_FOCUS_NOTIFICATION -> route(session, message)
                ControlMessageType.PING_REQUEST ->
                    control.send(
                        ControlMessageType.PING_RESPONSE,
                        pingResponse(parsePingRequest(message.body)),
                    )
                ControlMessageType.PING_RESPONSE -> {}
                ControlMessageType.BYE_BYE_REQUEST -> {
                    val reason = parseByeByeRequest(message.body)
                    Log.i(TAG, "The car says bye-bye with reason $reason")
                    control.sendLast(ControlMessageType.BYE_BYE_RESPONSE, byeByeResponse())
                    return
                }
                else -> logUnhandled(TAG, message)
            }
        }
    }

    private fun route(session: CarSession?, message: ChannelMessage) {
        if (session == null) logUnhandled(TAG, message) else session.onMessage(message)
    }

    private fun carInfo(services: ServiceDiscoveryResponse): CarInfo {
        services.services.forEach { Log.i(TAG, "Service on channel ${it.id}: $it") }
        val car =
            CarInfo(
                carName(services),
                isDriverOnRight(services),
                CarStatusBar(
                    isPhoneSignalOnCar(services),
                    isBatteryOnCar(services),
                ),
            )
        Log.i(TAG, "The car is $car")
        return car
    }

    private suspend fun awaitChange(current: CarComponents): Nothing {
        val next = components.first { it != current }
        throw IOException("The car components changed from $current to $next")
    }

    private suspend fun credentials(): FetchResult.Success? {
        val provider = certificates.holder.first()
        if (provider == null) {
            Log.w(TAG, "No session without a certificate provider that can be used")
            return null
        }
        return when (val result = certificates.fetch(provider)) {
            is FetchResult.Success -> result
            is FetchResult.Error -> {
                Log.w(TAG, "No certificate from ${provider.choice.packageName}: ${result.error}")
                null
            }
        }
    }
}
