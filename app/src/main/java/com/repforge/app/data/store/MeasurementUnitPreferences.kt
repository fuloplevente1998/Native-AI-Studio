package com.repforge.app.data.store

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.repforge.app.NativeDataReplacement
import com.repforge.shared.MeasurementUnits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

internal object MeasurementUnitPreferences {
    private val key = stringPreferencesKey("measurement_units")
    const val EXPORT_KEY = "measurementUnits"

    suspend fun exported(context: Context): String = observe(context).first().encode()

    /** A backup made before units existed keeps the choice already set on this device. */
    fun importPortable(prefs: MutablePreferences, settings: JSONObject) {
        (settings.opt(EXPORT_KEY) as? String)?.let { prefs[key] = MeasurementUnits.decode(it).encode() }
    }

    fun observe(context: Context): Flow<MeasurementUnits> = context.trainPilotDataStore.data
        .map { MeasurementUnits.decode(it[key]) }.distinctUntilChanged()

    suspend fun save(context: Context, units: MeasurementUnits) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[key] = units.encode() }
        }
    }
}
