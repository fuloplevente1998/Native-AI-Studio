package com.example

import com.example.localization.StudioLocale
import com.example.model.AppLanguage
import com.example.model.BodyWeightInput
import com.example.model.LoggedWorkoutEntry
import com.example.model.WorkoutGoalPeriod
import com.example.ui.components.chartStepLabel
import com.example.ui.components.chartStepTarget
import com.example.ui.components.weeklyGoalSummary
import com.example.ui.theme.EXPANDABLE_GLASS_CLOSE_MOTION_MS
import com.example.ui.theme.expandableGlassIsLive
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.NativePrivacyControls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * FIXES 193: findings of the independent review. Plain JVM tests: the logic that was moved into pure functions is
 * called directly, the rest is pinned as a source contract (the page-level glass and the services cannot run here).
 * The tests run with the module directory (app/) as working directory.
 */
class Fixes193AuditRegressionTest {
    private fun app(path: String): String = File("src/main/java/$path").readText()
    private fun wear(path: String): String = File("../wear/src/main/java/$path").readText()
    private fun count(text: String, needle: String): Int = Regex(Regex.escape(needle)).findAll(text).count()

    // ---- A. GPS privacy switch and foreground services ----

    @Test fun gpsDisabledMessageIsLocalisedAndDefaultsToHungarian() {
        val hu = NativePrivacyControls.gpsDisabledMessage("hu")
        val en = NativePrivacyControls.gpsDisabledMessage("en")
        val de = NativePrivacyControls.gpsDisabledMessage("de")
        val ro = NativePrivacyControls.gpsDisabledMessage("ro")
        assertEquals(4, setOf(hu, en, de, ro).size)
        assertTrue(listOf(hu, en, de, ro).none { it.isBlank() })
        assertEquals(hu, NativePrivacyControls.gpsDisabledMessage("xx"))
        assertEquals(hu, NativePrivacyControls.gpsDisabledMessage(""))
        assertEquals(en, NativePrivacyControls.gpsDisabledMessage("EN"))
        assertEquals(de, NativePrivacyControls.gpsDisabledMessage("De"))
    }

    @Test fun outdoorStartChecksThePrivacySwitchBeforeAnyStateChangeOrServiceStart() {
        val body = app("com/repforge/app/NativeWorkoutEditing.kt").substringAfter("fun startGps(").substringBefore("fun finishGps(")
        val privacy = body.indexOf("check(NativePrivacyControls.enabled(context, NativePrivacyControls.GPS))")
        assertTrue("privacy check missing from startGps", privacy > 0)
        assertTrue(body.contains("NativePrivacyControls.gpsDisabledMessage(frame.optString(\"language\", \"hu\"))"))
        listOf("interruptGps(context)", "NativeGpsMeasurement.prepare(", "commitEdit(", "ContextCompat.startForegroundService(").forEach { later ->
            assertTrue("$later must come after the privacy check", body.indexOf(later) > privacy)
        }
        val screen = app("com/example/ui/screens/measure/ActiveOutdoorGpsScreen.kt")
        assertTrue(screen.contains("NativePrivacyControls.gpsDisabledMessage(lang.name)"))
        assertEquals("start button and permission prompt both ask first", 2, count(screen, "gpsBlockedByPrivacy()"))
    }

    @Test fun distanceServiceEntersTheForegroundBeforeItRefusesAStart() {
        val svc = app("com/repforge/app/DistanceTrackingService.kt")
        assertTrue(svc.contains("if (!NativePrivacyControls.enabled(this, NativePrivacyControls.GPS)) return refuseStart()"))
        assertTrue(svc.contains("if (reqKey == null || reqLang == null) return refuseStart()"))
        assertEquals(3, count(svc, "return refuseStart()"))
        val refuse = svc.substringAfter("private fun refuseStart(): Int {").substringBefore("override fun onLocationChanged")
        assertTrue(refuse.indexOf("showRefusalNotification()") in 0 until refuse.indexOf("stopSelf()"))
        val notice = svc.substringAfter("private fun showRefusalNotification() {").substringBefore("private fun refuseStart()")
        assertTrue(notice.contains("startForeground(NOTIFICATION, notification())"))
        // The failure path of the real start enters the foreground too, before it stops.
        assertTrue(Regex("showRefusalNotification\\(\\)\\s*stopMeasurement\\(\\)\\s*stopSelf\\(\\)").containsMatchIn(svc))
        // The ownership and phone-owner conditions of the start stay as they were.
        assertTrue(svc.contains("!PhoneOwnership193.phoneAllowed(this, frame.optString(\"workoutId\"))"))
    }

