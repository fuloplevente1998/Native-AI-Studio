package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.data.store.MeasurementUnitPreferences
import com.repforge.shared.DistanceUnit
import com.repforge.shared.HeightUnit
import com.repforge.shared.MeasurementUnits
import com.repforge.shared.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MeasurementUnitPreferencesTest {
    @Test fun oneSavedPreferenceIsReadFromBothEntryPoints() = runBlocking(Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = MeasurementUnitPreferences.observe(context).first()
        try {
            val home = MeasurementUnitPreferences.observe(context)
            val settings = MeasurementUnitPreferences.observe(context)
            val mixed = MeasurementUnits(WeightUnit.LB, HeightUnit.FEET_INCHES, DistanceUnit.KM)
            MeasurementUnitPreferences.save(context, mixed)
            assertEquals(mixed, home.first())
            assertEquals(mixed, settings.first())
            val changed = mixed.copy(distance = DistanceUnit.MI)
            MeasurementUnitPreferences.save(context, changed)
            assertEquals(changed, MeasurementUnitPreferences.observe(context).first())
        } finally {
            MeasurementUnitPreferences.save(context, original)
        }
    }
}
