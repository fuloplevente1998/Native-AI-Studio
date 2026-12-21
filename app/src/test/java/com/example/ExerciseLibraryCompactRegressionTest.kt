package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.components.ExerciseThumbCache
import com.example.ui.components.rememberExercisePoster
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import com.example.ui.theme.LocalTrainPilotPalette
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
import com.example.ui.viewmodel.addExerciseToWorkoutQueue
import com.example.ui.viewmodel.mapExerciseEntity
import com.example.ui.viewmodel.removeExerciseFromWorkoutQueue
import com.example.ui.viewmodel.selectLanguage

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1200dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ExerciseLibraryCompactRegressionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun largeFiltersHaveFullLabelsAndKeepViewControlsAccessible() {
        val exercise = ExerciseItem(id = "incline-db-press", nameHu = "Ferdepados nyomás",
            category = com.example.model.ExerciseCategory.CHEST, equipmentHu = "2 kézisúlyzó")
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) {
            Box(Modifier.width(320.dp)) {
                ExerciseLibraryScreen(TrainPilotUiState(language = AppLanguage.HU, exercises = listOf(exercise)),
                    onBack = {}, onOpenSettings = {}, onSearchQueryChange = {}, onSelectCategory = {}, onSelectExercise = {})
            }
        } }
        val row = compose.onNodeWithTag("exercise_library_row_incline-db-press").getUnclippedBoundsInRoot()
        for (part in listOf("name", "meta")) {
            val text = compose.onNodeWithTag("exercise_library_${part}_incline-db-press", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            assertTrue(part, row.right - text.right >= 12.dp)
        }
        val toggle = compose.onNodeWithTag("exercise_library_view_toggle", useUnmergedTree = true)
            .assertIsDisplayed().getUnclippedBoundsInRoot()
        for ((key, label) in listOf("exercise_muscle_toggle" to "Izomtérkép", "exercise_equipment_filter" to "Felszerelés")) {
            val filter = compose.onNodeWithTag(key).assertHasClickAction().assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(toggle.bottom <= filter.top && filter.bottom - filter.top >= 48.dp)
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertEquals(1, layout.lineCount)
            assertFalse(layout.didOverflowHeight || layout.isLineEllipsized(0))
            assertEquals(label.length, layout.getLineEnd(0, visibleEnd = true))
        }
    }

    @Test fun posterCacheEvictsByAllocatedBytesAndKeepsVisibleImagesUsable() {
        val small = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val large = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        val cache = ExerciseThumbCache(large.allocationByteCount)
        cache.put("list", small.asImageBitmap())
        cache.put("grid", large.asImageBitmap())
        assertNull(cache.get("list"))
        assertFalse(small.isRecycled)
        assertEquals(large.allocationByteCount, cache.size())
    }

    @Test fun reusedPosterSlotChangesResolutionAndClearsForCustomExercise() {
        var sample by mutableIntStateOf(4)
        var path by mutableStateOf<String?>("exercise-videos/bench-press/poster.webp")
        fun awaitWidth(width: Int) {
            // Read the committed semantics tree so Robolectric drains the paused UI looper
            // after both the sample change and the asynchronous decode.
            compose.waitUntil(5000) {
                compose.onAllNodesWithTag("poster-$width").fetchSemanticsNodes().size == 1
            }
        }
        compose.setContent {
            val image = rememberExercisePoster(path, sample)
            Box(Modifier.testTag("poster-${image?.width ?: 0}"))
        }
        awaitWidth(160)
        compose.runOnIdle { sample = 2 }
        awaitWidth(320)
        compose.runOnIdle { path = null }
        awaitWidth(0)
    }

    @Test fun equipmentFilterFollowsTheSaveResultEvenWhenGearTextStaysTheSame() {
        var complete: ((Boolean) -> Unit)? = null
        val state = TrainPilotUiState(language = AppLanguage.HU, userGearConfigured = true,
            userSelectedEquipmentHu = "Saját testsúly",
            exercises = listOf(ExerciseItem(id = "pushup", nameHu = "Fekvőtámasz", equipmentHu = "testsúly"),
                ExerciseItem(id = "leg-press", nameHu = "Lábtoló", equipmentHu = "gép")))
        compose.setContent {
            TrainPilotTheme {
                ExerciseLibraryScreen(state, onBack = {}, onOpenSettings = {}, onSearchQueryChange = {},
                    onSelectCategory = {}, onSelectExercise = {}, onSaveMyEquipment = { _, _, done -> complete = done })
            }
        }
        fun save(success: Boolean) {
            compose.onNodeWithTag("exercise_equipment_filter").performClick()
            compose.onNodeWithTag("exercise_equipment_MINE_edit", useUnmergedTree = true).performClick()
            compose.onNodeWithTag("my_equipment_location_Edzőterem").performScrollTo().performClick()
            compose.onNodeWithTag("my_equipment_save").performScrollTo().performClick()
            compose.runOnIdle { requireNotNull(complete)(success); complete = null }
        }
        save(false)
        compose.onNodeWithTag("exercise_equipment_filter").assertIsNotSelected()
        compose.onNodeWithTag("exercise_library_row_leg-press").assertIsDisplayed()
        save(true)
        compose.onNodeWithTag("exercise_equipment_filter").assertIsSelected()
        compose.onNodeWithTag("exercise_library_row_pushup").assertIsDisplayed()
        compose.onNodeWithTag("exercise_library_row_leg-press").assertDoesNotExist()
    }

    @Test fun abdominalSelectionShowsBundledCrunchAndKeepsTheBroaderCoreFilter() {
        val model = TrainPilotViewModel()
        val catalog = com.repforge.app.data.db.TrainPilotDatabase.defaultExercises()
            .filter { it.id in setOf("crunch", "plank") }.map { model.mapExerciseEntity(it) }
        assertEquals(2, catalog.size)
        assertEquals("Has", catalog.single { it.id == "crunch" }.localizedPrimaryMuscles(AppLanguage.HU))
        assertEquals("Törzs", catalog.single { it.id == "plank" }.localizedPrimaryMuscles(AppLanguage.HU))
        compose.setContent {
            TrainPilotTheme {
                ExerciseLibraryScreen(TrainPilotUiState(language = AppLanguage.HU, exercises = catalog),
                    onBack = {}, onOpenSettings = {}, onSearchQueryChange = {}, onSelectCategory = {}, onSelectExercise = {})
            }
        }
        compose.onNodeWithTag("exercise_muscle_toggle").performClick()
        compose.onNodeWithTag("exercise_muscle_ABS").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Has").assertIsDisplayed()
        compose.onNodeWithTag("exercise_muscle_close").performClick()
        compose.onNodeWithTag("exercise_muscle_toggle").assertTextEquals("Izomtérkép · Has")
        compose.onNodeWithTag("exercise_library_row_crunch").assertIsDisplayed()
        compose.onNodeWithTag("exercise_library_row_plank").assertDoesNotExist()
        compose.onNodeWithTag("exercise_muscle_toggle").performClick()
        compose.onNodeWithTag("exercise_muscle_CORE").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("exercise_muscle_close").performClick()
        compose.onNodeWithTag("exercise_library_row_crunch").assertIsDisplayed()
        compose.onNodeWithTag("exercise_library_row_plank").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w393dp-h760dp-mdpi")
    fun muscleDialogPreviewsSelectionWithoutClosingInBothThemes() {
        val chest = com.example.model.ExerciseCategory.CHEST
        val all = com.example.model.ExerciseCategory.ALL
        val exercise = ExerciseItem(id = "incline-db-press", nameHu = "Ferdepados nyomás",
            category = chest, equipmentHu = "2 kézisúlyzó", catalogMuscleKeys = listOf("chest", "triceps", "shoulders"))
        val other = ExerciseItem(id = "leg-curl", nameHu = "Lábhajlítás", category = com.example.model.ExerciseCategory.LEGS,
            equipmentHu = "lábhajlító gép", catalogMuscleKeys = listOf("legs"))
        var category by mutableStateOf(all)
        var paletteId by mutableIntStateOf(1)
        compose.setContent {
            TrainPilotTheme(com.example.ui.theme.TrainPilotPalettes.getById(paletteId)) {
                ExerciseLibraryScreen(
                    TrainPilotUiState(language = AppLanguage.HU, exercises = listOf(exercise, other),
                        selectedExerciseCategory = category),
                    onBack = {}, onOpenSettings = {}, onSearchQueryChange = {},
                    onSelectCategory = { category = it }, onSelectExercise = {}
                )
            }
        }
        listOf(1, 33).forEach { palette ->
            compose.runOnIdle { paletteId = palette }
            compose.onNodeWithTag("exercise_category_CHEST").assertDoesNotExist()
            // Jóváhagyott lista-terv: a sorban nincs "Segédizmok" sor, csak név + 1 sor adat.
            compose.onNodeWithTag("exercise_library_secondary_incline-db-press", useUnmergedTree = true).assertDoesNotExist()
            compose.onNodeWithTag("exercise_library_meta_incline-db-press", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_toggle").performClick()
            compose.onNodeWithTag("exercise_muscle_picker").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_CORE").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_UPPER_CHEST").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_ARMS").assertExists()
            compose.onNodeWithTag("exercise_muscle_GLUTES").assertExists()
            val preview = compose.onNodeWithTag("exercise_muscle_preview")
            fun previewPixels(): Triple<Int, Int, Int> {
                val node = preview.fetchSemanticsNode()
                val bounds = node.boundsInRoot
                return compose.runOnIdle {
                    val view = (node.root as ViewRootForTest).view
                    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    try {
                        view.draw(Canvas(bitmap))
                        val chestPixel = bitmap.getPixel((bounds.left + bounds.width * .241f).toInt(),
                            (bounds.top + bounds.height * .278f).toInt())
                        val outsideMask = bitmap.getPixel((bounds.left + bounds.width * .065f).toInt(),
                            (bounds.top + bounds.height * .068f).toInt())
                        val calf = bitmap.getPixel((bounds.left + bounds.width * .619f).toInt(),
                            (bounds.top + bounds.height * .778f).toInt())
                        Triple(chestPixel, outsideMask, calf)
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
            val unselectedPixels = if (palette == 1) previewPixels() else null
            compose.onNodeWithTag("exercise_muscle_CHEST").performClick().assertIsSelected()
            compose.onNodeWithContentDescription("Mell").assertIsDisplayed()
            if (unselectedPixels != null) {
                val selectedPixels = previewPixels()
                assertNotEquals("The pectoral region must be tinted", unselectedPixels.first, selectedPixels.first)
                assertEquals("Outside the chest mask must be untouched", unselectedPixels.second, selectedPixels.second)
            }
            compose.onNodeWithTag("exercise_muscle_UPPER_CHEST").performClick().assertIsSelected()
            compose.onNodeWithContentDescription("Felső mell").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_CALVES").performScrollTo().performClick().assertIsSelected()
            compose.onNodeWithContentDescription("Vádli").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_anatomy_full").assertIsDisplayed()
            if (unselectedPixels != null) {
                val calfPixels = previewPixels()
                assertEquals("Calf selection must preserve the chest image", unselectedPixels.first, calfPixels.first)
                assertNotEquals("The rear calf must be tinted", unselectedPixels.third, calfPixels.third)
            }
            compose.onNodeWithTag("exercise_muscle_TRICEPS").performScrollTo().performClick()
            compose.onNodeWithTag("exercise_muscle_TRICEPS").assertIsSelected()
            compose.onNodeWithContentDescription("Tricepsz").assertIsDisplayed()
            compose.onNodeWithTag("exercise_muscle_close").performClick()
            compose.onNodeWithTag("exercise_muscle_picker").assertDoesNotExist()
            compose.onNodeWithTag("exercise_muscle_toggle").assertIsSelected()
                .assertTextEquals("Izomtérkép · Tricepsz").assertIsDisplayed()
            compose.onNodeWithTag("exercise_library_row_incline-db-press").assertIsDisplayed()
            compose.onNodeWithTag("exercise_library_row_leg-curl").assertDoesNotExist()
            compose.onNodeWithTag("exercise_muscle_toggle").performClick()
            compose.onNodeWithTag("exercise_muscle_all").performScrollTo().performClick()
            compose.onNodeWithTag("exercise_muscle_all").assertIsSelected()
            compose.onNodeWithTag("exercise_muscle_close").performClick()
            compose.onNodeWithTag("exercise_muscle_toggle").assertIsNotSelected().assertTextEquals("Izomtérkép")
            compose.onNodeWithTag("exercise_library_row_leg-curl").assertIsDisplayed()
            compose.onNodeWithTag("exercise_equipment_filter").performClick()
            compose.onNodeWithTag("exercise_equipment_DUMBBELL").performClick()
            compose.onNodeWithTag("exercise_equipment_filter").assertIsSelected()
            compose.onNodeWithTag("exercise_library_row_leg-curl").assertDoesNotExist()
            compose.onNodeWithTag("exercise_equipment_filter").performClick()
            compose.onNodeWithTag("exercise_equipment_DUMBBELL").assertIsSelected()
            compose.onNodeWithTag("exercise_equipment_ALL").performClick()
            compose.onNodeWithTag("exercise_equipment_filter").assertIsNotSelected()

            val plus = compose.onNodeWithTag("exercise_library_add_custom_button", useUnmergedTree = true)
            val plusVisual = compose.onNodeWithTag("exercise_library_add_custom_button_visual", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            val closeVisual = compose.onNodeWithTag("subscreen_back_button_visual", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            // V1 icon capsule: flat themes are 58 dp wide, Liquid keeps 48 dp; the height target is 48 dp for both.
            plus.assertWidthIsEqualTo(if (com.example.ui.theme.TrainPilotPalettes.getById(palette).isLiquidGlass) 48.dp else 58.dp)
                .assertHeightIsEqualTo(48.dp)
            assertEquals(closeVisual.right - closeVisual.left, plusVisual.right - plusVisual.left)
            assertEquals(closeVisual.bottom - closeVisual.top, plusVisual.bottom - plusVisual.top)
        }
    }

    @Test fun ownFilterAndMenuOfferConfirmedDeletionOnlyForCustomExercises() {
        val builtIn = ExerciseItem(id = "builtin", nameHu = "Beépített")
        val custom = ExerciseItem(id = "custom", nameHu = "Saját mérés", isCustom = true)
        var deleted: String? = null
        compose.setContent {
            CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU)) {
                TrainPilotTheme {
                    ExerciseLibraryScreen(TrainPilotUiState(exercises = listOf(builtIn, custom)),
                        onBack = {}, onOpenSettings = {}, onSearchQueryChange = {}, onSelectCategory = {},
                        onSelectExercise = {}, onDeleteCustomExercise = { deleted = it })
                }
            }
        }
        compose.onNodeWithTag("exercise_library_more_builtin").performClick()
        compose.onNodeWithTag("exercise_library_delete_builtin").assertDoesNotExist()
        compose.onNodeWithTag("exercise_library_add_to_queue_builtin").performClick()
        compose.onNodeWithTag("exercise_library_custom_only").performClick()
        compose.onNodeWithTag("exercise_library_row_builtin").assertDoesNotExist()
        compose.onNodeWithTag("exercise_library_more_custom").performClick()
        compose.onNodeWithTag("exercise_library_delete_custom").performClick()
        compose.runOnIdle { assertNull(deleted) }
        compose.onNodeWithTag("custom_exercise_confirm_delete").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("custom", deleted) }
    }

    @Test fun longLocalizedTitlesAndActionsRemainUsableAtNarrowWidthsAndLargeText() {
        val exercise = ExerciseItem(
            id = "long", nameHu = "Bicepszhajlítás – kétkezes súlyzóval állva",
            nameEn = "Standing barbell biceps curl with both hands",
            nameDe = "Bizepscurls mit der Langhantel im Stehen",
            nameRo = "Flexii pentru biceps cu bara din picioare",
            category = com.example.model.ExerciseCategory.ARMS,
            equipmentHu = "Kétkezes rúd (súlyzórúd)", primaryMusclesHu = "Bicepsz"
        )
        val arnold = ExerciseItem(id = "arnold", nameHu = "Arnold-nyomás", nameDe = "Arnold-Drücken",
            equipmentHu = "2 kézisúlyzó", primaryMusclesHu = "Váll", category = com.example.model.ExerciseCategory.SHOULDERS)
        val bird = ExerciseItem(id = "bird", nameHu = "Bird dog – négykézláb ellentétes kar és láb", nameDe = "Bird Dog im Vierfüßlerstand",
            category = com.example.model.ExerciseCategory.CORE)
        val squat = ExerciseItem(id = "squat", nameHu = "Guggolás", nameDe = "Kniebeuge",
            category = com.example.model.ExerciseCategory.LEGS)
        var language by mutableStateOf(AppLanguage.HU)
        var width by mutableIntStateOf(320)
        var scale by mutableFloatStateOf(1f)
        var favorite by mutableStateOf(false)
        var queued by mutableStateOf(false)
        var selected: String? = null
        var mutationBusy by mutableStateOf(false)
        var started = 0
        var video: Pair<String, String?>? = null
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale),
                LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(language),
                LocalOpenExerciseVideo provides { name, id -> video = name to id }
            ) {
                TrainPilotTheme {
                    Box(Modifier.width(width.dp).background(LocalTrainPilotPalette.current.background)) {
                        ExerciseLibraryScreen(
                            state = TrainPilotUiState(language = language, exercises = listOf(exercise, arnold, bird, squat),
                                favoriteExerciseIds = if (favorite) setOf(exercise.id) else emptySet(),
                                libraryMutationBusy = mutationBusy,
                                quickWorkoutQueue = if (queued) listOf(exercise) else emptyList()),
                            onBack = {}, onOpenSettings = {}, onSearchQueryChange = {},
                            onSelectCategory = {}, onSelectExercise = { selected = it },
                            onToggleFavorite = { favorite = !favorite },
                            onAddExerciseToQueue = { queued = true }, onRemoveExerciseFromQueue = { queued = false },
                            onStartExerciseNow = { started++ }
                        )
                    }
                }
            }
        }
        for (w in listOf(320, 360)) for (font in listOf(1f, 1.5f)) for (lang in AppLanguage.entries) {
            compose.runOnIdle { width = w; scale = font; language = lang }
            val name = exercise.localizedName(lang)
            val node = compose.onNodeWithTag("exercise_library_name_long", useUnmergedTree = true)
            node.performScrollTo().assertTextEquals(name)
            val layouts = mutableListOf<TextLayoutResult>()
            val action = node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
            assertTrue(action.action!!.invoke(layouts))
            val layout = layouts.single()
            // Jóváhagyott terv: a név legfeljebb 2 (gombok alatt 3) sor, utána kipontozva; szó nem törik.
            assertTrue("Title too tall: $name", layout.lineCount <= 3)
            for (line in 0 until layout.lineCount - 1) {
                val end = layout.getLineEnd(line)
                if (end in 1 until name.length) {
                    assertFalse("Word split in $name at $end", name[end - 1].isLetter() && name[end].isLetter())
                }
            }
            for (tag in listOf("exercise_library_favorite_long", "exercise_library_start_now_long",
                "exercise_library_more_long")) {
                val control = compose.onNodeWithTag(tag).performScrollTo().assertIsEnabled()
                val hit = control.getUnclippedBoundsInRoot()
                assertTrue("$tag width", (hit.right - hit.left) >= 48.dp)
                assertTrue("$tag height", (hit.bottom - hit.top) >= 48.dp)

            }
            // Option B: primary Start + more button on one line; video/add live in the menu.
            compose.onNodeWithTag("exercise_video_btn_${name.hashCode()}").assertDoesNotExist()
            compose.onNodeWithTag("exercise_library_add_to_queue_long").assertDoesNotExist()
            val startBounds = compose.onNodeWithTag("exercise_library_start_now_long").getUnclippedBoundsInRoot()
            val moreBounds = compose.onNodeWithTag("exercise_library_more_long").getUnclippedBoundsInRoot()
            assertTrue("More button must follow Start", moreBounds.left >= startBounds.right - 1.dp)
            assertTrue("Start and more share a row", moreBounds.top < startBounds.bottom && startBounds.top < moreBounds.bottom)
            val group = compose.onNodeWithTag("exercise_library_actions_long", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(group.left <= startBounds.left && group.right >= moreBounds.right)
            val titleBounds = node.getUnclippedBoundsInRoot()
            assertTrue("Actions must not overlap the title", group.left >= titleBounds.right || group.top >= titleBounds.bottom)
            val meta = compose.onNodeWithTag("exercise_library_meta_long", useUnmergedTree = true)
            meta.assert(!hasText("${exercise.defaultSets}×${exercise.defaultReps}", substring = true))
        }
        // Capture the actual Compose fixture via the Android Canvas, without PixelCopy.
        for (lang in listOf(AppLanguage.HU, AppLanguage.DE)) {
            compose.runOnIdle { width = 360; scale = 1f; language = lang }
            val favoriteFilter = compose.onNodeWithTag("studio_library_favorites_only").assertIsDisplayed().getUnclippedBoundsInRoot()
            val own = compose.onNodeWithTag("exercise_library_custom_only").assertIsDisplayed().getUnclippedBoundsInRoot()
            val add = compose.onNodeWithTag("exercise_library_add_custom_button").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertEquals("Favorite and custom filters share the search row", favoriteFilter.top, own.top)
            assertTrue("The library add button stays in the title row", add.bottom <= favoriteFilter.top)
            assertTrue("All three controls keep their touch size",
                listOf(favoriteFilter, own, add).all { it.right - it.left >= 48.dp && it.bottom - it.top >= 48.dp })
            compose.onNodeWithTag("exercise_library_row_long").performScrollTo()
            val shortCard = compose.onNodeWithTag("exercise_library_row_arnold").performScrollTo()
                .getUnclippedBoundsInRoot()
            assertTrue("Short title card must stay compact: ${(shortCard.bottom - shortCard.top)}", (shortCard.bottom - shortCard.top) <= 70.dp)
            val title = compose.onNodeWithTag("exercise_library_name_arnold", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val actions = compose.onNodeWithTag("exercise_library_actions_arnold", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue("Short title and actions should be inline", title.right <= actions.left && title.bottom > actions.top)
            compose.onNodeWithTag("studio_library_favorites_only").assertIsDisplayed()
            compose.runOnIdle {
                val view = compose.activity.findViewById<View>(android.R.id.content)
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                val cropped = Bitmap.createBitmap(bitmap, 0, 0, minOf(360, bitmap.width), minOf(800, bitmap.height))
                val appDir = if (File("app/build.gradle.kts").exists()) File("app") else File(".")
                val output = File(appDir, "build/reports/tests/device-ui/exercise-picker-${lang.code}.png")
                output.parentFile!!.mkdirs()
                output.outputStream().use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
                cropped.recycle()
                bitmap.recycle()
            }
        }
        compose.runOnIdle { mutationBusy = true }
        compose.onNodeWithTag("exercise_library_favorite_long").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { mutationBusy = false }
        compose.onNodeWithTag("exercise_library_favorite_long").performClick().assertIsOn()
        compose.onNodeWithTag("exercise_library_more_long").performScrollTo().performClick()
        compose.onNodeWithTag("exercise_video_btn_${exercise.localizedName(language).hashCode()}").performClick()
        assertEquals(exercise.localizedName(language) to exercise.id, video)
        compose.onNodeWithTag("exercise_library_more_long").performScrollTo().performClick()
        compose.onNodeWithTag("exercise_library_add_to_queue_long").performClick()
        assertTrue(queued)
        compose.onNodeWithTag("exercise_library_start_now_long").performScrollTo().performClick()
        assertEquals(1, started)
        assertNull("Action segments must not trigger the details click", selected)
        compose.onNodeWithTag("exercise_library_name_long", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals(exercise.id, selected)
    }

    @Test fun queuedCheckRemovesOnlyItsExerciseUpdatesCountAndAllowsReaddingInEveryLanguage() {
        val model = TrainPilotViewModel()
        val exercises = model.uiState.value.exercises.take(3)
        assertEquals(3, exercises.size)
        var added = 0
        var removed = 0
        var otherActions = 0
        compose.setContent {
            val state by model.uiState.collectAsState()
            CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(state.language)) {
                TrainPilotTheme { Box(Modifier.width(360.dp)) {
                    ExerciseLibraryScreen(state.copy(exercises = exercises), onBack = {}, onOpenSettings = {},
                        onSearchQueryChange = {}, onSelectCategory = {}, onSelectExercise = { otherActions++ },
                        onStartExerciseNow = { otherActions++ },
                        onAddExerciseToQueue = { added++; model.addExerciseToWorkoutQueue(it) },
                        onRemoveExerciseFromQueue = { removed++; model.removeExerciseFromWorkoutQueue(it) })
                } }
            }
        }
        val ids = exercises.map { it.id }
        fun button(id: String): SemanticsNodeInteraction {
            compose.onNodeWithTag("exercise_library_more_$id").performScrollTo().performClick()
            return compose.onNodeWithTag("exercise_library_add_to_queue_$id")
        }
        for (language in AppLanguage.entries) {
            compose.runOnIdle { model.selectLanguage(language) }
            exercises.forEach { button(it.id).performClick() }
            compose.runOnIdle { assertEquals(ids, model.uiState.value.quickWorkoutQueue.map { it.id }) }
            val before = model.uiState.value
            val undoLabel = when (language) {
                AppLanguage.HU -> "Visszavonás az összeállításból"
                AppLanguage.EN -> "Remove from workout selection"
                AppLanguage.DE -> "Aus Trainingsauswahl entfernen"
                AppLanguage.RO -> "Elimină din selecția antrenamentului"
            }
            button(ids[1]).assertContentDescriptionEquals(undoLabel).performClick()
            compose.runOnIdle {
                val after = model.uiState.value
                assertEquals(listOf(ids[0], ids[2]), after.quickWorkoutQueue.map { it.id })
                assertEquals(before.programs, after.programs)
                assertEquals(before.activeWorkoutExercises, after.activeWorkoutExercises)
                assertEquals(before.activeSetsByExerciseId, after.activeSetsByExerciseId)
                assertEquals(before.activeSets, after.activeSets)
                val messageWord = when (language) {
                    AppLanguage.HU -> "eltávolítva"
                    AppLanguage.EN -> "removed"
                    AppLanguage.DE -> "entfernt"
                    AppLanguage.RO -> "eliminat"
                }
                assertTrue(after.statusBannerMessage.orEmpty().contains(messageWord))
                model.removeExerciseFromWorkoutQueue(ids[1])
                assertEquals("An already removed item is a no-op", after, model.uiState.value)
            }
            val countLabel = when (language) {
                AppLanguage.HU -> "2 gyakorlat"
                AppLanguage.EN -> "2 exercises"
                AppLanguage.DE -> "2 Übungen"
                AppLanguage.RO -> "2 exerciții"
            }
            compose.onNodeWithText(countLabel).assertExists()
            button(ids[1]).assertContentDescriptionEquals(when (language) {
                AppLanguage.HU -> "Hozzáadás az edzéshez"
                AppLanguage.EN -> "Add to workout"
                AppLanguage.DE -> "Zum Training hinzufügen"
                AppLanguage.RO -> "Adaugă la antrenament"
            }).performClick()
            compose.runOnIdle { assertEquals(listOf(ids[0], ids[2], ids[1]), model.uiState.value.quickWorkoutQueue.map { it.id }) }
            ids.forEach { button(it).performClick() }
            compose.runOnIdle { assertTrue(model.uiState.value.quickWorkoutQueue.isEmpty()) }
            compose.onNodeWithTag("exercise_library_start_queued_workout_button").assertDoesNotExist()
        }
        compose.runOnIdle {
            assertEquals(16, added)
            assertEquals(16, removed)
            assertEquals("Queue controls must not open details or start a workout", 0, otherActions)
        }
    }

    @Test fun longCatalogComposesViewportAndCanReachLastExercise() {
        val catalog = (0 until 200).map { ExerciseItem(id = "cache_$it", nameHu = "Gyakorlat $it") }
        var selected: String? = null
        compose.setContent {
            CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU)) {
                TrainPilotTheme {
                    ExerciseLibraryScreen(TrainPilotUiState(exercises = catalog),
                        onBack = {}, onOpenSettings = {}, onSearchQueryChange = {}, onSelectCategory = {},
                        onSelectExercise = { selected = it })
                }
            }
        }
        compose.onNodeWithTag("exercise_library_row_cache_0").assertExists()
        compose.onNodeWithTag("exercise_library_row_cache_199").assertDoesNotExist()
        compose.onNodeWithTag("exercise_library_scroll").performScrollToKey("cache_199")
        compose.onNodeWithTag("exercise_library_row_cache_199").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("cache_199", selected) }
    }
}
