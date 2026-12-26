package io.github.octoclonius.libreauto.systemui.rail

import android.telephony.CellSignalStrength
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.designsystem.component.AppIcon
import io.github.octoclonius.libreauto.car.designsystem.component.BatteryBadge
import io.github.octoclonius.libreauto.car.designsystem.component.BatteryIndicator
import io.github.octoclonius.libreauto.car.designsystem.component.CloseIcon
import io.github.octoclonius.libreauto.car.designsystem.component.GlyphText
import io.github.octoclonius.libreauto.car.designsystem.component.SquircleButton
import io.github.octoclonius.libreauto.car.designsystem.component.dismissOnTouchDown
import io.github.octoclonius.libreauto.car.designsystem.layout.fittingCount
import io.github.octoclonius.libreauto.car.designsystem.layout.spacedLength
import io.github.octoclonius.libreauto.car.designsystem.theme.CarShapes
import io.github.octoclonius.libreauto.car.designsystem.theme.CarSpacing
import io.github.octoclonius.libreauto.systemui.R
import io.github.octoclonius.libreauto.systemui.RAIL_THICKNESS_DP
import io.github.octoclonius.libreauto.systemui.RailSide
import io.github.octoclonius.libreauto.systemui.SystemUiLayout

internal val RAIL_ICON_SIZE = 48.dp
private val RAIL_THICKNESS = RAIL_THICKNESS_DP.dp
private val RAIL_PADDING = CarSpacing.medium
private val SIDE_SLOT = DpSize(RAIL_THICKNESS, RAIL_ICON_SIZE)
private val BOTTOM_SLOT = DpSize(RAIL_ICON_SIZE, RAIL_THICKNESS)
private val SIDE_SLOT_GAP = CarSpacing.large
private val BOTTOM_SLOT_GAP = CarSpacing.extraLarge
private val CLOSE_ICON_SIZE = 28.dp
private const val PRESSED_SCALE = 1.1f
private val STATUS_SPACING = CarSpacing.extraSmall
private val STATUS_ROW_SPACING = CarSpacing.small
private val STATUS_ICON_SIZE = 24.dp
private val BUTTON_ICON_SIZE = 40.dp
private val BATTERY_HEIGHT = 16.dp
private val CLOCK_HEIGHT = 16.dp
private val ICON_PADDING = 2.dp
private val CALL_PILL_OUTSET = DpSize(CarSpacing.small, 2.dp)
private val FEEDBACK_INSET = CarSpacing.extraSmall
private val SIGNAL_LEVELS =
    CellSignalStrength.SIGNAL_STRENGTH_NONE_OR_UNKNOWN..CellSignalStrength.SIGNAL_STRENGTH_GREAT

private val WIFI_ICONS =
    listOf(
        R.drawable.ic_wifi_0,
        R.drawable.ic_wifi_1,
        R.drawable.ic_wifi_2,
        R.drawable.ic_wifi_3,
        R.drawable.ic_wifi_4,
    )

private val CELLULAR_ICONS =
    listOf(
        R.drawable.ic_cellular_0,
        R.drawable.ic_cellular_1,
        R.drawable.ic_cellular_2,
        R.drawable.ic_cellular_3,
        R.drawable.ic_cellular_4,
    )

@Composable
internal fun Rail(
    state: RailState,
    layout: SystemUiLayout,
    carStatusBar: CarStatusBar,
    actions: RailActions,
    modifier: Modifier = Modifier,
) {
    val uiState by state.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clock by remember(context) { phoneClock(context) }.collectAsStateWithLifecycle(null)
    val battery by remember(context) { phoneBattery(context) }.collectAsStateWithLifecycle(null)
    val connectivity by
        remember(context) { phoneConnectivity(context) }
            .collectAsStateWithLifecycle(Connectivity(wifiLevel = null, cellular = null))
    val status =
        RailStatus(
            clock = clock,
            wifiLevel = connectivity.wifiLevel,
            cellular = connectivity.cellular.takeUnless { carStatusBar.isPhoneSignalShown },
            battery = battery.takeUnless { carStatusBar.isBatteryShown },
            isCallUnderWay = uiState.isCallUnderWay,
        )
    var railCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var closeBounds by remember { mutableStateOf<Rect?>(null) }
    val isClosing by rememberUpdatedState(uiState.closingTaskId != null)
    val slots: @Composable (Int, DpSize) -> Unit = { count, size ->
        uiState.apps.take(count).forEach { app ->
            AppSlot(
                app,
                isClosing = app.task.taskId == uiState.closingTaskId,
                size = size,
                onClick = { actions.onAppClick(app.task) },
                onLongClick = { actions.onAppLongClick(app.task) },
                onClose = { actions.onAppClose(app.task) },
                onClosePlaced = { closeBounds = it },
            )
        }
    }
    val button: @Composable (Modifier) -> Unit = {
        RailButton(uiState.isAppInFront, actions::onAppsButton, it)
    }
    Surface(
        modifier
            .onPlaced { railCoordinates = it }
            .dismissOnTouchDown(state::cancelClosing) { position ->
                val isOnClose =
                    railCoordinates?.let { closeBounds?.contains(it.localToRoot(position)) } == true
                isClosing && !isOnClose
            }
    ) {
        if (layout.railSide == RailSide.Bottom) {
            BottomRail(
                status,
                layout.isDriverOnRight,
                uiState.apps.size,
                actions::onStatusClick,
                state::onShownCount,
                slots,
                button,
            )
        } else {
            SideRail(
                status,
                uiState.apps.size,
                actions::onStatusClick,
                state::onShownCount,
                slots,
                button,
            )
        }
    }
}

