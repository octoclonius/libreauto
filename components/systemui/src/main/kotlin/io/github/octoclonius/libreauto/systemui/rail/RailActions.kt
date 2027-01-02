package io.github.octoclonius.libreauto.systemui.rail

import io.github.octoclonius.libreauto.car.component.CarTask

internal interface RailActions {

    fun onAppsButton()

    fun onAppClick(task: CarTask)

    fun onAppLongClick(task: CarTask)

    fun onAppClose(task: CarTask)

    fun onStatusClick()
}
