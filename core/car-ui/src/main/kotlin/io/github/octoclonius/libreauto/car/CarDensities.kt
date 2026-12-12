package io.github.octoclonius.libreauto.car

import io.github.octoclonius.libreauto.projection.display.CarDisplay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

internal fun carDensities(display: CarDisplay): Flow<Int> =
    display.carDensity.filterNotNull().distinctUntilChanged()
