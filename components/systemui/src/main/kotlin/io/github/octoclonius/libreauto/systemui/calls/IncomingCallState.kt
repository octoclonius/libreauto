package io.github.octoclonius.libreauto.systemui.calls

import android.os.SystemClock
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
    private val _call = MutableStateFlow<PhoneCall?>(null)
    val call: StateFlow<PhoneCall?> = _call.asStateFlow()
    private var shownAtMillis = 0L

    val incoming: StateFlow<CallUiState?> =
        uiStateLoader.of(call, CALLER_AVATAR_SIZE).stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch {
            combine(repository.calls, hiddenIds, ::incomingCall).collect { next ->
                if (next != null && next.id != _call.value?.id) {
                    shownAtMillis = SystemClock.elapsedRealtime()
                }
                _call.value = next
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
        val shown = call.value ?: return
        hiddenIds.update { it + shown.id }
    }
}
