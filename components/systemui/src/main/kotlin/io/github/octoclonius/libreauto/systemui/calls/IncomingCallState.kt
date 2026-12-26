package io.github.octoclonius.libreauto.systemui.calls

import android.os.SystemClock
import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class IncomingCallState(
    scope: CoroutineScope,
    private val repository: CallRepository,
    uiStates: StateFlow<List<CallUiState>>,
) {

    private val hiddenIds = MutableStateFlow<Set<Int>>(emptySet())
    private var shownAtMillis = 0L

    private val _incoming = MutableStateFlow<CallUiState?>(null)
    val incoming: StateFlow<CallUiState?> = _incoming.asStateFlow()

    private val _bounds = MutableStateFlow<Rect?>(null)
    val bounds: StateFlow<Rect?> = _bounds.asStateFlow()

    init {
        scope.launch {
            combine(uiStates, hiddenIds) { states, hidden ->
                    popUpCall(states.calls, hidden)?.let(states::of)
                }
                .collect { next ->
                    if (next != null && next.call.id != _incoming.value?.call?.id) {
                        shownAtMillis = SystemClock.elapsedRealtime()
                    }
                    _incoming.value = next
                }
        }
    }

    fun acceptsTouch(): Boolean = isTouchAccepted(shownAtMillis, SystemClock.elapsedRealtime())

    fun answer(id: Int) {
        if (acceptsTouch()) repository.answer(id)
    }

    fun reject(id: Int) {
        if (acceptsTouch()) repository.reject(id)
    }

    fun hide() {
        val shown = incoming.value ?: return
        hiddenIds.update { it + shown.call.id }
    }

    fun onBounds(bounds: Rect?) {
        _bounds.value = bounds
    }
}