    @Test fun refusedTimerArmEntersTheForegroundWithoutChangingTheChecks() {
        val src = app("com/repforge/app/IntervalTimerService.kt")
        val arm = src.substringAfter("if (ARM == intent.action) {").substringBefore("handler.removeCallbacks(expire)")
        assertEquals(3, count(arm, "return refuseArm()"))
        assertFalse(arm.contains("return START_NOT_STICKY"))
        assertTrue(arm.contains("if (!PhoneOwnership193.phoneAllowed(this, requested.orEmpty())) return refuseArm()"))
        assertTrue(arm.contains("requested.isNullOrEmpty() || intent.getLongExtra(\"generation\", 0L) <= 0L"))
        assertTrue(arm.contains("\"complete\" != timeline!!.at(now()).phase && requested != workoutId"))
        val refuse = src.substringAfter("private fun refuseArm(): Int {").substringBefore("private fun channel()")
        assertTrue(refuse.contains("if (!foregroundStarted)"))
        assertTrue(refuse.indexOf("startForeground(NOTIFICATION") in 0 until refuse.indexOf("stopSelf()"))
        assertEquals(2, count(src, "startForeground(NOTIFICATION, notification()); foregroundStarted = true"))
    }

    @Test fun wearRouteServicePromotesBeforeRefusalAndKeepsItsAdmissionChecks() {
        val src = wear("com/repforge/app/wear/WearGpsRouteService193.kt")
        assertTrue(src.contains("if(workoutId.isEmpty()) { promoteBeforeRefusal();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf() }"))
        assertTrue(src.contains("{ promoteBeforeRefusal();finish(true,\"unavailable\");return START_NOT_STICKY }"))
        assertTrue(src.contains("{ promoteBeforeRefusal();finish(true,\"permission\");return START_NOT_STICKY }"))
        // Ownership, arming and node checks of the start are the same conditions as before.
        assertTrue(src.contains("current.workoutId!=intent.getStringExtra(\"workoutId\")||!WearGps193.armed(this,current.workoutId)||!owned(current)"))
        assertTrue(src.contains("!GpsRoutePacket193.id(sourceNode)||!GpsRoutePacket193.id(targetNode)||sourceNode==targetNode"))
        // promote() is the one place that enters the foreground; the location type stays on API 34 and up.
        assertEquals(2, count(src, "startForeground(193"))
        assertTrue(src.contains("if(Build.VERSION.SDK_INT>=34)startForeground(193,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)else startForeground(193,notice)"))
    }

    // ---- B. Body weight: input, durable list ----

    @Test fun bodyWeightParserAcceptsOnlyPlainDecimalsInsideTheRange() {
        listOf("72,5" to 72.5f, "72.5" to 72.5f, " 80 " to 80f, "20,1" to 20.1f, "349,9" to 349.9f, "100" to 100f).forEach { (text, kg) ->
            val parsed = BodyWeightInput.parse(text)
            assertEquals("'$text' must be accepted", BodyWeightInput.Problem.NONE, parsed.problem)
            assertTrue(parsed.valid)
            assertEquals(kg, parsed.kg)
        }
        listOf("", "   ").forEach { assertEquals(BodyWeightInput.Problem.EMPTY, BodyWeightInput.parse(it).problem) }
        listOf("abc", "1e2", "0x10", "NaN", "Infinity", "-5", "+72", "72,", ",5", "7 2", "72kg", "72,5,1", "72.5.1").forEach {
            val parsed = BodyWeightInput.parse(it)
            assertEquals("'$it' is not a plain decimal", BodyWeightInput.Problem.FORMAT, parsed.problem)
            assertFalse(parsed.valid)
            assertNull("an unreadable text is never replaced by a number", parsed.kg)
        }
        listOf("0", "19,99", "20", "20.0", "350", "350,0", "500", "9".repeat(60)).forEach {
            val parsed = BodyWeightInput.parse(it)
            assertEquals("'$it' is outside 20..350 kg", BodyWeightInput.Problem.RANGE, parsed.problem)
            assertFalse(parsed.valid)
            assertNull(parsed.kg)
        }
        assertFalse(BodyWeightInput.isAccepted(Float.NaN))
        assertFalse(BodyWeightInput.isAccepted(Float.POSITIVE_INFINITY))
        assertFalse(BodyWeightInput.isAccepted(20f))
        assertFalse(BodyWeightInput.isAccepted(350f))
        assertTrue(BodyWeightInput.isAccepted(72.5f))
    }

