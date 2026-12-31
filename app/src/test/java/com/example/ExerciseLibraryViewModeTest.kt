package com.example

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.ExerciseLibraryViewMode
import com.example.ui.screens.exerciseLibraryViewStore
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1200dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ExerciseLibraryViewModeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temp = TemporaryFolder()

    /** A felület a tartós nézetválasztást a processz-szintű DataStore-ban tartja; a rács ne szivárogjon a többi tesztbe. */
    @After fun resetPersistedViewMode() = runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.ui.screens.saveLibraryViewMode(context.exerciseLibraryViewStore(), ExerciseLibraryViewMode.LIST)
    }

    @Test fun parseDefaultsToListAndGridFallsBackToOneColumnAtLargeText() {
        assertEquals(ExerciseLibraryViewMode.LIST, ExerciseLibraryViewMode.parse(null))
        assertEquals(ExerciseLibraryViewMode.LIST, ExerciseLibraryViewMode.parse("bogus"))
        assertEquals(ExerciseLibraryViewMode.GRID, ExerciseLibraryViewMode.parse("GRID"))
        assertEquals(2, ExerciseLibraryViewMode.gridColumns(1.0f))
        assertEquals(2, ExerciseLibraryViewMode.gridColumns(1.29f))
        assertEquals(1, ExerciseLibraryViewMode.gridColumns(1.3f))
        assertEquals(1, ExerciseLibraryViewMode.gridColumns(1.8f))
        assertEquals(2, ExerciseLibraryViewMode.gridColumns(1f, 375f))
        assertEquals(3, ExerciseLibraryViewMode.gridColumns(1f, 376f))
        assertEquals(4, ExerciseLibraryViewMode.gridColumns(1f, 498f))
        assertEquals(1, ExerciseLibraryViewMode.gridColumns(1.3f, 510f))
    }

    @Test fun chosenViewIsDurablyStoredAndReadBack() = runBlocking {
        val file = temp.newFile("view.preferences_pb").also { it.delete() }
        val firstScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        val store = PreferenceDataStoreFactory.create(scope = firstScope, produceFile = { file })
        assertEquals(ExerciseLibraryViewMode.LIST, com.example.ui.screens.libraryViewModeFlow(store).first())
        com.example.ui.screens.saveLibraryViewMode(store, ExerciseLibraryViewMode.GRID)
        // A second DataStore on the same file is only legal after the first one is closed.
        firstScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelAndJoin()
        val secondScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        val reopened = PreferenceDataStoreFactory.create(scope = secondScope, produceFile = { file })
        assertEquals(ExerciseLibraryViewMode.GRID, com.example.ui.screens.libraryViewModeFlow(reopened).first())
        secondScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelAndJoin()
    }

    @Test fun gridShowsEveryExerciseWithItsControlsAndTheChoiceSurvivesRecomposition() {
        val custom = ExerciseItem(id = "own", nameHu = "Saját gyakorlat", isCustom = true)
        val builtin = ExerciseItem(id = "arnold-press", nameHu = "Arnold-nyomás", equipmentHu = "2 kézisúlyzó")
        var started = 0
        var favorite = 0
        var scale by mutableFloatStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale),
                LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU)
            ) { TrainPilotTheme { Box(Modifier.width(360.dp)) {
                ExerciseLibraryScreen(
                    TrainPilotUiState(language = AppLanguage.HU, exercises = listOf(custom, builtin)),
                    onBack = {}, onOpenSettings = {}, onSearchQueryChange = {}, onSelectCategory = {},
                    onSelectExercise = {}, onStartExerciseNow = { started++ }, onToggleFavorite = { favorite++ })
            } } }
        }
        // Alapértelmezett lista: minden sorban van kép (a sajátnál ikon) és nincs darabszám-sor.
        for (id in listOf("own", "arnold-press")) compose.onNodeWithTag("exercise_library_thumb_$id", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("2 gyakorlat").assertDoesNotExist()
        compose.onNodeWithTag("exercise_library_view_toggle").assertExists()
        compose.onNodeWithTag("exercise_library_view_grid").performClick()
        compose.waitUntil(5_000) {
            val a = compose.onAllNodesWithTag("exercise_library_row_own").fetchSemanticsNodes()
            val b = compose.onAllNodesWithTag("exercise_library_row_arnold-press").fetchSemanticsNodes()
            a.isNotEmpty() && b.isNotEmpty() && a[0].boundsInRoot.top == b[0].boundsInRoot.top
        }
        for (id in listOf("own", "arnold-press")) {
            compose.onNodeWithTag("exercise_library_thumb_$id", useUnmergedTree = true).assertExists()
            compose.onNodeWithTag("exercise_library_name_$id", useUnmergedTree = true).assertExists()
            for (control in listOf("favorite", "more", "start_now")) {
                val bounds = compose.onNodeWithTag("exercise_library_${control}_$id").assertExists().getUnclippedBoundsInRoot()
                assertTrue("$control width", bounds.right - bounds.left >= 48.dp)
                assertTrue("$control height", bounds.bottom - bounds.top >= 48.dp)
            }
        }
        compose.onNodeWithTag("exercise_library_start_now_arnold-press").performClick()
        compose.onNodeWithTag("exercise_library_favorite_arnold-press").performClick()
        assertEquals(1, started)
        assertEquals(1, favorite)
        // Rács egy oszlopa: nagy betűnél a két kártya egymás alatt van.
        val twoCols = listOf("own", "arnold-press").map { compose.onNodeWithTag("exercise_library_row_$it").getUnclippedBoundsInRoot() }
        assertEquals(twoCols[0].top, twoCols[1].top)
        compose.runOnIdle { scale = 1.5f }
        compose.waitForIdle()
        val oneCol = listOf("own", "arnold-press").map { compose.onNodeWithTag("exercise_library_row_$it").getUnclippedBoundsInRoot() }
        assertTrue("One column at large text", oneCol[1].top >= oneCol[0].bottom)
    }
}
