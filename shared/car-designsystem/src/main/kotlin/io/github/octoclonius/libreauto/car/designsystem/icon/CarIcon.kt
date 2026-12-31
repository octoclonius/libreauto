package io.github.octoclonius.libreauto.car.designsystem.icon

import android.content.Context
import android.content.pm.ActivityInfo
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
internal constructor(
    private val context: Context,
    private val open: (Configuration) -> IconSource,
) {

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
            Configuration.needNewResources(
                configuration.diff(current),
                changingConfigurations or ActivityInfo.CONFIG_UI_MODE,
            )
        val needed = if (isOutdated) pictures.keys + sizes else sizes - pictures.keys
        if (needed.isEmpty()) return
        val source = open(current)
        val look = source.look()
        configuration = current
        changingConfigurations = source.changingConfigurations
        val large = lazy { source.large() }
        needed.forEach { size ->
            val saved = SavedIcon(context, look, size)
            val known = saved.read()
            val icon = known ?: large.value.shrinkTo(size)
            pictures[size] = icon.asImageBitmap()
            if (known == null) saved.write(icon)
        }
        if (large.isInitialized()) large.value.recycle()
    }
}
