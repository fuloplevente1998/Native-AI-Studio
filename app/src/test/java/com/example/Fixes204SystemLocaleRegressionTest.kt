package com.example

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.data.store.AppLanguagePreference
import com.repforge.app.data.store.SystemAppLocaleSync
import com.repforge.app.data.store.SystemAppLocaleSync.Step
import com.repforge.app.data.store.TrainPilotSettingsStore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * FIXES 204: Android 13+ system app-language menu. It offers only the four built-in languages plus
 * "System default" (= "Telefon nyelve"). The app setting stays the source of the UI language; both sides
 * follow whichever one the user changed last, and an existing user's language never changes on upgrade.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes204SystemLocaleRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun store() = TrainPilotSettingsStore(context, publishTheme = {})
    private fun prefs(language: String? = "hu", auto: Boolean? = null, last: String? = null, onboarding: String? = "complete") =
        mutablePreferencesOf().also { p ->
            language?.let { p[TrainPilotSettingsStore.KEY_LANGUAGE] = it }
            auto?.let { p[AppLanguagePreference.KEY_AUTO] = it }
            last?.let { p[SystemAppLocaleSync.KEY_LAST] = it }
            onboarding?.let { p[TrainPilotSettingsStore.KEY_ONBOARDING_128] = it }
        }
    private val manager get() = context.getSystemService(LocaleManager::class.java)
    private fun systemMenu(tag: String) {
        manager.applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }
    private fun systemMenu(): String = manager.applicationLocales.let { if (it.isEmpty) "" else it.get(0).toLanguageTag() }

    @Test fun menuTagsMapOntoTheFourLanguagesAndSystemDefault() {
        assertEquals("", SystemAppLocaleSync.normalize(""))
        assertEquals("de", SystemAppLocaleSync.normalize("de-DE"))
        assertEquals("ro", SystemAppLocaleSync.normalize("mo"))
        // FIXES 205: fr is a shipped overlay language now; a language the app does not offer still maps to English.
        assertEquals("fr", SystemAppLocaleSync.normalize("fr"))
        assertEquals("en", SystemAppLocaleSync.normalize("ja"))
        assertEquals("", SystemAppLocaleSync.appTag(prefs(language = "de", auto = true)))
        assertEquals("de", SystemAppLocaleSync.appTag(prefs(language = "de", auto = false)))
        assertEquals("hu", SystemAppLocaleSync.appTag(prefs(language = null)))
    }

    @Test fun decisionsFollowTheSideThatChangedLast() {
        // No menu below Android 13, and nothing before the first-run state exists.
        assertEquals(Step.None, SystemAppLocaleSync.decide(prefs(), null))
        assertEquals(Step.None, SystemAppLocaleSync.decide(prefs(onboarding = null), "de"))
        // Upgrade: the menu still says "System default", so the app's language is pushed, never replaced.
        assertEquals(Step.Push("hu"), SystemAppLocaleSync.decide(prefs(language = null), ""))
        assertEquals(Step.Push(""), SystemAppLocaleSync.decide(prefs(auto = true), ""))
        // A language the user already picked in the menu before the first sync is respected.
        assertEquals(Step.Adopt("de"), SystemAppLocaleSync.decide(prefs(), "de"))
        // After agreement: a menu change is adopted, an app change is pushed, equal sides do nothing.
        assertEquals(Step.Adopt("ro"), SystemAppLocaleSync.decide(prefs(last = "hu"), "ro"))
        assertEquals(Step.Adopt(""), SystemAppLocaleSync.decide(prefs(last = "hu"), ""))
        assertEquals(Step.Push("en"), SystemAppLocaleSync.decide(prefs(language = "en", last = "hu"), "hu"))
        assertEquals(Step.Push(""), SystemAppLocaleSync.decide(prefs(auto = true, last = "hu"), "hu"))
        assertEquals(Step.None, SystemAppLocaleSync.decide(prefs(last = "hu"), "hu-HU"))
        assertEquals(Step.None, SystemAppLocaleSync.decide(prefs(auto = true, last = ""), ""))
    }

    @Test fun adoptionUsesTheSelectorWritePathAndVerifiedPushOnlyMovesTheMarker() {
        val manual = prefs(language = "hu", last = "hu")
        assertEquals(Step.Adopt("de"), SystemAppLocaleSync.edit(manual, "de", null))
        assertEquals("de", manual[TrainPilotSettingsStore.KEY_LANGUAGE])
        assertEquals(false, manual[AppLanguagePreference.KEY_AUTO])
        assertEquals("de", manual[SystemAppLocaleSync.KEY_LAST])

        val toDefault = prefs(language = "de", last = "de")
        assertEquals(Step.Adopt(""), SystemAppLocaleSync.edit(toDefault, "", null))
        assertEquals("de", toDefault[TrainPilotSettingsStore.KEY_LANGUAGE]) // kept for a later manual return
        assertEquals(true, toDefault[AppLanguagePreference.KEY_AUTO])

        val pushed = prefs(language = "ro", last = "hu")
        assertEquals(Step.Push("ro"), SystemAppLocaleSync.edit(pushed, "hu", null))
        assertEquals("hu", pushed[SystemAppLocaleSync.KEY_LAST]) // not moved before the push is read back
        assertEquals(Step.None, SystemAppLocaleSync.edit(pushed, null, "ro"))
        assertEquals("ro", pushed[SystemAppLocaleSync.KEY_LAST])
        assertEquals("ro", pushed[TrainPilotSettingsStore.KEY_LANGUAGE])
    }

    @Test fun storeAndSystemMenuStayInStepBothWays() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("language", "de")))
        systemMenu("")
        // Upgrade with a stored manual language: the menu is set to it, the app language is unchanged.
        SystemAppLocaleSync.reconcile(context, store)
        assertEquals("de", systemMenu())
        assertEquals("de", store.current().language)
        assertFalse(store.current().languageAuto)

        // The user picks Romanian in the Android menu.
        systemMenu("ro")
        SystemAppLocaleSync.reconcile(context, store)
        assertEquals("ro", store.current().language)
        assertFalse(store.current().languageAuto)

        // "System default" in the menu turns on "Telefon nyelve".
        systemMenu("")
        SystemAppLocaleSync.reconcile(context, store)
        assertTrue(store.current().languageAuto)
        assertEquals(AppLanguagePreference.systemLanguage.value, store.current().language)

        // A hand-picked language in the app reaches the menu; auto in the app clears it again.
        store.setLanguage("en")
        SystemAppLocaleSync.reconcile(context, store)
        assertEquals("en", systemMenu())
        assertEquals("en", store.current().language)
        store.setLanguage("en", auto = true)
        SystemAppLocaleSync.reconcile(context, store)
        assertEquals("", systemMenu())
        assertTrue(store.current().languageAuto)

        // Repeated reconciles with nothing changed keep both sides as they are.
        SystemAppLocaleSync.reconcile(context, store)
        assertEquals("", systemMenu())
        assertTrue(store.current().languageAuto)
    }

    @Test fun menuDeclaresExactlyTheBuiltInLanguagesAndEveryLanguageIsInstalled() {
        val config = File("src/main/res/xml/locales_config.xml").readText()
        val declared = Regex("<locale android:name=\"([a-z]+)\"").findAll(config).map { it.groupValues[1] }.toList()
        assertEquals(AppLanguagePreference.SUPPORTED, declared)
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:localeConfig=\"@xml/locales_config\""))
        // A language the phone does not use must still have its resources in a Play install.
        assertTrue(File("build.gradle.kts").readText().contains("bundle { language { enableSplit = false } }"))
        val activity = File("src/main/java/com/repforge/app/MainActivity.kt").readText()
        assertEquals(2, Regex("""SystemAppLocaleSync\.reconcile\(applicationContext, settingsStore\)""").findAll(activity).count())
        assertTrue(activity.contains("LaunchedEffect(settings.language, settings.languageAuto, settings.languageCode) {")) // FIXES 205 key
    }
}
