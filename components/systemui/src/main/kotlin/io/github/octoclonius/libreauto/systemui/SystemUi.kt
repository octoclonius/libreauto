package io.github.octoclonius.libreauto.systemui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility
import io.github.octoclonius.libreauto.car.designsystem.component.dismissOnTouchDown
import io.github.octoclonius.libreauto.systemui.calls.CallScreens
import io.github.octoclonius.libreauto.systemui.overlay.PopUps
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettings
import io.github.octoclonius.libreauto.systemui.rail.Rail

@Composable
internal fun SystemUi(ui: CarUi) {
    val layout by ui.layout.collectAsStateWithLifecycle()
    layout?.let { SystemUi(ui, it) }
}

@Composable
private fun SystemUi(ui: CarUi, layout: SystemUiLayout) {
    val isQuickSettingsOpen by ui.quickSettings.isOpen.collectAsStateWithLifecycle()
    val closingTaskId by ui.rail.closingTaskId.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.at(layout.apps)) { CallScreens(ui.callScreen) }
        if (isQuickSettingsOpen) {
            Box(Modifier.at(layout.apps).dismissOnTouchDown(ui.quickSettings::close))
        }
        RetainedVisibility(isQuickSettingsOpen, Modifier.at(layout.apps)) {
            QuickSettings(
                ui.quickSettings,
                ui.notifications,
                ui.callCard,
                layout,
                ui.navigation::onCallCardClick,
                ui.navigation::onPendingIntent,
            )
        }
        Box(Modifier.at(layout.apps)) {
            PopUps(ui.headsUp, ui.incomingCall, ui.navigation::onIncomingCallClick)
        }
        Rail(ui.rail, layout, ui.statusBar, ui.navigation, Modifier.at(layout.rail))
        if (isQuickSettingsOpen) {
            Box(Modifier.at(layout.rail).dismissOnTouchDown(ui.quickSettings::close))
        }
        if (closingTaskId != null) {
            Box(Modifier.at(layout.apps).dismissOnTouchDown(ui.rail::cancelClosing))
        }
    }
}

private fun Modifier.at(area: ScreenRect): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(area.width, area.height))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(area.left, area.top) }
}
