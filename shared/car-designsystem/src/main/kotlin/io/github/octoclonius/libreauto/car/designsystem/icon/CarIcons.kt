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
        drawAppIcon(context, activityInfo.packageName, Process.myUserHandle(), iconResource)
    }

fun ApplicationInfo.carIcon(context: Context): CarIcon =
    CarIcon(context) { drawAppIcon(context, packageName, Process.myUserHandle(), icon) }

fun badgedCarIcon(context: Context, app: ApplicationInfo, user: UserHandle): CarIcon =
    CarIcon(context) {
        val icon = drawAppIcon(context, app.packageName, user, app.icon)
        icon.bitmap.density = Bitmap.DENSITY_NONE
        val badged =
            context.packageManager.getUserBadgedIcon(BitmapDrawable(null, icon.bitmap), user)
        LargeIcon((badged as BitmapDrawable).bitmap, icon.changingConfigurations)
    }

fun defaultCarIcon(context: Context): CarIcon =
    CarIcon(context) { drawLarge { context.packageManager.defaultActivityIcon } }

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

private fun drawAppIcon(
    context: Context,
    packageName: String,
    user: UserHandle,
    iconResource: Int,
): LargeIcon {
    val packageManager = context.packageManager
    val app =
        try {
            context
                .getSystemService(LauncherApps::class.java)
                .getApplicationInfo(packageName, 0, user)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    return drawLarge { density ->
        val configuration = Configuration().apply { densityDpi = density }
        app?.let {
            withAppResources(packageManager, it, configuration) { resources ->
                resources.getDrawable(iconResource, null)
            }
        } ?: packageManager.defaultActivityIcon
    }
}
