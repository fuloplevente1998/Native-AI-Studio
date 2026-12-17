package com.repforge.app.data.store

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * FIXES 204 – Android 13+ system app-language menu (Settings › Apps › TrainPilot › Language).
 *
 * The menu lists exactly the four built-in languages of `res/xml/locales_config.xml` plus
 * "System default". It translates nothing; Android only stores a per-app locale. The app's own
 * DataStore setting stays the single source of the UI language, and this object keeps both in step:
 *  - "System default" in the menu is "Telefon nyelve" (auto) in the app; a listed language is a manual choice.
 *  - [KEY_LAST] is the per-app locale both sides last agreed on. A system value that differs from it means the
 *    user changed the menu, so the app adopts it. Otherwise an app value that differs from it (selector,
 *    onboarding, restore) is pushed to the system, and [KEY_LAST] moves only after the push is read back.
 *  - Before the first agreement the app value is pushed, so an existing user's language never changes because
 *    the menu still says "System default"; only a language the user already picked in the menu is adopted.
 *    Nothing happens before the first-run state exists.
 * Below Android 13 there is no menu: the system tag is null and nothing happens.
 */
internal object SystemAppLocaleSync {
    val KEY_LAST = stringPreferencesKey("systemAppLocale204")
    private val lock = Mutex()

    sealed interface Step {
        data object None : Step
        data class Push(val tag: String) : Step
        data class Adopt(val tag: String) : Step
    }

    /** "" = System default (auto); otherwise one of the four built-in codes (others map like the phone language). */
    fun normalize(tag: String): String =
        if (tag.isBlank()) "" else AppLanguagePreference.fromLocale(Locale.forLanguageTag(tag))

    private fun manualLanguage(prefs: Preferences): String =
        prefs[TrainPilotSettingsStore.KEY_LANGUAGE]?.takeIf { it in AppLanguagePreference.SUPPORTED } ?: "hu"

    fun appTag(prefs: Preferences): String = if (AppLanguagePreference.auto(prefs)) "" else manualLanguage(prefs)

    fun decide(prefs: Preferences, systemTag: String?): Step {
        if (systemTag == null || prefs[TrainPilotSettingsStore.KEY_ONBOARDING_128] == null) return Step.None
        val system = normalize(systemTag)
        val app = appTag(prefs)
        // No agreement yet: a non-default menu value was chosen by the user (the app never pushed), else the app wins.
        val last = prefs[KEY_LAST] ?: return if (system.isNotEmpty()) Step.Adopt(system) else Step.Push(app)
        return when {
            system != last -> Step.Adopt(system)
            app != last -> Step.Push(app)
            else -> Step.None
        }
    }

    /** One DataStore transaction: either records a verified push or decides (and applies an adoption). */
    fun edit(prefs: MutablePreferences, systemTag: String?, verifiedPush: String?): Step {
        if (verifiedPush != null) {
            prefs[KEY_LAST] = verifiedPush
            return Step.None
        }
        val step = decide(prefs, systemTag)
        if (step is Step.Adopt) {
            // Same write path as the in-app selector; "System default" keeps the manual language for later.
            AppLanguagePreference.write(prefs, if (step.tag.isEmpty()) manualLanguage(prefs) else step.tag, step.tag.isEmpty())
            prefs[KEY_LAST] = step.tag
        }
        return step
    }

    fun readSystem(context: Context): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
                when {
                    locales == null -> null
                    locales.isEmpty -> ""
                    else -> locales.get(0)?.toLanguageTag()
                }
            }.getOrNull()
        } else null

    private fun writeSystem(context: Context, tag: String): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val manager = context.getSystemService(LocaleManager::class.java)
                manager?.applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                manager != null
            }.getOrDefault(false)
        } else false

    /**
     * Runs on every resume and after every app-side language change. Serialized and never cancelled half-way
     * (a pushed locale may recreate the activity). A failed or unverified push is simply retried next time.
     */
    suspend fun reconcile(context: Context, store: TrainPilotSettingsStore) {
        withContext(Dispatchers.IO + NonCancellable) {
            lock.withLock {
                runCatching {
                    val step = store.syncSystemLocale(readSystem(context))
                    if (step is Step.Push && writeSystem(context, step.tag) &&
                        readSystem(context)?.let(::normalize) == step.tag
                    ) store.syncSystemLocale(null, verifiedPush = step.tag)
                }
            }
        }
    }
}
