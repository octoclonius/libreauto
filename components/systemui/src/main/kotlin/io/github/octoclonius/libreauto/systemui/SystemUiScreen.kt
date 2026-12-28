package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal data class SystemUiScreen(val geometry: CarGeometry, val apps: ScreenRect)
