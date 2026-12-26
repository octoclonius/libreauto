package io.github.octoclonius.libreauto.systemui.calls

internal data class InCallUiState(
    val call: CallUiState,
    val heldCaller: Caller?,
    val buttons: CallScreenButtons,
    val keypad: CallScreenKeypad?,
    val audioOutputs: CallScreenAudioOutputs?,
)

internal data class RingingUiState(val call: CallUiState, val canAnswerAndRelease: Boolean)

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
