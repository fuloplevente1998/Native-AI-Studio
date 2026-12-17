package com.repforge.app.ui.text

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/**
 * Explicit DataStore language without replacing Activity contexts needed by Health/SAF.
 * FIXES 205: English with an active overlay language reads that language's generated values-<code>.
 */
internal fun nativeResources(context: Context, language: String): Resources {
    val configuration = Configuration(context.resources.configuration)
    val base = language.takeIf { it in listOf("hu", "en", "de", "ro") } ?: "hu"
    configuration.setLocale(Locale.forLanguageTag(com.repforge.app.localization.I18nOverlay.resourceLanguage(base)))
    return context.createConfigurationContext(configuration).resources
}

/** Stored translations only; a missing translation keeps the user's original Hungarian/name field. */
internal fun nativeLocalizedName(language: String, hu: String, en: String, de: String, ro: String): String =
    when (language) { "en" -> com.repforge.app.localization.I18nOverlay.en(en); "de" -> de; "ro" -> ro; else -> hu }.ifBlank { hu }
