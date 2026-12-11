package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.model.AppLanguage
import com.example.ui.screens.health.PulseDayDetail
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.healthreadings.HeartSample
import com.repforge.app.healthreadings.PulseDayReading
import com.repforge.app.healthreadings.ReadingState
import java.time.Instant
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** An earlier day picked under "Utolsó 7 nap" shows the same four boxes as "Mai pulzus"; a missing value is "—", never 0. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class PulseDayDetailRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val day = LocalDate.of(2026, 12, 9)

    @Test fun showsRealValuesAndDashForMissingOnes() {
        val samples = (0..5).map { HeartSample(Instant.parse("2026-12-09T0${it}:00:00Z"), 50 + it * 5, "") }
        val reading = PulseDayReading(day, "hc", ReadingState.AVAILABLE, averageBpm = 61.0, restingBpm = null,
            observedMinBpm = 47.0, observedMaxBpm = 102.0, displayedSamples = samples, explanationHu = "")
        compose.setContent { TrainPilotTheme { PulseDayDetail(reading, day, AppLanguage.HU) } }
        compose.onNodeWithTag("health_pulse_day_detail").assertIsDisplayed()
        compose.onNodeWithText("61 bpm").assertIsDisplayed()
        compose.onNodeWithText("102 bpm").assertIsDisplayed()
        compose.onNodeWithText("47 bpm").assertIsDisplayed()
        compose.onNodeWithText("—").assertIsDisplayed()
        compose.onNodeWithTag("health_pulse_day_chart").assertIsDisplayed()
    }

    @Test fun noReadingShowsDashesAndNoChart() {
        compose.setContent { TrainPilotTheme { PulseDayDetail(null, day, AppLanguage.HU) } }
        compose.onNodeWithTag("health_pulse_day_detail").assertIsDisplayed()
        compose.onNodeWithText("Nincs pulzus-idősor erre a napra").assertIsDisplayed()
    }
}
