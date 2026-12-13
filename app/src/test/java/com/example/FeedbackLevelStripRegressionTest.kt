package com.example

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.layout.Column
import com.example.ui.components.FeedbackLevelStrip
import com.example.ui.components.FeedbackSummaryHeader
import com.example.ui.components.feedbackLevel
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeedbackLevelStripRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun levelsMapToUnchangedStoredKeysAndPainIsNotALevel() {
        assertEquals(listOf(1, 2, 3, 4, 5, 0), listOf("easy", "light", "right", "challenging", "hard", "pain").map(::feedbackLevel))
        assertEquals(3, feedbackLevel("good"))
    }

    @Test fun oneRowSelectsStoredKeyAndShowsTheNameBelow() {
        val effort = mutableStateOf<String?>(null)
        compose.setContent { TrainPilotTheme { FeedbackLevelStrip(effort.value, "hu", true, { effort.value = it }, "fb") } }
        listOf("easy", "light", "right", "challenging", "hard", "pain").forEach { compose.onNodeWithTag("fb_$it").assertExists() }
        compose.onNodeWithTag("fb_challenging").performClick()
        compose.onNodeWithTag("fb_challenging").assertIsSelected()
        compose.onNodeWithTag("fb_selected_label").assertTextEquals("Nehéz")
        compose.onNodeWithTag("fb_pain").performClick()
        compose.runOnIdle { assertEquals("pain", effort.value) }
        compose.onNodeWithTag("fb_selected_label").assertTextEquals("Fájdalom")
    }

    @Test fun collapsedHeaderShowsDashUntilAnsweredThenNameAndOpensTheStrip() {
        val effort = mutableStateOf<String?>(null)
        val open = mutableStateOf(false)
        compose.setContent { TrainPilotTheme { Column {
            FeedbackSummaryHeader("Edzés visszajelzés", effort.value, "hu", open.value, { open.value = !open.value }, "fbh")
            if (open.value) FeedbackLevelStrip(effort.value, "hu", true, { effort.value = it }, "fb", toggleClear = true)
        } } }
        compose.onNodeWithTag("fbh_summary", useUnmergedTree = true).assertTextEquals("—")
        compose.onNodeWithTag("fb_hard").assertDoesNotExist()
        compose.onNodeWithTag("fbh_toggle").performClick()
        compose.onNodeWithTag("fb_hard").performClick()
        compose.runOnIdle { assertEquals("hard", effort.value) }
        compose.onNodeWithTag("fbh_summary", useUnmergedTree = true).assertTextEquals("Túl nehéz")
        compose.onNodeWithTag("fb_pain").performClick()
        compose.onNodeWithTag("fbh_summary", useUnmergedTree = true).assertTextEquals("Fájdalom")
        compose.onNodeWithTag("fb_pain").performClick()
        compose.runOnIdle { assertNull(effort.value) }
        compose.onNodeWithTag("fbh_summary", useUnmergedTree = true).assertTextEquals("—")
        compose.onNodeWithTag("fbh_toggle").performClick()
        compose.onNodeWithTag("fb_hard").assertDoesNotExist()
    }
}
