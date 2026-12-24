package io.github.octoclonius.libreauto.privileged.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.SystemClock
import android.view.KeyEvent

internal class DisplayKeys(context: Context) {

    private val inputManager = context.getSystemService(InputManager::class.java)

    fun press(displayId: Int, keyCode: Int) {
        val downTimeMillis = SystemClock.uptimeMillis()
        inject(
            displayId,
            KeyEvent(downTimeMillis, downTimeMillis, KeyEvent.ACTION_DOWN, keyCode, 0),
        )
        val upTimeMillis = SystemClock.uptimeMillis()
        inject(displayId, KeyEvent(downTimeMillis, upTimeMillis, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun inject(displayId: Int, event: KeyEvent) {
        event.setDisplayId(displayId)
        inputManager.injectInputEvent(event, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC)
    }
}
