package com.repforge.shared

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementUnitsTest {
    @Test fun oldAndUnknownPreferencesUseMetricDefaults() {
        assertEquals(MeasurementUnits.METRIC, MeasurementUnits.decode(null))
        assertEquals(MeasurementUnits.METRIC, MeasurementUnits.decode("unknown,unknown,unknown"))
        val mixed = MeasurementUnits(WeightUnit.LB, HeightUnit.CM, DistanceUnit.MI)
        assertEquals(mixed, MeasurementUnits.decode(mixed.encode()))
    }

    @Test fun poundsUseTheExactConversionAndRoundTripWithoutChangingSavedKilograms() {
        val kg = 61.25
        val pounds = WeightUnit.LB.fromKilograms(kg)
        assertEquals(45.359237, WeightUnit.LB.toKilograms(100.0), 1e-10)
        assertEquals(kg, WeightUnit.LB.toKilograms(pounds), 1e-10)
    }

    @Test fun feetAndInchesCarryAcrossTheFootBoundary() {
        assertEquals("5 ft 11 in", HeightUnit.FEET_INCHES.label(180))
        assertEquals("6 ft 0 in", HeightUnit.FEET_INCHES.label(183))
        assertEquals(183, HeightUnit.centimetersForInches(72))
    }

    @Test fun mileDistanceSpeedAndPaceUseTheSameFactor() {
        assertEquals(1609.344, DistanceUnit.MI.toMeters(1.0), 1e-10)
        assertEquals(1.0, DistanceUnit.MI.fromMeters(1609.344), 1e-10)
        assertEquals(6.0, DistanceUnit.MI.speed(1609.344 / 600.0), 1e-10)
        assertEquals(600.0, DistanceUnit.MI.paceSeconds(600.0, 1609.344)!!, 1e-10)
    }
}
