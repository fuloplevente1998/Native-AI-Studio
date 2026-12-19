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
        else -> {
            val withHoursHu = "$hours óra $mins perc"
            if (hours > 0) withHoursHu else "$mins perc"
        }
    }
}

private val rawPackageIdentifier = Regex("^[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+$")

/**
 * Prefer the app label provided by Health Connect/Samsung Health over its package ID.
 * Raw identifiers continue to be used only for querying/filtering, never as the UI label.
 */
internal fun friendlyHealthSourceName(source: String, suppliedName: String, channelFallback: String): String {
    val label = suppliedName.trim()
    if (label.isNotEmpty() && !label.equals(source, ignoreCase = true) && !rawPackageIdentifier.matches(label)) {
        return label
    }
    val lower = source.lowercase(Locale.ROOT)
    return when {
        lower.contains("shealth") || lower.contains("samsung") -> "Samsung Health"
        lower.contains("google.android.apps.fitness") -> "Google Fit"
        lower.contains("healthconnect") || lower.contains("healthdata") -> "Health Connect"
        source.isNotBlank() && !rawPackageIdentifier.matches(source) -> source
        else -> channelFallback
    }
}

internal fun healthRecordNumber(value: Double?, language: String): String = value?.let {
    NumberFormat.getNumberInstance(Locale.forLanguageTag(language)).apply { maximumFractionDigits = 2 }.format(it)
} ?: "—"
