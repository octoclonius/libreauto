package io.github.octoclonius.libreauto.protocol.media

private const val AUDIO_PCM = 1
private const val AUDIO_AAC_LC = 2
private const val AUDIO_AAC_LC_ADTS = 4

enum class AudioCodec(internal val type: Int) {
    Pcm(AUDIO_PCM),
    AacLc(AUDIO_AAC_LC),
    AacLcAdts(AUDIO_AAC_LC_ADTS),
}

internal fun audioCodec(type: Int?): AudioCodec? =
    when (type) {
        null,
        AUDIO_PCM -> AudioCodec.Pcm
        AUDIO_AAC_LC -> AudioCodec.AacLc
        AUDIO_AAC_LC_ADTS -> AudioCodec.AacLcAdts
        else -> null
    }
