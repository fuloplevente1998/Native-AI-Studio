package com.repforge.app.ui.workout

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.R
import com.repforge.app.ui.text.nativeResources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NativeGpsDisclosureRegressionTest {
    @Test fun permissionRationaleExplainsPreciseRepeatedOutdoorTrackingInAllLocales() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val requiredPhrases = mapOf(
            "hu" to listOf("ismételt, pontos GPS-mintákból", "általad elindított kültéri"),
            "en" to listOf("repeated, precise GPS samples", "outdoor workout you start"),
            "de" to listOf("wiederholten, genauen GPS-Messungen", "von dir gestarteten Outdoor-Trainings"),
            "ro" to listOf("GPS precise și repetate", "antrenament în aer liber pornit de tine")
        )

        requiredPhrases.forEach { (language, phrases) ->
            val rationale = nativeResources(context, language)
                .getString(R.string.native_gps_recovery_denied)
            phrases.forEach { phrase ->
                assertTrue("$language rationale must contain '$phrase'",
                    rationale.contains(phrase, ignoreCase = true))
            }
        }
    }

    @Test fun approximateLocationDoesNotQualifyForPreciseRouteTracking() {
        assertEquals(
            NativeGpsPermissionBlocker.APPROXIMATE,
            NativeGpsPermissionRecovery.decide(
                precise = false,
                approximate = true,
                gpsEnabled = true,
                requestedBefore = false,
                rationale = true
            )
        )
    }
}
