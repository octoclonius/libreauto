package io.github.octoclonius.libreauto.projection.images

import android.graphics.Bitmap
import io.github.octoclonius.libreauto.images.resizedTo
import kotlin.math.max
import kotlin.math.roundToInt

internal const val CAR_IMAGE_SIZE = 256

internal data class ImageSize(val width: Int, val height: Int)

internal val Bitmap.size: ImageSize
    get() = ImageSize(width, height)

internal fun Bitmap.resizedTo(size: ImageSize): Bitmap =
    if (size == this.size) this else resizedTo(size.width, size.height)

internal fun fitWithin(size: ImageSize, limit: Int): ImageSize {
    val scale = limit.toFloat() / max(size.width, size.height)
    return ImageSize(
        (size.width * scale).roundToInt().coerceIn(1, limit),
        (size.height * scale).roundToInt().coerceIn(1, limit),
    )
}

internal fun shrinkWithin(size: ImageSize, limit: Int): ImageSize =
    if (size.width <= limit && size.height <= limit) size else fitWithin(size, limit)
