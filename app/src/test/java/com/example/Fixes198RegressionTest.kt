package com.example

import com.example.model.AppLanguage
import com.example.ui.components.homePlannedDateLine
import com.example.ui.screens.compactWatchName
import com.example.ui.screens.workoutDayDateLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * FIXES 198: design fixes found on the user's Liquid (emerald) device screenshots of 1.7.13-test583,
 * each approved from a before/after mockup. The red video button stays as it is (user's decision).
 */
class Fixes198RegressionTest {
    private val main = File("src/main/java")
    private fun src(path: String) = File(main, path).readText()

    @Test fun everyPrimaryFilledButtonGoesThroughTheGlassPrimaryButton() {
        // Liquid lifts palette.primary to near-white for text contrast; painted raw as a fill it gave the white
        // "Előnézet"-type buttons. Only TrainPilotGlassPrimaryButton turns that fill into the glass material.
        val fill = Regex("""containerColor\s*=\s*(palette|p)\.primary\b""")
        val call = Regex("""\b([\w.]*Button)\s*\(""")
        val offenders = main.walkTopDown().filter { it.isFile && it.extension == "kt" }.flatMap { file ->
            val text = file.readText()
            fill.findAll(text).mapNotNull { hit ->
                val owner = call.findAll(text.substring(0, hit.range.first)).lastOrNull()?.groupValues?.get(1)
                if (owner?.endsWith("TrainPilotGlassPrimaryButton") == true) null
                else "${file.path}:${text.substring(0, hit.range.first).count { it == '\n' } + 1} ($owner)"
            }.toList()
        }.toList()
        assertTrue(offenders.joinToString("\n"), offenders.isEmpty())
        assertTrue(src("com/example/ui/screens/StudioWorkoutModesDialog.kt").contains("TrainPilotGlassPrimaryButton("))
    }

    @Test fun liquidOffSwitchIsASmallDimThumbNotAWhiteDisc() {
        val controls = src("com/example/ui/components/TrainPilotControls.kt")
        val switch = controls.substringAfter("internal fun TrainPilotSwitch(").substringBefore("\n}\n")
        assertTrue(switch.contains("uncheckedThumbColor = p.textSecondary.copy(alpha = .62f)"))
        // With thumb content Material keeps the off thumb full size; the shine is only on the on thumb.
        assertTrue(switch.contains("thumbContent = if (p.isLiquidGlass && enabled && checked)"))
        // Flat themes take both states from the palette.
        assertTrue(switch.contains("uncheckedTrackColor = p.surfaceElevated"))
        assertTrue(switch.contains("else colors ?: paletteColors"))
    }

    @Test fun denseJournalSetLabelIsTheOrdinalOnly() {
        val editor = src("com/repforge/app/ui/journal/JournalEditorDialog.kt")
        assertTrue(editor.contains("if (short) \"\${s + 1}.\""))
        assertTrue(editor.contains("setTitle(Modifier.width(34.dp), true)"))
        assertTrue(editor.contains("setTitle(Modifier.weight(1f), false)"))
        assertTrue(editor.substringAfter("val setTitle").substringBefore("setTitle(Modifier.width(34.dp)").contains("maxLines = 1"))
    }

    @Test fun keepTrainingCoversTheDockOnLiquidAndTheDockLineIsFlatOnly() {
        val bar = src("com/example/ui/components/ActiveWorkoutBottomBar.kt")
        val sheet = bar.substringAfter("fun WorkoutFinishSheet(")
        assertTrue(sheet.contains(".liquidWindowMaterial(palette, continueShape, GlassMaterialRole.Button)"))
        assertTrue(sheet.contains("_finish_continue"))
        val dock = bar.substringAfter("fun Modifier.activeWorkoutDockFrame(")
        assertTrue(dock.substringBefore("drawLine(").contains("if (!glass)"))
    }

    @Test fun progressTilesCarryNoDecorativeDash() {
        val progress = src("com/example/ui/screens/progress/ProgressVolumeAndMuscle.kt")
        assertFalse(progress.contains("dashSuffix"))
        // A missing average still reads as "—", never a measured-looking 0.
        assertTrue(progress.contains("val avgVolumeValue = if (periodWorkouts.isEmpty()) \"—\""))
    }

    @Test fun colourEmojisAreReplacedByThemedLineIcons() {
        val emojis = listOf("🏃", "🚶", "🚴", "🛼", "🥾", "⚡", "📅")
        for (path in listOf("com/example/ui/screens/OutdoorGpsDashboard.kt", "com/example/ui/components/QuickWorkoutHubSheet.kt",
            "com/example/ui/components/HomePlannedDateLine.kt", "com/example/ui/screens/workout/PlannerControls.kt")) {
            val text = src(path)
            emojis.forEach { assertFalse("$path still shows $it", text.contains(it)) }
        }
        val strip = src("com/example/ui/components/FeedbackLevelStrip.kt")
        assertFalse(strip.contains("Text(\"⚠️\""))
        assertEquals(2, Regex("Icons.Outlined.WarningAmber").findAll(strip).count())
        assertTrue(src("com/example/ui/screens/OutdoorGpsDashboard.kt").contains("Icons.Default.FavoriteBorder"))
        assertTrue(src("com/example/ui/components/PlannedDateLineText.kt").contains("Icons.Outlined.CalendarToday"))
        // The calendar icon lives in the UI now, so the date texts themselves carry no emoji in any language.
        val zone = ZoneId.of("Europe/Budapest")
        val now = ZonedDateTime.of(2026, 12, 16, 14, 30, 0, 0, zone)
        val starts = listOf(now.minusHours(2), now.plusHours(2), now.plusDays(1), now.plusDays(4)).map { it.toInstant().toString() }
        for (language in AppLanguage.entries) for (start in starts) {
            assertFalse(homePlannedDateLine(start, now, language).text.contains("📅"))
            assertFalse(homePlannedDateLine(start, now, language, compact = true).text.contains("📅"))
            assertFalse(requireNotNull(workoutDayDateLine(start, now, language)).first.contains("📅"))
        }
        assertEquals("Holnap, 10:00", homePlannedDateLine(now.plusDays(1).withHour(10).withMinute(0).toInstant().toString(),
            now, AppLanguage.HU).text)
    }

    @Test fun shortLabelsFitTheirTiles() {
        assertEquals("Galaxy Watch7", compactWatchName("Galaxy Watch7 (ZW4J)"))
        assertEquals("Pixel Watch 3", compactWatchName("Pixel Watch 3"))
        assertEquals("(ZW4J)", compactWatchName("(ZW4J)"))
        assertTrue(src("com/example/ui/screens/HomeScreen.kt").contains("compactWatchName(state.watchName)"))
        assertTrue(src("com/example/ui/screens/OutdoorGpsDashboard.kt").contains("\"GPS-pont\", \"Kalória/pulzus\""))
    }

    @Test fun libraryRowsAreCardsOnFlatThemesAndTheLightListOnLiquid() {
        val rows = src("com/example/ui/screens/workout/ExerciseLibraryRows.kt")
        val listRow = rows.substringAfter("internal fun ExerciseListRow(").substringBefore("internal fun ExerciseGridCard(")
        assertTrue(listRow.contains("val cards = !palette.isLiquidGlass"))
        assertTrue(listRow.contains("val shape = SoftShape(if (cards) 22.dp else 14.dp)"))
        assertTrue(listRow.contains("else if (cards) palette.surfaceCard else Color.Transparent"))
        // FIXES 199: per-row glass made Liquid lists stutter on the device; no per-row rim or glass material.
        assertFalse(listRow.contains("trainPilotGlassRim"))
        assertFalse(listRow.contains("trainPilotGlassMaterial"))
        assertFalse(listRow.contains("liquidDropMaterial"))
        assertTrue(listRow.substringBefore("exercise_library_meta_").substringAfterLast("Text(metadata").contains("maxLines = 2"))
        val screen = src("com/example/ui/screens/workout/ExerciseLibraryScreen.kt")
        val listItems = screen.substringAfter("} else itemsIndexed(filtered").substringBefore("\n        }\n")
        val liquid = listItems.substringAfter("if (palette.isLiquidGlass)").substringBefore("} else Box(")
        assertTrue("Liquid keeps the hairline list", liquid.contains("if (index > 0) TrainPilotListDivider()"))
        val flat = listItems.substringAfter("} else Box(")
        assertFalse(flat.contains("TrainPilotListDivider"))
        // FIXES 199: 4 dp side margin, so a long name does not lose its second line to the card gutter.
        assertTrue(flat.contains("padding(horizontal = 4.dp, vertical = 4.dp)"))
    }

    @Test fun calendarCellsAreRounderWithACentredBadge() {
        assertTrue(src("com/example/ui/screens/workout/PlannerControls.kt").contains("internal val calendarDayShape = SoftShape(14.dp)"))
        val calendar = src("com/example/ui/screens/workout/CalendarPlannerScreen.kt")
        val cell = calendar.substringAfter(".testTag(\"calendar_day_\$dayNumber\")").substringBefore("// The planner follows")
        assertTrue(cell.contains("horizontalAlignment = Alignment.CenterHorizontally"))
        assertFalse(cell.contains("Arrangement.SpaceBetween"))
        assertTrue(cell.contains("plannedEv.splitBadge"))
    }

    @Test fun privacyTextFadesBeforeTheCloseButtonOnlyWhileMoreTextFollows() {
        val settings = src("com/example/ui/screens/settings/SettingsMainScreen.kt")
        assertTrue(settings.contains("bottom = if (privacyScroll.canScrollForward) 16.dp else 0.dp"))
        assertTrue(settings.contains(".verticalScroll(privacyScroll)"))
        val fade = src("com/example/ui/components/ScrollEdgeFade.kt")
        assertTrue(fade.contains("BlendMode.DstIn"))
        assertTrue(fade.contains("CompositingStrategy.Offscreen"))
    }
}