    @Test fun bodyWeightErrorTextsAreLocalisedAndOnlyForRealProblems() {
        for (language in AppLanguage.entries) {
            assertNull(BodyWeightInput.errorText(BodyWeightInput.Problem.NONE, language))
            assertNull("an empty field only disables Save", BodyWeightInput.errorText(BodyWeightInput.Problem.EMPTY, language))
            assertNotNull(BodyWeightInput.errorText(BodyWeightInput.Problem.FORMAT, language))
            assertNotNull(BodyWeightInput.errorText(BodyWeightInput.Problem.RANGE, language))
        }
        for (problem in listOf(BodyWeightInput.Problem.FORMAT, BodyWeightInput.Problem.RANGE)) {
            assertEquals(4, AppLanguage.entries.map { BodyWeightInput.errorText(problem, it) }.toSet().size)
        }
    }

    @Test fun weightSheetAndListFollowTheDurableData() {
        val sheet = app("com/example/ui/screens/health/HealthWeightEntrySheet.kt")
        assertTrue(sheet.contains("KeyboardType.Decimal"))
        assertTrue(sheet.contains("isError = weightError != null"))
        assertTrue(sheet.contains("enabled = weight.valid"))
        assertTrue(sheet.contains("health_weight_input"))
        assertTrue(sheet.contains("contentDescription = "))
        assertFalse("the dialog must not fall back to a number the user did not type", sheet.contains("toFloatOrNull()"))
        val tab = app("com/example/ui/screens/health/HealthTabScreen.kt")
        assertTrue(tab.contains("HealthWeightEntrySheet("))
        assertTrue(tab.contains("if (editId != null) onUpdateWeight(editId, kg, dateLabel) else onSaveNewWeight(kg, dateLabel)"))
        assertTrue(tab.contains("onDelete = { entry -> onDeleteWeightLog(entry.id) }"))
        assertFalse(tab.contains("?: uiState.currentBodyWeightKg"))
        // The only assignment left is the photo count, written after the photo was stored.
        assertEquals(1, Regex("recentMeasurements\\s*=").findAll(tab).count())
        assertTrue(app("com/example/ui/viewmodel/VmHealthWeight.kt").contains("com.example.model.BodyWeightInput.isAccepted(weightKg)"))
    }

    // ---- C. The day moves on ----

    private fun workout(id: String, startIso: String) = LoggedWorkoutEntry(id = id, titleHu = "Edzés", savedStartIso = startIso)

