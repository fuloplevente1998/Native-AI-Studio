package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.ui.onboarding.NativeFirstLaunchGate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class NativeFirstLaunchGateRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Before fun isolateSettings() = runBlocking {
        // DataStore's delegate may survive Robolectric application recreation.
        // Reset only this test sandbox, through the existing settings API.
        TrainPilotSettingsStore(context).resetAllSettingsForEraseLocal()
    }
    private fun awaitTag(tag: String) {
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
    @Test fun firstRunShowsAppearanceThenAutomaticProfileThenPermissionsAndOnlyCommittedFinishOpensHome() {
        val store = TrainPilotSettingsStore(context)
        runBlocking {
            store.initializeOnboardingForMigration(false)
            store.markMigrationComplete()
            assertEquals("welcome", store.current().onboarding128)
        }
        compose.setContent { TrainPilotTheme {
            NativeFirstLaunchGate(com.example.ui.viewmodel.TrainPilotViewModel()) { Text("Home",Modifier.testTag("gated_home")) }
        } }
        awaitTag("onboarding_welcome")
        compose.onNodeWithTag("first_run_permissions").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_skip").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_step_1_active").assertExists()
        compose.onNodeWithTag("onboarding_step_2_active").assertExists()
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        // FIXES 205 (picker A): the language row opens the list; EN is picked there.
        compose.onNodeWithTag("onboarding_language_row").performScrollTo().performClick()
        compose.onNodeWithTag("onboarding_language_EN").performClick()
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            runBlocking { store.current().language == "en" } &&
                compose.onAllNodes(hasTestTag("onboarding_begin") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("settings_theme_category_toggle_4").performScrollTo().performClick()
        compose.onNodeWithTag("onboarding_palette_34").performScrollTo().performClick()
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            runBlocking { store.current().themeKey == "glass_ice" } &&
                compose.onAllNodes(hasTestTag("onboarding_begin") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("onboarding_begin").performScrollTo().performClick()
        awaitTag("profile_height_box")
        compose.onNodeWithTag("onboarding_edit_profile").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_step_3_active").assertExists()
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onAllNodes(hasTestTag("onboarding_skip") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("onboarding_skip").assertIsDisplayed().performClick()
        awaitTag("first_run_permissions")
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_step_3_skipped").assertExists()
        compose.onNodeWithTag("onboarding_step_4_active").assertExists()
        assertEquals(true, runBlocking { store.current().onboardingPermissionsPending })
        // The cloud card is intentionally withheld until the asynchronous privacy
        // initialization completes. Scroll to the stable lazy footer and wait for
        // its real enabled state, rather than searching for an absent offscreen node.
        // The cloud card appears above the footer once the choices are ready and pushes the
        // lazy footer out of the composed window, so re-scroll on every poll.
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onNodeWithTag("permissions_screen").performScrollToKey("onboarding-footer")
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onAllNodes(hasTestTag("first_run_permissions_skip") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("permissions_screen").performScrollToKey("onboarding-extras")
        compose.onNodeWithTag("permissions_screen").performScrollToNode(hasTestTag("studio_google_cloud_card"))
        compose.onNodeWithTag("studio_google_cloud_card").assertExists()
        compose.onNodeWithTag("permissions_screen").performScrollToNode(hasTestTag("first_run_permissions_skip"))
        compose.onNodeWithTag("first_run_permissions_skip").performClick()
        awaitTag("gated_home")
        assertEquals(false, runBlocking { store.current().onboardingPermissionsPending })
        assertEquals("skipped",runBlocking { store.current().onboarding128 })
        assertEquals("en", runBlocking { store.current().language })
        assertEquals("glass_ice", runBlocking { store.current().themeKey })
    }
    @Test fun interruptedFinalPermissionStepResumesAfterProcessRestart() {
        val store = TrainPilotSettingsStore(context)
        runBlocking {
            store.initializeOnboardingForMigration(false)
            store.markMigrationComplete()
            val ticket = com.repforge.app.NativeDataReplacement.continuationForCurrentData(context)
            store.transitionOnboarding("welcome", "in_progress", ticket)
            store.transitionOnboarding("in_progress", "skipped", ticket)
            assertEquals(true, store.current().onboardingPermissionsPending)
        }
        compose.setContent { TrainPilotTheme {
            NativeFirstLaunchGate(com.example.ui.viewmodel.TrainPilotViewModel()) { Text("Home", Modifier.testTag("gated_home")) }
        } }
        awaitTag("first_run_permissions")
        compose.onNodeWithTag("onboarding_welcome").assertDoesNotExist()
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        // The footer button stays disabled until the first-run choices load, and the cloud card
        // that appears then shifts the lazy footer, so re-scroll on every poll before clicking.
        waitUntilDiagnosed(compose) {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onNodeWithTag("permissions_screen").performScrollToKey("onboarding-footer")
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.onAllNodes(hasTestTag("first_run_permissions_continue") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("first_run_permissions_continue").performClick()
        awaitTag("gated_home")
        assertEquals(false, runBlocking { store.current().onboardingPermissionsPending })
    }

    @Test fun migratedUserDoesNotReceiveFreshInstallOnboarding() {
        val store=TrainPilotSettingsStore(context)
        runBlocking {
            store.importPortableSettings(org.json.JSONObject().put("settings",
                org.json.JSONObject().put("onboarding128", "complete")))
            store.initializeOnboardingForMigration(true)
            store.markMigrationComplete()
            assertEquals("complete", store.current().onboarding128)
        }
        compose.setContent { TrainPilotTheme {
            NativeFirstLaunchGate(com.example.ui.viewmodel.TrainPilotViewModel()) { Text("Home",Modifier.testTag("gated_home")) }
        } }
        awaitTag("gated_home")
        compose.onNodeWithTag("onboarding_welcome").assertDoesNotExist()
        compose.onNodeWithTag("first_run_permissions").assertDoesNotExist()
    }

    @Test fun setupPassesOnlyTheExplicitlySelectedFeatures() {
        var requested: Set<String>? = null
        compose.setContent { TrainPilotTheme {
            com.repforge.app.ui.onboarding.FirstRunPermissionsScreen(
                "hu", listOf(
                    com.repforge.app.ui.onboarding.FirstRunPermissionOption("health_connect", "Health Connect"),
                    com.repforge.app.ui.onboarding.FirstRunPermissionOption("notifications", "Értesítések")
                ), busy = false, error = false, onContinue = { requested = it }, onSkip = {}
            )
        } }
        compose.onNodeWithTag("first_run_permissions_continue").assertIsNotEnabled()
        compose.onNodeWithTag("first_run_permission_health_connect").performClick()
        compose.onNodeWithTag("first_run_permissions_continue").performClick()
        compose.runOnIdle { assertEquals(setOf("health_connect"), requested) }
    }
}
