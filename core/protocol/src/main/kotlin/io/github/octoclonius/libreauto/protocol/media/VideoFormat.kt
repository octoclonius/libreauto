package io.github.octoclonius.libreauto.protocol.media

import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import io.github.octoclonius.libreauto.protocol.control.UiConfig
import io.github.octoclonius.libreauto.protocol.control.UiInsets
import io.github.octoclonius.libreauto.protocol.control.UiRect
import io.github.octoclonius.libreauto.protocol.control.VideoConfig
import java.net.ProtocolException
import kotlin.math.roundToInt

private const val VIDEO_1280X720 = 2
private const val VIDEO_1920X1080 = 3
private const val VIDEO_2560X1440 = 4
private const val VIDEO_3840X2160 = 5
private const val VIDEO_720X1280 = 6
private const val VIDEO_1080X1920 = 7
private const val VIDEO_1440X2560 = 8
private const val VIDEO_2160X3840 = 9

private const val VIDEO_FPS_30 = 2

private const val SQUARE_PIXEL_ASPECT_RATIO_E4 = 10_000

private const val DEFAULT_DECODER_DEPTH = 4
private const val FIRST_MAJOR_WITHOUT_DECODER_DEPTH = 6

data class CarInsets(val top: Int, val bottom: Int, val left: Int, val right: Int) {
    companion object {
        val NONE = CarInsets(0, 0, 0, 0)
    }
}

data class CarRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val area: Long
        get() =
            if (right > left && bottom > top) (right.toLong() - left) * (bottom.toLong() - top)
            else 0
}

data class VideoFormat(
    val frameWidth: Int,
    val frameHeight: Int,
    val framesPerSecond: Int,
    val density: Int,
    val margins: CarInsets = CarInsets.NONE,
    val contentInsets: CarInsets = CarInsets.NONE,
    val stableInsets: CarInsets = CarInsets.NONE,
    val pixelAspectRatioE4: Int = SQUARE_PIXEL_ASPECT_RATIO_E4,
    val cutouts: List<CarRect> = emptyList(),
) {
    val visibleWidth: Int
        get() = frameWidth - margins.left - margins.right

    val visibleHeight: Int
        get() = frameHeight - margins.top - margins.bottom

    val pixelsOutsideCutouts: Int
        get() =
            (visibleWidth.toLong() * visibleHeight - cutouts.sumOf { it.area })
                .coerceAtLeast(0)
                .toInt()

    val displayWidth: Int
        get() = widthOnDisplay(visibleWidth)

    val displayHeight: Int
        get() = heightOnDisplay(visibleHeight)

    val frameDisplayWidth: Int
        get() = widthOnDisplay(frameWidth)

    val frameDisplayHeight: Int
        get() = heightOnDisplay(frameHeight)

    val areContentInsetsUsable: Boolean
        get() = contentInsets.leavesArea(visibleWidth, visibleHeight)

    val areStableInsetsUsable: Boolean
        get() = stableInsets.leavesArea(visibleWidth, visibleHeight)

    val displayContentInsets: CarInsets
        get() = if (areContentInsetsUsable) displayInsets(contentInsets) else CarInsets.NONE

    val displayStableInsets: CarInsets
        get() = if (areStableInsetsUsable) displayInsets(stableInsets) else CarInsets.NONE

    val displayCutoutInsets: CarInsets
        get() {
            val cutout = cutouts.firstOrNull() ?: return CarInsets.NONE
            val width = displayX(cutout.right) - displayX(cutout.left)
            if (width <= 0 || width >= displayWidth) return CarInsets.NONE
            return if (cutout.left == 0) {
                CarInsets(top = 0, bottom = 0, left = width, right = 0)
            } else {
                CarInsets(top = 0, bottom = 0, left = 0, right = width)
            }
        }

    private fun widthOnDisplay(width: Int): Int =
        if (pixelAspectRatioE4 > SQUARE_PIXEL_ASPECT_RATIO_E4) {
            (width.toDouble() * pixelAspectRatioE4 / SQUARE_PIXEL_ASPECT_RATIO_E4).roundToInt()
        } else {
            width
        }

    private fun heightOnDisplay(height: Int): Int =
        if (pixelAspectRatioE4 < SQUARE_PIXEL_ASPECT_RATIO_E4) {
            (height.toDouble() * SQUARE_PIXEL_ASPECT_RATIO_E4 / pixelAspectRatioE4).roundToInt()
        } else {
            height
        }

    private fun displayInsets(insets: CarInsets): CarInsets =
        CarInsets(
            top = displayY(insets.top),
            bottom = displayY(insets.bottom),
            left = displayX(insets.left),
            right = displayX(insets.right),
        )

    fun displayX(visibleX: Int): Int =
        (visibleX.toDouble() * displayWidth / visibleWidth).roundToInt()

    fun displayY(visibleY: Int): Int =
        (visibleY.toDouble() * displayHeight / visibleHeight).roundToInt()

    fun visibleX(displayX: Int): Int =
        (displayX.toDouble() * visibleWidth / displayWidth).roundToInt()

    fun visibleY(displayY: Int): Int =
        (displayY.toDouble() * visibleHeight / displayHeight).roundToInt()
}

data class VideoMode(
    val codec: VideoCodec,
    val width: Int,
    val height: Int,
    val framesPerSecond: Int,
)

enum class EncoderKind {
    SOFTWARE,
    HARDWARE,
}

private class Candidate(val index: Int, val mode: VideoMode, val encoder: EncoderKind)

private val BEST_FIRST: Comparator<Candidate> =
    compareByDescending<Candidate> { it.encoder == EncoderKind.HARDWARE }
        .thenByDescending { it.mode.width.toLong() * it.mode.height }
        .thenByDescending { efficiency(it.mode.codec) }
        .thenByDescending { it.mode.framesPerSecond }

