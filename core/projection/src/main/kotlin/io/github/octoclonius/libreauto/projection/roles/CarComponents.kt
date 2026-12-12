package io.github.octoclonius.libreauto.projection.roles

import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository.CarLauncher
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository.CarSystemUi

internal class CarComponents(val launcher: CarLauncher, val systemUi: CarSystemUi)
