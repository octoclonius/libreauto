package io.github.octoclonius.libreauto.systemui.calls

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class CallScreenState(
    scope: CoroutineScope,
    private val repository: CallRepository,
    uiStates: StateFlow<List<CallUiState>>,
    incoming: StateFlow<CallUiState?>,
) {

    private val stack = MutableStateFlow<List<CallScreenEntry>>(emptyList())
    private val keypad = MutableStateFlow(Keypad())
    private val isAudioOutputsShown = MutableStateFlow(false)
    private var toneCallId: Int? = null

    val shown: StateFlow<CallScreenEntry?> =
        combine(stack, repository.calls, ::reconciledCallScreen)
            .map { it.lastOrNull() }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val inCallScreen: StateFlow<InCallUiState?> =
        combine(uiStates, keypad, isAudioOutputsShown, repository.audio, ::inCallUiState)
            .filterNotNull()
            .stateIn(scope, SharingStarted.Eagerly, null)

    val ringingScreen: StateFlow<RingingUiState?> =
        combine(uiStates, shown, incoming, ::ringingUiState)
            .filterNotNull()
            .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch {
            var previous = emptyList<PhoneCall>()
            repository.calls.collect { calls ->
                stack.update { reconciledCallScreen(it, calls) }
                keypad.update { reconciledKeypad(it, previous, calls) }
                isAudioOutputsShown.update { reconciledAudioOutputsShown(it, previous, calls) }
                previous = calls
            }
        }
    }

    fun open(entry: CallScreenEntry) {
        stack.update { pushedCallScreen(it, entry, repository.calls.value) }
    }

    fun back(): Boolean {
        val entries = stack.value
        if (entries.isEmpty()) return false
        if (entries.last() == CallScreenEntry.InCall) {
            val screen = inCallScreen.value
            if (screen?.audioOutputs != null) {
                isAudioOutputsShown.value = false
                return true
            }
            if (screen?.keypad != null) {
                keypad.update { it.copy(isShown = false) }
                return true
            }
        }
        stack.value = entries.dropLast(1)
        return true
    }

    fun close(): Boolean = stack.getAndUpdate { emptyList() }.isNotEmpty()

    fun perform(action: CallAction) {
        when (action) {
            is CallAction.SetMuted -> repository.setMuted(action.isMuted)
            is CallAction.SetKeypadShown -> keypad.update { it.copy(isShown = action.isShown) }
            is CallAction.PlayDtmfTone -> {
                keypad.update { it.copy(digits = it.digits + action.digit) }
                toneCallId = action.id
                repository.playDtmfTone(action.id, action.digit)
            }
            CallAction.StopDtmfTone -> {
                toneCallId?.let(repository::stopDtmfTone)
                toneCallId = null
            }
            is CallAction.SetAudioOutputsShown -> isAudioOutputsShown.value = action.isShown
            is CallAction.SelectAudioOutput -> {
                isAudioOutputsShown.value = false
                repository.requestAudioOutput(action.output)
            }
            is CallAction.Hold -> repository.hold(action.id)
            is CallAction.Unhold -> repository.unhold(action.id)
            is CallAction.Merge -> repository.merge(action.id)
            is CallAction.SwapConference -> repository.swapConference(action.id)
            is CallAction.Disconnect -> repository.disconnect(action.id)
            is CallAction.Answer -> repository.answer(action.id)
            is CallAction.AnswerAndRelease -> repository.answerAndRelease(action.id)
            is CallAction.Reject -> repository.reject(action.id)
        }
    }
}
