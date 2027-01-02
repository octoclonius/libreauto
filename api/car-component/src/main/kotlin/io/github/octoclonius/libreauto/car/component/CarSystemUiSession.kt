package io.github.octoclonius.libreauto.car.component

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Insets
import android.graphics.Rect
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import androidx.annotation.MainThread
import androidx.annotation.RequiresPermission
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.PhoneSetting

/**
 * Parameters for creating a [CarSystemUiSession], provided to [CarSystemUiService.onCreateSession].
 */
public class CarSystemUiSessionParameters
internal constructor(internal val session: ICarSystemUiSession, internal val car: CarInfo)

/**
 * Base class for a session between the car system UI and a connected car.
 *
 * The session displays the view from [onCreateView] on top of all apps. Callbacks for state
 * changes, such as [onTasksChanged], are also called with the current state right after the view is
 * created. The [lifecycle] of the session is [Lifecycle.State.RESUMED] while the view is visible,
 * and [Lifecycle.State.DESTROYED] after the car disconnects.
 *
 * @param parameters the parameters provided to [CarSystemUiService.onCreateSession]
 */
@MainThread
public abstract class CarSystemUiSession(parameters: CarSystemUiSessionParameters) :
    LifecycleOwner {

    /** The connected car. */
    public val car: CarInfo = parameters.car

    private val session = parameters.session
    private val registry = LifecycleRegistry(this)
    private val notificationOpener = NotificationOpener(session)
    private var presentation: CarPresentation? = null

    final override val lifecycle: Lifecycle
        get() = registry

    internal val hasView: Boolean
        get() = presentation != null

    /**
     * Creates the [View] to show on the main display.
     *
     * The view has the size of the display and should be transparent in the area in which apps are
     * displayed. The [context] should be used to inflate the view, because it has the density of
     * the display.
     *
     * Note that windows opened from the view, such as menus and dialogs, do not receive touch
     * events. Use [showActivity] for content that requires a keyboard.
     *
     * @param context the [Context] associated with the display
     * @return the view to show
     */
    public abstract fun onCreateView(context: Context): View

    /**
     * Called when the geometry of the main display or the area in which apps are displayed changes.
     *
     * @param geometry the geometry of the display
     * @param apps the area in which apps are displayed, in pixels, relative to the view
     */
    public open fun onLayoutChanged(geometry: CarGeometry, apps: Rect) {}

    /**
     * Called when the user presses the back button of the car.
     *
     * @return `true` if the event was handled, `false` to send it to the activity in the foreground
     */
    public open fun onBack(): Boolean = false

    /**
     * Called when the tasks on the displays of the car change.
     *
     * Tasks of the car launcher and the car system UI, and tasks that are excluded from the recent
     * tasks list, are not reported.
     *
     * @param tasks the tasks on each display, ordered from front to back
     * @param isAppInFront whether an app is displayed on top of the home screen
     */
    public open fun onTasksChanged(tasks: List<CarTask>, isAppInFront: Boolean) {}

    /**
     * Called when the car launcher opens or closes its all apps list.
     *
     * @param isOpen whether the list is open, even if an app covers it
     */
    public open fun onAllAppsOpenChanged(isOpen: Boolean) {}

    /**
     * Called when the car starts or stops showing LibreAuto on its cluster display.
     *
     * @param isProjected whether the cluster display is showing LibreAuto
     * @see CarSystemUiSession.stackTaskOnCluster
     */
    public open fun onClusterProjectionChanged(isProjected: Boolean) {}

    /**
     * Called when panels that cover apps should be closed, such as when the user presses the home
     * button of the car.
     */
    public open fun onCloseSystemDialogs() {}

    /**
     * Called when the user presses the phone button of the car during a call. The car system UI
     * should respond by showing the in-call screen.
     */
    public abstract fun onShowInCallScreen()

    /** Called when the session is destroyed. */
    public open fun onDestroy() {}

    /** Shows the home screen on the main display. */
    public fun showHome() {
        callLibreAuto("show the home") { session.showHome() }
    }

    /** Opens the all apps list of the car launcher on the main display. */
    public fun openAllApps() {
        callLibreAuto("open all apps") { session.openAllApps() }
    }

    /** Requests the car launcher to close its all apps list. */
    public fun closeAllApps() {
        callLibreAuto("close all apps") { session.closeAllApps() }
    }

    /**
     * Requests the car to show its own UI on the main display. The user can return to LibreAuto
     * from there.
     *
     * @see CarGeometry.hasNativeUiAffordance
     */
    public fun showCarScreen() {
        callLibreAuto("show the car's screen") { session.showCarScreen() }
    }

    /** Sends a back event to the activity in the foreground of the main display. */
    public fun sendBack() {
        callLibreAuto("send BACK") { session.sendBack() }
    }

    /**
     * Moves a task to the front of the main display, with the home screen immediately behind it.
     *
     * Use this method to switch to an app, for example, when the user selects it in a system bar.
     * Leaving the app will return the user to the home screen.
     *
     * @param task the task to move
     * @see CarSystemUiSession.stackTask
     */
    public fun showTask(task: CarTask) {
        callLibreAuto("show $task") { session.showTask(task.taskId) }
    }

    /**
     * Moves a task to the front of the main display, on top of the task in the foreground. Use
     * [showTask] to position the home screen behind the task instead.
     *
     * @param task the task to move
     */
    public fun stackTask(task: CarTask) {
        callLibreAuto("stack $task") { session.stackTask(task.taskId) }
    }

    /**
     * Moves a task to the front of the cluster display.
     *
     * This has no effect until the car has shown LibreAuto on its cluster display.
     *
     * @param task the task to move
     * @see CarSystemUiSession.onClusterProjectionChanged
     */
    public fun stackTaskOnCluster(task: CarTask) {
        callLibreAuto("stack $task on the cluster") { session.stackTaskOnCluster(task.taskId) }
    }

    /**
     * Moves a task to the back of the main display, behind the home screen. If the task is in the
     * foreground, the task behind it will become visible.
     *
     * @param task the task to move
     */
    public fun moveTaskToBack(task: CarTask) {
        callLibreAuto("move $task to the back") { session.moveTaskToBack(task.taskId) }
    }

    /**
     * Closes a task and removes it from the recent tasks list.
     *
     * @param task the task to close
     */
    public fun closeTask(task: CarTask) {
        callLibreAuto("close $task") { session.closeTask(task.taskId) }
    }

    /**
     * Starts an activity on the main display, on top of the task in the foreground.
     *
     * To position the home screen immediately behind an app instead, set
     * [Intent.FLAG_ACTIVITY_NEW_TASK] and [Intent.FLAG_ACTIVITY_TASK_ON_HOME] on its intent.
     * Activities of the car system UI are finished when the car disconnects.
     *
     * @param activity a [PendingIntent] for the activity to start
     */
    public fun showActivity(activity: PendingIntent) {
        callLibreAuto("show an activity") { session.showActivity(activity) }
    }

    /**
     * Opens a notification on the main display by sending its [Notification.contentIntent]. The
     * notification will then be removed if [Notification.FLAG_AUTO_CANCEL] is set.
     *
     * @param notification the notification to open
     * @return `true` if the notification has an intent to send, `false` otherwise
     */
    public fun openNotification(notification: StatusBarNotification): Boolean =
        notificationOpener.open(notification)

    /**
     * Removes a notification that the user has dismissed. The notification must still be active, or
     * another notification of the same app might be removed.
     *
     * Unlike [NotificationListenerService.cancelNotification], this also removes ongoing
     * notifications and notifications that the user has replied to.
     *
     * @param notification the notification to remove
     */
    public fun clearNotification(notification: StatusBarNotification) {
        callLibreAuto("clear a notification") {
            session.onNotificationClear(
                notification.packageName,
                notification.user,
                notification.key,
            )
        }
    }

    /**
     * Enables or disables Wi-Fi.
     *
     * @param isEnabled whether to enable Wi-Fi
     */
    public fun setWifiEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.WIFI, isEnabled)
    }

    /**
     * Enables or disables Bluetooth.
     *
     * LibreAuto may enable Bluetooth again to connect to the car for calls.
     *
     * @param isEnabled whether to enable Bluetooth
     */
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public fun setBluetoothEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.BLUETOOTH, isEnabled)
    }

    /**
     * Enables or disables mobile data for the default data subscription.
     *
     * @param isEnabled whether to enable mobile data
     */
    public fun setMobileDataEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.MOBILE_DATA, isEnabled)
    }

    /**
     * Enables or disables airplane mode.
     *
     * @param isEnabled whether to enable airplane mode
     */
    public fun setAirplaneModeEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.AIRPLANE_MODE, isEnabled)
    }

    /**
     * Enables or disables Do Not Disturb. This only takes effect if the app has notification policy
     * access.
     *
     * @param isEnabled whether to enable Do Not Disturb
     * @see NotificationManager.isNotificationPolicyAccessGranted
     */
    public fun setDoNotDisturbEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.DO_NOT_DISTURB, isEnabled)
    }

    /**
     * Enables or disables location.
     *
     * @param isEnabled whether to enable location
     */
    public fun setLocationEnabled(isEnabled: Boolean) {
        setPhoneSetting(PhoneSetting.LOCATION, isEnabled)
    }

    /**
     * Sets the regions in which touch gestures are sent to the view instead of the app behind it,
     * such as the bounds of an open panel.
     *
     * Gestures that start outside of the area in which apps are displayed are always sent to the
     * view.
     *
     * @param regions the regions in pixels, relative to the view
     */
    public fun setTouchableRegions(regions: List<Rect>) {
        callLibreAuto("take the touchable regions") {
            session.setTouchableRegions(regions.map(Rect::toScreenRect))
        }
    }

    internal fun setAppsLayout(requestId: Int, providedInsets: Insets, densityDpi: Int) {
        callLibreAuto("take the apps layout") {
            session.setAppsLayout(requestId, providedInsets.toScreenInsets(), densityDpi)
        }
    }

    internal fun create() {
        registry.currentState = Lifecycle.State.CREATED
    }

    internal fun setVisible(isVisible: Boolean) {
        registry.currentState = if (isVisible) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
    }

    internal fun setLayout(geometry: CarGeometry, apps: Rect) {
        presentation?.setGeometry(geometry)
        onLayoutChanged(geometry, apps)
    }

    internal fun attach(
        context: Context,
        surface: Surface,
        width: Int,
        height: Int,
        geometry: CarGeometry,
        apps: Rect,
    ) {
        detach()
        presentation =
            CarPresentation.show(context, surface, width, height, geometry, ::onCreateView)
                ?: return
        onLayoutChanged(geometry, apps)
    }

    internal fun detach() {
        val shown = presentation ?: return
        setVisible(false)
        presentation = null
        shown.close()
    }

    internal fun dispatchTouchEvent(event: MotionEvent) {
        presentation?.dispatchTouchEvent(event)
    }

    internal fun onCarDisplayFocused(requestId: Int) {
        notificationOpener.onCarDisplayFocused(requestId)
    }

    internal fun end() {
        detach()
        registry.currentState = Lifecycle.State.DESTROYED
        onDestroy()
    }

    private fun setPhoneSetting(setting: Int, isOn: Boolean) {
        callLibreAuto("change the phone setting $setting") {
            session.setPhoneSetting(setting, isOn)
        }
    }
}
