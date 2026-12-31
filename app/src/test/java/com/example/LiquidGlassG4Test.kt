package com.example

import androidx.compose.ui.graphics.Color
import com.example.model.SubScreen
import com.example.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Integration contracts for the G4 screen paint migration; device acceptance is separate. */
class LiquidGlassG4Test {
    private fun source(path: String) = File("src/main/java/com/example/$path").readText()

    @Test fun fixedListChromeUsesTheApprovedOpticsOnlyWithLocalCapture() {
        val material = source("ui/theme/GlassContentBackdrop.kt")
            .substringAfter("internal fun Modifier.pinnedListGlassMaterial(")
            .substringBefore("@Composable")
        assertTrue(material.contains("LocalPinnedGlassChrome.current.forThisWindow()"))
        assertTrue(material.contains("LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current"))
        assertTrue(material.contains("glassHeaderMaterial(palette, shape, showRim = showRim)"))
        assertTrue(material.contains("else paletteGradientChrome(palette, shape, showRim = showRim)"))
        for (path in listOf("ui/screens/log/LogTabScreen.kt",
            "ui/components/StudioHealthMetricsBrowser.kt", "ui/screens/workout/ExerciseLibraryScreen.kt",
            "ui/screens/workout/ProgramsListScreen.kt", "ui/components/StudioCoachDomainPanels.kt")) {
            val file = source(path)
            assertTrue(path, file.contains("localWindow = true"))
            assertTrue(path, file.contains(".pinnedListGlassMaterial("))
            assertFalse(path, file.substringAfter("GlassScrollChrome(").substringBefore("top = {").contains("enabled = false"))
        }
        assertTrue(source("ui/screens/StudioStatisticsScreen.kt").contains("protectScrollingContent = true"))
    }

    @Test fun migratedPanelAndTilePaintDoesNotChangeLegacyThemes() {
        val custom = requireNotNull(resolveCustomTheme(
            CustomThemeDraft.fromStyle(CustomThemeStyle.CONTRAST, "G4"), newCustomThemeKey())).palette
        for (p in TrainPilotPalettes.allPalettes + custom) {
            for (legacy in listOf(p.surfaceCard, p.surfaceElevated, p.background.copy(alpha = .55f), p.primary)) {
                assertEquals(legacy, p.glassCardFill(legacy))
                assertEquals(legacy, p.glassTile(legacy, elevated = true))
            }
        }
        for (p in LiquidGlassPalettes.all) {
            assertEquals(Color.Transparent, p.glassCardFill(p.surfaceCard))
            assertTrue(p.glassTile(p.surfaceCard, elevated = true).alpha < 1f)
        }
    }

    @Test fun measuringScreensUseSharedBackdropAndKeepExpensiveOpticsOff() {
        for ((file, screen) in listOf(
            "measure/ActiveStrengthWorkoutScreen.kt" to SubScreen.ACTIVE_STRENGTH,
            "measure/ActiveTimedWorkoutScreen.kt" to SubScreen.ACTIVE_TIMED,
            "measure/ActiveBilateralWorkoutScreen.kt" to SubScreen.ACTIVE_BILATERAL,
            "OutdoorGpsDashboard.kt" to SubScreen.ACTIVE_OUTDOOR_GPS
        )) {
            assertFalse(glassOpticsEnabledFor(screen))
            assertTrue(file, source("ui/screens/$file").contains("trainPilotScreenBackdrop(palette)"))
        }
        // The rest dock sits inside the bottom bar and keeps its opaque paint; the fixed bars are near-opaque glass (#631).
        for ((file, material) in listOf("StudioRestTimerDock.kt" to ".paletteGradientChrome(palette,",
                "StudioWorkoutHandoverBar.kt" to ".stickyBarGlass(palette,")) {
            val text = source("ui/components/$file")
            assertTrue(file, text.contains(material))
            assertFalse(file, text.contains("Modifier.glassHeaderMaterial(palette"))
        }
        for (file in listOf("Strength", "Timed", "Bilateral")) {
            val screen = source("ui/screens/measure/Active${file}WorkoutScreen.kt")
            assertTrue(file, screen.contains(".stickyBarGlass(palette,"))
            // Landscape panes run under the shared bar as well.
            assertFalse(file, screen.contains("enabled = !splitWorkout"))
        }
        val sticky = source("ui/theme/GlassContentBackdrop.kt").substringAfter("internal fun Modifier.stickyBarGlass(")
            .substringBefore("@Composable")
        assertTrue(sticky.contains("return paletteGradientChrome(palette, shape)"))
        assertTrue(sticky.contains("pinnedRefraction = true"))
        for (clarity in listOf(0, 50, 100)) assertTrue(com.example.ui.theme.stickyBarShadeAlpha(clarity) in .8f.. .9f)
        val shared = source("ui/theme/GlassSurfaces.kt").substringAfter("internal fun Modifier.paletteGradientChrome(")
        assertTrue(shared.contains("if (!palette.isLiquidGlass) return this"))
        assertTrue(shared.contains("showRim: Boolean = true"))
        assertTrue(shared.contains("background(brush, shape).then(if (showRim)"))
        assertTrue(shared.contains("Modifier.trainPilotGlassRim(palette, shape, GlassMaterialRole.Performance) else Modifier)"))
        assertFalse(shared.contains("kyantGlass("))
        for (p in LiquidGlassPalettes.all) {
            assertTrue(com.example.ui.theme.paletteChromeStops(p).distinct().size > 1)
        }
        assertTrue(glassOpticsEnabledFor(SubScreen.NONE))
    }
}
