package io.github.octoclonius.libreauto.systemui.calls

internal data class InCallUiState(
    val call: CallUiState,
    val heldCaller: Caller?,
    val buttons: CallScreenButtons,
    val keypad: CallScreenKeypad?,
    val audioOutputs: CallScreenAudioOutputs?,
)

internal data class RingingUiState(val call: CallUiState, val canAnswerAndRelease: Boolean)

internal data class CallScreenButtons(
    val mute: CallButton?,
    val keypad: CallButton,
    val sound: SoundButton,
    val holdOrMerge: CallButton?,
    val swap: CallButton?,
    val disconnect: CallAction,
)

internal data class CallButton(
    val action: CallAction,
    val isEnabled: Boolean,
    val isChecked: Boolean = false,
)

internal data class SoundButton(val button: CallButton, val icon: AudioOutputType)

internal sealed interface CallAction {
    data class SetMuted(val isMuted: Boolean) : CallAction

    data class SetKeypadShown(val isShown: Boolean) : CallAction

    data class PlayDtmfTone(val id: Int, val digit: Char) : CallAction

    data object StopDtmfTone : CallAction

    data class SetAudioOutputsShown(val isShown: Boolean) : CallAction

    data class SelectAudioOutput(val output: AudioOutput) : CallAction

    data class Hold(val id: Int) : CallAction

    data class Unhold(val id: Int) : CallAction

    data class Merge(val id: Int) : CallAction

    data class SwapConference(val id: Int) : CallAction

    data class Disconnect(val id: Int) : CallAction

    data class Answer(val id: Int) : CallAction

    data class AnswerAndRelease(val id: Int) : CallAction

    data class Reject(val id: Int) : CallAction
}

internal data class CallScreenKeypad(val digits: String, val toneCallId: Int?)

internal data class CallScreenAudioOutputs(
    val outputs: List<AudioOutput>,
    val selected: AudioOutput?,
)

internal fun inCallUiState(
    uiStates: List<CallUiState>,
    keypad: Keypad,
    isAudioOutputsShown: Boolean,
    audio: CallAudio,
): InCallUiState? {
    val screenCalls = callScreenCalls(uiStates.calls) ?: return null
    val shownKeypad = callScreenKeypad(screenCalls, uiStates.calls, keypad)
    return InCallUiState(
        uiStates.of(screenCalls.primary),
        screenCalls.secondary?.caller,
        callScreenButtons(screenCalls, audio, isKeypadShown = shownKeypad != null),
        shownKeypad,
        if (isAudioOutputsShown && screenCalls.primary.status.isLive) {
            CallScreenAudioOutputs(audioOutputsInOrder(audio.outputs), audio.output)
        } else {
            null
        },
    )
}

internal fun ringingUiState(
    uiStates: List<CallUiState>,
    top: CallScreenEntry?,
    incoming: CallUiState?,
): RingingUiState? {
    val ringing = shownRingingCall(top, incoming?.call, uiStates.calls) ?: return null
    return RingingUiState(uiStates.of(ringing), canAnswerAndRelease(uiStates.calls, ringing))
}
