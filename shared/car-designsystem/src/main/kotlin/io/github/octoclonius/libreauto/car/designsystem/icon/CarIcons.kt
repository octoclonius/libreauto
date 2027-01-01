package io.github.octoclonius.libreauto.car.designsystem.icon

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Process
import android.os.UserHandle

fun ResolveInfo.carIcon(context: Context): CarIcon =
    CarIcon(context) {
        appIcon(context, it, activityInfo.packageName, Process.myUserHandle(), iconResource)
    }

fun badgedCarIcon(
    context: Context,
    app: ApplicationInfo,
    user: UserHandle,
    iconResource: Int = app.icon,
): CarIcon =
    CarIcon(context) {
        appIcon(context, it, app.packageName, user, iconResource) { icon ->
            icon.density = Bitmap.DENSITY_NONE
            val badged = context.packageManager.getUserBadgedIcon(BitmapDrawable(null, icon), user)
            (badged as BitmapDrawable).bitmap
        }
    }

fun defaultCarIcon(context: Context): CarIcon =
    CarIcon(context) { IconSource("") { context.packageManager.defaultActivityIcon } }

fun <T> withAppResources(
    packageManager: PackageManager,
    app: ApplicationInfo,
    configuration: Configuration? = null,
    read: (Resources) -> T?,
): T? =
    try {
        read(packageManager.getResourcesForApplication(app, configuration))
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: Resources.NotFoundException) {
        null
    }

private fun appIcon(
    context: Context,
    configuration: Configuration,
    packageName: String,
    user: UserHandle,
    iconResource: Int,
    badge: (Bitmap) -> Bitmap = { it },
): IconSource {
    val packageManager = context.packageManager
    val app =
        try {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val profile = user.takeIf { it in launcherApps.profiles } ?: Process.myUserHandle()
            launcherApps.getApplicationInfo(packageName, 0, profile)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    return IconSource("${app?.sourceDir} $iconResource", badge) { density ->
        val drawn = Configuration(configuration).apply { densityDpi = density }
        app?.let {
            withAppResources(packageManager, it, drawn) { resources ->
                resources.getDrawable(iconResource, null)
            }
        } ?: packageManager.defaultActivityIcon
    }
}
