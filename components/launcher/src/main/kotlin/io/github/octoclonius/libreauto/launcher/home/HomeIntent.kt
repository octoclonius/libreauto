package io.github.octoclonius.libreauto.launcher.home

import android.content.Intent

internal enum class HomeIntentAction {
    SHOW_HOME,
    TOGGLE_ALL_APPS,
}

internal fun homeIntentAction(action: String?): HomeIntentAction =
    if (action == Intent.ACTION_ALL_APPS) HomeIntentAction.TOGGLE_ALL_APPS
    else HomeIntentAction.SHOW_HOME
