package io.github.octoclonius.libreauto.launcher.apps

import android.content.ComponentName
import android.graphics.drawable.Drawable

internal class PhoneApp(val component: ComponentName, val label: String, val icon: Drawable)

internal class AppSection(val label: String, val apps: List<PhoneApp>)
