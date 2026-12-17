package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppLanguage
import com.example.ui.components.StudioLanguageSelector
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.data.store.AppLanguagePreference
import com.repforge.app.data.store.TrainPilotSettingsStore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/**
 * FIXES 202 (user feedback): "Telefon nyelve" mode. Fresh installs follow the phone language (four
 * built-in languages, any other phone language → English); existing users keep their stored language;
 * a hand-picked language always wins and turns auto mode off. Backups carry the flag.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes202LanguageRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun store() = TrainPilotSettingsStore(context, publishTheme = {})
    private val system get() = AppLanguagePreference.systemLanguage.value

    @Test fun phoneLocaleMapsOntoTheFourBuiltInLanguagesElseEnglish() {
        assertEquals("hu", AppLanguagePreference.fromLocale(Locale.forLanguageTag("hu-HU")))
        assertEquals("de", AppLanguagePreference.fromLocale(Locale.forLanguageTag("de-AT")))
        assertEquals("ro", AppLanguagePreference.fromLocale(Locale.forLanguageTag("ro-RO")))
        assertEquals("ro", AppLanguagePreference.fromLocale(Locale.forLanguageTag("mo")))
        assertEquals("en", AppLanguagePreference.fromLocale(Locale.forLanguageTag("en-GB")))
        // FIXES 205: fr is a shipped overlay now; a non-shipped language still falls back to English.
        assertEquals("fr", AppLanguagePreference.fromLocale(Locale.forLanguageTag("fr-FR")))
        assertEquals("en", AppLanguagePreference.fromLocale(Locale.forLanguageTag("fi-FI")))
        assertEquals("en", AppLanguagePreference.fromLocale(null))
        assertTrue(system in AppLanguagePreference.SUPPORTED)
    }

    @Test fun freshInstallStartsInPhoneLanguageMode() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.initializeOnboardingForMigration(false, phoneLanguageForFreshInstall = true)
        val settings = store.current()
        assertEquals("welcome", settings.onboarding128)
        assertTrue(settings.languageAuto)
        assertEquals(system, settings.language)
    }

    @Test fun existingUsersKeepTheirLanguageAfterTheUpgrade() = runBlocking {
        val store = store()
        // Existing user who never touched the picker: no stored language, onboarding complete.
        store.resetAllSettingsForEraseLocal()
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("onboarding128", "complete")))
        store.initializeOnboardingForMigration(true, phoneLanguageForFreshInstall = true)
        assertFalse(store.current().languageAuto)
        assertEquals("hu", store.current().language)
        // Existing user with an explicit language, even if still on the welcome step.
        store.resetAllSettingsForEraseLocal()
        store.setLanguage("de")
        store.initializeOnboardingForMigration(false, phoneLanguageForFreshInstall = true)
        assertFalse(store.current().languageAuto)
        assertEquals("de", store.current().language)
    }

    @Test fun manualChoiceTurnsAutoOffAndSwitchingOffKeepsTheShownLanguage() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.initializeOnboardingForMigration(false, phoneLanguageForFreshInstall = true)
        store.setLanguage("ro")
        assertFalse(store.current().languageAuto)
        assertEquals("ro", store.current().language)
        store.setLanguage("ro", auto = true)
        assertTrue(store.current().languageAuto)
        assertEquals(system, store.current().language)
        store.setLanguage(store.current().language, auto = false)
        assertFalse(store.current().languageAuto)
        assertEquals(system, store.current().language)
        assertEquals(system, store().current().language)
    }

    @Test fun onboardingSwitchUsesTheSameWelcomeOnlyWritePath() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.initializeOnboardingForMigration(false)
        store.markMigrationComplete()
        val ticket = com.repforge.app.NativeDataReplacement.continuationForCurrentData(context)
        assertTrue(store.setOnboardingAppearance(ticket, language = "de", languageAuto = true))
        assertTrue(store.current().languageAuto)
        assertTrue(store.setOnboardingAppearance(ticket, language = "en"))
        assertFalse(store.current().languageAuto)
        assertEquals("en", store.current().language)
    }

    @Test fun backupsCarryTheFlagAndOlderBackupsRestoreTheirExplicitLanguage() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("language", "de").put("languageAuto202", true)))
        assertTrue(store.current().languageAuto)
        assertEquals(system, store.current().language)
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("language", "de")))
        assertFalse(store.current().languageAuto)
        assertEquals("de", store.current().language)
        val migrator = File("src/main/java/com/repforge/app/data/migration/LegacyWebViewMigrator.kt").readText()
        assertTrue(migrator.contains(".put(com.repforge.app.data.store.AppLanguagePreference.EXPORT_KEY, settings.languageAuto)"))
        assertTrue(migrator.contains("initializeOnboardingForMigration(hasLegacyData, phoneLanguageForFreshInstall = true)"))
    }

    @Test fun selectorShowsPhoneLanguageSwitchAndALanguageTapIsAManualChoice() {
        var auto by mutableStateOf(true)
        var picked: AppLanguage? = null
        compose.setContent { TrainPilotTheme {
            StudioLanguageSelector(AppLanguage.EN, { picked = it; auto = false }, "fx202", auto = auto,
                onSelectAuto = { auto = it })
        } }
        compose.onNodeWithTag("fx202_auto_switch").assertIsOn()
        compose.onNodeWithTag("fx202_auto_status").assertTextContains("Automatic · now: English")
        compose.onNodeWithTag("fx202_row").performClick()
        compose.onNodeWithTag("fx202_DE").performClick() // FIXES 205: the list sheet opens from the row
        compose.runOnIdle { assertEquals(AppLanguage.DE, picked); assertFalse(auto) }
        compose.onNodeWithTag("fx202_auto_switch").assertIsOff()
        compose.onNodeWithTag("fx202_auto_status").assertTextContains("Off · your chosen language stays")
        compose.onNodeWithTag("fx202_auto_switch").performClick()
        compose.runOnIdle { assertTrue(auto) }
    }

    @Test fun bothPickersAndTheActivityAreWired() {
        val settings = File("src/main/java/com/example/ui/screens/settings/SettingsMainScreen.kt").readText()
        assertTrue(settings.contains("auto = languageAuto, onSelectAuto = onSelectLanguageAuto"))
        val onboarding = File("src/main/java/com/repforge/app/ui/onboarding/NativeOnboardingScreen.kt").readText()
        assertTrue(onboarding.contains("auto = settings.languageAuto, onSelectAuto = onSelectLanguageAuto"))
        val gate = File("src/main/java/com/repforge/app/ui/onboarding/NativeFirstLaunchGate.kt").readText()
        assertTrue(gate.contains("languageAuto = on"))
        val activity = File("src/main/java/com/repforge/app/MainActivity.kt").readText()
        assertTrue(activity.contains("AppLanguagePreference.refreshSystem()"))
        assertTrue(activity.contains("languageAuto = settings.languageAuto"))
        val studio = File("src/main/java/com/example/MainActivity.kt").readText()
        assertTrue(studio.contains("languageAuto = viewModel.languageAutoState.collectAsStateWithLifecycle().value, onSelectLanguageAuto = { viewModel.selectLanguageAuto(it) }"))
        // TrainPilotUiState is at the JVM 255 parameter-slot limit; the flag must stay outside it.
        assertFalse(File("src/main/java/com/example/ui/viewmodel/TrainPilotUiState.kt").readText().contains("languageAuto"))
    }
}
