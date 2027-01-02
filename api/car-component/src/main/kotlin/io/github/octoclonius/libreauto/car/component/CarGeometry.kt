package io.github.octoclonius.libreauto.car.component

import android.graphics.Insets
import java.util.Objects

/**
 * Metrics about the main display of a car, such as its size, density, and insets.
 *
 * This is provided to [CarSystemUiService.onGetProvidedInsets] and
 * [CarSystemUiSession.onLayoutChanged].
 */
public class CarGeometry(
    /** The width of the display in pixels. */
    public val width: Int,
    /** The height of the display in pixels. */
    public val height: Int,
    /** The density of the display in dots per inch. */
    public val densityDpi: Int,
    /** Whether the driver's seat is on the right side of the car. */
    public val isDriverOnRight: Boolean,
    /**
     * The insets in pixels that include areas where content may be covered by the car's own UI.
     * This includes the display cutout.
     */
    public val stableInsets: Insets,
    /**
     * The insets in pixels that include areas where content is currently covered by the car's own
     * UI. This includes the [stableInsets].
     */
    public val safeInsets: Insets,
    /** Whether the car displays a clock in its own UI. */
    public val hasClock: Boolean,
    /** Whether the car displays the battery level of the phone in its own UI. */
    public val hasBatteryLevel: Boolean,
    /** Whether the car displays the signal strength of the phone in its own UI. */
    public val hasPhoneSignal: Boolean,
    /** Whether the car is known to display a button to return to its own UI. */
    public val hasNativeUiAffordance: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        other is CarGeometry &&
            width == other.width &&
            height == other.height &&
            densityDpi == other.densityDpi &&
            isDriverOnRight == other.isDriverOnRight &&
            stableInsets == other.stableInsets &&
            safeInsets == other.safeInsets &&
            hasClock == other.hasClock &&
            hasBatteryLevel == other.hasBatteryLevel &&
            hasPhoneSignal == other.hasPhoneSignal &&
            hasNativeUiAffordance == other.hasNativeUiAffordance

    override fun hashCode(): Int =
        Objects.hash(
            width,
            height,
            densityDpi,
            isDriverOnRight,
            stableInsets,
            safeInsets,
            hasClock,
            hasBatteryLevel,
            hasPhoneSignal,
            hasNativeUiAffordance,
        )

    override fun toString(): String =
        "CarGeometry(width=$width, height=$height, densityDpi=$densityDpi, " +
            "isDriverOnRight=$isDriverOnRight, stableInsets=$stableInsets, " +
            "safeInsets=$safeInsets, hasClock=$hasClock, hasBatteryLevel=$hasBatteryLevel, " +
            "hasPhoneSignal=$hasPhoneSignal, hasNativeUiAffordance=$hasNativeUiAffordance)"
}
