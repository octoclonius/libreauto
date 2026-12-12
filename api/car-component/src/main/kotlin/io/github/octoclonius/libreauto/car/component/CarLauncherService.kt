package io.github.octoclonius.libreauto.car.component

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.ICarLauncherService
import io.github.octoclonius.libreauto.car.api.LIBREAUTO_PACKAGE

abstract class CarLauncherService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private var isSessionStarted = false
    private var isDestroyed = false

    private val binder =
        object : ICarLauncherService.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                if (code != INTERFACE_TRANSACTION && !isLibreAuto(Binder.getCallingUid())) {
                    throw SecurityException("Only LibreAuto may call a car launcher")
                }
                return super.onTransact(code, data, reply, flags)
            }

            override fun getApiVersion(): Int = CAR_API_VERSION

            override fun startSession(coreApiVersion: Int) {
                post { this@CarLauncherService.startSession(coreApiVersion) }
            }

            override fun onCarDensityChanged(densityDpi: Int) {
                post { this@CarLauncherService.onCarDensityChanged(densityDpi) }
            }

            override fun endSession() {
                post { this@CarLauncherService.endSession() }
            }
        }

    final override fun onBind(intent: Intent): IBinder = binder

    @CallSuper
    override fun onDestroy() {
        isDestroyed = true
        endSession()
        super.onDestroy()
    }

    @MainThread open fun onSessionStarted(coreApiVersion: Int) {}

    @MainThread open fun onCarDensityChanged(densityDpi: Int) {}

    @MainThread open fun onSessionEnded() {}

    private fun post(block: () -> Unit) {
        main.post { if (!isDestroyed) block() }
    }

    private fun startSession(coreApiVersion: Int) {
        endSession()
        isSessionStarted = true
        onSessionStarted(coreApiVersion)
    }

    private fun endSession() {
        if (!isSessionStarted) return
        isSessionStarted = false
        onSessionEnded()
    }

    private fun isLibreAuto(uid: Int): Boolean =
        try {
            packageManager.getPackageUid(LIBREAUTO_PACKAGE, 0) == uid
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
}
