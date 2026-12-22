package io.github.octoclonius.libreauto.telecom

import android.app.NotificationManager
import android.content.Context
import android.telecom.Call
import android.util.Log

private const val HIDDEN_VISUAL_EFFECTS =
    NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
        NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT

private val ACTIVE_OR_HELD_STATES = setOf(Call.STATE_ACTIVE, Call.STATE_HOLDING)

class DoNotDisturbCalls(context: Context, private val tag: String) {

    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val verdicts = DoNotDisturbVerdicts<Call>()

    fun onCallAdded(call: Call) {
        verdicts.onCallAdded(call.details.state)
    }

    fun retainAll(calls: Collection<Call>) {
        verdicts.retainAll(calls)
    }

    fun isHidden(call: Call, calls: Collection<Call>, callName: String): Boolean =
        verdicts.isHidden(call, call.details.state) {
            val extras = call.details.extras
            val isMarked = extras?.containsKey(Call.EXTRA_IS_SUPPRESSED_BY_DO_NOT_DISTURB) == true
            val isDoNotDisturbOn =
                notifications.currentInterruptionFilter !=
                    NotificationManager.INTERRUPTION_FILTER_ALL
            if (isDoNotDisturbOn && !isMarked) {
                Log.i(tag, "Telecom gave $callName no Do Not Disturb mark (no contacts access)")
            }
            isSilencedByDoNotDisturb(
                    extras?.getBoolean(Call.EXTRA_IS_SUPPRESSED_BY_DO_NOT_DISTURB) == true,
                    notifications.consolidatedNotificationPolicy.suppressedVisualEffects,
                    call.details.hasProperty(Call.Details.PROPERTY_SELF_MANAGED),
                    calls.filter { it !== call }.map { it.details.state },
                )
                .also { isSilenced ->
                    if (isSilenced) Log.i(tag, "Do Not Disturb silences $callName; hidden")
                }
        }
}

internal class DoNotDisturbVerdicts<K : Any> {

    private val verdicts = HashMap<K, Boolean>()

    fun isHidden(call: K, state: Int, isSilenced: () -> Boolean): Boolean =
        when (state) {
            Call.STATE_RINGING -> verdicts.getOrPut(call, isSilenced)
            Call.STATE_DISCONNECTING,
            Call.STATE_DISCONNECTED -> verdicts[call] ?: false
            else -> {
                verdicts -= call
                false
            }
        }

    fun onCallAdded(state: Int) {
        if (state in ACTIVE_OR_HELD_STATES) verdicts.clear()
    }

    fun retainAll(calls: Collection<K>) {
        verdicts.keys.retainAll(calls.toSet())
    }
}

internal fun isSilencedByDoNotDisturb(
    isSuppressedByDoNotDisturb: Boolean,
    suppressedVisualEffects: Int,
    isSelfManaged: Boolean,
    otherCallStates: Collection<Int>,
): Boolean =
    isSuppressedByDoNotDisturb &&
        suppressedVisualEffects and HIDDEN_VISUAL_EFFECTS == HIDDEN_VISUAL_EFFECTS &&
        !isSelfManaged &&
        otherCallStates.none { it in ACTIVE_OR_HELD_STATES }
