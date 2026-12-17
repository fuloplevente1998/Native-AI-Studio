package com.repforge.app.data.store

import android.content.res.Resources
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.repforge.app.localization.AppLanguageOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * FIXES 202 – "Telefon nyelve" (phone language) mode.
 *
 * In auto mode the effective language follows the phone's system language; a phone language the app
 * does not offer falls back to English. A missing flag means manual mode, so existing users keep
 * their stored language (default Hungarian) after the upgrade. Only a fresh install starts in auto
 * mode. Choosing a language by hand always turns auto mode off.
 *
 * FIXES 205: besides the four built-in languages the shipped overlay languages
 * ([com.repforge.app.localization.I18nOverlay]) can be chosen. [KEY_LANGUAGE][TrainPilotSettingsStore.KEY_LANGUAGE]
 * keeps the built-in base ("en" for an overlay), so every existing reader still gets hu/en/de/ro;
 * [KEY_OVERLAY] holds the chosen overlay code. [effectiveCode] is the full code shown to the user.
 */
internal object AppLanguagePreference {
    val KEY_AUTO = booleanPreferencesKey("languageAuto202")
    val KEY_OVERLAY = stringPreferencesKey("languageOverlay205")
    const val EXPORT_KEY = "languageAuto202"
    const val EXPORT_CODE_KEY = "languageCode205"
    val SUPPORTED: List<String> get() = AppLanguageOptions.codes

    private val system = MutableStateFlow(detect())

    /** The phone's current system language mapped onto the offered languages (English otherwise). */
    val systemLanguage: StateFlow<String> = system.asStateFlow()

    fun fromLocale(locale: Locale?): String = AppLanguageOptions.fromLanguage(locale?.language) ?: "en"

    /** System (not app-overridden) locale; the app never replaces the process default locale. */
    fun detect(): String = runCatching {
        fromLocale(Resources.getSystem().configuration.locales.get(0))
    }.getOrDefault("en")

    /** Called when the activity resumes, so a phone language change is picked up without restart. */
    fun refreshSystem() { system.value = detect() }

    fun auto(prefs: Preferences): Boolean = prefs[KEY_AUTO] ?: false

    /** The hand-picked language (full code), kept while auto mode is on. */
    fun manual(prefs: Preferences): String =
        prefs[KEY_OVERLAY]?.takeIf { it in SUPPORTED && it !in AppLanguageOptions.BUILT_IN }
            ?: prefs[TrainPilotSettingsStore.KEY_LANGUAGE]?.takeIf { it in AppLanguageOptions.BUILT_IN } ?: "hu"

    /** Full code of the language shown (an overlay code or a built-in one). */
    fun effectiveCode(prefs: Preferences, systemLanguage: String): String =
        if (auto(prefs)) systemLanguage.takeIf { it in SUPPORTED } ?: "en" else manual(prefs)

    /** Built-in base language shown: hu/en/de/ro. */
    fun effective(prefs: Preferences, systemLanguage: String): String =
        AppLanguageOptions.base(effectiveCode(prefs, systemLanguage))

    /**
     * One write path for the language pair. The manual language is kept while auto mode is on, so
     * turning auto off (which passes the language currently shown) never jumps to another language.
     */
    fun write(prefs: MutablePreferences, language: String, auto: Boolean) {
        require(language in SUPPORTED)
        prefs[TrainPilotSettingsStore.KEY_LANGUAGE] = AppLanguageOptions.base(language)
        if (language in AppLanguageOptions.BUILT_IN) prefs.remove(KEY_OVERLAY) else prefs[KEY_OVERLAY] = language
        prefs[KEY_AUTO] = auto
    }

    /** Fresh install only: nothing chosen yet, so the phone language is used. */
    fun startFreshInstall(prefs: MutablePreferences) {
        if (prefs[TrainPilotSettingsStore.KEY_LANGUAGE] == null && prefs[KEY_AUTO] == null) prefs[KEY_AUTO] = true
    }
}
