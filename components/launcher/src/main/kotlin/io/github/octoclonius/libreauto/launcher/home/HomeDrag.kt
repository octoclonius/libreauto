package io.github.octoclonius.libreauto.launcher.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import io.github.octoclonius.libreauto.launcher.apps.PhoneApp

@Stable
internal class HomeDrag {
    var app by mutableStateOf<PhoneApp?>(null)
        private set

    var from by mutableStateOf<Int?>(null)
        private set

    var position by mutableStateOf(Offset.Zero)

    var removeCenter by mutableStateOf<Offset?>(null)
    var removeRadius by mutableFloatStateOf(0f)
    val cells = mutableStateMapOf<Int, Rect>()

    val isDragging: Boolean
        get() = app != null

    fun lift(app: PhoneApp, from: Int?) {
        this.app = app
        this.from = from
    }

    fun targetCell(): Int? {
        if (!isDragging || isOverRemove()) return null
        return nearestCell(cells, position)
    }

    fun isOverRemove(): Boolean {
        val center = removeCenter ?: return false
        return (position - center).getDistance() <= removeRadius
    }

    fun reset() {
        app = null
        from = null
    }
}

internal fun dropIndex(indices: List<Int>, from: Int?, hole: Int): Int {
    val rest = indices.filter { it != from }.map { if (from != null && it > from) it - 1 else it }
    return rest.getOrNull(hole) ?: rest.lastOrNull()?.plus(1) ?: 0
}

internal fun nearestCell(cells: Map<Int, Rect>, point: Offset): Int? =
    cells.entries.filter { !it.value.isEmpty }.minByOrNull { distanceSquared(it.value, point) }?.key

private fun distanceSquared(rect: Rect, point: Offset): Float {
    val dx = maxOf(rect.left - point.x, 0f, point.x - rect.right)
    val dy = maxOf(rect.top - point.y, 0f, point.y - rect.bottom)
    return dx * dx + dy * dy
}

internal fun Modifier.homeDrag(
    drag: HomeDrag,
    onDrop: (app: PhoneApp, from: Int?, cell: Int?) -> Unit,
): Modifier =
    pointerInput(drag) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            drag.position = down.position
            try {
                while (true) {
                    val change =
                        awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull {
                            it.id == down.id
                        } ?: break
                    drag.position = change.position
                    val app = drag.app
                    if (app != null) {
                        if (change.changedToUp()) onDrop(app, drag.from, drag.targetCell())
                        change.consume()
                    }
                    if (!change.pressed) break
                }
            } finally {
                drag.reset()
            }
        }
    }
