package io.github.octoclonius.libreauto.systemui.calls

import io.github.octoclonius.libreauto.systemui.card.CARD_IMAGE_SIZE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

internal class CallCardState(
    scope: CoroutineScope,
    private val repository: CallRepository,
    popUpCall: StateFlow<PhoneCall?>,
    uiStateLoader: CallUiStateLoader,
) {

    val card: StateFlow<CallUiState?> =
        uiStateLoader
            .of(
                combine(repository.calls, popUpCall, ::listedCall).distinctUntilChanged(),
                CARD_IMAGE_SIZE,
            )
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
