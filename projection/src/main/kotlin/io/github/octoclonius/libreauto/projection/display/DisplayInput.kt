package io.github.octoclonius.libreauto.projection.display

import android.view.MotionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal const val TOUCH_BUFFER = 64

class DisplayInput internal constructor() {
    private val _touches = MutableSharedFlow<MotionEvent>(extraBufferCapacity = TOUCH_BUFFER)
    val touches: SharedFlow<MotionEvent> = _touches.asSharedFlow()

    val outsideTouches = TouchCapture()

    internal fun onTouch(event: MotionEvent): Boolean = _touches.tryEmit(event)
}