private data class RailStatus(
    val clock: String?,
    val wifiLevel: Int?,
    val cellular: Cellular?,
    val battery: BatteryState?,
    val isCallUnderWay: Boolean,
)

@Composable
private fun SideRail(
    status: RailStatus,
    appCount: Int,
    onStatusClick: () -> Unit,
    onShownCount: (Int) -> Unit,
    slots: @Composable (Int, DpSize) -> Unit,
    button: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        var statusHeight by remember { mutableStateOf(0.dp) }
        val capacity =
            fittingCount(
                    maxHeight - statusHeight - RAIL_THICKNESS,
                    SIDE_SLOT.height,
                    SIDE_SLOT_GAP,
                )
                .coerceIn(0, MAX_RAIL_APPS)
        LaunchedEffect(capacity) { onShownCount(capacity) }
        val count = minOf(capacity, appCount)
        val slotsHeight = spacedLength(count, SIDE_SLOT.height, SIDE_SLOT_GAP)
        val top =
            centered(maxHeight, slotsHeight, statusHeight, maxHeight - RAIL_THICKNESS - slotsHeight)
        StatusButton(
            status.isCallUnderWay,
            onStatusClick,
            Modifier.align(Alignment.TopCenter).fillMaxWidth().onSizeChanged {
                statusHeight = with(density) { it.height.toDp() }
            },
        ) {
            Column(
                Modifier.padding(vertical = RAIL_PADDING),
                verticalArrangement = Arrangement.spacedBy(STATUS_ROW_SPACING),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                status.clock?.let { Clock(it, status.isCallUnderWay) }
                Row(horizontalArrangement = Arrangement.spacedBy(STATUS_SPACING)) {
                    status.wifiLevel?.let { Wifi(it) }
                    status.cellular?.let { CellularIcon(it) }
                }
                status.battery?.let { Battery(it, isBodyCentered = true) }
            }
        }
        Column(
            Modifier.align(Alignment.TopCenter).offset(y = top),
            verticalArrangement = Arrangement.spacedBy(SIDE_SLOT_GAP),
        ) {
            slots(count, SIDE_SLOT)
        }
        button(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun BottomRail(
    status: RailStatus,
    isDriverOnRight: Boolean,
    appCount: Int,
    onStatusClick: () -> Unit,
    onShownCount: (Int) -> Unit,
    slots: @Composable (Int, DpSize) -> Unit,
    button: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        var statusWidth by remember { mutableStateOf(0.dp) }
        val capacity =
            fittingCount(
                    maxWidth - statusWidth - RAIL_THICKNESS,
                    BOTTOM_SLOT.width,
                    BOTTOM_SLOT_GAP,
                )
                .coerceIn(0, MAX_RAIL_APPS)
        LaunchedEffect(capacity) { onShownCount(capacity) }
        val count = minOf(capacity, appCount)
        val slotsWidth = spacedLength(count, BOTTOM_SLOT.width, BOTTOM_SLOT_GAP)
        val leftEdge = if (isDriverOnRight) statusWidth else RAIL_THICKNESS
        val rightEdge = maxWidth - if (isDriverOnRight) RAIL_THICKNESS else statusWidth
        val left = centered(maxWidth, slotsWidth, leftEdge, rightEdge - slotsWidth)
        StatusButton(
            status.isCallUnderWay,
            onStatusClick,
            Modifier.align(
                    if (isDriverOnRight) AbsoluteAlignment.CenterLeft
                    else AbsoluteAlignment.CenterRight
                )
                .fillMaxHeight()
                .onSizeChanged { statusWidth = with(density) { it.width.toDp() } },
        ) {
            BottomStatus(status, Modifier.padding(horizontal = RAIL_PADDING))
        }
        Row(
            Modifier.align(AbsoluteAlignment.CenterLeft).absoluteOffset(x = left),
            horizontalArrangement = Arrangement.spacedBy(BOTTOM_SLOT_GAP),
        ) {
            slots(count, BOTTOM_SLOT)
        }
        button(
            Modifier.align(
                if (isDriverOnRight) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft
            )
        )
    }
}

@Composable
private fun StatusButton(
    isCallUnderWay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val description = stringResource(R.string.quick_settings)
    val callState = stringResource(R.string.call_in_progress)
    SquircleButton(
        onClick,
        FEEDBACK_INSET,
        CarShapes.largeIncreased,
        modifier.semantics {
            contentDescription = description
            if (isCallUnderWay) stateDescription = callState
        },
    ) {
        content()
    }
}

private fun centered(length: Dp, content: Dp, min: Dp, max: Dp): Dp =
    ((length - content) / 2).coerceAtMost(max).coerceAtLeast(min)

@Composable
private fun BottomStatus(status: RailStatus, modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(STATUS_ROW_SPACING),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(STATUS_SPACING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            status.wifiLevel?.let { Wifi(it) }
            status.cellular?.let { CellularIcon(it) }
            status.battery?.let { Battery(it) }
        }
        status.clock?.let { Clock(it, status.isCallUnderWay) }
    }
}