private fun candidate(
    index: Int,
    config: VideoConfig,
    encoderKind: (VideoMode) -> EncoderKind?,
): Candidate? {
    val mode = videoMode(config) ?: return null
    return encoderKind(mode)?.let { Candidate(index, mode, it) }
}

fun videoMode(config: VideoConfig): VideoMode? {
    val codec = videoCodec(config.video_codec_type) ?: return null
    val (width, height) = frameSize(config)
    return VideoMode(codec, width, height, framesPerSecond(config))
}

fun preferredVideoCodec(
    configs: List<VideoConfig>,
    encoderKind: (VideoMode) -> EncoderKind?,
): VideoCodec? =
    configs
        .mapIndexedNotNull { index, config -> candidate(index, config, encoderKind) }
        .sortedWith(BEST_FIRST)
        .firstOrNull()
        ?.mode
        ?.codec

@Throws(ProtocolException::class)
fun preferredConfigIndex(
    configs: List<VideoConfig>,
    accepted: List<Int>,
    codec: VideoCodec,
    encoderKind: (VideoMode) -> EncoderKind?,
): Int? {
    if (accepted.isEmpty()) throw ProtocolException("The car accepted no video config")
    accepted
        .firstOrNull { it !in configs.indices }
        ?.let { throw ProtocolException("The car accepted video config $it of ${configs.size}") }
    return accepted
        .mapNotNull { index -> candidate(index, configs[index], encoderKind) }
        .filter { it.mode.codec == codec }
        .sortedWith(BEST_FIRST)
        .firstOrNull()
        ?.index
}

@Throws(ProtocolException::class)
fun videoFormat(config: VideoConfig): VideoFormat {
    val (width, height) = frameSize(config)
    val framesPerSecond = framesPerSecond(config)
    val density = config.density
    if (density == null || density <= 0) {
        throw ProtocolException("The car's video config has density $density")
    }
    val pixelAspectRatioE4 = config.pixel_aspect_ratio_e4 ?: SQUARE_PIXEL_ASPECT_RATIO_E4
    if (pixelAspectRatioE4 <= 0) {
        throw ProtocolException(
            "The car's video config has pixel aspect ratio $pixelAspectRatioE4 / 10000"
        )
    }
    val margins = margins(config)
    if (!margins.leavesArea(width, height)) {
        throw ProtocolException(
            "The car's video config has margins $margins for a ${width}x$height frame"
        )
    }
    return VideoFormat(
            width,
            height,
            framesPerSecond,
            density,
            margins,
            pixelAspectRatioE4 = pixelAspectRatioE4,
        )
        .withUiConfig(uiConfig(config))
}

fun uiConfig(config: VideoConfig): UiConfig =
    config.ui_config ?: UiConfig(margins = uiInsets(margins(config)))

fun VideoFormat.withUiConfig(ui: UiConfig): VideoFormat {
    val newMargins = margins(ui)
    val content = ui.content_insets?.let(::insets)
    val stable = ui.stable_insets?.let(::insets)
    return copy(
        margins = if (newMargins.leavesArea(frameWidth, frameHeight)) newMargins else margins,
        contentInsets = content ?: stable ?: CarInsets.NONE,
        stableInsets = stable ?: content ?: CarInsets.NONE,
        cutouts = ui.cutouts.mapNotNull { it.bounds?.let(::rect) },
    )
}

fun margins(ui: UiConfig): CarInsets = ui.margins?.let(::insets) ?: CarInsets.NONE

fun decoderDepth(config: VideoConfig, car: ProtocolVersion): Int =
    if (car.major >= FIRST_MAJOR_WITHOUT_DECODER_DEPTH) {
        0
    } else {
        (config.decoder_additional_depth ?: DEFAULT_DECODER_DEPTH).coerceAtLeast(0)
    }

private fun frameSize(config: VideoConfig): Pair<Int, Int> =
    when (config.resolution) {
        VIDEO_1280X720 -> 1280 to 720
        VIDEO_1920X1080 -> 1920 to 1080
        VIDEO_2560X1440 -> 2560 to 1440
        VIDEO_3840X2160 -> 3840 to 2160
        VIDEO_720X1280 -> 720 to 1280
        VIDEO_1080X1920 -> 1080 to 1920
        VIDEO_1440X2560 -> 1440 to 2560
        VIDEO_2160X3840 -> 2160 to 3840
        else -> 800 to 480
    }

private fun framesPerSecond(config: VideoConfig): Int =
    if (config.frame_rate == VIDEO_FPS_30) 30 else 60

private fun margins(config: VideoConfig): CarInsets {
    val ui = config.ui_config
    if (ui != null) return margins(ui)
    val width = config.width_margin ?: 0
    val height = config.height_margin ?: 0
    return CarInsets(
        top = height - height / 2,
        bottom = height / 2,
        left = width / 2,
        right = width - width / 2,
    )
}

private fun insets(sides: UiInsets): CarInsets =
    CarInsets(
        top = sides.top ?: 0,
        bottom = sides.bottom ?: 0,
        left = sides.left ?: 0,
        right = sides.right ?: 0,
    )

private fun rect(bounds: UiRect): CarRect =
    CarRect(
        left = bounds.left ?: 0,
        top = bounds.top ?: 0,
        right = bounds.right ?: 0,
        bottom = bounds.bottom ?: 0,
    )

private fun CarInsets.leavesArea(width: Int, height: Int): Boolean =
    minOf(top, bottom, left, right) >= 0 &&
        left.toLong() + right < width &&
        top.toLong() + bottom < height
