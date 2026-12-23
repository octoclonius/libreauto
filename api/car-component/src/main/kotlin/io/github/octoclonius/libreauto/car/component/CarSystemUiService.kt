package io.github.octoclonius.libreauto.car.component

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.Parcel
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import androidx.annotation.BinderThread
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect

abstract class CarSystemUiService : Service() {

    private val callbacks = SessionCallbacks { onSessionEnded() }
    private var presentation: CarPresentation? = null
    private var geometry: CarGeometry? = null

    private val binder =
        object : ICarSystemUiService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car system UI")
                return super.onTransact(code, data, reply, flags)
            }

            override fun getApiVersion(): Int = CAR_API_VERSION

            override fun startSession(
                coreApiVersion: Int,
                session: ICarSystemUiSession,
                statusBar: CarStatusBar,
            ) {
                callbacks.post {
                    detach()
                    geometry = null
                    callbacks.startSession {
                        onSessionStarted(coreApiVersion, CarSystemUiSession(session), statusBar)
                    }
                }
            }

            override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets =
                this@CarSystemUiService.getProvidedInsets(geometry)

            override fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {
                callbacks.post {
                    this@CarSystemUiService.geometry = geometry
                    presentation?.setGeometry(geometry)
                    this@CarSystemUiService.onLayoutChanged(geometry, apps)
                }
            }

            override fun attachSurface(surface: Surface, width: Int, height: Int, densityDpi: Int) {
                callbacks.post { attach(surface, width, height, densityDpi) }
            }

            override fun detachSurface() {
                callbacks.post(::detach)
            }

            override fun onTasksChanged(tasks: List<CarTask>, frontTaskId: Int) {
                callbacks.post { this@CarSystemUiService.onTasksChanged(tasks, frontTaskId) }
            }

            override fun onKey(keyCode: Int) {
                callbacks.post { this@CarSystemUiService.onKey(keyCode) }
            }

            override fun closeSystemDialogs(reason: String?) {
                callbacks.post { onCloseSystemDialogs(reason) }
            }

            override fun showInCallScreen() {
                callbacks.post { onShowInCallScreen() }
            }

            override fun onClusterVideoFocusChanged(isProjected: Boolean) {
                callbacks.post {
                    this@CarSystemUiService.onClusterVideoFocusChanged(isProjected)
                }
            }

            override fun onTouchEvent(event: MotionEvent) {
                callbacks.post {
                    presentation?.dispatchTouchEvent(event)
                    event.recycle()
                }
            }

            override fun endSession() {
                callbacks.post {
                    detach()
                    callbacks.endSession()
                }
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        detach()
        callbacks.destroy()
        super.onDestroy()
    }

    @BinderThread abstract fun getProvidedInsets(geometry: CarGeometry): ScreenInsets

    @MainThread
    open fun onSessionStarted(
        coreApiVersion: Int,
        session: CarSystemUiSession,
        statusBar: CarStatusBar,
    ) {}

    @MainThread open fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {}

    @MainThread abstract fun onCreateView(context: Context): View

    @MainThread open fun onDestroyView() {}

    @MainThread open fun onTasksChanged(tasks: List<CarTask>, frontTaskId: Int) {}

    @MainThread open fun onKey(keyCode: Int) {}

    @MainThread open fun onCloseSystemDialogs(reason: String?) {}

    @MainThread open fun onShowInCallScreen() {}

    @MainThread open fun onClusterVideoFocusChanged(isProjected: Boolean) {}

    @MainThread open fun onSessionEnded() {}

    private fun attach(surface: Surface, width: Int, height: Int, densityDpi: Int) {
        detach()
        presentation =
            CarPresentation.show(this, surface, width, height, densityDpi, ::onCreateView)
        geometry?.let { presentation?.setGeometry(it) }
    }

    private fun detach() {
        val shown = presentation ?: return
        presentation = null
        shown.close()
        onDestroyView()
    }
}
