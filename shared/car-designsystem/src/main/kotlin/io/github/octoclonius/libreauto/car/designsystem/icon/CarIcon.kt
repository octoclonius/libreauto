package io.github.octoclonius.libreauto.car.designsystem.icon

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import androidx.annotation.WorkerThread
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

@Stable
class CarIcon
internal constructor(private val context: Context, private val drawLarge: () -> LargeIcon) {

    private val pictures = mutableStateMapOf<Int, ImageBitmap>()
    private var configuration = Configuration()
    private var changingConfigurations = 0

    internal fun picture(size: Int): ImageBitmap? =
        pictures[size] ?: pictures.values.maxByOrNull { it.width }

    @WorkerThread
    fun load(carDensity: Int, sizes: List<Dp>) {
        val density = Density(carDensity.toFloat() / DisplayMetrics.DENSITY_DEFAULT)
        load(sizes.map { with(density) { it.roundToPx() } })
    }

    @WorkerThread
    @Synchronized
    internal fun load(sizes: List<Int>) {
        val current =
            Configuration(context.resources.configuration).apply {
                densityDpi = Configuration.DENSITY_DPI_UNDEFINED
            }
        val isOutdated =
            Configuration.needNewResources(configuration.diff(current), changingConfigurations)
        val needed = if (isOutdated) pictures.keys + sizes else sizes - pictures.keys
        if (needed.isEmpty()) return
        val large = drawLarge()
        configuration = current
        changingConfigurations = large.changingConfigurations
        needed.forEach { pictures[it] = large.bitmap.shrinkTo(it).asImageBitmap() }
        large.bitmap.recycle()
    }
}
