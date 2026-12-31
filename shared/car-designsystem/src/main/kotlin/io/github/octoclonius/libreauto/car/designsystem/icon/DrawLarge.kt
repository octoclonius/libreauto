package io.github.octoclonius.libreauto.car.designsystem.icon

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.LayerDrawable
import android.util.DisplayMetrics
import kotlin.math.ceil

private const val VECTOR_DRAWABLE_MAX_SIZE = 2048
private const val ADAPTIVE_ICON_LAYER_DP = 108
private const val ICON_DP = 48

internal fun drawLarge(load: (density: Int) -> Drawable): Bitmap {
    val normal = load(DisplayMetrics.DENSITY_XXXHIGH)
    val normalSide = normal.layerSide(DisplayMetrics.DENSITY_XXXHIGH)
    normal.setLayerSide(normalSide)
    val sharpestSide =
        normal
            .bitmaps()
            .filter { it.bitmap != null && !it.bounds.isEmpty }
            .maxOfOrNull { normalSide * it.bitmap.width / it.bounds.width() }
            ?.coerceAtLeast(1) ?: normalSide
    val isTooSharp = sharpestSide > VECTOR_DRAWABLE_MAX_SIZE
    val side =
        if (isTooSharp) VECTOR_DRAWABLE_MAX_SIZE
        else sharpestSide * (VECTOR_DRAWABLE_MAX_SIZE / sharpestSide)
    val large = load(DisplayMetrics.DENSITY_XXXHIGH * side / normalSide).mutate()
    large.bitmaps().forEach { it.isFilterBitmap = isTooSharp }
    large.setLayerSide(side)
    return large.toPicture()
}

internal fun drawSmall(small: Drawable): Bitmap {
    small.setLayerSide(small.layerSide(DisplayMetrics.DENSITY_DEFAULT))
    return small.toPicture()
}

private fun Drawable.toPicture(): Bitmap =
    Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888).also {
        draw(Canvas(it))
    }

private fun Drawable.layerSide(density: Int): Int {
    val scale = density / DisplayMetrics.DENSITY_DEFAULT
    return when {
        this is AdaptiveIconDrawable -> ADAPTIVE_ICON_LAYER_DP * scale
        intrinsicWidth > 0 -> intrinsicWidth
        else -> ICON_DP * scale
    }
}

private fun Drawable.setLayerSide(side: Int) {
    val size =
        if (this is AdaptiveIconDrawable) {
            ceil(side / (1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction())).toInt()
        } else {
            side
        }
    setBounds(0, 0, size, size)
}

private fun Drawable.bitmaps(): List<BitmapDrawable> =
    if (this is BitmapDrawable) listOf(this) else children().flatMap { it.bitmaps() }

private fun Drawable.children(): List<Drawable> =
    when (this) {
        is AdaptiveIconDrawable -> listOfNotNull(background, foreground)
        is LayerDrawable -> (0 until numberOfLayers).mapNotNull(::getDrawable)
        is DrawableWrapper -> listOfNotNull(drawable)
        else -> emptyList()
    }
