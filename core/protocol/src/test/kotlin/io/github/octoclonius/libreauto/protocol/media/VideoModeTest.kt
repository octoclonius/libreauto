package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.VideoConfiguration
import io.github.octoclonius.libreauto.protocol.varint
import java.net.ProtocolException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class VideoModeTest {

    @Test
    fun theHighestAcceptedResolutionIsPreferred() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 1),
                VideoConfiguration(codec_resolution = 3),
                VideoConfiguration(codec_resolution = 2),
            )
        assertEquals(1, preferredConfigIndex(configs, listOf(0, 2, 1), VideoCodec.H264, ::any))
        assertEquals(2, preferredConfigIndex(configs, listOf(0, 2), VideoCodec.H264, ::any))
    }

    @Test
    fun anUnknownResolutionCountsAs800x480() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 10),
                VideoConfiguration(codec_resolution = 2),
            )
        assertEquals(1, preferredConfigIndex(configs, listOf(0, 1), VideoCodec.H264, ::any))
    }

    @Test
    fun aHigherFrameRateWinsAtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 2),
                VideoConfiguration(codec_resolution = 3, frame_rate = 1),
            )
        assertEquals(1, preferredConfigIndex(configs, listOf(0, 1), VideoCodec.H264, ::any))
    }

    @Test
    fun equalConfigsKeepTheCarsOrder() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3),
                VideoConfiguration(codec_resolution = 7),
            )
        assertEquals(0, preferredConfigIndex(configs, listOf(0, 1), VideoCodec.H264, ::any))
        assertEquals(1, preferredConfigIndex(configs, listOf(1, 0), VideoCodec.H264, ::any))
    }

    @Test
    fun theCodecIsField10() {
        assertEquals(
            VideoMode(VideoCodec.H265, 1920, 1080, 60),
            videoMode(videoConfiguration(varint(1, 3), varint(5, 160), varint(10, 7))),
        )
    }

    @Test
    fun aConfigWithoutACodecIsH264() {
        assertEquals(
            VideoMode(VideoCodec.H264, 1920, 1080, 60),
            videoMode(videoConfiguration(varint(1, 3), varint(5, 160))),
        )
        assertEquals(
            VideoCodec.H264,
            videoMode(VideoConfiguration(codec_resolution = 3, video_codec_type = 3))?.codec,
        )
    }

    @Test
    fun aConfigWithAnUnknownCodecIsNeverUsed() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 4, video_codec_type = 99),
                VideoConfiguration(codec_resolution = 2),
            )
        assertNull(videoMode(configs[0]))
        assertEquals(VideoCodec.H264, preferredVideoCodec(configs, ::any))
        assertEquals(1, preferredConfigIndex(configs, listOf(0, 1), VideoCodec.H264, ::any))
    }

    @Test
    fun theResolutionWinsOverTheCodecAndTheFrameRate() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1, video_codec_type = 7),
                VideoConfiguration(codec_resolution = 4, frame_rate = 2, video_codec_type = 3),
            )
        assertEquals(VideoCodec.H264, preferredVideoCodec(configs, ::any))
    }

    @Test
    fun h265WinsOverH264AndTheFrameRateAtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1, video_codec_type = 3),
                VideoConfiguration(codec_resolution = 3, frame_rate = 2, video_codec_type = 7),
            )
        assertEquals(VideoCodec.H265, preferredVideoCodec(configs, ::any))
    }

    @Test
    fun codec5IsVp9() {
        assertEquals(
            VideoCodec.Vp9,
            videoMode(VideoConfiguration(codec_resolution = 3, video_codec_type = 5))?.codec,
        )
    }

    @Test
    fun vp9WinsOverH264AtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1, video_codec_type = 3),
                VideoConfiguration(codec_resolution = 3, frame_rate = 2, video_codec_type = 5),
            )
        assertEquals(VideoCodec.Vp9, preferredVideoCodec(configs, ::any))
    }

    @Test
    fun h265WinsOverVp9AtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1, video_codec_type = 5),
                VideoConfiguration(codec_resolution = 3, frame_rate = 2, video_codec_type = 7),
            )
        assertEquals(VideoCodec.H265, preferredVideoCodec(configs, ::any))
        assertEquals(VideoCodec.H265, preferredVideoCodec(configs.reversed(), ::any))
    }

    @Test
    fun codec6IsAv1() {
        assertEquals(
            VideoCodec.Av1,
            videoMode(VideoConfiguration(codec_resolution = 3, video_codec_type = 6))?.codec,
        )
    }

    @Test
    fun av1WinsOverH265AtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1, video_codec_type = 7),
                VideoConfiguration(codec_resolution = 3, frame_rate = 2, video_codec_type = 6),
            )
        assertEquals(VideoCodec.Av1, preferredVideoCodec(configs, ::any))
        assertEquals(VideoCodec.Av1, preferredVideoCodec(configs.reversed(), ::any))
    }

    @Test
    fun hardwareH264WinsOverSoftwareAv1AtTheSameResolution() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, video_codec_type = 6),
                VideoConfiguration(codec_resolution = 3, video_codec_type = 3),
            )
        assertEquals(VideoCodec.H264, preferredVideoCodec(configs, ::softwareAv1))
    }

    @Test
    fun hardwareWinsOverALargerSoftwareConfig() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 4, video_codec_type = 6),
                VideoConfiguration(codec_resolution = 3, video_codec_type = 3),
            )
        assertEquals(VideoCodec.H264, preferredVideoCodec(configs, ::softwareAv1))
    }

    @Test
    fun softwareIsUsedWhenNothingElseCanEncode() {
        val configs = listOf(VideoConfiguration(codec_resolution = 3, video_codec_type = 6))
        assertEquals(VideoCodec.Av1, preferredVideoCodec(configs, ::softwareAv1))
    }

    @Test
    fun aHardwareConfigWinsOverALargerSoftwareOneOfTheSameCodec() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 4),
                VideoConfiguration(codec_resolution = 3),
            )
        assertEquals(
            1,
            preferredConfigIndex(configs, listOf(0, 1), VideoCodec.H264) {
                if (it.width > 1920) EncoderKind.Software else EncoderKind.Hardware
            },
        )
    }

    @Test
    fun theCodecOfAConfigThatCantBeEncodedIsNotChosen() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 4, video_codec_type = 7),
                VideoConfiguration(codec_resolution = 3, video_codec_type = 3),
            )
        assertEquals(
            VideoCodec.H264,
            preferredVideoCodec(configs, hardwareIf { it.codec == VideoCodec.H264 }),
        )
    }

    @Test
    fun noEncodableConfigHasNoCodec() {
        assertNull(preferredVideoCodec(listOf(VideoConfiguration(codec_resolution = 1))) { null })
    }

    @Test
    fun onlyConfigsWithTheChosenCodecAreUsed() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 4, video_codec_type = 3),
                VideoConfiguration(codec_resolution = 3, video_codec_type = 7),
                VideoConfiguration(codec_resolution = 2, video_codec_type = 3),
            )
        assertEquals(1, preferredConfigIndex(configs, listOf(0, 1, 2), VideoCodec.H265, ::any))
        assertEquals(0, preferredConfigIndex(configs, listOf(0, 1, 2), VideoCodec.H264, ::any))
    }

    @Test
    fun noAcceptedConfigWithTheChosenCodecIsNull() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, video_codec_type = 7),
                VideoConfiguration(codec_resolution = 2),
            )
        assertNull(preferredConfigIndex(configs, listOf(1), VideoCodec.H265, ::any))
    }

    @Test
    fun noAcceptedConfigIsAProtocolError() {
        assertThrows<ProtocolException> {
            preferredConfigIndex(
                listOf(VideoConfiguration(codec_resolution = 1)),
                emptyList(),
                VideoCodec.H264,
                ::any,
            )
        }
    }

    @Test
    fun anAcceptedIndexWithoutAConfigIsAProtocolError() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 1),
                VideoConfiguration(codec_resolution = 3),
            )
        for (indexes in listOf(listOf(2), listOf(1, 2), listOf(-1, 0))) {
            assertThrows<ProtocolException> {
                preferredConfigIndex(configs, indexes, VideoCodec.H264, ::any)
            }
        }
    }

    @Test
    fun aResolutionThatCantBeEncodedIsSkipped() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 2),
                VideoConfiguration(codec_resolution = 5),
                VideoConfiguration(codec_resolution = 3),
            )
        assertEquals(
            2,
            preferredConfigIndex(
                configs,
                listOf(0, 1, 2),
                VideoCodec.H264,
                hardwareIf { it.width <= 1920 && it.height <= 1080 },
            ),
        )
    }

    @Test
    fun theFrameRateIsCheckedToo() {
        val configs =
            listOf(
                VideoConfiguration(codec_resolution = 3, frame_rate = 1),
                VideoConfiguration(codec_resolution = 3, frame_rate = 2),
            )
        assertEquals(
            1,
            preferredConfigIndex(
                configs,
                listOf(0, 1),
                VideoCodec.H264,
                hardwareIf { it.framesPerSecond == 30 },
            ),
        )
    }

    @Test
    fun noEncodableConfigIsNull() {
        assertNull(
            preferredConfigIndex(
                listOf(VideoConfiguration(codec_resolution = 1)),
                listOf(0),
                VideoCodec.H264,
            ) {
                null
            }
        )
    }

    private fun any(mode: VideoMode): EncoderKind = EncoderKind.Hardware

    private fun softwareAv1(mode: VideoMode): EncoderKind =
        if (mode.codec == VideoCodec.Av1) EncoderKind.Software else EncoderKind.Hardware

    private fun hardwareIf(isEncodable: (VideoMode) -> Boolean): (VideoMode) -> EncoderKind? = {
        if (isEncodable(it)) EncoderKind.Hardware else null
    }
}
