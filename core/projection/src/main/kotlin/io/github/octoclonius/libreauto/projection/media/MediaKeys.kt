package io.github.octoclonius.libreauto.projection.media

import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

internal fun AudioManager.pressMediaKey(keyCode: Int) {
    val nowMillis = SystemClock.uptimeMillis()
    for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
        dispatchMediaKeyEvent(KeyEvent(nowMillis, nowMillis, action, keyCode, 0))
    }
}
