package io.github.octoclonius.libreauto.car.component

import java.util.Objects

/** Information about a car, such as its make and model. */
public class CarInfo(
    /** The name of the car to display to the user, or `null` if it is unknown. */
    public val name: String?,
    /** The make of the car, or `null` if it is unknown. */
    public val make: String?,
    /** The model of the car, or `null` if it is unknown. */
    public val model: String?,
    /** The model year of the car, or `null` if it is unknown. */
    public val year: String?,
    /** Whether the driver's seat is on the right side of the car. */
    public val isDriverOnRight: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        other is CarInfo &&
            name == other.name &&
            make == other.make &&
            model == other.model &&
            year == other.year &&
            isDriverOnRight == other.isDriverOnRight

    override fun hashCode(): Int = Objects.hash(name, make, model, year, isDriverOnRight)

    override fun toString(): String =
        "CarInfo(name=$name, make=$make, model=$model, year=$year, " +
            "isDriverOnRight=$isDriverOnRight)"
}
