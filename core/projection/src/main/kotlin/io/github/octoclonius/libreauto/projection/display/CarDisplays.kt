package io.github.octoclonius.libreauto.projection.display

internal class CarDisplays(home: CarHome) {

    val car = CarDisplay(home)
    val systemUi = SystemUiDisplay()
    val videoFocus = VideoFocusState()
    val clusterVideoFocus = VideoFocusState()
}
