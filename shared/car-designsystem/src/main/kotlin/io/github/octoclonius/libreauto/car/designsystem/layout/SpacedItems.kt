package io.github.octoclonius.libreauto.car.designsystem.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun fittingCount(length: Dp, item: Dp, gap: Dp): Int = ((length + gap) / (item + gap)).toInt()

fun spacedLength(count: Int, item: Dp, gap: Dp): Dp =
    if (count == 0) 0.dp else item * count + gap * (count - 1)
