package io.github.octoclonius.libreauto.systemui.calls

import androidx.compose.ui.graphics.ImageBitmap
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon

internal data class CallUiState(
    val call: PhoneCall,
    val subtitle: CallSubtitle?,
    val appIcon: CarIcon?,
    val photo: ImageBitmap?,
)

internal val List<CallUiState>.calls: List<PhoneCall>
    get() = map { it.call }

internal fun List<CallUiState>.of(call: PhoneCall): CallUiState = first { it.call.id == call.id }
