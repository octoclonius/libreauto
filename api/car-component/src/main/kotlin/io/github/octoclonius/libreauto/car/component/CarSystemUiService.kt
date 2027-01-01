package io.github.octoclonius.libreauto.car.component

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.view.MotionEvent
import android.view.Surface
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect

abstract class CarSystemUiService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private var session: CarSystemUiSession? = null
    private var isDestroyed = false

    private val binder =
        object : ICarSystemUiService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car system UI")
                return super.onTransact(code, data, reply, flags)
            }

            override fun startSession(session: ICarSystemUiSession, statusBar: CarStatusBar) {
                main.post {
                    if (isDestroyed) return@post
                    end()
                    this@CarSystemUiService.session =
                        onCreateSession(CarSystemUiSessionParameters(session, statusBar))
                }
            }

            override fun endSession() {
                main.post(::end)
            }

            override fun requestProvidedInsets(requestId: Int, geometry: CarGeometry) {
                post { it.setProvidedInsets(requestId, getProvidedInsets(geometry)) }
            }

            override fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {
                post { it.setLayout(geometry, apps) }
            }

            override fun attachSurface(
                surface: Surface,
                width: Int,
                height: Int,
                geometry: CarGeometry,
                apps: ScreenRect,
            ) {
                main.post {
                    session?.attach(this@CarSystemUiService, surface, width, height, geometry, apps)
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
                post { if (!it.onBack()) it.sendBack() }
            }

            override fun onTasksChanged(tasks: List<CarTask>, isAppInFront: Boolean) {
                post { it.onTasksChanged(tasks, isAppInFront) }
            }

            override fun onClusterProjectionChanged(isProjected: Boolean) {
                post { it.onClusterProjectionChanged(isProjected) }
            }

            override fun closeSystemDialogs() {
                post { it.onCloseSystemDialogs() }
            }

            override fun showInCallScreen() {
                post { it.onShowInCallScreen() }
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        isDestroyed = true
        end()
        super.onDestroy()
    }

    @MainThread abstract fun getProvidedInsets(geometry: CarGeometry): ScreenInsets

    @MainThread
    abstract fun onCreateSession(parameters: CarSystemUiSessionParameters): CarSystemUiSession

    private fun post(block: (CarSystemUiSession) -> Unit) {
        main.post { session?.let(block) }
    }

    private fun end() {
        val ended = session ?: return
        session = null
        ended.end()
    }
}
