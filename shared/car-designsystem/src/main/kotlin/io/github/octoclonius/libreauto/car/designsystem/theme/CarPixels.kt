package io.github.octoclonius.libreauto.car.designsystem.theme

import android.util.DisplayMetrics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

fun Dp.roundToCarPx(carDensity: Int): Int =
    with(Density(carDensity.toFloat() / DisplayMetrics.DENSITY_DEFAULT)) { roundToPx() }
