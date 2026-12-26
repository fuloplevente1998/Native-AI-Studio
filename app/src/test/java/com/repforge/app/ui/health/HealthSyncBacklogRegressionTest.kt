package com.repforge.app.ui.health

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.HealthJournalStore
import com.repforge.app.HealthSyncText
import com.repforge.app.NativeHealthProviderBatch
import com.repforge.app.NativeHealthSync
import com.repforge.app.erase
import com.repforge.app.markExternalImportDirtyDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

/** Any number of marked days is read in finite steps, and the change token never passes an unmarked unread day. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthSyncBacklogRegressionTest {
    private val today = LocalDate.parse("2026-12-26")

    /** Days [from] until [until] before today, newest first. */
    private fun ago(from: Int, until: Int) = (from until until).map { today.minusDays(it.toLong()) }

    /** Provider and journal in one: like the real journal, a complete read clears the mark of its day. */
    private class Health(marks: Collection<LocalDate>) : NativeHealthSync.Provider, NativeHealthSync.Journal {
        val marks = marks.toMutableSet()
        val changes = ArrayDeque<Collection<LocalDate>>()
        var marksChanges = true
        var failing = emptySet<LocalDate>()
        var afterRead: (LocalDate) -> Unit = {}
        val reads = mutableListOf<LocalDate>()
        var stored = NativeHealthSync.Checkpoint("scope", "token", true)
        var commits = 0
        private var cursor: LocalDate? = null

        override val changesSupported = true
        override suspend fun createToken() = "created"
        override suspend fun pollPage(token: String): NativeHealthSync.ChangePage {
            val days = changes.removeFirstOrNull().orEmpty().toSet()
            if (marksChanges) marks += days
            return NativeHealthSync.ChangePage("$token+", false, days)
        }
        override fun invalidToken(error: Throwable) = false
        override suspend fun requireIdentity() {}
        override suspend fun readDay(day: LocalDate): Boolean {
            reads += day
            if (day in failing) return false
            marks -= day
            afterRead(day)
            return true
        }
        override suspend fun checkpoint() = stored
        override suspend fun dirtyDays() = marks.toSet()
        override suspend fun keepDirty(day: LocalDate) { marks += day }
        override suspend fun batchCursor() = cursor
        override suspend fun saveBatchCursor(day: LocalDate) { cursor = day }
        override suspend fun attempt(at: Instant) {}
        override suspend fun commit(expected: NativeHealthSync.Checkpoint, next: NativeHealthSync.Checkpoint,
            full: Boolean, at: Instant) { stored = next; commits++ }
    }

    private suspend fun sync(health: Health, full: Boolean = false) =
        NativeHealthSync.run(health, health, "scope", today, full, {}, {})

    @Test fun everyBacklogDrainsWhileEachSyncReadsTheRecentDaysAndStoresItsToken() = runBlocking<Unit> {
        // 500 older days and the 30 recent ones still fit in one sync; one more day used to block every sync.
        for ((count, expectedSyncs) in mapOf(500 to 1, 501 to 2, 531 to 2, 1200 to 8)) {
            val older = ago(30, 30 + count)
            val health = Health(older)
            var syncs = 0
            do {
                val before = health.reads.size
                val report = sync(health, full = syncs == 0)
                syncs++
                val read = health.reads.drop(before)
                assertTrue("$count: ${read.size}", read.size <= NativeHealthSync.DAY_LIMIT)
                assertEquals(ago(0, if (syncs == 1) 30 else 2), read.take(if (syncs == 1) 30 else 2))
                assertEquals(emptyList<LocalDate>(), report.failedDays)
                assertEquals(health.marks.size, report.pendingDays)
                assertEquals(health.marks.isEmpty(), report.successful)
                assertEquals(syncs, health.commits)
            } while (health.marks.isNotEmpty() && syncs < 20)
            assertEquals("$count", expectedSyncs, syncs)
            assertEquals("each older day once, newest first", older, health.reads.filter { it < today.minusDays(29) })
        }
    }

    @Test fun aLargeImportInTheChangeLogIsAcknowledgedAndContinuesWhereItStopped() = runBlocking<Unit> {
        val health = Health(emptyList())
        health.changes.addLast(ago(0, 1200))
        assertEquals(1098, sync(health).pendingDays)
        assertEquals("token+", health.stored.token)
        assertEquals(ago(0, 102), health.reads)
        assertEquals(ago(102, 1200).toSet(), health.marks)
        health.reads.clear()
        sync(health)
        assertEquals(ago(0, 2) + ago(102, 202), health.reads)
    }

    @Test fun leavingTheAppDuringABatchKeepsTheMarkOfTheInterruptedDay() {
        for (interruption in listOf(CancellationException("left the app"), IllegalStateException("not in foreground"))) {
            val health = Health(ago(30, 1230))
            var visible = true
            health.afterRead = { if (health.reads.size == 50) { visible = false; throw interruption } }
            val actual = assertThrows(Exception::class.java) {
                runBlocking {
                    NativeHealthSync.run(health, health, "scope", today, true,
                        { if (!visible) throw interruption }, {})
                }
            }
            assertEquals(interruption.message, actual.message)
            assertEquals(0, health.commits)
            assertEquals(ago(49, 1230).toSet(), health.marks)
            visible = true
            health.afterRead = {}
            runBlocking { repeat(12) { sync(health) } }
            assertEquals(emptySet<LocalDate>(), health.marks)
        }
    }

    @Test fun daysThatKeepFailingDoNotHoldBackTheOthersOrTheToken() = runBlocking<Unit> {
        val health = Health(ago(30, 1230))
        health.failing = ago(30, 180).toSet()
        repeat(12) { index ->
            assertTrue(sync(health).failedDays.isNotEmpty() || health.marks.size > health.failing.size)
            assertEquals(index + 1, health.commits)
        }
        assertEquals(health.failing, health.marks)
        assertEquals(ago(30, 180).toSet(), sync(health).failedDays.toSet())
    }

    @Test fun theTokenStaysWhenARecentOrAnUnmarkedDayIsNotRead() = runBlocking<Unit> {
        val old = ago(40, 41)
        val marked = Health(old).also { it.failing = old.toSet() }
        assertEquals(old, sync(marked).failedDays)
        assertEquals(1, marked.commits)
        val unmarked = Health(emptyList()).also { it.changes.addLast(old); it.marksChanges = false; it.failing = old.toSet() }
        assertEquals(old, sync(unmarked).failedDays)
        assertEquals(0, unmarked.commits)
        val recent = Health(ago(0, 1)).also { it.failing = ago(0, 1).toSet() }
        assertEquals(ago(0, 1), sync(recent).failedDays)
        assertEquals(0, recent.commits)
    }

    @Test fun journalReturnsEveryMarkedDayAndRemembersWhereTheBatchStopped() {
        HealthJournalStore(ApplicationProvider.getApplicationContext<Context>()).use { store ->
            store.erase()
            val days = ago(0, 600)
            days.forEach { store.markExternalImportDirtyDay(it.toString(), store.generation()) }
            assertEquals(days.toSet(), store.nativeSyncDirtyDays())
            assertNull(store.nativeSyncBatchCursor())
            store.nativeSyncBatchCursor(today, store.generation())
            assertEquals(today, store.nativeSyncBatchCursor())
            assertThrows(IllegalStateException::class.java) {
                store.nativeSyncBatchCursor(today.minusDays(1), store.generation() + 1)
            }
            assertEquals(today, store.nativeSyncBatchCursor())
            store.erase()
        }
    }

    @Test fun aWaitingBacklogIsShownAsANoteButNeverHidesAnError() = runBlocking<Unit> {
        suspend fun message(partial: Boolean) = NativeHealthProviderBatch.run({ true }, {}, includeSamsung = false) {
            Result.success(JSONObject().put("partial", partial).put("pendingDays", 401))
        }
        val waiting = message(partial = false)
        assertTrue(waiting.successful)
        for (language in listOf("hu", "en", "de", "ro"))
            assertTrue(waiting.json(language).getString("message").endsWith(": " + HealthSyncText.olderDaysPending(language)))
        val failed = message(partial = true)
        assertFalse(failed.successful)
        assertTrue(failed.json("en").getString("message").contains("partial sync"))
    }
}
