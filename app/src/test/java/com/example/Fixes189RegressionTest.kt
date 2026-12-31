package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.components.GlassThemeAccess
import com.example.ui.components.LiquidGlassControl
import com.example.ui.components.LocalGlassThemeAccess
import com.example.ui.components.TrainPilotBottomTabBar
import com.example.ui.theme.GlassAwareScaffold
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.theme.glassBottomUnderlapRoute
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * FIXES 189: with the tabs at the bottom, the Liquid bar is the same slightly transparent glass as the header and the
 * page content runs under it. Only routes that reserve the bar's height at the end of their scroll do so.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes189RegressionTest {
    @get:Rule val compose = createComposeRule()

    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
    private val barHeight = 70.dp

    private class Measured(var bodyBottom: Dp = (-1).dp, var inset: Dp = (-1).dp)
    private class Route(val tab: MainTab, val sub: SubScreen, val barShown: Boolean)

    private val route = mutableStateOf(Route(MainTab.HOME, SubScreen.NONE, false))
    private val live = Measured()
    private var scaffoldShown = false

    /** setContent runs once per test; later routes are switched through state and re-measured. */
    private fun scaffold(tab: MainTab, sub: SubScreen, bottomBarShown: Boolean): Measured {
        live.bodyBottom = (-1).dp
        live.inset = (-1).dp
        if (!scaffoldShown) {
            scaffoldShown = true
            route.value = Route(tab, sub, bottomBarShown)
            compose.setContent {
                TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                    val current = route.value
                    GlassAwareScaffold(TrainPilotUiState(currentTab = current.tab, currentSubScreen = current.sub),
                        LocalTrainPilotPalette.current,
                        topBar = { Box(Modifier.fillMaxWidth().height(80.dp)) },
                        bottomBar = { Box(Modifier.fillMaxWidth().height(barHeight).testTag("fixture_bottom_bar")) },
                        bottomBarShown = current.barShown) { padding, _, _, bottomInset ->
                        live.bodyBottom = padding.calculateBottomPadding()
                        live.inset = bottomInset
                        Box(Modifier.fillMaxSize().testTag("fixture_body"))
                    }
                }
            }
        } else {
            compose.runOnIdle { route.value = Route(tab, sub, bottomBarShown) }
        }
        compose.waitForIdle()
        return Measured(live.bodyBottom, live.inset)
    }

    @Test fun onlyRoutesThatReserveTheBarHeightRunUnderTheBottomBar() {
        for (tab in listOf(MainTab.HOME, MainTab.WORKOUT, MainTab.HEALTH, MainTab.COACH))
            assertTrue(tab.name, glassBottomUnderlapRoute(tab, SubScreen.NONE))
        assertTrue(glassBottomUnderlapRoute(MainTab.HOME, SubScreen.SETTINGS_MAIN))
        assertTrue(glassBottomUnderlapRoute(MainTab.HEALTH, SubScreen.COACH_DETAIL))
        // Journal and Progress have local list chrome, Programs/Calendar a padded host, the rest are full pages.
        for (tab in listOf(MainTab.PROGRAMS, MainTab.PROGRESS, MainTab.LOG, MainTab.CALENDAR))
            assertFalse(tab.name, glassBottomUnderlapRoute(tab, SubScreen.NONE))
        for (sub in listOf(SubScreen.ACTIVE_STRENGTH, SubScreen.ACTIVE_TIMED, SubScreen.ACTIVE_BILATERAL, SubScreen.PROGRAMS_LIST))
            assertFalse(sub.name, glassBottomUnderlapRoute(MainTab.WORKOUT, sub))
    }

    @Test fun contentRunsUnderTheBottomBarOnReservingRoutesAndKeepsItsPaddedBodyElsewhere() {
        for ((tab, sub) in listOf(MainTab.HOME to SubScreen.NONE, MainTab.WORKOUT to SubScreen.NONE,
            MainTab.HEALTH to SubScreen.NONE, MainTab.COACH to SubScreen.NONE, MainTab.HOME to SubScreen.SETTINGS_MAIN)) {
            val under = scaffold(tab, sub, bottomBarShown = true)
            assertEquals("$tab/$sub body", 0f, under.bodyBottom.value, .5f)
            assertEquals("$tab/$sub reserved", barHeight.value, under.inset.value, .5f)
        }
    }

    @Test fun paddedRoutesAndAMissingBarKeepTheOldBodyPadding() {
        for ((tab, sub) in listOf(MainTab.PROGRAMS to SubScreen.NONE, MainTab.LOG to SubScreen.NONE,
            MainTab.PROGRESS to SubScreen.NONE, MainTab.WORKOUT to SubScreen.ACTIVE_STRENGTH)) {
            val padded = scaffold(tab, sub, bottomBarShown = true)
            assertEquals("$tab/$sub body", barHeight.value, padded.bodyBottom.value, .5f)
            assertEquals("$tab/$sub reserved", 0f, padded.inset.value, .5f)
        }
        // Tabs at the top: no bottom bar, nothing is reserved.
        val top = scaffold(MainTab.HOME, SubScreen.NONE, bottomBarShown = false)
        assertEquals(0f, top.inset.value, .5f)
        compose.onNodeWithTag("fixture_bottom_bar").assertExists()
    }

    @Test fun liquidBottomBarPaintsTheHeaderGlassBandAndFlatThemesDoNot() {
        var palette by mutableStateOf(35)
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(palette)) {
                Box(Modifier.width(400.dp)) { TrainPilotBottomTabBar(MainTab.HOME, SubScreen.NONE, strings) {} }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("bottom_bar_glass_background", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("glass_pill_row_background_0", useUnmergedTree = true).assertExists()
        compose.runOnIdle { palette = 1 }
        compose.waitForIdle()
        compose.onNodeWithTag("bottom_bar_glass_background", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("bottom_tab_bar").assertExists()
    }

    @Test fun everyScreenOnAReservingRouteKeepsTheBarHeightAtTheEndOfItsScroll() {
        fun src(path: String) = File("src/main/java/com/example/$path").readText()
        for (screen in listOf("ui/screens/HomeScreen.kt", "ui/screens/workout/WorkoutTabScreen.kt",
            "ui/screens/health/HealthTabScreen.kt", "ui/screens/settings/SettingsMainScreen.kt", "ui/screens/health/CoachDetailScreen.kt"))
            assertTrue(screen, src(screen).contains("LocalGlassBottomInset.current"))
        // The "more below" arrow and the floating workout bar / banner sit above the bar, not under it.
        assertTrue(src("ui/components/common/ScrollHelpers.kt").contains("indicatorBottomPadding + LocalGlassBottomInset.current"))
        val root = src("MainActivity.kt")
        assertTrue(root.contains("bottomBarShown = chrome.navAtBottom"))
        assertTrue(root.contains("WorkoutLiveHost(") && root.contains("glassBottomInset = glassBottomInset"))
        val live = src("ui/components/ActiveWorkoutLiveBar.kt")
        assertTrue(live.contains("66.dp else 14.dp) + glassBottomInset"))
        assertTrue(live.contains("top = glassTopInset + 4.dp, bottom = glassBottomInset + 4.dp"))
        assertTrue(root.contains(".padding(bottom = glassBottomInset)"))
    }

    @Test fun liquidControlHasACompactPreviewAndNoOwnBackgroundPicker() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                CompositionLocalProvider(LocalGlassThemeAccess provides GlassThemeAccess(50, {}, {})) {
                    Box(Modifier.width(400.dp)) { LiquidGlassControl(AppLanguage.HU, 35) }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("liquid_glass_clarity").assertExists()
        compose.onNodeWithTag("liquid_glass_preview").assertExists().assertHeightIsEqualTo(92.dp)
        compose.onNodeWithTag("liquid_glass_backdrop").assertDoesNotExist()
        compose.onNodeWithTag("liquid_glass_backdrop_pick").assertDoesNotExist()
        compose.onNodeWithTag("liquid_glass_backdrop_remove").assertDoesNotExist()
        compose.onNodeWithText("Háttérkép választása").assertDoesNotExist()
        compose.onNodeWithText("Élő üvegelőnézet").assertExists()
    }

    @Test fun theOwnBackgroundImageFunctionIsGoneFromTheUiAndTheRootWhileStoredDataIsKept() {
        fun src(path: String) = File("src/main/java/$path").readText()
        val control = src("com/example/ui/components/common/LiquidGlassControl.kt")
        assertFalse(control.contains("pickBackdrop"))
        assertFalse(control.contains("Háttérkép választása"))
        val root = src("com/repforge/app/MainActivity.kt")
        assertFalse(root.contains("pickBackdrop"))
        assertFalse(root.contains("backdropOperation"))
        // A photo saved earlier is neither drawn nor deleted: the scene host gets no image, and the store / backup
        // plumbing stays, so old backups and the private file keep round-tripping (GlassBackdropStore2809Test).
        assertTrue(root.contains("GlassSceneHost(\"\", { null })"))
        assertTrue(src("com/repforge/app/GlassBackdropImages.kt").contains("PORTABLE_KEY"))
    }
}
