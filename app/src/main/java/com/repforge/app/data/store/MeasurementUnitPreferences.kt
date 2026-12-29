package com.repforge.app.data.store

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.repforge.app.NativeDataReplacement
import com.repforge.shared.MeasurementUnits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal object MeasurementUnitPreferences {
    private val key = stringPreferencesKey("measurement_units")

    fun observe(context: Context): Flow<MeasurementUnits> = context.trainPilotDataStore.data
        .map { MeasurementUnits.decode(it[key]) }.distinctUntilChanged()

    suspend fun save(context: Context, units: MeasurementUnits) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[key] = units.encode() }
        }
    }
}
