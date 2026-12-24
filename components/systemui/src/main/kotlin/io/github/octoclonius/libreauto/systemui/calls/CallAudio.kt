package io.github.octoclonius.libreauto.systemui.calls

internal enum class AudioOutputType {
    Bluetooth,
    Speaker,
    WiredHeadset,
    Earpiece,
}

internal data class AudioOutput(val id: String, val type: AudioOutputType, val name: String)

internal data class CallAudio(
    val isMuted: Boolean,
    val output: AudioOutput?,
    val outputs: List<AudioOutput>,
)
