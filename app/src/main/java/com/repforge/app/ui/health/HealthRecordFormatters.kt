package com.repforge.app.ui.health

import com.repforge.app.localization.I18nOverlay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal fun formatSleepDurationHero(minutesValue: Double, langCode: String): String {
    val totalMinutes = minutesValue.roundToInt().coerceAtLeast(0)
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when (langCode) {
        "en" -> if (hours > 0) I18nOverlay.en("$hours hr $mins min") else I18nOverlay.en("$mins min")
        "de" -> if (hours > 0) "$hours Std. $mins Min." else "$mins Min."
        "ro" -> if (hours > 0) "$hours ore $mins min" else "$mins min"
        else -> if (hours > 0) "$hours óra $mins perc" else "$mins perc"
    }
}

internal fun healthRecordNumber(value: Double?, language: String): String = value?.let {
    NumberFormat.getNumberInstance(Locale.forLanguageTag(language)).apply { maximumFractionDigits = 2 }.format(it)
} ?: "—"
