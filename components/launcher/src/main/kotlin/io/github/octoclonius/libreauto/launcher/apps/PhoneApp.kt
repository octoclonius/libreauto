package io.github.octoclonius.libreauto.launcher.apps

import android.content.ComponentName
import androidx.compose.runtime.Stable
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon

@Stable
internal data class PhoneApp(val component: ComponentName, val label: String, val icon: CarIcon)

internal data class AppSection(val label: String, val apps: List<PhoneApp>)
