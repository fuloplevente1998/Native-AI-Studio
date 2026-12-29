package com.example

import com.repforge.app.HealthConnectReadDiagnosis
import com.repforge.app.HealthConnectRepository
import com.repforge.app.HealthSyncText
import com.repforge.app.ui.health.NativeHealthForegroundAdmission
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * FIXES 201 (user feedback, English UI): the health sync status lines and the Health Connect read
 * diagnosis were Hungarian in every language, the last read time was a raw ISO instant, and a read that
 * found no daily basics (steps, heart rate, sleep, active calories) said nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes201RegressionTest {
    private val hungarianOnly = Regex("[áéíóőúű]")
    private val label = "Health Connect"

    private fun day(vararg fields: Pair<String, Any>): JSONObject {
        val permissions = JSONObject()
        for (permission in HealthConnectRepository.READ_PERMS) permissions.put(permission, true)
        val out = JSONObject().put("permissions", permissions).put("warnings", JSONArray())
            .put("availableStepOrigins", JSONArray()).put("steps", JSONObject.NULL).put("activeCalories", JSONObject.NULL)
        for ((key, value) in fields) out.put(key, value)
        return out
    }

    private fun allLines(language: String): List<String> {
        val statuses = listOf(HealthConnectReadDiagnosis.NO_DATA, HealthConnectReadDiagnosis.NO_DATA_LIMITED_GRANTS,
            HealthConnectReadDiagnosis.PARTIAL_GRANTS, HealthConnectReadDiagnosis.READ_ERROR,
            HealthConnectReadDiagnosis.STEP_ORIGIN_NOT_OBSERVED, HealthConnectReadDiagnosis.CORE_DATA_MISSING)
        return listOf(HealthSyncText.running(label, language), HealthSyncText.succeeded(label, language),
            HealthSyncText.partial(label, language), HealthSyncText.failed(label, "x", language),
            HealthSyncText.notStarted(label, null, language), HealthSyncText.visibleScreenRequired(language),
            HealthSyncText.cannotStartNow(language), HealthSyncText.providerStatus(true, language),
            HealthSyncText.providerStatus(false, language), HealthSyncText.olderDaysPending(language)) +
            NativeHealthForegroundAdmission.Block.values().map { HealthSyncText.notStarted(label, it, language) } +
            statuses.map { HealthConnectReadDiagnosis.describe(JSONObject().put("status", it), language) }
    }

    @Test fun englishHealthStatusLinesHaveNoHungarianText() {
        for (line in allLines("en")) {
            assertTrue(line, line.isNotBlank())
            assertFalse(line, hungarianOnly.containsMatchIn(line))
        }
        assertEquals("Health Connect: syncing…", HealthSyncText.running(label, "en"))
        assertEquals("Health Connect • read access granted", HealthSyncText.providerStatus(true, "en"))
    }

    @Test fun everyLanguageHasItsOwnTextAndHungarianKeepsTheEarlierWording() {
        val hu = allLines("hu")
        for (language in listOf("en", "de", "ro")) allLines(language).zip(hu).forEach { (line, original) ->
            assertNotEquals(language, original, line)
        }
        assertEquals("Health Connect: szinkronizálás…", HealthSyncText.running(label, "hu"))
        assertEquals("Health Connect: sikeres szinkron", HealthSyncText.succeeded(label, "hu"))
        assertEquals("Health Connect • olvasási hozzáférés engedélyezett", HealthSyncText.providerStatus(true, "hu"))
        for (block in NativeHealthForegroundAdmission.Block.values())
            assertEquals(block.message, HealthSyncText.blockMessage(block, "hu"))
    }

    @Test fun lastReadTimeIsLocalDateTimeAndThePlaceholderStays() {
        assertTrue(Regex("""\d{4}\. \d{2}\. \d{2}\. \d{2}:\d{2}""")
            .matches(HealthSyncText.readAt("2026-12-16T22:23:17.560371Z", "hu")))
        assertEquals("—", HealthSyncText.readAt("—", "hu"))
    }

    @Test fun aReadWithoutDailyBasicsIsReportedInsteadOfSilentlyPresent() {
        val onlyOther = HealthConnectReadDiagnosis.inspect(day("totalCalories" to 1800.0, "weightKg" to 80.0), "auto")
        assertEquals(HealthConnectReadDiagnosis.CORE_DATA_MISSING, onlyOther.getString("status"))
        assertTrue("other measured data is still real data", onlyOther.getBoolean("hasMeasurements"))
        assertTrue(HealthConnectReadDiagnosis.describe(onlyOther, "en").contains("steps"))
        val pulse = day("heartRateSeries" to JSONArray().put(JSONObject().put("bpm", 61)))
        assertEquals(HealthConnectReadDiagnosis.DATA_PRESENT, HealthConnectReadDiagnosis.inspect(pulse, "auto").getString("status"))
        assertEquals(HealthConnectReadDiagnosis.DATA_PRESENT,
            HealthConnectReadDiagnosis.inspect(day("steps" to 0), "auto").getString("status"))
        assertEquals("", HealthConnectReadDiagnosis.describe(JSONObject().put("status", HealthConnectReadDiagnosis.DATA_PRESENT), "en"))
    }

    @Test fun theScreensUseTheLocalizedHelpers() {
        val vm = File("src/main/java/com/repforge/app/ui/health/HealthDashboardViewModel.kt").readText()
        assertFalse(vm.contains("szinkronizálás…\""))
        assertFalse(vm.contains("\"sikeres szinkron\""))
        assertFalse(vm.contains("Látható egészségképernyő szükséges."))
        assertTrue(vm.contains("HealthConnectReadDiagnosis.describe(") && vm.contains("?: JSONObject(), language)"))
        val main = File("src/main/java/com/example/MainActivity.kt").readText()
        assertFalse(main.contains("olvasási hozzáférés engedélyezett"))
        val routes = File("src/main/java/com/example/StudioTabRoutes.kt").readText()
        assertFalse(routes.contains("olvasási hozzáférés engedélyezett"))
        assertTrue(main.contains("StudioHealthTabRoute("))
        assertTrue(routes.contains("HealthSyncText.readAt(health.lastReadAt, uiState.language.code)"))
    }
}
