package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotViewModel
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.store.NativeTrainingModes
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.ui.onboarding.NativeFirstLaunchGate
import com.repforge.app.ui.onboarding.NativeOnboardingPolicy
import com.repforge.app.data.store.MeasurementUnitPreferences
import com.repforge.shared.MeasurementUnits
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class FirstRunPlannerRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var store: TrainPilotSettingsStore
    private lateinit var db: TrainPilotDatabase
    private val parent = SupervisorJob()
    private val scope = CoroutineScope(parent + Dispatchers.Main.immediate)

    @Before fun prepare() = runBlocking {
        store = TrainPilotSettingsStore(context)
        store.resetAllSettingsForEraseLocal()
        store.initializeOnboardingForMigration(false)
        store.markMigrationComplete()
        val field = TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as? TrainPilotDatabase)?.close()
        db = Room.inMemoryDatabaseBuilder(context, TrainPilotDatabase::class.java)
            .allowMainThreadQueries().build()
        field.set(null, db)
    }

    @After fun close() {
        parent.cancel()
        await { parent.isCompleted }
        db.close()
        TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }

    private fun await(condition: () -> Boolean) = waitUntilDiagnosed(compose) {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun awaitTag(tag: String) = await { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun show(bound: Boolean = true): TrainPilotViewModel {
        val model = TrainPilotViewModel()
        if (bound) {
            model.bindNativeEnvironment(context, store, db, scope)
            await { !model.uiState.value.savedRecordsLoading && model.uiState.value.exercises.isNotEmpty() }
        }
        compose.setContent { TrainPilotTheme {
            NativeFirstLaunchGate(model) { Text("Home", Modifier.testTag("gated_home")) }
        } }
        return model
    }

    private fun beginAndEdit() {
        awaitTag("onboarding_welcome")
        compose.onNodeWithTag("first_run_permissions").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_begin").performScrollTo().performClick()
        awaitTag("profile_height_box")
        compose.onNodeWithTag("onboarding_stable_host").assertExists()
        compose.onNodeWithTag("onboarding_inline_form").assertExists()
        compose.onNodeWithTag("onboarding_step_3_active").assertExists()
        compose.onNodeWithTag("onboarding_edit_profile").assertDoesNotExist()
        compose.onNodeWithTag("full_height_form_footer").assertIsDisplayed()
        compose.onNodeWithTag("profile_field_height").assertDoesNotExist()
    }

    private fun finishPermissions() {
        awaitTag("first_run_permissions")
        compose.onNodeWithTag("onboarding_stable_host").assertExists()
        compose.onNodeWithTag("onboarding_inline_form").assertDoesNotExist()
        assertTrue(runBlocking { store.current().onboardingPermissionsPending })
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_step_3_done").assertExists()
        val skip = hasTestTag("first_run_permissions_skip") and isEnabled()
        // The cloud card appears above the footer after the choices are ready and pushes the
        // lazy footer out of the composed window, so re-scroll on every poll.
        await {
            compose.onNodeWithTag("permissions_screen").performScrollToKey("onboarding-footer")
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodes(skip).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(skip).performClick()
        awaitTag("gated_home")
        assertFalse(runBlocking { store.current().onboardingPermissionsPending })
    }

    @Test fun profileUnitsSwitchIndependentlyAndSaveTheOriginalMetricValues() {
        show()
        beginAndEdit()
        awaitTag("onboarding_measurement_units")
        val header = compose.onNodeWithTag("onboarding_measurement_units")
        header.assertIsDisplayed().assertTextContains("kg · cm · km")
        compose.onNodeWithTag("measurement_units_weight_LB").assertDoesNotExist()
        compose.onNodeWithTag("profile_height_box").performClick()
        compose.onNodeWithText("181 cm").performScrollTo().performClick()
        compose.onNodeWithTag("profile_weight_box").performClick()
        compose.onNodeWithText("75 kg").performScrollTo().performClick()
        header.performClick()

        fun choose(tag: String, summary: String) {
            val selector = hasTestTag("measurement_units_$tag") and isEnabled()
            await { compose.onAllNodes(selector).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(selector).performScrollTo().performClick()
            await {
                compose.onAllNodes(selector and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
            header.assertTextContains(summary)
        }
        choose("distance_MI", "kg · cm · mi")
        compose.onNodeWithTag("profile_height_box").assertTextContains("181 cm")
        compose.onNodeWithTag("profile_weight_box").assertTextContains("75 kg")
        choose("height_FEET_INCHES", "kg · ft + in · mi")
        compose.onNodeWithTag("profile_height_box").assertTextContains("5 ft 11 in")
        choose("weight_LB", "lb · ft + in · mi")
        compose.onNodeWithTag("profile_weight_box").assertTextContains("165,35 lb")
        choose("weight_KG", "kg · ft + in · mi")
        compose.onNodeWithTag("profile_weight_box").assertTextContains("75 kg")
        choose("weight_LB", "lb · ft + in · mi")
        header.performClick()
        compose.onNodeWithTag("measurement_units_weight_LB").assertDoesNotExist()
        compose.onNodeWithTag("planner_save_button").performClick()
        finishPermissions()
        val profile = JSONObject(runBlocking { store.current().profileJson })
        assertEquals(181, profile.getInt("height"))
        assertEquals(75.0, profile.getDouble("weight"), 0.00001)
        assertEquals("LB,FEET_INCHES,MI", runBlocking { MeasurementUnitPreferences.observe(context).first().encode() })
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h360dp-land-mdpi")
    fun landscapeFirstRunKeepsProfileFieldsAndPermissionActionsAccessible() {
        show()
        awaitTag("onboarding_welcome")
        fun bounds(tag: String) = compose.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(bounds("onboarding_begin").right <= bounds("onboarding_language_panel").left)
        compose.onNodeWithTag("onboarding_begin").performClick()
        awaitTag("profile_height_box")
        assertTrue(bounds("full_height_form_footer").right <= bounds("profile_height_box").left)
        bounds("onboarding_measurement_units")
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_days_box"))
        compose.onNodeWithTag("profile_days_box").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("onboarding_skip").performScrollTo().performClick()
        awaitTag("first_run_permissions")
        assertTrue(bounds("first_run_permissions_skip").right <= bounds("first_run_permissions_continue").left)
        assertTrue(bounds("permissions_screen").bottom <= bounds("first_run_permissions_continue").top)
    }

    @Test fun persistedUnitsApplyBeforeEditingAndSurviveSkippingTheProfile() {
        val mixed = MeasurementUnits.decode("LB,CM,MI")
        runBlocking { MeasurementUnitPreferences.save(context, mixed) }
        show()
        beginAndEdit()
        await {
            compose.onAllNodes(hasTestTag("onboarding_measurement_units") and hasText("lb · cm · mi"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("profile_height_box").assertTextContains("179 cm")
        compose.onNodeWithTag("profile_weight_box").assertTextContains("lb", substring = true)
        compose.onNodeWithTag("onboarding_skip").performClick()
        awaitTag("first_run_permissions")
        assertEquals(mixed, runBlocking { MeasurementUnitPreferences.observe(context).first() })
        assertEquals("{}", runBlocking { store.current().profileJson })
    }

    @Test fun continueUsesApprovedPlannerAndCommitsProfileAndPlanBeforeHome() {
        val model = show()
        beginAndEdit()
        compose.onNodeWithTag("profile_height_box").performClick()
        compose.onNodeWithText("181 cm").performScrollTo().performClick()
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_days_box"))
        compose.onNodeWithTag("profile_days_box").performClick()
        compose.onNodeWithText("Heti 4 nap").performScrollTo().performClick()
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_duration_box"))
        compose.onNodeWithTag("profile_duration_box").performClick()
        compose.onNodeWithText("75 perc").performScrollTo().performClick()
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_training_style_box"))
        compose.onNodeWithTag("profile_training_style_box").performClick()
        compose.onNodeWithText("HIT-inspirált").performClick()
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_progression_mode_box"))
        compose.onNodeWithTag("profile_progression_mode_box").performClick()
        compose.onNodeWithText("Lineáris").performClick()
        compose.onNodeWithTag("planner_save_button").assertIsDisplayed().performClick()
        finishPermissions()

        val saved = runBlocking { store.current() }
        assertEquals("complete", saved.onboarding128)
        val profile = JSONObject(saved.profileJson)
        assertEquals(181, profile.getInt("height"))
        assertEquals(4, profile.getInt("daysPerWeek"))
        assertEquals(75, profile.getInt("minutes"))
        assertTrue(saved.activeProgramId.startsWith("custom_plan_"))
        val modes = NativeTrainingModes.resolveSavedJson(saved.trainingModes197Json, saved.activeProgramId)
        assertEquals("program", modes.source)
        assertEquals("hit", modes.trainingStyle)
        assertEquals("linear", modes.progressionMode)
        assertFalse(NativeTrainingModes.globalChoice(saved.trainingModes197Json).explicitChoice)
        val program = runBlocking { db.programDao().getProgramWithDaysById(saved.activeProgramId) }!!
        assertEquals(2, program.days.size)
        assertTrue(program.days.all { org.json.JSONArray(it.exercisesJson).length() > 0 })

        model.bindNativeEnvironment(context, store, db, scope)
        await { model.uiState.value.profileComplete && model.uiState.value.userHeightCm == 181 }
        assertEquals(4, model.uiState.value.userScheduleDaysPerWeek)
        compose.onNodeWithTag("onboarding_profile").assertDoesNotExist()
    }

    @Test fun recommendationActivatesAnExistingProgramWithoutChangingItsDaysOrCreatingACopy() {
        show()
        beginAndEdit()
        val before = runBlocking { db.programDao().getProgramsWithDays() }
        val quick = before.first { it.program.id == "home-quick-30" }
        awaitTag("planner_recommended_button")
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_progression_mode_box"))
        compose.onNodeWithTag("profile_progression_mode_box").performClick()
        compose.onNodeWithText("RIR / Coach").performClick()
        compose.onNodeWithTag("planner_recommended_button").performClick()
        finishPermissions()
        val saved = runBlocking { store.current() }
        assertEquals("complete", saved.onboarding128)
        assertEquals(quick.program.id, saved.activeProgramId)
        val modes = NativeTrainingModes.resolveSavedJson(saved.trainingModes197Json, quick.program.id)
        assertEquals("program", modes.source)
        assertEquals("normal", modes.trainingStyle)
        assertEquals("rir", modes.progressionMode)
        val after = runBlocking { db.programDao().getProgramsWithDays() }
        assertEquals(before.associate { it.program.id to it.days }, after.associate { it.program.id to it.days })
    }

    @Test fun closingPlannerDoesNotCompleteOnboardingOrPersistUnconfirmedFields() {
        show()
        beginAndEdit()
        compose.onNodeWithTag("profile_height_box").performClick()
        compose.onNodeWithText("181 cm").performScrollTo().performClick()
        compose.onNodeWithTag("personal_planner_scroll").performScrollToNode(hasTestTag("profile_training_style_box"))
        compose.onNodeWithTag("profile_training_style_box").performClick()
        compose.onNodeWithText("HIT-inspirált").performClick()
        compose.onNodeWithTag("planner_skip_btn").performClick()
        await { compose.onAllNodesWithTag("profile_height_box").fetchSemanticsNodes().isEmpty() }
        awaitTag("onboarding_welcome")
        assertEquals("welcome", runBlocking { store.current().onboarding128 })
        assertEquals("{}", runBlocking { store.current().profileJson })
        assertNull(runBlocking { store.current().trainingModes197Json })
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_begin").performScrollTo().performClick()
        awaitTag("profile_height_box")
        compose.onNodeWithTag("profile_height_box").assertTextContains("179 cm")
    }

    @Test fun interruptedFirstRunResumesIntoTheSamePlannerWithPersistedProfileValues() {
        runBlocking {
            val ticket = com.repforge.app.NativeDataReplacement.continuationForCurrentData(context)
            assertTrue(store.transitionOnboarding("welcome", NativeOnboardingPolicy.IN_PROGRESS, ticket))
            store.saveTrainingProfile(JSONObject().put("height", 185).put("weight", 74.5)
                .put("daysPerWeek", 4).put("minutes", 75).put("lineage", "keep"))
        }
        show()
        awaitTag("profile_height_box")
        compose.onNodeWithTag("onboarding_welcome").assertDoesNotExist()
        compose.onNodeWithTag("onboarding_edit_profile").assertDoesNotExist()
        compose.onNodeWithTag("profile_height_box").assertTextContains("185 cm")
        compose.onNodeWithTag("planner_save_button").performClick()
        finishPermissions()
        assertEquals("keep", JSONObject(runBlocking { store.current().profileJson }).getString("lineage"))
    }

    @Test fun unavailablePersistenceShowsErrorAndKeepsFirstRunIncomplete() {
        show(bound = false)
        beginAndEdit()
        compose.onNodeWithTag("planner_save_button").performClick()
        awaitTag("planner_save_error")
        compose.onNodeWithTag("planner_save_button").assertIsEnabled()
        compose.onNodeWithTag("gated_home").assertDoesNotExist()
        assertEquals("in_progress", runBlocking { store.current().onboarding128 })
        assertEquals("{}", runBlocking { store.current().profileJson })
    }
}
