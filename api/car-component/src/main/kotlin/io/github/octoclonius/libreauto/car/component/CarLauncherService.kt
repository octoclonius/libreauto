package io.github.octoclonius.libreauto.car.component

import android.app.ActivityOptions
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import androidx.lifecycle.LifecycleService
import io.github.octoclonius.libreauto.car.api.CarInfo as WireCarInfo
import io.github.octoclonius.libreauto.car.api.CarLauncherContract
import io.github.octoclonius.libreauto.car.api.ICarLauncherService
import io.github.octoclonius.libreauto.car.api.ICarLauncherSession

/**
 * Base class for a service that provides the home screen of a car.
 *
 * Manifest requirements:
 * - The manifest declaration of this service must include `android:exported="true"` and an intent
 *   filter for [SERVICE_INTERFACE]. It must also include
 *   `android:permission="io.github.octoclonius.libreauto.permission.BIND_CAR_LAUNCHER_SERVICE"` to
 *   ensure that only LibreAuto can bind to it.
 * - The app must include an exported home activity with an intent filter for
 *   `io.github.octoclonius.libreauto.car.component.action.CAR_HOME` and
 *   `android:permission="io.github.octoclonius.libreauto.permission.START_CAR_HOME"`. Its launch
 *   mode must not be `singleTask` or `singleInstance`.
 * - The app can include an exported activity with an intent filter for
 *   [Intent.ACTION_APPLICATION_PREFERENCES] to show a settings button for the car launcher in
 *   LibreAuto. This activity must not require a permission.
 *
 * For example:
 * ```
 * <service
 *     android:name=".MyCarLauncherService"
 *     android:exported="true"
 *     android:permission="io.github.octoclonius.libreauto.permission.BIND_CAR_LAUNCHER_SERVICE">
 *     <intent-filter>
 *         <action android:name="io.github.octoclonius.libreauto.car.component.CarLauncherService" />
 *     </intent-filter>
 * </service>
 *
 * <activity
 *     android:name=".MyCarHomeActivity"
 *     android:exported="true"
 *     android:permission="io.github.octoclonius.libreauto.permission.START_CAR_HOME">
 *     <intent-filter>
 *         <action android:name="io.github.octoclonius.libreauto.car.component.action.CAR_HOME" />
 *     </intent-filter>
 * </activity>
 * ```
 *
 * LibreAuto starts the home activity with [Intent.CATEGORY_HOME] to display the home screen, and
 * with [Intent.ACTION_ALL_APPS] to display the all apps list. The activity must handle back events,
 * or the system will finish it. It should use [ActivityOptions.setLaunchDisplayId] and
 * [Intent.FLAG_ACTIVITY_NEW_TASK] to launch apps on its own display.
 */
@MainThread
public abstract class CarLauncherService : LifecycleService() {

    public companion object {
        /**
         * The intent action used to bind to the service. [CarLauncherService] must declare an
         * intent filter for this action in the manifest.
         */
        public const val SERVICE_INTERFACE: String = CarLauncherContract.SERVICE_INTERFACE
    }

    private val main = Handler(Looper.getMainLooper())
    private var session: ICarLauncherSession? = null
    private var isAllAppsOpen = false

    private val binder =
        object : ICarLauncherService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car launcher")
                return super.onTransact(code, data, reply, flags)
            }

            override fun startSession(session: ICarLauncherSession, car: WireCarInfo) {
                main.post {
                    this@CarLauncherService.session = session
                    onCarConnected(car.toCarInfo())
                    reportAllApps()
                }
            }

            override fun onCarDensityChanged(densityDpi: Int) {
                main.post { this@CarLauncherService.onCarDensityChanged(densityDpi) }
            }

            override fun closeAllApps() {
                main.post(::onCloseAllApps)
            }

            override fun onNativeUiAffordanceChanged(hasNativeUiAffordance: Boolean) {
                main.post {
                    this@CarLauncherService.onNativeUiAffordanceChanged(hasNativeUiAffordance)
                }
            }
        }

    final override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    @CallSuper
    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /**
     * Called when a car connects.
     *
     * @param car the car that has connected
     */
    public open fun onCarConnected(car: CarInfo) {}

    /**
     * Called when a car connects and when the density of its main display changes.
     *
     * The home activity should use this density for its content, because its resources have the
     * density of apps.
     *
     * @param densityDpi the density of the display in dots per inch
     * @see CarSystemUiService.onGetAppsDensity
     */
    public open fun onCarDensityChanged(densityDpi: Int) {}

    /** Called when the car system UI requests the all apps list to be closed. */
    public open fun onCloseAllApps() {}

    /**
     * Called when a car connects and when it starts or stops displaying a button to return to its
     * own UI. The car launcher does not need to offer [showCarScreen] while the car displays one.
     *
     * @param hasNativeUiAffordance whether the car is known to display such a button
     */
    public open fun onNativeUiAffordanceChanged(hasNativeUiAffordance: Boolean) {}

    /**
     * Notifies the car system UI that the all apps list has been opened or closed.
     *
     * @param isOpen whether the list is open, even if an app covers it
     * @see CarSystemUiSession.onAllAppsOpenChanged
     */
    public fun notifyAllAppsOpenChanged(isOpen: Boolean) {
        isAllAppsOpen = isOpen
        reportAllApps()
    }

    /**
     * Requests the car to show its own UI on the main display. The user can return to LibreAuto
     * from there.
     *
     * @see CarLauncherService.onNativeUiAffordanceChanged
     */
    public fun showCarScreen() {
        callLibreAuto("show the car's screen") { session?.showCarScreen() }
    }

    private fun reportAllApps() {
        val session = session ?: return
        callLibreAuto("hear whether all apps is open") {
            session.notifyAllAppsOpenChanged(isAllAppsOpen)
        }
    }
}
