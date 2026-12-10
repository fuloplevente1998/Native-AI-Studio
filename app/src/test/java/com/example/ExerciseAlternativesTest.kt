package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.model.AlternativeFilter
import com.example.model.ExerciseItem
import com.example.model.exerciseAlternatives
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

private fun ex(id: String, equipment: String, keys: List<String>, timed: Boolean = false) =
    ExerciseItem(id = id, nameHu = id, equipmentHu = equipment, catalogMuscleKeys = keys, isTimed = timed)

/** Csere mód alternatívák: katalógus-alapú ajánlás, megerősítés csere előtt. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ExerciseAlternativesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val goblet = ex("goblet", "1 kézisúlyzó", listOf("legs", "glutes"))
    private val pool = listOf(
        goblet,
        ex("bodyweight", "Saját testsúly", listOf("legs", "glutes")),
        ex("dbsquat", "2 kézisúlyzó", listOf("legs", "glutes", "core")),
        ex("curl", "2 kézisúlyzó", listOf("biceps")),
        ex("plank", "Saját testsúly", listOf("legs"), timed = true),
        ex("inworkout", "Saját testsúly", listOf("legs"))
    )

    @Test fun alternativesShareThePrimaryMuscleAndSkipTheCurrentTimedAndAlreadyPlannedOnes() {
        val ids = exerciseAlternatives(goblet, pool, setOf("inworkout"), AlternativeFilter.SAME_MUSCLE).map { it.id }
        assertEquals(listOf("bodyweight", "dbsquat"), ids.sorted())
        assertTrue("goblet" !in ids && "curl" !in ids && "plank" !in ids && "inworkout" !in ids)
    }

    @Test fun equipmentFiltersNarrowTheSameMuscleList() {
        val bodyweight = exerciseAlternatives(goblet, pool, emptySet(), AlternativeFilter.NO_EQUIPMENT).map { it.id }
        assertEquals(listOf("bodyweight", "inworkout"), bodyweight.sorted())
        val same = exerciseAlternatives(goblet, pool.map { if (it.id == "dbsquat") it.copy(equipmentHu = "1 kézisúlyzó") else it },
            emptySet(), AlternativeFilter.SAME_EQUIPMENT).map { it.id }
        assertEquals(listOf("dbsquat"), same)
    }

    @Test fun noPrimaryMuscleMeansNoGuessedAlternatives() {
        val unknown = ExerciseItem(id = "u", nameHu = "u", primaryMusclesHu = "", catalogMuscleKeys = emptyList())
        assertTrue(exerciseAlternatives(unknown, pool + unknown.copy(id = "v"), emptySet(), AlternativeFilter.SAME_MUSCLE).isEmpty())
    }

    @Test fun pickingAnAlternativeAsksForConfirmationAndOnlyThenReplaces() {
        var started: ExerciseItem? = null
        val state = TrainPilotUiState(exercises = pool, activeWorkoutExercises = listOf(goblet), activeExerciseIndex = 0, exerciseSwapMode = true)
        compose.setContent { TrainPilotTheme {
            ExerciseLibraryScreen(state, {}, {}, {}, {}, {}, onStartExerciseNow = { started = it })
        } }
        compose.onNodeWithTag("exercise_alternatives").assertExists()
        compose.onNodeWithTag("exercise_alternative_bodyweight").performClick()
        compose.runOnIdle { assertEquals(null, started) }
        compose.onNodeWithTag("exercise_library_confirm_swap").performClick()
        compose.runOnIdle { assertEquals("bodyweight", started?.id) }
    }

    @Test fun detailPageAlternativesStartCollapsedOpenOnTapAndOpenTheChosenDetail() {
        var opened: ExerciseItem? = null
        val state = TrainPilotUiState(exercises = pool, selectedExerciseId = "goblet")
        compose.setContent { TrainPilotTheme {
            ExerciseDetailScreen(state, onBack = {}, onOpenSettings = {}, onAddExerciseToWorkout = {},
                onStartDemoWithExercise = {}, onOpenAlternative = { opened = it })
        } }
        compose.onNodeWithTag("exercise_alternatives").assertExists()
        compose.onNodeWithTag("exercise_alternative_bodyweight").assertDoesNotExist()
        compose.onNodeWithTag("exercise_alternatives_toggle").performClick()
        compose.onNodeWithTag("exercise_alternative_bodyweight").performClick()
        compose.runOnIdle { assertEquals("bodyweight", opened?.id) }
    }

    @Test fun alternativesDoNotAppearOutsideSwapMode() {
        val state = TrainPilotUiState(exercises = pool, activeWorkoutExercises = listOf(goblet), exerciseSwapMode = false)
        compose.setContent { TrainPilotTheme { ExerciseLibraryScreen(state, {}, {}, {}, {}, {}) } }
        compose.onNodeWithTag("exercise_alternatives").assertDoesNotExist()
    }

    /** Jóváhagyott lista-terv: minden sorban van kép, nagy betűnél is (csak a szó kitörését megelőző szélsőséges eset marad ki). */
    @Test fun rowsShowAPosterThumbnailAtNormalAndLargeText() {
        var width by androidx.compose.runtime.mutableStateOf(420)
        var scale by androidx.compose.runtime.mutableStateOf(1f)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    androidx.compose.ui.platform.LocalDensity.current.density, scale)
            ) {
                TrainPilotTheme {
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.width(width.dp)) {
                        ExerciseLibraryScreen(TrainPilotUiState(exercises = pool), {}, {}, {}, {}, {})
                    }
                }
            }
        }
        compose.onNodeWithTag("exercise_library_thumb_goblet", useUnmergedTree = true).assertExists()
        compose.runOnIdle { scale = 1.5f }
        compose.onNodeWithTag("exercise_library_thumb_goblet", useUnmergedTree = true).assertExists()
    }
}
