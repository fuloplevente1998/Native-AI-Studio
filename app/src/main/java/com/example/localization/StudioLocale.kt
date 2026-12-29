package com.example.localization

import com.repforge.app.localization.I18nOverlay
import com.example.model.AppLanguage
import java.util.Locale

internal object StudioLocale {
    fun forLanguage(language: AppLanguage): Locale = when (language) {
        AppLanguage.HU -> Locale.forLanguageTag("hu-HU")
        AppLanguage.EN -> Locale.forLanguageTag(I18nOverlay.code ?: "en-GB") // FIXES 205: overlay dates/months
        AppLanguage.DE -> Locale.GERMANY
        AppLanguage.RO -> Locale.forLanguageTag("ro-RO")
    }
    // Display only. Storage keys and editable date fields have their own formats.
    private val hungarianDate = java.time.format.DateTimeFormatter.ofPattern("uuuu. MM. dd.", Locale.ROOT)

    fun displayDate(language: String): java.time.format.DateTimeFormatter {
        val locale = when (language.lowercase(Locale.ROOT)) {
            "hu", "hu-hu" -> return hungarianDate
            "en" -> forLanguage(AppLanguage.EN)
            else -> Locale.forLanguageTag(language)
        }
        return java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
            .withLocale(locale)
    }

    fun displayDateTime(language: String): java.time.format.DateTimeFormatter {
        val date = displayDate(language)
        return java.time.format.DateTimeFormatterBuilder().append(date).appendPattern(" HH:mm").toFormatter(date.locale)
    }

    fun durationMinutes(minutes: Int, language: AppLanguage): String = when (language) {
        AppLanguage.HU -> "${minutes / 60} ó ${minutes % 60} p"
        AppLanguage.EN -> I18nOverlay.en("${minutes / 60} h ${minutes % 60} min")
        AppLanguage.DE -> "${minutes / 60} Std. ${minutes % 60} Min."
        AppLanguage.RO -> "${minutes / 60} h ${minutes % 60} min"
    }
}
