package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.screens.ExternalWorkoutFilters
import com.example.ui.screens.ExternalWorkoutImportPanel
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.HealthJournalStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class ExternalWorkoutFiltersRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun healthImportEntryOpensTheSharedDialogInNormalAndLiquidThemes() {
        var paletteId by mutableIntStateOf(25)
        compose.setContent {
            TrainPilotTheme(TrainPilotPalettes.getById(paletteId)) {
                ExternalWorkoutImportPanel(AppLanguage.HU, enabled = true, samsungEnabled = false)
            }
        }
        compose.onNodeWithTag("external_workout_import").performClick()
        for (id in listOf(25, 1, 33)) {
            compose.runOnIdle { paletteId = id }
            compose.onNodeWithTag("external_workout_dialog").assertIsDisplayed()
            compose.onNodeWithTag("external_workout_list").assertIsDisplayed()
            compose.onNodeWithTag("external_workout_close").assertIsDisplayed()
        }
    }

    @Test fun selectedFiltersStaySelectedAndDoNotReloadOnRepeatedTap() {
        var paletteId by mutableIntStateOf(1)
        var provider by mutableStateOf(HealthJournalStore.HC)
        var days by mutableLongStateOf(7L)
        var samsung by mutableStateOf(true)
        var busy by mutableStateOf(false)
        var changes = 0
        compose.setContent {
            TrainPilotTheme(TrainPilotPalettes.getById(paletteId)) {
                Box(Modifier.width(320.dp)) {
                    ExternalWorkoutFilters(AppLanguage.HU, provider, days, samsung, busy,
                        onProvider = { provider = it; changes++ },
                        onDays = { days = it; changes++ })
                }
            }
        }
        for (id in listOf(1, 33)) {
            compose.runOnIdle { paletteId = id; provider = HealthJournalStore.HC; days = 7L; changes = 0 }
            compose.onNodeWithTag("external_provider_hc").assertIsSelected().assertIsEnabled().performClick()
            compose.onNodeWithTag("external_days_7").assertIsSelected().assertIsEnabled().performClick()
            compose.runOnIdle { assertEquals(0, changes) }
            compose.onNodeWithTag("external_provider_samsung").performClick().assertIsSelected()
            compose.onNodeWithTag("external_days_30").performClick().assertIsSelected()
            compose.runOnIdle { assertEquals(2, changes); busy = true }
            compose.onNodeWithTag("external_days_7").assertIsNotEnabled()
            compose.onNodeWithTag("external_provider_samsung").assertIsSelected().assertIsNotEnabled()
            compose.runOnIdle { busy = false }
        }
        compose.runOnIdle { samsung = false; provider = HealthJournalStore.HC }
        compose.onNodeWithTag("external_provider_samsung").assertDoesNotExist()
        compose.onNodeWithTag("external_provider_hc").assertIsSelected().assertIsEnabled()
    }
}
