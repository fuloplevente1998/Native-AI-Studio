package com.repforge.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthSourceAppLabelTest {
    @Test fun matchingLabelsKeepDistinctImportIdentities() {
        val packageManager = ApplicationProvider.getApplicationContext<Context>().packageManager
        val sources = listOf("com.sec.android.app.shealth", "com.example.health")
        for (source in sources) {
            shadowOf(packageManager).installPackage(PackageInfo().apply {
                packageName = source
                applicationInfo = ApplicationInfo().apply {
                    packageName = source
                    nonLocalizedLabel = "Samsung Health"
                }
            })
            assertEquals("Samsung Health", healthSourceAppLabel(packageManager, source))
        }

        val ids = sources.map { ExternalWorkoutImport.localId(ExternalWorkoutIdentity(HealthJournalStore.HC, it, "same-record")) }
        assertNotEquals(ids[0], ids[1])
        assertEquals("missing.source", healthSourceAppLabel(packageManager, "missing.source"))
    }
}
