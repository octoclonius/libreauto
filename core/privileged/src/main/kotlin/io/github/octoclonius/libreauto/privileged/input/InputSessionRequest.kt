package io.github.octoclonius.libreauto.privileged.input

internal fun inputSessionRequestError(
    displayId: Int,
    isDisplayVisible: Boolean,
    targetPackage: String,
    appPackage: String,
): String? =
    when {
        isDisplayVisible ->
            "The display $displayId is visible to the shell, so it isn't one of the app's " +
                "private displays"
        targetPackage != appPackage -> "Touches may only go to $appPackage, not $targetPackage"
        else -> null
    }
