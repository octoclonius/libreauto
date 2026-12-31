package io.github.octoclonius.libreauto.systemui.notifications

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.badgedCarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.withAppResources
import io.github.octoclonius.libreauto.systemui.card.CARD_IMAGE_SIZE
import kotlin.math.roundToInt

internal class NotificationUiStateLoader(private val context: Context) {

    companion object {
        private const val TAG = "NotificationUiStateLoader"
        private const val ICON_APP_FLAGS =
            PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.GET_SHARED_LIBRARY_FILES
    }

    private data class AppKey(
        val packageName: String,
        val user: UserHandle,
        val sourceDir: String?,
        val carDensity: Int,
    )

    private class App(val label: String, val icon: CarIcon?, val isHeadlessSystemApp: Boolean)

    private data class StateKey(val notification: PhoneNotification, val carDensity: Int)

    private val packageManager = context.packageManager
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val apps = HashMap<AppKey, App>()
    private val states = HashMap<StateKey, NotificationUiState>()

    fun uiStates(
        notifications: List<PhoneNotification>,
        carDensity: Int,
    ): List<NotificationUiState> {
        val stateKeys = notifications.map { StateKey(it, carDensity) }
        states.keys.retainAll(stateKeys.toSet())
        apps.keys.retainAll(notifications.mapTo(HashSet()) { it.appKey(carDensity) })
        val uiStates = stateKeys.map {
            states.getOrPut(it) { uiState(it.notification, carDensity) }
        }
        uiStates
            .mapNotNull { it.icon as? NotificationIcon.App }
            .forEach { it.icon.load(carDensity, listOf(CARD_IMAGE_SIZE)) }
        return uiStates
    }

    private fun uiState(notification: PhoneNotification, carDensity: Int): NotificationUiState {
        val app = apps.getOrPut(notification.appKey(carDensity)) { load(notification) }
        val smallIcon =
            if (notification.prefersSmallIcon || app.isHeadlessSystemApp) {
                loadSmallIcon(notification, carDensity)
            } else {
                null
            }
        return NotificationUiState(
            notification,
            notification.substituteAppName ?: app.label,
            smallIcon?.let(NotificationIcon::Small) ?: app.icon?.let(NotificationIcon::App),
        )
    }

    private fun load(notification: PhoneNotification): App {
        val info =
            notification.app
                ?: return App(notification.packageName, icon = null, isHeadlessSystemApp = false)
        val user =
            notification.user.takeIf { it in userManager.userProfiles } ?: Process.myUserHandle()
        return App(
            info.loadLabel(packageManager).toString(),
            badgedCarIcon(context, info, user),
            isHeadlessSystemApp =
                (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    launcherApps.getActivityList(info.packageName, user).isEmpty(),
        )
    }

    private fun PhoneNotification.appKey(carDensity: Int) =
        AppKey(packageName, user, app?.sourceDir, carDensity)

    private fun loadSmallIcon(notification: PhoneNotification, carDensity: Int): Drawable? {
        val icon = notification.smallIcon ?: return null
        val density = (carDensity * SMALL_ICON_SCALE).roundToInt()
        val drawable =
            if (icon.type == Icon.TYPE_RESOURCE) {
                iconApp(notification, icon.resPackage.ifEmpty { notification.packageName })?.let {
                    withAppResources(packageManager, it) { resources ->
                        resources.getDrawableForDensity(icon.resId, density, context.theme)
                    }
                }
            } else {
                icon.loadDrawable(context)
            }
        return drawable?.mutate()
    }

    private fun iconApp(notification: PhoneNotification, packageName: String): ApplicationInfo? =
        notification.app?.takeIf { it.packageName == packageName }
            ?: try {
                packageManager.getApplicationInfo(packageName, ICON_APP_FLAGS)
            } catch (e: PackageManager.NameNotFoundException) {
                Log.w(
                    TAG,
                    "${notification.packageName}'s notification icon is in $packageName, which " +
                        "isn't installed",
                    e,
                )
                null
            }
}
