package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.discovery
import io.github.octoclonius.libreauto.protocol.message
import io.github.octoclonius.libreauto.protocol.varint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AudioSinkTest {

    private val pcm = 1
    private val aacLc = 2
    private val aacLcAdts = 4
    private val media = 3
    private val guidance = 1
    private val anyConfig = { _: AudioCodec, _: PcmConfig -> true }

    @Test
    fun theAudioSinkOfATypeIsTheMediaSinkWithThatAudioType() {
        val sinks =
            arrayOf(
                sink(4, varint(1, pcm), varint(2, guidance), config(16000, 16, 1)),
                sink(5, varint(1, pcm), varint(2, media), config(48000, 16, 2)),
            )
        assertEquals(5, pick(media, *sinks))
        assertEquals(4, pick(guidance, *sinks))
    }

    @Test
    fun aTypeTheCarHasNoSinkForIsNull() {
        assertNull(pick(2, sink(5, varint(1, pcm), varint(2, media), config(48000, 16, 2))))
    }

    @Test
    fun theCodecIsField1() {
        assertEquals(
            AudioCodec.PCM,
            audioSink(
                    discovery(sink(5, varint(1, pcm), varint(2, media), config(48000, 16, 2))),
                    media,
                    anyConfig,
                )
                ?.codec,
        )
    }

    @Test
    fun codec2IsAacLc() {
        assertEquals(
            AudioCodec.AAC_LC,
            audioSink(
                    discovery(sink(5, varint(1, 2), varint(2, media), config(48000, 16, 2))),
                    media,
                    anyConfig,
                )
                ?.codec,
        )
    }

    @Test
    fun codec4IsAacLcAdts() {
        assertEquals(
            AudioCodec.AAC_LC_ADTS,
            audioSink(
                    discovery(sink(5, varint(1, 4), varint(2, media), config(48000, 16, 2))),
                    media,
                    anyConfig,
                )
                ?.codec,
        )
    }

    @Test
    fun aMissingCodecIsPcm() {
        assertEquals(
            AudioCodec.PCM,
            audioSink(discovery(sink(5, varint(2, media), config(48000, 16, 2))), media, anyConfig)
                ?.codec,
        )
    }

    @Test
    fun anUnknownCodecIsSkipped() {
        assertNull(pick(media, sink(5, varint(1, 99), varint(2, media), config(48000, 16, 2))))
    }

    @Test
    fun aSinkWithAnUnknownCodecIsSkippedForTheNextOfItsType() {
        assertEquals(
            6,
            pick(
                media,
                sink(5, varint(1, 99), varint(2, media), config(48000, 16, 2)),
                sink(6, varint(1, pcm), varint(2, media), config(48000, 16, 2)),
            ),
        )
    }

    @Test
    fun theConfigsAreFieldThreeWithTheirPositionAsIndex() {
        val sink =
            audioSink(
                discovery(
                    sink(
                        5,
                        varint(2, media),
                        config(16000, 16, 1),
                        config(48000, 16, 2),
                    )
                ),
                media,
                anyConfig,
            )
        assertEquals(
            listOf(Triple(0, 16000, 1), Triple(1, 48000, 2)),
            sink?.configs?.map { Triple(it.index, it.sampleRate, it.channelCount) },
        )
    }

    @Test
    fun configsThatArentSixteenBitOrOneOrTwoChannelsAreSkippedButKeepTheirIndexes() {
        val sink =
            audioSink(
                discovery(
                    sink(
                        5,
                        varint(2, media),
                        config(48000, 8, 2),
                        config(48000, 16, 6),
                        config(44100, 16, 2),
                    )
                ),
                media,
                anyConfig,
            )
        assertEquals(listOf(2), sink?.configs?.map { it.index })
    }

    @Test
    fun aSinkWithoutUsableConfigsIsNull() {
        assertNull(pick(media, sink(5, varint(2, media), config(48000, 8, 2))))
    }

    @Test
    fun aFrameIsTheSamplesTimesTheChannelsTimesTwoBytes() {
        assertEquals(8192, pcmFrameBytes(PcmConfig(0, 48000, 2), 2048))
        assertEquals(2048, pcmFrameBytes(PcmConfig(0, 16000, 1), 1024))
    }

    @Test
    fun theSetupRequestHasTheCodecAsField1() {
        assertEquals(listOf<Byte>(0x08, 0x01), audioSetupRequest(AudioCodec.PCM).toList())
        assertEquals(listOf<Byte>(0x08, 0x02), audioSetupRequest(AudioCodec.AAC_LC).toList())
        assertEquals(listOf<Byte>(0x08, 0x04), audioSetupRequest(AudioCodec.AAC_LC_ADTS).toList())
    }

    @Test
    fun pcmWinsOverAacWhereverTheCarListsIt() {
        assertEquals(
            6,
            pick(
                media,
                sink(5, varint(1, aacLc), varint(2, media), config(48000, 16, 2)),
                sink(6, varint(1, pcm), varint(2, media), config(48000, 16, 2)),
            ),
        )
    }

    @Test
    fun pcmWinsOverAacEvenAtALowerQuality() {
        assertEquals(
            6,
            pick(
                media,
                sink(5, varint(1, aacLc), varint(2, media), config(48000, 16, 2)),
                sink(6, varint(1, pcm), varint(2, media), config(16000, 16, 1)),
            ),
        )
    }

    @Test
    fun aHigherSampleRateWinsWithinACodec() {
        assertEquals(
            6,
            pick(
                media,
                sink(5, varint(1, pcm), varint(2, media), config(16000, 16, 2)),
                sink(6, varint(1, pcm), varint(2, media), config(48000, 16, 2)),
            ),
        )
    }

    @Test
    fun moreChannelsWinAtTheSameSampleRate() {
        assertEquals(
            6,
            pick(
                media,
                sink(5, varint(1, pcm), varint(2, media), config(48000, 16, 1)),
                sink(6, varint(1, pcm), varint(2, media), config(48000, 16, 2)),
            ),
        )
    }

    @Test
    fun aSinksBestConfigCounts() {
        assertEquals(
            5,
            pick(
                media,
                sink(
                    5,
                    varint(1, pcm),
                    varint(2, media),
                    config(16000, 16, 1),
                    config(48000, 16, 2),
                ),
                sink(6, varint(1, pcm), varint(2, media), config(44100, 16, 2)),
            ),
        )
    }

    @Test
    fun equalSinksKeepTheCarsOrder() {
        assertEquals(
            5,
            pick(
                media,
                sink(5, varint(1, aacLcAdts), varint(2, media), config(48000, 16, 2)),
                sink(6, varint(1, aacLc), varint(2, media), config(48000, 16, 2)),
            ),
        )
    }

    @Test
    fun configsLibreAutoCantEncodeAreLeftOut() {
        val sink =
            audioSink(
                discovery(
                    sink(5, varint(1, aacLc), varint(2, media), config(48000, 16, 2)),
                    sink(
                        6,
                        varint(1, aacLc),
                        varint(2, media),
                        config(8000, 16, 1),
                        config(44100, 16, 2),
                    ),
                ),
                media,
            ) { _, config ->
                config.sampleRate != 48000
            }
        assertEquals(6, sink?.channel)
        assertEquals(listOf(0, 1), sink?.configs?.map { it.index })
    }

    @Test
    fun aTypeWhoseConfigsLibreAutoCantEncodeIsNull() {
        assertNull(
            audioSink(
                discovery(sink(5, varint(1, aacLc), varint(2, media), config(48000, 16, 2))),
                media,
            ) { _, _ ->
                false
            }
        )
    }

    @Test
    fun theBestAcceptedConfigIsUsed() {
        val configs = listOf(PcmConfig(0, 16000, 1), PcmConfig(1, 48000, 2), PcmConfig(2, 44100, 2))
        assertEquals(1, preferredAudioConfig(configs, listOf(0, 2, 1))?.index)
        assertEquals(2, preferredAudioConfig(configs, listOf(0, 2))?.index)
    }

    @Test
    fun noAcceptedConfigIsNull() {
        assertNull(preferredAudioConfig(listOf(PcmConfig(1, 48000, 2)), listOf(0, 2)))
    }

    private fun pick(type: Int, vararg services: ByteArray) =
        audioSink(discovery(*services), type, anyConfig)?.channel

    private fun sink(channel: Int, vararg fields: ByteArray) =
        varint(1, channel) + message(3, *fields)

    private fun config(sampleRate: Int, bitDepth: Int, channels: Int) =
        message(3, varint(1, sampleRate), varint(2, bitDepth), varint(3, channels))
}
