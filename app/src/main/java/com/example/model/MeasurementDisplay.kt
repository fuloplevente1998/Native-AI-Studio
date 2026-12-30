package com.example.model

import com.example.localization.StudioLocale
import com.repforge.shared.DistanceUnit
import com.repforge.shared.MeasurementUnits
import com.repforge.shared.WeightUnit
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

internal fun measurementNumber(value: Double, locale: Locale, decimals: Int = 2, minimumDecimals: Int = 0): String =
    NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        maximumFractionDigits = decimals
        minimumFractionDigits = minimumDecimals
    }.format(value)

internal fun WeightUnit.label(kg: Number, language: AppLanguage, minimumDecimals: Int = 0): String =
    "${measurementNumber(fromKilograms(kg.toDouble()), StudioLocale.forLanguage(language), minimumDecimals = minimumDecimals)} $symbol"

internal fun DistanceUnit.label(meters: Number, language: AppLanguage): String =
    "${measurementNumber(fromMeters(meters.toDouble()), StudioLocale.forLanguage(language), minimumDecimals = 2)} $symbol"

/**
 * Saved record texts ("45,4 kg (45,4 kg × 8)", "5.2 km") stay as stored; only the display changes.
 * They are rounded to 0.1 kg, so a result within that rounding of a half pound is shown as that half pound.
 */
internal fun MeasurementUnits.savedRecordLabel(saved: String, language: AppLanguage): String =
    if (weight == WeightUnit.KG && distance == DistanceUnit.KM) saved
    else SAVED_MEASUREMENT.replace(saved) { match ->
        val value = match.groupValues[1].replace(',', '.').toDouble()
        when {
            match.groupValues[2] == "kg" && weight != WeightUnit.KG -> {
                val exact = weight.fromKilograms(value)
                val half = (exact * 2).roundToLong() / 2.0
                val shown = if (kotlin.math.abs(exact - half) <= 0.12) half else exact
                "${measurementNumber(shown, StudioLocale.forLanguage(language), decimals = 1)} ${weight.symbol}"
            }
            match.groupValues[2] == "km" && distance != DistanceUnit.KM -> distance.label(value * 1000.0, language)
            else -> match.value
        }
    }

private val SAVED_MEASUREMENT = Regex("""(\d+(?:[.,]\d+)?) (kg|km)\b""")

internal fun DistanceUnit.paceLabel(seconds: Double, meters: Double): String =
    paceSeconds(seconds, meters)?.let { secondsPerUnit(it) } ?: "— /$symbol"

internal fun DistanceUnit.savedPaceLabel(metricLabel: String): String {
    if (this == DistanceUnit.KM) return metricLabel
    val pieces = metricLabel.substringBefore('/').trim().split(':')
    if (pieces.size != 2) return "— /$symbol"
    val minutes = pieces[0].toLongOrNull() ?: return "— /$symbol"
    val seconds = pieces[1].toIntOrNull() ?: return "— /$symbol"
    return secondsPerUnit((60.0 * minutes + seconds) * (metersPerUnit / 1000.0))
}

private fun DistanceUnit.secondsPerUnit(value: Double): String {
    val seconds = value.roundToLong()
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} /$symbol"
}
