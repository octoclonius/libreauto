package io.github.octoclonius.libreauto.launcher.home

import android.content.Intent

internal enum class HomeIntentAction {
    ShowHome,
    ToggleAllApps,
}

internal fun homeIntentAction(action: String?): HomeIntentAction =
    if (action == Intent.ACTION_ALL_APPS) HomeIntentAction.ToggleAllApps
    else HomeIntentAction.ShowHome
