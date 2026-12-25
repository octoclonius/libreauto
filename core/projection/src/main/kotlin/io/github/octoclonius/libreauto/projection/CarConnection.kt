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
import io.github.octoclonius.libreauto.protocol.control.byeByeResponse
import io.github.octoclonius.libreauto.protocol.control.carName
import io.github.octoclonius.libreauto.protocol.control.isBatteryOnCar
import io.github.octoclonius.libreauto.protocol.control.isDriverOnRight
import io.github.octoclonius.libreauto.protocol.control.isPhoneSignalOnCar
import io.github.octoclonius.libreauto.protocol.control.parseByeByeRequest
import io.github.octoclonius.libreauto.protocol.control.parsePingRequest
import io.github.octoclonius.libreauto.protocol.control.parseServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.pingRequest
import io.github.octoclonius.libreauto.protocol.control.pingResponse
import io.github.octoclonius.libreauto.protocol.control.serviceDiscoveryRequest
import java.io.EOFException
import java.io.IOException
import java.net.ProtocolException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

internal class CarConnection(
    private val holder: CarSessionHolder,
    private val certificates: CertificateRepository,
    private val launchers: CarLauncherRepository,
    private val systemUis: CarSystemUiRepository,
    private val newSession:
        (CarLink, ChannelSender, ProtocolVersion, CarInfo, CarComponents) -> CarSession,
) {

    companion object {
        private const val TAG = "CarConnection"
    }

    private val components: Flow<CarComponents?> =
        combine(launchers.holder, systemUis.holder) { launcher, systemUi ->
            if (launcher == null || systemUi == null) null
            else CarComponents(launcher.component, systemUi.component)
        }

    fun run(transport: CarTransport): Boolean {
        holder.onState(CarConnectionState.Connecting)
        var changeJob: Job? = null
        try {
            val components = runBlocking { components.first() }
            if (components == null) {
                Log.w(TAG, "No session without a car launcher and a car system UI")
                return false
            }
            changeJob = closeWhenChanged(transport, components)
            val credentials = runBlocking { credentials() } ?: return false
            connect(transport, components, TlsServer(credentials.certificate, credentials.key))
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
        } catch (e: IOException) {
            Log.w(TAG, "Connection to the car failed", e)
            return true
        } finally {
            changeJob?.cancel()
            holder.onState(
                if (holder.state.value is CarConnectionState.Connected) {
                    CarConnectionState.Disconnected
                } else {
                    CarConnectionState.Failed
                }
            )
            transport.close()
        }
    }

    private fun connect(transport: CarTransport, components: CarComponents, tls: TlsServer) {
        val reader = FrameReader(transport.input, tls::decrypt, SystemClock::uptimeNanos)
        val ping = CarPing(SystemClock::uptimeNanos, transport::close)
        val readMessage = {
            val message =
                try {
                    reader.readMessage()
                } catch (e: IOException) {
                    throw ping.failure ?: e
                }
            ping.onHeard()
            message
        }
        try {
            val version = Handshake(readMessage, FrameWriter(transport.output), tls).run()
            Log.i(TAG, "Handshake done with a car on protocol $version")
            val link = CarLink(FrameWriter(transport.output, tls::encrypt))
            try {
                link.start()
                val control = link.sender(CONTROL_CHANNEL, SendPriority.Default)
                control.send(
                    ControlMessageType.SERVICE_DISCOVERY_REQUEST,
                    serviceDiscoveryRequest("${Build.MANUFACTURER} ${Build.MODEL}"),
                )
                ping.sendPings { timestamp ->
                    control.send(ControlMessageType.PING_REQUEST, pingRequest(timestamp))
                }
                serve(readMessage, link, control, version, components)
            } catch (e: Throwable) {
                transport.close()
                throw e
            } finally {
                link.close()
            }
        } finally {
            ping.close()
        }
    }

    private fun serve(
        readMessage: () -> ChannelMessage,
        link: CarLink,
        control: ChannelSender,
        version: ProtocolVersion,
        components: CarComponents,
    ) {
        var session: CarSession? = null
        try {
            while (true) {
                val message = readMessage()
                if (link.isLost) throw IOException("Sending to the car failed")
                session?.failure?.let { throw it }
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
                            session = start(link, control, version, message, components)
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
        } finally {
            if (session != null) {
                holder.onSession(null)
                session.close()
            }
        }
    }

    private fun route(session: CarSession?, message: ChannelMessage) {
        if (session == null) logUnhandled(TAG, message) else session.onMessage(message)
    }

    private fun start(
        link: CarLink,
        control: ChannelSender,
        version: ProtocolVersion,
        message: ChannelMessage,
        components: CarComponents,
    ): CarSession {
        val services = parseServiceDiscoveryResponse(message.body)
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
        val session = newSession(link, control, version, car, components)
        holder.onSession(session)
        holder.onState(CarConnectionState.Connected(car))
        session.start(services)
        return session
    }

    private fun closeWhenChanged(transport: CarTransport, current: CarComponents): Job =
        CoroutineScope(Dispatchers.IO).launch {
            val next = components.first { it != current }
            Log.i(TAG, "Ending the session of $current; the components are now $next")
            transport.close()
        }

    private suspend fun credentials(): FetchResult.Success? {
        val choice = certificates.choice.first()
        if (choice == null) {
            Log.w(TAG, "No certificate provider selected")
            return null
        }
        return when (val result = certificates.fetch(choice)) {
            is FetchResult.Success -> result
            is FetchResult.Error -> {
                Log.w(TAG, "No certificate from ${choice.packageName}: ${result.message}")
                null
            }
        }
    }
}
