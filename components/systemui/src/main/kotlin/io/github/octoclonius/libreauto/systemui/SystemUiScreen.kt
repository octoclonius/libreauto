package io.github.octoclonius.libreauto.systemui

import android.graphics.Rect
import io.github.octoclonius.libreauto.car.component.CarGeometry

internal data class SystemUiScreen(val geometry: CarGeometry, val apps: Rect)