    @Test fun workoutCounterIsDerivedFromTheHistoryForTheGivenDay() {
        val history = listOf(workout("sunday", "2026-12-13T09:00:00"), workout("monday", "2026-12-14T12:00:00"))
        val state = TrainPilotUiState(loggedWorkouts = history, workoutGoalPeriod = WorkoutGoalPeriod.WEEKLY,
            workoutGoalTarget = 3, workoutGoalCompleted = 7)
        // 2026-12-14 is a Monday: the calendar week holds only that day, whatever number was stored earlier.
        assertEquals(1, weeklyGoalSummary(state, LocalDate.of(2026, 12, 14)).workoutsDone)
        assertEquals(1, weeklyGoalSummary(state, LocalDate.of(2026, 12, 15)).workoutsDone)
        // The next Monday starts a new week: the counter returns to 0 without any stored value being rewritten.
        assertEquals(0, weeklyGoalSummary(state, LocalDate.of(2026, 12, 21)).workoutsDone)
        assertEquals(3, weeklyGoalSummary(state, LocalDate.of(2026, 12, 15)).workoutsTarget)
        val monthly = state.copy(workoutGoalPeriod = WorkoutGoalPeriod.MONTHLY)
        assertEquals(2, weeklyGoalSummary(monthly, LocalDate.of(2026, 12, 20)).workoutsDone)
        assertEquals(0, weeklyGoalSummary(monthly, LocalDate.of(2027, 1, 1)).workoutsDone)
        assertTrue(weeklyGoalSummary(monthly, LocalDate.of(2027, 1, 1)).monthly)
    }

    @Test fun stateWithoutHistoryKeepsTheSuppliedCount() {
        val stored = TrainPilotUiState(workoutGoalTarget = 3, workoutGoalCompleted = 2)
        assertEquals(2, weeklyGoalSummary(stored, LocalDate.of(2026, 12, 14)).workoutsDone)
    }

    @Test fun screensReadTheTrackedTodayInsteadOfTheDayTheyWereFirstComposedOn() {
        listOf(
            "com/example/ui/screens/health/HealthTabScreen.kt", "com/example/ui/screens/workout/CalendarPlannerScreen.kt",
            "com/example/ui/screens/progress/ProgressVolumeAndMuscle.kt", "com/example/ui/screens/log/LogTabScreen.kt",
            "com/example/ui/screens/StudioTodayHeader.kt", "com/example/ui/screens/StudioTodayStatusGrid.kt",
            "com/example/ui/components/StudioDailyHealthStatus.kt", "com/example/ui/screens/StudioStatisticsScreen.kt",
            "com/example/ui/screens/HomeScreen.kt", "com/example/ui/screens/health/HealthWeightAndGoals.kt"
        ).forEach { path ->
            val source = app(path)
            assertFalse("$path still reads LocalDate.now()", source.contains("LocalDate.now()"))
            assertTrue("$path must use rememberToday()", source.contains("rememberToday()"))
        }
        val goals = app("com/example/ui/components/WeeklyGoals.kt")
        assertEquals("only the default parameter of the pure function reads the clock", 1, count(goals, "LocalDate.now()"))
        assertTrue(goals.contains("today: LocalDate = LocalDate.now()"))
        assertTrue(goals.contains("weeklyGoalSummary(state, rememberToday())"))
        assertTrue(app("com/example/MainActivity.kt").contains("com.example.ui.components.LocalToday provides com.example.ui.components.rememberToday()"))
        val today = app("com/example/ui/components/RememberToday.kt")
        assertTrue(today.contains("NativeHomeRepository.dayChanges().drop(1)"))
        assertTrue(today.contains("Lifecycle.Event.ON_RESUME"))
    }

    // ---- D. Glass on cards whose height animates ----

    @Test fun expandableGlassIsLiveOnlyWhenClosedAndSettled() {
        assertFalse(expandableGlassIsLive(expanded = true, settled = false))
        assertFalse(expandableGlassIsLive(expanded = true, settled = true))
        assertFalse("still shrinking: bounded paint", expandableGlassIsLive(expanded = false, settled = false))
        assertTrue(expandableGlassIsLive(expanded = false, settled = true))
        assertTrue("the paint must outlast the 220 ms disclosure motion", EXPANDABLE_GLASS_CLOSE_MOTION_MS > 220L)
    }

    @Test fun cardsWithAnimatedHeightUseTheExpandableGlass() {
        mapOf(
            "com/example/ui/screens/settings/SettingsMainScreen.kt" to 1,
            "com/example/ui/screens/settings/GoogleCloudSyncCard.kt" to 1,
            "com/example/ui/screens/progress/ProgressVolumeAndMuscle.kt" to 2,
            "com/example/ui/components/visual/MuscleHeatmapCard.kt" to 1
        ).forEach { (path, expected) -> assertEquals(path, expected, count(app(path), ".expandableGlassMaterial(")) }
        val material = app("com/example/ui/theme/ExpandableGlassMaterial.kt")
        assertTrue(material.contains("liquidViewport(palette, shape, resizing = !expandableGlassIsLive(expanded, settled))"))
        val viewport = app("com/example/ui/theme/LiquidViewport.kt")
        assertTrue(viewport.contains("liquidDropMaterial(palette, shape, GlassMaterialRole.Panel, live = false)"))
    }

