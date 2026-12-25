package io.github.octoclonius.libreauto.systemui.calls

import android.os.SystemClock
import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.systemui.card.CARD_IMAGE_SIZE
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class IncomingCallState(
    scope: CoroutineScope,
    private val repository: CallRepository,
    uiStateLoader: CallUiStateLoader,
) {

    private val hiddenIds = MutableStateFlow<Set<Int>>(emptySet())
    private val _popUpCall = MutableStateFlow<PhoneCall?>(null)
    val popUpCall: StateFlow<PhoneCall?> = _popUpCall.asStateFlow()
    private var shownAtMillis = 0L

    val incoming: StateFlow<CallUiState?> =
        uiStateLoader.of(popUpCall, CARD_IMAGE_SIZE).stateIn(scope, SharingStarted.Eagerly, null)

    private val _bounds = MutableStateFlow<Rect?>(null)
    val bounds: StateFlow<Rect?> = _bounds.asStateFlow()

    init {
        scope.launch {
            combine(repository.calls, hiddenIds, ::popUpCall).collect { next ->
                if (next != null && next.id != _popUpCall.value?.id) {
                    shownAtMillis = SystemClock.elapsedRealtime()
                }
                _popUpCall.value = next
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
        val shown = popUpCall.value ?: return
        hiddenIds.update { it + shown.id }
    }

    fun onBounds(bounds: Rect?) {
        _bounds.value = bounds
    }
}
