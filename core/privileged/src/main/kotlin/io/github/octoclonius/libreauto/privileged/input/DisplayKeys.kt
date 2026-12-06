package io.github.octoclonius.libreauto.privileged.input

import android.os.SystemClock
import android.view.KeyEvent

internal class DisplayKeys(private val injector: InputInjector) {

    fun press(displayId: Int, keyCode: Int) {
        val downTime = SystemClock.uptimeMillis()
        injector.inject(displayId, KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        val upTime = SystemClock.uptimeMillis()
        injector.inject(displayId, KeyEvent(downTime, upTime, KeyEvent.ACTION_UP, keyCode, 0))
    }
}
