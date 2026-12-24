package io.github.octoclonius.libreauto.systemui.calls

import android.os.SystemClock
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class IncomingCallState(
    private val repository: CallRepository,
    private val uiStateLoader: CallUiStateLoader,
) {

    private val hiddenIds = MutableStateFlow<Set<Int>>(emptySet())
    private val _call = MutableStateFlow<PhoneCall?>(null)
    val call: StateFlow<PhoneCall?> = _call.asStateFlow()
    private var shownAtMillis = 0L

    private val _isShown = MutableStateFlow(false)
    val isShown: StateFlow<Boolean> = _isShown.asStateFlow()

    private val _incoming = MutableStateFlow<CallUiState?>(null)
    val incoming: StateFlow<CallUiState?> = _incoming.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(repository.calls, hiddenIds, ::incomingCall).collect { next ->
                if (next != null && next.id != _call.value?.id) {
                    shownAtMillis = SystemClock.elapsedRealtime()
                }
                _call.value = next
                _isShown.value = next != null
            }
        }
        scope.launch { uiStateLoader.of(call, CALLER_AVATAR_SIZE).collect { _incoming.value = it } }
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
