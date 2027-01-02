package io.github.octoclonius.libreauto.protocol.control

private val FIRST_VERSION_WITH_UI_ELEMENTS = ProtocolVersion(4, 3)

private val UI_ELEMENTS_BY_FLAG =
    mapOf(
        SessionConfiguration.UI_CONFIG_HIDE_CLOCK to UiElement.CLOCK,
        SessionConfiguration.UI_CONFIG_HIDE_PHONE_SIGNAL to UiElement.PHONE_SIGNAL,
        SessionConfiguration.UI_CONFIG_HIDE_BATTERY_LEVEL to UiElement.BATTERY_LEVEL,
    )

object UiElement {
    const val CLOCK = 1
    const val BATTERY_LEVEL = 2
    const val PHONE_SIGNAL = 3
    const val NATIVE_UI_AFFORDANCE = 4
    const val NAVIGATION_TURN_DATA_AVAILABLE = 5
}

fun uiElements(config: UiConfig, sessionConfiguration: Int, car: ProtocolVersion): Set<Int> =
    if (car >= FIRST_VERSION_WITH_UI_ELEMENTS) {
        config.ui_elements.toSet()
    } else {
        UI_ELEMENTS_BY_FLAG.filterKeys { sessionConfiguration and it != 0 }.values.toSet()
    }
