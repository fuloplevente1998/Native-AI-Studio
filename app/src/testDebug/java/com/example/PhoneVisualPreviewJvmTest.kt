package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem
import com.example.model.ProgramDayModel
import com.example.model.TrainingProgramModel
import com.example.ui.components.WorkoutLiveHost
import com.example.ui.screens.ActiveStrengthWorkoutScreen
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OutdoorGpsDisplay
import com.example.ui.screens.OutdoorGpsActions
import com.example.ui.screens.OutdoorGpsDashboard
import com.example.ui.screens.outdoorSpeed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.drawGlassSceneCompose
import com.example.ui.theme.GlassSceneState
import com.example.ui.theme.LocalGlassScene
import com.example.ui.theme.liquidWallpaperResource
import com.example.ui.theme.loadLiquidWallpaper
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.mapExerciseEntity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File

/**
 * Phone visual preview (trainpilot-phone-visual-preview.yml): renders key phone screens with the real
 * composables through Robolectric native graphics and writes PNGs to build/phone-visual-preview-jvm/.
 * Debug unit tests only; DEMO fixtures in memory (bundled catalog + an invented demo program), no stores,
 * no user data, no measurements (no heart-rate/kcal values are passed). Not emulator pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class PhoneVisualPreviewJvmTest {
    @get:Rule val compose = createComposeRule()
    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
    private val outDir = File("build/phone-visual-preview-jvm").apply { mkdirs() }

    private fun catalog(): List<ExerciseItem> {
        val model = TrainPilotViewModel()
        val ids = listOf("goblet-squat", "db-floor-press", "one-arm-row")
        val byId = com.repforge.app.data.db.TrainPilotDatabase.defaultExercises()
            .filter { it.id in ids }.associate { it.id to model.mapExerciseEntity(it) }
        return ids.map { id -> byId[id] ?: ExerciseItem(id, id) }
    }

    private fun demoState(): TrainPilotUiState {
        val exercises = catalog()
        val program = TrainingProgramModel("demo-ab", "Demó A/B", "Demo A/B", "", "", emptyList(), false, true, listOf(
            ProgramDayModel("demo-ab:a", "A nap", "A", "A", 45, exercises),
            ProgramDayModel("demo-ab:b", "B nap", "B", "B", 45, exercises.reversed())))
        return TrainPilotUiState(language = AppLanguage.HU, programs = listOf(program), exercises = exercises,
            selectedExerciseId = exercises.first().id)
    }

    /** Running demo workout: 2nd set of the first exercise is current, the first is done. */
    private fun workout(phoneControls: Boolean, elapsedSeconds: Long = 14 * 60L): TrainPilotUiState {
        val base = demoState()
        return base.copy(activeWorkoutExercises = base.exercises, activeWorkoutId = "visual-preview-demo",
            activeWorkoutGeneration = 1L, isWorkoutSessionActive = true, phoneControlsWorkout = phoneControls,
            workoutStartedEpochMs = System.currentTimeMillis() - elapsedSeconds * 1000L,
            activeSets = listOf(ExerciseSetItem(1, 12.5f, 12, 2, true, id = "demo-1"),
                ExerciseSetItem(2, 12.5f, 12, 2, false, id = "demo-2"),
                ExerciseSetItem(3, 12.5f, 12, 2, false, id = "demo-3")))
    }
    @Test
    fun silverWorkoutFinishAndDiscard() {
        compose.setContent {
            TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(33)) {
                androidx.compose.runtime.CompositionLocalProvider(com.example.ui.theme.LocalGlassOpticsEnabled provides false) {
                    PageBackground {
                        com.example.ui.components.WorkoutFinishSheet(
                            language = AppLanguage.HU, enabled = true, completedSets = 0, totalSets = 3,
                            elapsedLabel = "", tagPrefix = "preview", onFinish = {}, onDiscard = {}, onDismiss = {})
                    }
                }
            }
        }
        val keepTraining = compose.onNodeWithTag("preview_finish_continue").assertIsDisplayed()
        writeFrame("silver-workout-finish", keepTraining.fetchSemanticsNode())
        compose.onNodeWithTag("preview_finish_discard").performClick()
        val confirm = compose.onNodeWithTag("preview_discard_confirm").assertIsDisplayed()
        writeFrame("silver-workout-discard", confirm.fetchSemanticsNode())
    }


    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.setContent { TrainPilotTheme { PageBackground { content() } } }
        compose.waitForIdle()
        writeFrame(name, compose.onRoot().fetchSemanticsNode())
    }

    private fun writeFrame(name: String, node: SemanticsNode) {
        val file = File(outDir, "$name.png")
        compose.runOnIdle {
            val view = (node.root as ViewRootForTest).view
            assertTrue("$name not laid out", view.width > 0 && view.height > 0)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            try {
                view.draw(Canvas(bitmap))
                val colors = HashSet<Int>()
                for (y in 0 until bitmap.height step 16) for (x in 0 until bitmap.width step 16) colors += bitmap.getPixel(x, y)
                assertTrue("$name rendered a blank frame", colors.size > 8)
                file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { bitmap.recycle() }
        }
        assertTrue("$name.png missing", file.length() > 0)
    }

    /** The app root paints the palette background behind every page; the bare test root is transparent. */
    @Composable
    private fun PageBackground(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().background(LocalTrainPilotPalette.current.background)) { content() }
    }

    @Composable
    private fun HomeWithLiveBar(state: TrainPilotUiState) {
        WorkoutLiveHost(state, onContinue = {}, onFinish = {}, onDiscard = {}, onTakeBack = {}) {
            HomeScreen(state, strings, {}, {}, {}, {}, {}, {}, {})
        }
    }

    @Composable
    private fun ActiveWorkout(state: TrainPilotUiState, onToggleDevice: (() -> Unit)? = null) {
        ActiveStrengthWorkoutScreen(state, strings, onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {},
            onToggleSetCompleted = {}, onAdjustSetValues = { _, _, _, _ -> }, onUndoLastSet = {}, onAdjustRestTimer = {},
            onToggleRestRunning = {}, onSkipRest = {}, onOpenExerciseDetail = {}, onTakeBackWorkout = {}, onToggleWorkoutDevice = onToggleDevice)
    }

    @Test @Config(sdk = [34], qualifiers = "w360dp-h780dp-port-xhdpi")
    fun portraitWorkoutHandoverUses184Layout() {
        val workout = workout(phoneControls = true, elapsedSeconds = 7)
        val state = androidx.compose.runtime.mutableStateOf(workout.copy(
            watchAppAvailable = true, watchConnected = true,
            permissionAccess = workout.permissionAccess.copy(trainPilotWearEnabled = true)
        ))
        capture("portrait-workout-handover-watch") {
            LandscapeFrame(com.example.model.MainTab.WORKOUT, live = false) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    com.example.ui.components.StudioWorkoutHandoverBar(state.value, strings) {}
                    Box(Modifier.weight(1f)) { ActiveWorkout(state.value) }
                }
            }
        }
        fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val frame = bounds("workout_handover_frame")
        val watchTimer = bounds("active_workout_elapsed")
        // The 1.8.4 portrait capsule was 136 × 52 dp, at 2x density in this fixture.
        assertTrue(kotlin.math.abs(frame.width - 272f) < 2f)
        assertTrue(kotlin.math.abs(frame.height - 104f) < 2f)
        assertTrue(frame.right <= watchTimer.left && kotlin.math.abs(frame.center.y - watchTimer.center.y) < 2f)
        compose.runOnIdle { state.value = workout }
        compose.onNodeWithTag("workout_handover_action").assertDoesNotExist()
        val owner = bounds("workout_control_owner")
        val phoneTimer = bounds("active_workout_elapsed")
        assertTrue(owner.right <= phoneTimer.left && owner.top >= phoneTimer.top && owner.bottom <= phoneTimer.bottom)
        writeFrame("portrait-workout-handover-phone", compose.onRoot().fetchSemanticsNode())
    }

    @Composable
    private fun LandscapeFrame(tab: com.example.model.MainTab, elapsedSeconds: Long = 14 * 60L, live: Boolean = true, content: @Composable () -> Unit) {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
            com.example.ui.components.TrainPilotGlobalTopHeaderAndNav(
                tab, com.example.model.SubScreen.NONE, AppLanguage.HU, 1, strings,
                {}, { _, _ -> }, {}, {}, {}, onCustomize = {})
            if (live && tab == com.example.model.MainTab.WORKOUT) {
                com.example.ui.components.StudioWorkoutHandoverBar(workout(phoneControls = true, elapsedSeconds = elapsedSeconds), strings) {}
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }

    private fun wallpaper(id: Int, landscape: Boolean): GlassSceneState {
        val config = android.content.res.Configuration().apply {
            orientation = if (landscape) android.content.res.Configuration.ORIENTATION_LANDSCAPE
                else android.content.res.Configuration.ORIENTATION_PORTRAIT
        }
        val resources = org.robolectric.RuntimeEnvironment.getApplication().createConfigurationContext(config).resources
        val resource = requireNotNull(liquidWallpaperResource(com.example.ui.theme.TrainPilotPalettes.getById(id).key))
        return GlassSceneState(true).apply {
            image = requireNotNull(kotlinx.coroutines.runBlocking { loadLiquidWallpaper(resources, resource) })
        }
    }

    /** The same Compose pass as the Kyant backdrop, frozen at t=0 without controls or user data. */
    @Test fun liquidWallpaperReferences() {
        val scope = androidx.compose.ui.graphics.drawscope.CanvasDrawScope()
        for (id in 33..40) {
            val palette = com.example.ui.theme.TrainPilotPalettes.getById(id)
            for ((w, h) in listOf(360 to 800, 800 to 360)) {
                val scene = wallpaper(id, w > h)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                try {
                    scope.draw(androidx.compose.ui.unit.Density(1.5f), androidx.compose.ui.unit.LayoutDirection.Ltr,
                        androidx.compose.ui.graphics.Canvas(Canvas(bitmap)),
                        androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())) {
                        drawGlassSceneCompose(palette, scene, Offset.Zero, size.width, size.height)
                    }
                    assertTrue(bitmap.getPixel(w/2, h/8) != bitmap.getPixel(w/2, h*7/8))
                    File(outDir, "liquid-$id-${palette.key}-${w}x$h.png").outputStream().use {
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                } finally { bitmap.recycle(); scene.image?.recycle() }
            }
        }
    }

    /** Design comparison only. Scope the text tint to the glyph, never the surrounding labels. */
    @Test @Config(sdk = [34], qualifiers = "w360dp-h276dp-land-xxhdpi")
    fun videoTriangleTints() = capture("video-triangle-tints") {
        val gold = com.example.ui.theme.TrainPilotPalettes.getById(40)
        val choices = listOf("Világos" to gold.textPrimary, "Piros" to Color(0xFFFF3038), "Korall" to Color(0xFFFF7979))
        TrainPilotTheme(gold) {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Color(0xFF200E17)).padding(12.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                for (tone in listOf(0xFF523833, 0xFF80243F, 0xFF341325)) {
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().background(Color(tone), androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                            .padding(vertical = 5.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                        for ((title, ink) in choices) {
                            androidx.compose.foundation.layout.Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                androidx.compose.material3.Text(title, color = gold.textPrimary, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
                                androidx.compose.runtime.CompositionLocalProvider(LocalTrainPilotPalette provides gold.copy(textPrimary = ink)) {
                                    com.example.ui.screens.ExerciseStartCapsule(false, title, "preview_${tone}_$title", {})
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w360dp-h800dp-port-xhdpi")
    fun compactProgramExercises() {
        val state = demoState().copy(editingProgramId = "demo-ab", selectedPaletteId = 40)
        capture("program-exercise-icons") {
            TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(40)) {
                LandscapeFrame(com.example.model.MainTab.PROGRAMS) {
                    com.example.ui.screens.ProgramEditorScreen(state, {}, {}, {}, {}, { _, _, _, _, _ -> }, {}, {})
                }
            }
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeLiquidSettings() {
        val scene = wallpaper(40, true)
        capture("landscape-liquid-settings") {
            androidx.compose.runtime.CompositionLocalProvider(LocalGlassScene provides scene) {
                TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(40)) {
                    LandscapeFrame(com.example.model.MainTab.HOME) {
                        com.example.ui.screens.SettingsMainScreen(uiState = TrainPilotUiState(selectedPaletteId = 40),
                            strings = strings, onBack = {}, onOpenPalettePicker = {}, onSelectPalette = {},
                            onSelectLanguage = {}, onCycleRestTimer = {}, onToggleSoundAlert = {},
                            onToggleProgressionModal = {}, onToggleVibration = {}, onNavigateToSubScreen = {}, onShowBanner = {})
                    }
                }
            }
        }
        compose.onNodeWithTag("settings_category_CLOUD").assertIsSelected()
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeLiquidLiveRail() {
        val scene = wallpaper(40, true)
        capture("landscape-liquid-live") {
            androidx.compose.runtime.CompositionLocalProvider(LocalGlassScene provides scene) {
                TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(40)) {
                    LandscapeFrame(com.example.model.MainTab.HOME) {
                        HomeWithLiveBar(workout(phoneControls = true, elapsedSeconds = 3723).copy(selectedPaletteId = 40))
                    }
                }
            }
        }
        compose.onNodeWithTag("live_workout_rail", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeLiveRail() {
        capture("landscape-live") {
            LandscapeFrame(com.example.model.MainTab.HOME) { HomeWithLiveBar(workout(phoneControls = true)) }
        }
        compose.onNodeWithTag("live_workout_rail", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeEditor() {
        val request = com.example.ui.components.PageLayoutRequest()
        compose.setContent {
            TrainPilotTheme {
                androidx.compose.runtime.CompositionLocalProvider(com.example.ui.components.LocalPageLayoutRequest provides request) {
                    LandscapeFrame(com.example.model.MainTab.HOME) {
                        HomeScreen(demoState(), strings, {}, {}, {}, {}, {}, {}, {})
                    }
                }
            }
        }
        compose.runOnIdle { request.request("home") }
        compose.onNodeWithTag("page_layout_save").assertIsDisplayed()
        compose.onNodeWithTag("page_layout_preview").assertIsDisplayed()
        writeFrame("landscape-editor", compose.onRoot().fetchSemanticsNode())
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h393dp-land-xhdpi")
    fun landscapeHome() {
        capture("landscape-home") {
            LandscapeFrame(com.example.model.MainTab.HOME) {
                HomeScreen(demoState(), strings, {}, {}, {}, {}, {}, {}, {})
            }
        }
        compose.onNodeWithTag("landscape_inline_tabs").assertIsDisplayed()
        compose.onNodeWithTag("landscape_home").assertIsDisplayed()
        val advice = compose.onNodeWithTag("home_coach_advice_card").fetchSemanticsNode().boundsInRoot
        val status = compose.onNodeWithTag("home_today_status_group").fetchSemanticsNode().boundsInRoot
        assertTrue(advice.right <= status.left)
        for (key in listOf("sleep", "calories", "pulse", "steps", "workout", "recovery")) {
            compose.onNodeWithTag("home_today_$key", useUnmergedTree = true).assertIsDisplayed()
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeTrainingChoices() {
        capture("landscape-training") {
            LandscapeFrame(com.example.model.MainTab.WORKOUT, live = false) {
                com.example.ui.screens.WorkoutTabScreen(demoState(), {}, {}, {}, {}, {},
                    onOpenProgramEditor = { _, _ -> }, onStartWorkoutDay = {}, onOpenCalendar = {},
                    onOpenCoach = {}, onOpenProgressionModal = {})
            }
        }
        val quick = compose.onNodeWithTag("workout_tab_quick_title").fetchSemanticsNode().boundsInRoot
        val program = compose.onNodeWithTag("workout_tab_program_title").fetchSemanticsNode().boundsInRoot
        assertTrue(quick.right <= program.left && kotlin.math.abs(quick.center.y - program.center.y) <= 2f)
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h363dp-land-xhdpi")
    fun landscapeStepStatistics() {
        val today = java.time.LocalDate.now()
        val days = (13 downTo 0).map { back ->
            com.example.ui.viewmodel.WeeklyHealthDaySummary(today.minusDays(back.toLong()).toString(), "",
                4743 + back * 3507 % 6500, 0, "", 0, 0, "Health Connect", stepsAvailable = true, stepsSourceLabelHu = "Health Connect")
        }
        capture("landscape-steps") {
            LandscapeFrame(com.example.model.MainTab.PROGRESS) {
                com.example.ui.screens.StudioStatisticsContent(demoState().copy(statsSubTab = 1,
                    cardioFilterStepsMode = true, dailyActivityDays = days),
                    com.repforge.app.ui.progress.ProgressUiState(), {}, {}, {}, {}, {}, {})
            }
        }
        val selection = compose.onNodeWithTag("statistics_steps_selected").fetchSemanticsNode().boundsInRoot
        val chart = compose.onNodeWithTag("statistics_steps_chart").fetchSemanticsNode().boundsInRoot
        assertTrue(selection.right <= chart.left)

    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h393dp-land-xhdpi")
    fun landscapeGoldWorkoutDock() {
        val scene = wallpaper(40, true)
        val state = workout(phoneControls = true, elapsedSeconds = 65)
        capture("landscape-gold-workout-dock") {
            androidx.compose.runtime.CompositionLocalProvider(LocalGlassScene provides scene) {
                TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(40)) {
                    LandscapeFrame(com.example.model.MainTab.WORKOUT, live = false) {
                        ActiveWorkout(state.copy(selectedPaletteId = 40,
                            permissionAccess = state.permissionAccess.copy(trainPilotWearEnabled = true))) {}
                    }
                }
            }
        }
        fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("workout_sticky_handover").assertDoesNotExist()
        val dock = bounds("active_workout_dock")
        val body = bounds("landscape_trailing")
        val timer = bounds("active_workout_elapsed")
        val previous = bounds("active_prev_exercise_btn")
        val finish = bounds("active_finish_menu_btn")
        val next = bounds("active_next_exercise_btn")
        assertTrue(body.bottom <= dock.top)
        assertTrue(timer.top >= dock.top && timer.right < previous.left)
        assertTrue(previous.right < finish.left && finish.right < next.left)
        assertTrue(kotlin.math.abs(timer.center.y - previous.center.y) < 16f)
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h393dp-land-xhdpi")
    fun landscapeStrength() {
        capture("landscape-strength") {
            LandscapeFrame(com.example.model.MainTab.WORKOUT) {
                ActiveWorkout(workout(phoneControls = true))
            }
        }
        val left = compose.onNodeWithTag("landscape_leading").fetchSemanticsNode().boundsInRoot
        val right = compose.onNodeWithTag("landscape_trailing").fetchSemanticsNode().boundsInRoot
        assertTrue(left.width > 0 && right.width > 0 && left.right <= right.left)
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h393dp-land-xhdpi")
    fun landscapeGps() {
        capture("landscape-gps") {
            TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(16)) {
                LandscapeFrame(com.example.model.MainTab.WORKOUT, elapsedSeconds = 18 * 60L + 36) { OutdoorDemo(true) }
            }
        }
        val owner = compose.onNodeWithTag("workout_control_owner").fetchSemanticsNode().boundsInRoot
        val clock = compose.onNodeWithTag("active_workout_elapsed").fetchSemanticsNode().boundsInRoot
        assertTrue(owner.right <= clock.left && owner.center.y in clock.top..clock.bottom)
        val map = compose.onNodeWithTag("outdoor_compact_map_viewport").fetchSemanticsNode().boundsInRoot
        val finish = compose.onNodeWithTag("gps_finish_workout_btn").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(map.height > 0 && map.right <= finish.left)
        compose.onNodeWithTag("outdoor_manual_distance_input").performScrollTo().assertIsDisplayed()
        assertTrue(finish == compose.onNodeWithTag("gps_finish_workout_btn").fetchSemanticsNode().boundsInRoot)
    }

    @Test fun p1HomeIdle() = capture("p1-home-idle") { HomeScreen(demoState(), strings, {}, {}, {}, {}, {}, {}, {}) }

    @Test fun p2HomeLiveBarWatchOwned() = capture("p2-home-livebar-watch-owned") { HomeWithLiveBar(workout(phoneControls = false)) }

    @Test fun p3HomeLiveBarPhoneOwned() = capture("p3-home-livebar-phone-owned") { HomeWithLiveBar(workout(phoneControls = true)) }

    @Test fun p4ActiveWorkoutWatchOwned() = capture("p4-active-workout-watch-owned") { ActiveWorkout(workout(phoneControls = false)) }

    @Test fun p5ActiveWorkoutPhoneOwned() = capture("p5-active-workout-phone-owned") { ActiveWorkout(workout(phoneControls = true)) }

    @Test fun p6ExerciseDetailWithStill() {
        val state = demoState()
        compose.setContent { TrainPilotTheme {
            PageBackground {
                ExerciseDetailScreen(state, onBack = {}, onOpenSettings = {}, onAddExerciseToWorkout = {}, onStartDemoWithExercise = {})
            }
        } }
        // The bundled movement still (assets) loads on Dispatchers.IO; wait for its caption, then capture.
        runCatching { compose.waitUntil(8_000) { compose.onAllNodesWithText("Mozdulatminta").fetchSemanticsNodes().isNotEmpty() } }
        // Muscle map loads asynchronously too ("Izomtérkép betöltése…"); give it the same chance.
        runCatching { compose.waitUntil(8_000) { compose.onAllNodesWithText("Izomtérkép betöltése…").fetchSemanticsNodes().isEmpty() } }
        val node = compose.onRoot().fetchSemanticsNode()
        val file = File(outDir, "p6-exercise-detail-still.png")
        compose.runOnIdle {
            val view = (node.root as ViewRootForTest).view
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            try {
                view.draw(Canvas(bitmap))
                file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { bitmap.recycle() }
        }
        assertTrue("p6 png missing", file.length() > 0)
    }

    @Test @Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
    fun outdoorCompact() = capture("outdoor-compact") { OutdoorDemo(false) }

    private fun painPreview(name: String, palette: Int, scale: Float) {
        val demo = workout(phoneControls = true).copy(currentSubScreen = com.example.model.SubScreen.ACTIVE_STRENGTH)
        val state = androidx.compose.runtime.mutableStateOf(demo)
        compose.setContent {
            TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(palette), scale) {
                val actions = com.example.ui.components.rememberActiveFeedback(state.value,
                    onNext = { error("Pain cannot advance the exercise") },
                    onEffort = { id, choice ->
                        state.value = demo.copy(exerciseFeedbackWorkoutId = demo.activeWorkoutId,
                            exerciseFeedbackChoices = mapOf(id to choice))
                    }, onNote = { _, _ -> }, onFinish = { error("Preview cannot finish a workout") })
                PageBackground { actions.editor() }
            }
        }
        val exercise = demo.activeWorkoutExercises[demo.activeExerciseIndex]
        val pain = compose.onNodeWithTag("active_feedback_${demo.activeWorkoutId}_${exercise.id}_pain")
        pain.performClick()
        // The dialog has its own Android window. Capture its root, not the editor behind it.
        writeFrame(name, compose.onNodeWithTag("active_pain_prompt").fetchSemanticsNode())
        for (tag in listOf("active_pain_finish", "active_pain_return")) {
            compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag("active_pain_return").performClick()
        compose.onNodeWithTag("active_pain_prompt").assertDoesNotExist()
        pain.assertIsSelected()
        pain.performClick()
        compose.onNodeWithTag("active_pain_prompt").assertDoesNotExist()
    }

    @Test fun painPetrol() = painPreview("pain-petrol", 16, 1f)

    @Test @Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
    fun painLightLarge() = painPreview("pain-light-large", 25, 1.6f)

    private fun queuePreview(name: String, palette: Int) = capture(name) {
        TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(palette)) {
            PageBackground {
                val model = TrainPilotViewModel()
                val items = com.repforge.app.data.db.TrainPilotDatabase.defaultExercises()
                    .take(18).map { model.mapExerciseEntity(it) }
                com.example.ui.screens.ExerciseLibraryScreen(
                    TrainPilotUiState(language = AppLanguage.HU, exercises = items, quickWorkoutQueue = items.take(1)),
                    {}, {}, {}, {}, {}
                )
            }
        }
    }

    @Test fun queueDark() = queuePreview("queue-dark", 16)
    @Test fun queueLight() = queuePreview("queue-light", 25)

    @Test fun homePetrol() = capture("home-petrol") {
        TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(16)) {
            PageBackground { HomeScreen(demoState(), strings, {}, {}, {}, {}, {}, {}, {}) }
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
    fun weeklyGoalsLarge() = capture("weekly-goals-large") {
        TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(16), 1.6f) {
            PageBackground {
                Box(Modifier.padding(12.dp)) { com.example.ui.screens.HealthWeeklyGoalsPanel(demoState()) }
            }
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
    fun summaryLarge() = capture("summary-large") {
        TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(16), 1.6f) {
            PageBackground {
                Box(Modifier.padding(12.dp)) {
                    androidx.compose.material3.Surface(shape = com.repforge.app.ui.theme.SoftShape(16.dp),
                        color = LocalTrainPilotPalette.current.surfaceCard) {
                        com.example.ui.screens.WorkoutStatGroup(
                            listOf("Időtartam" to "01:23:45", "Távolság" to "12,45 km", "Energia" to "750 kcal"))
                    }
                }
            }
        }
    }

    @Test fun outdoorReady() = capture("outdoor-ready") { OutdoorDemo(false) }
    @Test fun outdoorRunning() = capture("outdoor-running") { OutdoorDemo(true) }
    @Test fun outdoorLargeText() = capture("outdoor-large") { OutdoorDemo(false, 1.3f) }

    @Test
    fun outdoorLiquidAurora() {
        val scene = wallpaper(34, false)
        capture("outdoor-liquid-aurora") {
            androidx.compose.runtime.CompositionLocalProvider(LocalGlassScene provides scene) {
                OutdoorDemo(false, paletteId = 34)
            }
        }
        compose.onNodeWithTag("outdoor_compact_map_viewport").assertIsDisplayed()
        compose.onNodeWithTag("expand_map_fullscreen_btn").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("route_map_style_toggle").assertIsDisplayed()
        compose.onNodeWithTag("outdoor_metric_tile_2").assertIsDisplayed()
        compose.onNodeWithTag("gps_start_workout_btn").assertIsDisplayed()
    }

    @Test @Config(sdk = [34], qualifiers = "w852dp-h393dp-land-xhdpi")
    fun outdoorLiquidGoldLandscape() {
        val scene = wallpaper(40, true)
        capture("outdoor-liquid-gold-landscape") {
            androidx.compose.runtime.CompositionLocalProvider(LocalGlassScene provides scene) {
                OutdoorDemo(true, paletteId = 40)
            }
        }
        compose.onNodeWithTag("outdoor_landscape").assertIsDisplayed()
        val map = compose.onNodeWithTag("outdoor_compact_map_viewport").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val finish = compose.onNodeWithTag("gps_finish_workout_btn").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(map.right <= finish.left)
    }

    @Composable
    private fun OutdoorDemo(running: Boolean, font: Float = 1f, paletteId: Int = 16) {
        TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(paletteId), font) {
            PageBackground {
                val state = OutdoorGpsDisplay(
                    title = "Kültéri futás", status = if (running) "Élő GPS-jel (286 pont • ±4 m)" else "Indításra kész",
                    gpsEnabled = true, started = running, paused = false, elapsed = if (running) "18:36" else "00:00",
                    distance = if (running) "3,10 km" else "0,00 km", pace = if (running) "6:00 /km" else "— /km",
                    calories = "— kcal", heartRate = "♥ — bpm", pointCount = if (running) 286 else 0,
                    lapCount = 1, latestLap = "", error = "", motionId = if (running) "demo" else "",
                    motionEnabled = running, kmLap = if (running) "3 km · 5:55 /km" else "",
                    speed = if (running) outdoorSpeed(3.0, java.util.Locale.forLanguageTag("hu-HU")) else null
                )
                OutdoorGpsDashboard(state, strings, OutdoorGpsActions({}, {}, {}, {}, {}, {}, {}, {}, {}),
                    restSlot = { com.example.ui.screens.OutdoorRestToggle(AppLanguage.HU, false) {} }
                ) { modifier ->
                    Box(modifier) {
                        DemoMap(Modifier.fillMaxSize(), running)
                        if (LocalTrainPilotPalette.current.isLiquidGlass) {
                            com.example.ui.components.mapcontrols.MapAppearanceSelector(
                                appearance = com.repforge.app.data.store.MapAppearance.FOLLOW_APP,
                                onSelect = {},
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                outdoorLiquidControls = true
                            )
                        }
                    }
                }
            }
        }
    }

    /** Offline schematic, no Maps credentials or real location data in CI. */
    @Composable private fun DemoMap(modifier: Modifier, running: Boolean) {
        Box(modifier.clip(com.repforge.app.ui.theme.SoftShape(24.dp)).background(Color(0xff14212c))) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                fun pt(x: Float, y: Float) = Offset(size.width * x, size.height * y)
                fun line(a: Offset, b: Offset, color: Long, width: Float) =
                    drawLine(Color(color), a, b, width.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawOval(Color(0xff1a3731), pt(.52f, .22f), androidx.compose.ui.geometry.Size(size.width * .42f, size.height * .57f))
                for (i in -4..14) {
                    line(pt(i*.09f, 0f), pt(i*.09f-.20f,1f), 0xff263744, 1.5f)
                    line(pt(0f,i*.14f), pt(1f,i*.14f+.42f), 0xff263744, 1.5f)
                }
                line(pt(.55f,-.2f), pt(.21f,1.2f), 0xff123f59, 49f)
                for (y in listOf(.12f,.58f)) line(pt(0f,y), pt(1f,y+.31f), 0xff40505c, 4f)
                if (running) {
                    val route = listOf(pt(.22f,.65f),pt(.33f,.21f),pt(.51f,.28f),pt(.72f,.35f),
                        pt(.85f,.54f),pt(.79f,.82f),pt(.55f,.74f),pt(.62f,.44f))
                    route.zipWithNext().forEach { (a,b) -> line(a,b,0xff69edc2,4f) }
                    drawCircle(Color.White,5.dp.toPx(),route.first())
                    drawCircle(Color(0x4469edc2),14.dp.toPx(),route.last())
                    drawCircle(Color.White,7.dp.toPx(),route.last())
                    drawCircle(Color(0xff00a885),5.dp.toPx(),route.last())
                }
            }
            androidx.compose.material3.Text("DEMÓ", color = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
        }
    }
}
