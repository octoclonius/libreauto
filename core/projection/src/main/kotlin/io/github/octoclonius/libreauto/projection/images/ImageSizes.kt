package io.github.octoclonius.libreauto.projection.images

import kotlin.math.max
import kotlin.math.roundToInt

internal data class ImageSize(val width: Int, val height: Int)

internal fun fitWithin(size: ImageSize, limit: Int): ImageSize {
    val scale = limit.toFloat() / max(size.width, size.height)
    return ImageSize(
        (size.width * scale).roundToInt().coerceIn(1, limit),
        (size.height * scale).roundToInt().coerceIn(1, limit),
    )
}

internal fun shrinkWithin(size: ImageSize, limit: Int): ImageSize =
    if (size.width <= limit && size.height <= limit) size else fitWithin(size, limit)
