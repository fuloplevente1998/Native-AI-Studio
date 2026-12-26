package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.HealthJournalStore
import com.repforge.app.erase
import com.repforge.app.exportSnapshot
import com.repforge.app.finishRestore
import com.repforge.app.installRestore
import com.repforge.app.markExternalImportDirtyDay
import com.repforge.app.pendingRestore
import com.repforge.app.prepareRestore
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Whatever the health journal exports can be restored, and a failed restore gives back its pending days too. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthRestoreRollbackRegressionTest {
    private lateinit var store: HealthJournalStore
    // Older than the 30 days a full sync reads again: a lost mark would never be made up for.
    private val pendingDay = "2026-08-01"
    private val pendingDays get() = store.nativeSyncDirtyDays().map { it.toString() }

    @Before fun open() {
        store = HealthJournalStore(ApplicationProvider.getApplicationContext<Context>())
        store.erase()
        store.markExternalImportDirtyDay(pendingDay, store.generation())
    }

    @After fun close() = store.close()

    @Test fun failedRestoreKeepsTheDaysWaitingForSync() {
        val token = store.prepareRestore(snapshot(1))
        store.installRestore(token)
        assertEquals(emptyList<String>(), pendingDays)
        store.finishRestore(token, false)
        assertEquals(listOf(pendingDay), pendingDays)
        assertEquals(0, store.exportSnapshot().getJSONArray("days").length())
        assertEquals("", store.pendingRestore())
        assertEquals(0, rollbackTables())
    }

    @Test fun restoreInterruptedBeforeInstallKeepsThemFromEveryPendingFormat() {
        val copies = listOf("records", "days", "deletions", "dirty_days")
        // Nothing missing: this version. Only dirty_days missing: 1.8.2. All missing: a JSON snapshot before 1.8.2.
        for (missing in listOf(emptyList<String>(), listOf("dirty_days"), copies)) {
            val old = store.exportSnapshot()
            val token = store.prepareRestore(snapshot(1))
            store.transaction { db ->
                missing.forEach { db.execSQL("DROP TABLE rollback_$it") }
                if (missing == copies) store.putSnapshot(db, "restore_old", old)
                null
            }
            store.finishRestore(token, false)
            assertEquals("missing copies: $missing", listOf(pendingDay), pendingDays)
            assertEquals(0, rollbackTables())
        }
    }

    @Test fun completedRestoreDropsThePendingDaysOfTheReplacedJournal() {
        val token = store.prepareRestore(snapshot(1))
        store.installRestore(token)
        store.finishRestore(token, true)
        assertEquals(emptyList<String>(), pendingDays)
        assertEquals(1, store.exportSnapshot().getJSONArray("days").length())
        assertEquals(0, rollbackTables())
    }

    @Test fun journalWithMoreRowsThanTheFormerRestoreLimitRoundTrips() {
        val rows = 20_001
        val first = store.prepareRestore(snapshot(rows))
        store.installRestore(first)
        store.finishRestore(first, true)
        val exported = store.exportSnapshot()
        assertEquals(rows, exported.getJSONArray("days").length())
        store.erase()
        val second = store.prepareRestore(exported)
        store.installRestore(second)
        store.finishRestore(second, true)
        assertEquals(rows, store.exportSnapshot().getJSONArray("days").length())
    }

    private fun snapshot(dayCount: Int): JSONObject {
        val days = JSONArray()
        val start = LocalDate.of(1971, 1, 1)
        repeat(dayCount) { index ->
            days.put(JSONObject().put("day", start.plusDays(index.toLong()).toString())
                .put("channel", HealthJournalStore.HC).put("source", "@aggregate")
                .put("data", JSONObject().put("steps", index)))
        }
        return JSONObject().put("schemaVersion", 1).put("records", JSONArray()).put("days", days)
            .put("deletions", JSONArray())
    }

    private fun rollbackTables(): Int = store.readableDatabase
        .rawQuery("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name LIKE 'rollback%'", null)
        .use { it.moveToFirst(); it.getInt(0) }
}
