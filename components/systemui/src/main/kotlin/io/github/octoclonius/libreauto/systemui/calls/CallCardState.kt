package io.github.octoclonius.libreauto.systemui.calls

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal class CallCardState(
    scope: CoroutineScope,
    private val repository: CallRepository,
    uiStates: StateFlow<List<CallUiState>>,
    incoming: StateFlow<CallUiState?>,
) {

    val card: StateFlow<CallUiState?> =
        combine(uiStates, incoming) { states, popUp ->
                listedCall(states.calls, popUp?.call)?.let(states::of)
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    fun answer(id: Int) {
        repository.answer(id)
    }

    fun reject(id: Int) {
        repository.reject(id)
    }

    fun disconnect(id: Int) {
        repository.disconnect(id)
    }
}
