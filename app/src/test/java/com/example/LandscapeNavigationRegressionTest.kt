package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.components.TrainPilotGlobalTopHeaderAndNav
import com.example.ui.components.useLandscapePanes
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w852dp-h393dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class LandscapeNavigationRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun narrowWindowsAndLargeTextKeepOneReadableColumn() {
        assertTrue(useLandscapePanes(680.dp, 340.dp, 1f))
        assertFalse(useLandscapePanes(679.dp, 340.dp, 1f))
        assertFalse(useLandscapePanes(852.dp, 393.dp, 1.6f))
        assertFalse(useLandscapePanes(720.dp, 960.dp, 1f))
        assertTrue(useLandscapePanes(1120.dp, 520.dp, 1.6f))
    }

    @Test fun navigationUsesOneRowWhileWideAndKeepsSelectionAcrossReflow() {
        var width by mutableStateOf(820.dp)
        var selected by mutableStateOf(MainTab.HOME)
        var bottom by mutableStateOf(false)
        var edits = 0
        compose.setContent {
            TrainPilotTheme {
                Box(Modifier.width(width)) {
                    TrainPilotGlobalTopHeaderAndNav(selected, SubScreen.NONE, AppLanguage.HU, 1,
                        TrainPilotStrings.forLanguage(AppLanguage.HU), { selected = it }, { _, _ -> },
                        {}, {}, {}, navAtBottom = bottom, onCustomize = { edits++ })
                }
            }
        }
        fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val brand = bounds("top_bar_brand_home")
        val tabs = bounds("top_nav_row")
        assertTrue(tabs.left >= brand.right && tabs.right <= bounds("top_bar_customize_button").left)
        assertTrue(tabs.center.y in brand.top..brand.bottom)
        compose.onNodeWithTag("top_nav_health").assertWidthIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("top_bar_customize_button").performClick()
        compose.runOnIdle {
            assertEquals(MainTab.HEALTH, selected)
            assertEquals(1, edits)
            width = 380.dp
        }
        compose.onNodeWithTag("landscape_inline_tabs").assertDoesNotExist()
        assertTrue(bounds("top_nav_row").top >= bounds("top_bar_brand_home").bottom)
        compose.runOnIdle { width = 820.dp; bottom = true }
        compose.onNodeWithTag("top_nav_row").assertDoesNotExist()
        compose.onNodeWithTag("top_bar_settings_button").assertIsDisplayed()
        compose.runOnIdle { assertEquals(MainTab.HEALTH, selected) }
    }
}
