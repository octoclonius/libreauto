package io.github.octoclonius.libreauto.car.designsystem.icon

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.compose.ui.unit.Dp
import kotlin.math.ceil

private const val LEGACY_ICON_SIZE_DP = 48f
private const val ADAPTIVE_ICON_LAYER_SIZE_DP = 108f

fun ResolveInfo.loadCarIcon(
    packageManager: PackageManager,
    carDensity: Int,
    size: Dp,
): Drawable =
    loadCarIcon(packageManager, activityInfo.applicationInfo, iconResource, carDensity, size) {
        loadIcon(packageManager)
    }

fun ApplicationInfo.loadCarIcon(
    packageManager: PackageManager,
    carDensity: Int,
    size: Dp,
): Drawable = loadCarIcon(packageManager, this, icon, carDensity, size) { loadIcon(packageManager) }

fun loadBadgedCarIcon(
    packageManager: PackageManager,
    app: ApplicationInfo,
    user: UserHandle,
    carDensity: Int,
    size: Dp,
): Drawable =
    packageManager.getUserBadgedIcon(app.loadCarIcon(packageManager, carDensity, size), user)

private fun loadCarIcon(
    packageManager: PackageManager,
    app: ApplicationInfo,
    iconResource: Int,
    carDensity: Int,
    size: Dp,
    fallback: () -> Drawable,
): Drawable {
    if (iconResource == Resources.ID_NULL) return fallback()
    return withAppResources(packageManager, app) { resources ->
        val legacyDensity = iconDensity(carDensity, size.value / LEGACY_ICON_SIZE_DP)
        when (val icon = resources.getDrawableForDensity(iconResource, legacyDensity, null)) {
            is AdaptiveIconDrawable -> {
                val layerScale = size.value * adaptiveIconLayerScale() / ADAPTIVE_ICON_LAYER_SIZE_DP
                val layerDensity = iconDensity(carDensity, layerScale)
                resources.getDrawableForDensity(iconResource, layerDensity, null) ?: icon
            }
            else -> icon
        }
    } ?: fallback()
}

fun <T> withAppResources(
    packageManager: PackageManager,
    app: ApplicationInfo,
    read: (Resources) -> T?,
): T? =
    try {
        read(packageManager.getResourcesForApplication(app))
    } catch (e: PackageManager.NameNotFoundException) {
        null
    } catch (e: Resources.NotFoundException) {
        null
    }

private fun adaptiveIconLayerScale(): Float = 1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction()

private fun iconDensity(carDensity: Int, scale: Float): Int = ceil(carDensity * scale).toInt()
