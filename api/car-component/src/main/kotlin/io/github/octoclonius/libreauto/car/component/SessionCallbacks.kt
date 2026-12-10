package io.github.octoclonius.libreauto.car.component

import android.os.Handler
import android.os.Looper

internal class SessionCallbacks(private val onSessionEnded: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var isSessionStarted = false
    private var isDestroyed = false

    fun post(block: () -> Unit) {
        main.post { if (!isDestroyed) block() }
    }

    fun startSession(onSessionStarted: () -> Unit) {
        endSession()
        isSessionStarted = true
        onSessionStarted()
    }

    fun endSession() {
        if (!isSessionStarted) return
        isSessionStarted = false
        onSessionEnded()
    }

    fun destroy() {
        isDestroyed = true
        endSession()
    }
}
