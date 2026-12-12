package io.github.octoclonius.libreauto.car.component

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Parcel
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.ICarLauncherService

abstract class CarLauncherService : Service() {

    private val callbacks = SessionCallbacks { onSessionEnded() }

    private val binder =
        object : ICarLauncherService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car launcher")
                return super.onTransact(code, data, reply, flags)
            }

            override fun getApiVersion(): Int = CAR_API_VERSION

            override fun startSession(coreApiVersion: Int) {
                callbacks.post { callbacks.startSession { onSessionStarted(coreApiVersion) } }
            }

            override fun onCarDensityChanged(densityDpi: Int) {
                callbacks.post { this@CarLauncherService.onCarDensityChanged(densityDpi) }
            }

            override fun endSession() {
                callbacks.post(callbacks::endSession)
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        callbacks.destroy()
        super.onDestroy()
    }

    @MainThread open fun onSessionStarted(coreApiVersion: Int) {}

    @MainThread open fun onCarDensityChanged(densityDpi: Int) {}

    @MainThread open fun onSessionEnded() {}
}
