package io.github.octoclonius.libreauto.car.component

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.ICarLauncherService

abstract class CarLauncherService : Service() {

    private val main = Handler(Looper.getMainLooper())

    private val binder =
        object : ICarLauncherService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkLibreAutoCaller(code, "car launcher")
                return super.onTransact(code, data, reply, flags)
            }

            override fun onCarDensityChanged(densityDpi: Int) {
                main.post { this@CarLauncherService.onCarDensityChanged(densityDpi) }
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @MainThread open fun onCarDensityChanged(densityDpi: Int) {}
}
