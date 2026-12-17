package com.repforge.app.data.store

import android.content.res.Resources
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * FIXES 202 – "Telefon nyelve" (phone language) mode.
 *
 * The app ships four built-in languages (hu/en/de/ro); there is no runtime machine translation.
 * In auto mode the effective language follows the phone's system language; any phone language
 * outside the four falls back to English. A missing flag means manual mode, so existing users keep
 * their stored language (default Hungarian) after the upgrade. Only a fresh install starts in auto
 * mode. Choosing a language by hand always turns auto mode off.
 */
internal object AppLanguagePreference {
    val KEY_AUTO = booleanPreferencesKey("languageAuto202")
    const val EXPORT_KEY = "languageAuto202"
    val SUPPORTED = listOf("hu", "en", "de", "ro")

    private val system = MutableStateFlow(detect())

    /** The phone's current system language mapped onto the four built-in languages. */
    val systemLanguage: StateFlow<String> = system.asStateFlow()

    fun fromLocale(locale: Locale?): String = when (locale?.language?.lowercase(Locale.ROOT)) {
        "hu" -> "hu"
        "de" -> "de"
        "ro", "mo" -> "ro"
        else -> "en"
    }

    /** System (not app-overridden) locale; the app never replaces the process default locale. */
    fun detect(): String = runCatching {
        fromLocale(Resources.getSystem().configuration.locales.get(0))
    }.getOrDefault("en")

    /** Called when the activity resumes, so a phone language change is picked up without restart. */
    fun refreshSystem() { system.value = detect() }

    fun auto(prefs: Preferences): Boolean = prefs[KEY_AUTO] ?: false

    fun effective(prefs: Preferences, systemLanguage: String): String =
        if (auto(prefs)) systemLanguage.takeIf { it in SUPPORTED } ?: "en"
        else prefs[TrainPilotSettingsStore.KEY_LANGUAGE] ?: "hu"

    /**
     * One write path for the language pair. The manual language is kept while auto mode is on, so
     * turning auto off (which passes the language currently shown) never jumps to another language.
     */
    fun write(prefs: MutablePreferences, language: String, auto: Boolean) {
        require(language in SUPPORTED)
        prefs[TrainPilotSettingsStore.KEY_LANGUAGE] = language
        prefs[KEY_AUTO] = auto
    }

    /** Fresh install only: nothing chosen yet, so the phone language is used. */
    fun startFreshInstall(prefs: MutablePreferences) {
        if (prefs[TrainPilotSettingsStore.KEY_LANGUAGE] == null && prefs[KEY_AUTO] == null) prefs[KEY_AUTO] = true
    }
}
