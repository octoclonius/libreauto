package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import io.github.octoclonius.libreauto.triggers.broadcastTriggers
import java.util.Date
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal fun phoneClock(context: Context): Flow<String> =
    broadcastTriggers(
            context,
            Intent.ACTION_TIME_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
        .map { clockText(DateFormat.getTimeFormat(context), Date()) }
