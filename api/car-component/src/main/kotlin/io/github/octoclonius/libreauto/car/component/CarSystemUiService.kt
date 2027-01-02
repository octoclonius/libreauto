package io.github.octoclonius.libreauto.car.component

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Insets
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.service.notification.NotificationListenerService
import android.telecom.InCallService
import android.view.MotionEvent
import android.view.Surface
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CarGeometry as WireCarGeometry
import io.github.octoclonius.libreauto.car.api.CarInfo as WireCarInfo
import io.github.octoclonius.libreauto.car.api.CarSystemUiContract
import io.github.octoclonius.libreauto.car.api.CarTask as WireCarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenRect

/**
 * Base class for a service that provides the system UI of a car, such as system bars,
 * notifications, and calls.
 *
 * A car system UI service must implement [onCreateSession] to provide a [CarSystemUiSession] for
 * each car that connects.
 *
 * Manifest requirements:
 * - The manifest declaration of this service must include `android:exported="true"` and an intent
 *   filter for [SERVICE_INTERFACE]. It must also include
 *   `android:permission="io.github.octoclonius.libreauto.permission.BIND_CAR_SYSTEM_UI_SERVICE"` to
 *   ensure that only LibreAuto can bind to it.
 * - The app must declare an [InCallService] and the [Manifest.permission.MANAGE_ONGOING_CALLS]
 *   permission to display calls. LibreAuto grants this permission to the selected car system UI.
 * - The app can include a [NotificationListenerService] to display notifications.
 * - The app can include an exported activity with an intent filter for
 *   [Intent.ACTION_APPLICATION_PREFERENCES] to show a settings button for the car system UI in
 *   LibreAuto. This activity must not require a permission.
 *
 * For example:
 * ```
 * <service
 *     android:name=".MyCarSystemUiService"
 *     android:exported="true"
 *     android:permission="io.github.octoclonius.libreauto.permission.BIND_CAR_SYSTEM_UI_SERVICE">
 *     <intent-filter>
 *         <action android:name="io.github.octoclonius.libreauto.car.component.CarSystemUiService" />
 *     </intent-filter>
 * </service>
 * ```
 */
@MainThread
public abstract class CarSystemUiService : Service() {

    public companion object {
        /**
         * The intent action used to bind to the service. [CarSystemUiService] must declare an
         * intent filter for this action in the manifest.
         */
        public const val SERVICE_INTERFACE: String = CarSystemUiContract.SERVICE_INTERFACE
    }

    private val main = Handler(Looper.getMainLooper())
    private var session: CarSystemUiSession? = null
    private var isDestroyed = false

    private val binder =
        object : ICarSystemUiService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car system UI")
                return super.onTransact(code, data, reply, flags)
            }

            override fun startSession(session: ICarSystemUiSession, car: WireCarInfo) {
                main.post {
                    if (isDestroyed) return@post
                    end()
                    val parameters = CarSystemUiSessionParameters(session, car.toCarInfo())
                    this@CarSystemUiService.session =
                        onCreateSession(parameters).also { it.create() }
                }
            }

            override fun endSession() {
                main.post(::end)
            }

            override fun requestAppsLayout(requestId: Int, geometry: WireCarGeometry) {
                post {
                    val carGeometry = geometry.toCarGeometry()
                    it.setAppsLayout(
                        requestId,
                        onGetProvidedInsets(it.car, carGeometry),
                        onGetAppsDensity(it.car, carGeometry),
                    )
                }
            }

            override fun onLayoutChanged(geometry: WireCarGeometry, apps: ScreenRect) {
                postToView { it.setLayout(geometry.toCarGeometry(), apps.toRect()) }
            }

            override fun attachSurface(
                surface: Surface,
                width: Int,
                height: Int,
                geometry: WireCarGeometry,
                apps: ScreenRect,
            ) {
                main.post {
                    session?.attach(
                        this@CarSystemUiService,
                        surface,
                        width,
                        height,
                        geometry.toCarGeometry(),
                        apps.toRect(),
                    )
                    surface.release()
                }
            }

            override fun detachSurface() {
                post { it.detach() }
            }

            override fun onTouchEvent(event: MotionEvent) {
                post {
                    it.dispatchTouchEvent(event)
                    event.recycle()
                }
            }

            override fun onBack() {
                postToView { if (!it.onBack()) it.sendBack() }
            }

            override fun onTasksChanged(tasks: List<WireCarTask>, isAppInFront: Boolean) {
                postToView { it.onTasksChanged(tasks.map(WireCarTask::toCarTask), isAppInFront) }
            }

            override fun onAllAppsOpenChanged(isOpen: Boolean) {
                postToView { it.onAllAppsOpenChanged(isOpen) }
            }

            override fun onProjectionChanged(isProjected: Boolean) {
                postToView { it.setVisible(isProjected) }
            }

            override fun onClusterProjectionChanged(isProjected: Boolean) {
                postToView { it.onClusterProjectionChanged(isProjected) }
            }

            override fun onCarDisplayFocused(requestId: Int) {
                post { it.onCarDisplayFocused(requestId) }
            }

            override fun closeSystemDialogs() {
                postToView { it.onCloseSystemDialogs() }
            }

            override fun showInCallScreen() {
                postToView { it.onShowInCallScreen() }
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        isDestroyed = true
        end()
        super.onDestroy()
    }

    /**
     * Returns the insets of the system bars on the main display. Apps are displayed within these
     * insets and the [CarGeometry.safeInsets].
     *
     * This is called when a car connects and when the geometry of its main display changes.
     *
     * @param car the connected car
     * @param geometry the geometry of the display
     * @return the insets in pixels, measured from the edges of the display
     */
    public abstract fun onGetProvidedInsets(car: CarInfo, geometry: CarGeometry): Insets

    /**
     * Returns the density of apps on the main display. This is called together with
     * [onGetProvidedInsets].
     *
     * The default implementation returns [Configuration.DENSITY_DPI_UNDEFINED], for which LibreAuto
     * uses the density of the display, or a lower one on small displays to let apps use their
     * tablet layout.
     *
     * @param car the connected car
     * @param geometry the geometry of the display
     * @return the density in dots per inch
     */
    public open fun onGetAppsDensity(car: CarInfo, geometry: CarGeometry): Int =
        Configuration.DENSITY_DPI_UNDEFINED

    /**
     * Creates the session for a car that has connected.
     *
     * @param parameters the parameters to pass to the constructor of [CarSystemUiSession]
     * @return the session to use until the car disconnects
     */
    public abstract fun onCreateSession(
        parameters: CarSystemUiSessionParameters
    ): CarSystemUiSession

    private fun post(block: (CarSystemUiSession) -> Unit) {
        main.post { session?.let(block) }
    }

    private fun postToView(block: (CarSystemUiSession) -> Unit) {
        post { if (it.hasView) block(it) }
    }

    private fun end() {
        val ended = session ?: return
        session = null
        ended.end()
    }
}
