package io.github.octoclonius.libreauto.systemui.calls

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal class CallCardState(
    private val repository: CallRepository,
    private val popUpCall: StateFlow<PhoneCall?>,
    private val uiStateLoader: CallUiStateLoader,
) {

    private val _card = MutableStateFlow<CallUiState?>(null)
    val card: StateFlow<CallUiState?> = _card.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch {
            uiStateLoader
                .of(
                    combine(repository.calls, popUpCall, ::listedCall).distinctUntilChanged(),
                    CALLER_AVATAR_SIZE,
                )
                .collect { _card.value = it }
        }
    }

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
