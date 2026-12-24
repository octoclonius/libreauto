package io.github.octoclonius.libreauto.protocol.media

private const val VIDEO_H264_BP = 3
private const val VIDEO_VP9 = 5
private const val VIDEO_AV1 = 6
private const val VIDEO_H265 = 7

enum class VideoCodec(internal val type: Int) {
    H264(VIDEO_H264_BP),
    Vp9(VIDEO_VP9),
    H265(VIDEO_H265),
    Av1(VIDEO_AV1),
}

internal fun videoCodec(type: Int?): VideoCodec? =
    VideoCodec.entries.firstOrNull { it.type == (type ?: VIDEO_H264_BP) }
