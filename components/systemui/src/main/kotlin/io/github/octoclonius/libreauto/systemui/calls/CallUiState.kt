package io.github.octoclonius.libreauto.systemui.calls

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap

internal data class CallUiState(
    val call: PhoneCall,
    val subtitle: CallSubtitle?,
    val appIcon: Drawable?,
    val photo: ImageBitmap?,
)

internal val List<CallUiState>.calls: List<PhoneCall>
    get() = map { it.call }

internal fun List<CallUiState>.of(call: PhoneCall): CallUiState = first { it.call.id == call.id }
