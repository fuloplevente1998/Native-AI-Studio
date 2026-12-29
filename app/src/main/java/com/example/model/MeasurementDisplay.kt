package com.example.model

import com.example.localization.StudioLocale
import com.repforge.shared.DistanceUnit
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
