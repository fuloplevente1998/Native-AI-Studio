package com.repforge.shared

import kotlin.math.roundToInt

enum class WeightUnit(val symbol: String, private val kilogramsPerUnit: Double) {
    KG("kg", 1.0), LB("lb", 0.45359237);

    fun fromKilograms(kg: Double): Double = kg / kilogramsPerUnit
    fun toKilograms(value: Double): Double = value * kilogramsPerUnit
}

enum class HeightUnit(val symbol: String) {
    CM("cm"), FEET_INCHES("ft + in");

    fun label(centimeters: Int): String = when (this) {
        CM -> "$centimeters cm"
        FEET_INCHES -> {
            val inches = (centimeters / CM_PER_INCH).roundToInt()
            "${inches / 12} ft ${inches % 12} in"
        }
    }

    companion object {
        const val CM_PER_INCH = 2.54
        fun centimetersForInches(inches: Int): Int = (inches * CM_PER_INCH).roundToInt()
    }
}

enum class DistanceUnit(val symbol: String, val metersPerUnit: Double) {
    KM("km", 1000.0), MI("mi", 1609.344);

    fun fromMeters(meters: Double): Double = meters / metersPerUnit
    fun toMeters(value: Double): Double = value * metersPerUnit
    fun speed(metersPerSecond: Double): Double = fromMeters(metersPerSecond * 3600.0)
    fun paceSeconds(seconds: Double, meters: Double): Double? =
        if (meters > 0.0 && meters.isFinite() && seconds > 0 && seconds.isFinite()) seconds / fromMeters(meters) else null
}

/** Presentation preferences. The workout, backup and Wear command formats keep metric values. */
data class MeasurementUnits(
    val weight: WeightUnit = WeightUnit.KG,
    val height: HeightUnit = HeightUnit.CM,
    val distance: DistanceUnit = DistanceUnit.KM
) {
    fun encode(): String = listOf(weight.name, height.name, distance.name).joinToString(",")

    companion object {
        const val WATCH_HOME_KEY = "measurementUnits"
        val METRIC = MeasurementUnits()

        fun decode(raw: String?): MeasurementUnits {
            val parts = raw.orEmpty().split(',', limit = 3)
            return MeasurementUnits(
                WeightUnit.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: WeightUnit.KG,
                HeightUnit.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: HeightUnit.CM,
                DistanceUnit.entries.firstOrNull { it.name == parts.getOrNull(2) } ?: DistanceUnit.KM
            )
        }
    }
}