@Composable
private fun AppSlot(
    app: RailApp,
    isClosing: Boolean,
    size: DpSize,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClose: () -> Unit,
    onClosePlaced: (Rect) -> Unit,
) {
    val description = if (isClosing) stringResource(R.string.close_app, app.label) else app.label
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    Box(
        Modifier.size(size)
            .then(
                if (isClosing) Modifier.onGloballyPositioned { onClosePlaced(it.boundsInRoot()) }
                else Modifier
            )
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                onLongClick = onLongClick,
                onClick = if (isClosing) onClose else onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(RAIL_ICON_SIZE).scale(if (isPressed) PRESSED_SCALE else 1f),
            contentAlignment = Alignment.Center,
        ) {
            if (isClosing) {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseIcon(MaterialTheme.colorScheme.onError, Modifier.size(CLOSE_ICON_SIZE))
                }
            } else {
                AppIcon(app.icon, RAIL_ICON_SIZE)
            }
        }
    }
}

@Composable
private fun RailButton(isAppInFront: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SquircleButton(
        onClick,
        FEEDBACK_INSET,
        CarShapes.largeIncreased,
        modifier.size(RAIL_THICKNESS),
    ) {
        Icon(
            painterResource(if (isAppInFront) R.drawable.ic_home else R.drawable.ic_apps),
            contentDescription =
                stringResource(if (isAppInFront) R.string.home else R.string.all_apps),
            modifier = Modifier.size(BUTTON_ICON_SIZE),
        )
    }
}

@Composable
private fun Clock(time: String, isCallUnderWay: Boolean) {
    if (isCallUnderWay) {
        GlyphText(
            time,
            CLOCK_HEIGHT,
            Modifier.callPill(MaterialTheme.colorScheme.primary).padding(vertical = ICON_PADDING),
            MaterialTheme.colorScheme.onPrimary,
        )
    } else {
        GlyphText(time, CLOCK_HEIGHT, Modifier.padding(vertical = ICON_PADDING))
    }
}

private fun Modifier.callPill(color: Color): Modifier = drawBehind {
    val outset = Offset(CALL_PILL_OUTSET.width.toPx(), CALL_PILL_OUTSET.height.toPx())
    val pill = Size(size.width + outset.x * 2, size.height + outset.y * 2)
    translate(-outset.x, -outset.y) {
        drawOutline(CarShapes.full.createOutline(pill, layoutDirection, this), color)
    }
}

@Composable
private fun Wifi(level: Int) {
    StatusIcon(WIFI_ICONS[level.coerceIn(SIGNAL_LEVELS)])
}

@Composable
private fun CellularIcon(cellular: Cellular) {
    StatusIcon(
        when (cellular) {
            Cellular.AirplaneMode -> R.drawable.ic_airplane_mode
            Cellular.NoService -> R.drawable.ic_cellular_no_service
            is Cellular.Signal -> CELLULAR_ICONS[cellular.level.coerceIn(SIGNAL_LEVELS)]
        }
    )
}

@Composable
private fun Battery(battery: BatteryState, isBodyCentered: Boolean = false) {
    Box(Modifier.height(STATUS_ICON_SIZE), contentAlignment = Alignment.Center) {
        BatteryIndicator(
            percent = battery.percent,
            badge =
                when {
                    battery.isPowerSaveMode -> BatteryBadge.PowerSave
                    battery.isChargingPaused -> BatteryBadge.ChargingPaused
                    battery.isPluggedIn -> BatteryBadge.Charging
                    else -> null
                },
            height = BATTERY_HEIGHT,
            isBodyCentered = isBodyCentered,
        )
    }
}

@Composable
private fun StatusIcon(@DrawableRes icon: Int) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(STATUS_ICON_SIZE),
    )
}