    // ---- E. Durable writes survive a cancelled screen scope ----

    @Test fun finishAndWeightWritesRunInNonCancellable() {
        val finish = app("com/example/ui/viewmodel/VmFinishWorkout.kt")
        val guarded = finish.indexOf("withContext(NonCancellable)")
        val write = finish.indexOf("TrainPilotWorkoutFinalization(ctx, db).finishWorkout(activeToFinalize, watchMeasurement = watchMeasurement)")
        assertTrue("the finalization call must sit inside the NonCancellable block", guarded in 0 until write)
        assertTrue(finish.contains("import kotlinx.coroutines.NonCancellable"))
        val weight = app("com/example/ui/viewmodel/VmHealthWeight.kt")
        assertEquals(2, count(weight, "withContext(NonCancellable)"))
        assertTrue(weight.indexOf("withContext(NonCancellable)") in 0 until weight.indexOf("repository.add(weightKg.toDouble(), dayKey)"))
        assertTrue(weight.lastIndexOf("withContext(NonCancellable)") in 0 until weight.indexOf("NativeWeightJournalRepository(context, db).delete(expected)"))
        assertTrue(weight.contains("import kotlinx.coroutines.NonCancellable"))
    }

    // ---- F. Averages, IO-thread state, number format, label ----

    @Test fun anEmptyPeriodHasNoAverageInsteadOfZero() {
        val source = app("com/example/ui/screens/progress/ProgressVolumeAndMuscle.kt")
        assertTrue(source.contains("val avgVolumeValue = if (periodWorkouts.isEmpty()) \"—\" else"))
        assertTrue(source.contains("val avgDurationValue = if (periodWorkouts.isEmpty()) \"—\" else"))
    }

    @Test fun stateWrittenOnAnIoThreadIsUpdatedAtomically() {
        val workout = app("com/repforge/app/ui/workout/ActiveWorkoutViewModel.kt")
        assertTrue(workout.contains("_uiState.update { it.copy(availableLibraryExercises = list) }"))
        assertFalse(workout.contains("_uiState.value = _uiState.value.copy(availableLibraryExercises"))
        assertFalse(Regex("_uiState\\.value\\s*=\\s*_uiState\\.value\\.copy").containsMatchIn(app("com/repforge/app/GoogleSyncRepository.kt")))
    }

    @Test fun numbersFollowTheAppLanguage() {
        assertEquals("72,5", String.format(StudioLocale.forLanguage(AppLanguage.HU), "%.1f", 72.5f))
        assertEquals("72.5", String.format(StudioLocale.forLanguage(AppLanguage.EN), "%.1f", 72.5f))
        assertEquals("72,5", String.format(StudioLocale.forLanguage(AppLanguage.DE), "%.1f", 72.5f))
        assertEquals("72,5", String.format(StudioLocale.forLanguage(AppLanguage.RO), "%.1f", 72.5f))
        val formatters = mapOf(
            "com/example/ui/screens/health/HealthTabScreen.kt" to "weightUnit.label(item.kg, uiState.language",
            "com/example/ui/screens/health/HealthWeightAndGoals.kt" to "StudioLocale.forLanguage(lang)",
            "com/example/ui/screens/progress/ProgressVolumeAndMuscle.kt" to "unit.label(loggedTotalKg, uiState.language)",
            "com/example/ui/screens/log/LogWorkoutDetailScreen.kt" to "units.distance.label(workout.distanceKm * 1000.0, uiState.language)",
            "com/example/model/MeasurementDisplay.kt" to "StudioLocale.forLanguage(language)"
        )
        formatters.forEach { (path, formatter) ->
            val source = app(path)
            assertTrue("$path must format with the app language", source.contains(formatter))
            assertFalse("$path must not force a decimal comma", source.contains("replace('.', ',')"))
        }
        val log = app("com/example/ui/screens/log/LogTabScreen.kt")
        assertTrue(log.contains("trL(uiState.language, \"Összes hónap\", \"All months\", \"Alle Monate\", \"Toate lunile\")"))
        assertFalse("the all-months filter spans every year, the label must not name one", log.contains("Összes hónap ("))
    }

