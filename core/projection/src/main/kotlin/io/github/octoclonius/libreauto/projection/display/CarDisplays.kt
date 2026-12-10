package io.github.octoclonius.libreauto.projection.display

class CarDisplays internal constructor(home: CarHome) {

    val car = CarDisplay(home)
    val systemUi = SystemUiDisplay()
}
