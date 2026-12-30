package com.example

import com.example.model.AppLanguage
import com.example.model.BodyWeightInput
import com.example.model.ExerciseSetItem
import com.example.model.StudioWorkoutJournalDisplay
import com.example.model.savedPaceLabel
import com.example.model.savedRecordLabel
import com.example.model.label
import com.repforge.app.StudioWorkoutBridge
import com.repforge.shared.DistanceUnit
import com.repforge.shared.MeasurementUnits
import com.repforge.shared.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasurementUnitsRegressionTest {
    @Test fun alternateInputsStoreMetricValuesAndKeepTheExistingValidation() {
        assertEquals(90.718474f, BodyWeightInput.parse("200", WeightUnit.LB).kg!!, 0.00001f)
        assertNull(BodyWeightInput.parse("20", WeightUnit.LB).kg)
        assertNull(BodyWeightInput.parse("200 lbs", WeightUnit.LB).kg)
        assertEquals(2414.0, StudioWorkoutBridge.validateManualDistanceKm("1,5", DistanceUnit.MI)!!, 0.001)
        assertEquals(1500.0, StudioWorkoutBridge.validateManualDistanceKm("1,5")!!, 0.001)
        assertNull(StudioWorkoutBridge.validateManualDistanceKm("2000", DistanceUnit.MI))
    }

    @Test fun choosingPoundsStillUsesTheAppLanguageForDecimalSeparators() {
        assertEquals("135.03 lb", WeightUnit.LB.label(61.25, AppLanguage.EN))
        for (language in listOf(AppLanguage.HU, AppLanguage.DE, AppLanguage.RO)) {
            assertEquals("135,03 lb", WeightUnit.LB.label(61.25, language))
        }
    }

    @Test fun oneSavedSetCanBeShownInEitherUnitWithoutChangingItsWeight() {
        val set = ExerciseSetItem(setNumber = 1, weightKg = 61.25f, reps = 8, rir = 2, completed = true)
        val metric = StudioWorkoutJournalDisplay.setLabel(set, "reps", "reps", false, AppLanguage.EN)
        val pounds = StudioWorkoutJournalDisplay.setLabel(set, "reps", "reps", false, AppLanguage.EN,
            MeasurementUnits(weight = WeightUnit.LB))
        assertEquals("61.25 kg × 8", metric)
        assertEquals("135.03 lb × 8", pounds)
        assertEquals(61.25f, set.weightKg, 0f)
        assertEquals("8:03 /mi", DistanceUnit.MI.savedPaceLabel("5:00 /km"))
    }

    @Test fun savedRecordsFollowTheChosenUnitsAndMetricTextStaysAsStored() {
        val saved = "95 kg → 100,5 kg (100,5 kg × 8)"
        assertEquals(saved, MeasurementUnits.METRIC.savedRecordLabel(saved, AppLanguage.HU))
        val imperial = MeasurementUnits(weight = WeightUnit.LB, distance = DistanceUnit.MI)
        // 100 lb was stored as 45.4 kg (rounded to 0.1 kg); 60 kg is not a half-pound load.
        assertEquals("100 lb (100 lb × 8)", imperial.savedRecordLabel("45.4 kg (45.4 kg × 8)", AppLanguage.EN))
        assertEquals("132,3 lb", imperial.savedRecordLabel("60 kg", AppLanguage.HU))
        assertEquals("— → 102.5 lb e1RM", imperial.savedRecordLabel("— → 46.5 kg e1RM", AppLanguage.EN))
        assertEquals("3.11 mi", imperial.savedRecordLabel("5.0 km", AppLanguage.EN))
        assertEquals("5.0 km", MeasurementUnits(weight = WeightUnit.LB).savedRecordLabel("5.0 km", AppLanguage.EN))
        assertEquals("10 → 12", imperial.savedRecordLabel("10 → 12", AppLanguage.EN))
    }
}