    @Test fun unusedWearDependenciesAreRemovedAndGsonAndSerializationStay() {
        val appBuild = File("build.gradle.kts").readText()
        val wearBuild = File("../wear/build.gradle.kts").readText()
        val catalog = File("../gradle/libs.versions.toml").readText()
        val proguard = File("../wear/proguard-rules.pro").readText()
        // kotlinx-serialization-json stays: dropping it broke the dependency resolution of navigation-compose in CI.
        assertTrue(appBuild.contains("libs.kotlinx.serialization.json"))
        assertTrue(catalog.contains("kotlinx-serialization-json"))
        assertTrue(wearBuild.contains("androidx.fragment:fragment:1.8.6"))
        assertFalse(wearBuild.contains("androidx.wear.compose:compose-material:"))
        assertTrue(wearBuild.contains("androidx.wear.compose:compose-material3:"))
        assertFalse(proguard.contains("androidx.wear.compose.material.**"))
        assertTrue(proguard.contains("WearableListenerService"))
        // The Samsung Health Data SDK is a plain AAR without a POM whose classes call Gson at runtime.
        assertTrue(appBuild.contains("implementation(libs.gson)"))
        assertTrue(appBuild.contains("samsung-health-data-api-1.1.0.aar"))
        assertTrue(catalog.contains("gson"))
    }

    // ---- G. Accessibility: chart points without aiming at a drawn point ----

    @Test fun chartStepTargetWalksThePointsWithoutLeavingThem() {
        assertNull(chartStepTarget(0, -1, 1))
        assertNull(chartStepTarget(1, 0, 1))
        assertNull(chartStepTarget(1, 0, -1))
        // Nothing selected yet: next starts at the first point, previous at the last one.
        assertEquals(0, chartStepTarget(5, -1, 1))
        assertEquals(4, chartStepTarget(5, -1, -1))
        assertEquals(0, chartStepTarget(5, 99, 1))
        assertEquals(4, chartStepTarget(5, 99, -1))
        assertEquals(3, chartStepTarget(5, 2, 1))
        assertEquals(1, chartStepTarget(5, 2, -1))
        assertNull(chartStepTarget(5, 4, 1))
        assertNull(chartStepTarget(5, 0, -1))
    }

    @Test fun chartStepLabelsAreLocalised() {
        assertEquals(4, AppLanguage.entries.map { chartStepLabel(it, next = true) }.toSet().size)
        assertEquals(4, AppLanguage.entries.map { chartStepLabel(it, next = false) }.toSet().size)
        assertEquals("Next point", chartStepLabel(AppLanguage.EN, next = true))
        assertEquals("Previous point", chartStepLabel(AppLanguage.EN, next = false))
        assertEquals("Következő pont", chartStepLabel(AppLanguage.HU, next = true))
    }

    @Test fun everyLineChartPassesItsPointsToTheTapModifier() {
        val statistics = app("com/example/ui/screens/StudioStatisticsScreen.kt")
        assertTrue(statistics.contains("selectedLabel, shown.size, sel)"))
        assertTrue(statistics.contains("selectedLabel, points.size, sel)"))
        assertTrue(app("com/example/ui/screens/health/HealthWeightAndGoals.kt").contains("pointCount = pts.size, selectedIndex = selectedPoint"))
        assertTrue(app("com/example/ui/screens/health/HealthTodayStatusSheet.kt").contains("pointCount = fractions.size, selectedIndex = selectedPulse"))
        assertTrue(app("com/example/ui/components/TrainPilotChartSelection.kt").contains("if (pointCount > 1) customActions"))
    }
}
