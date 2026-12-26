package com.repforge.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Foreground orchestration only: existing adapters own SDK IO and the journal owns all data. */
internal object NativeHealthSync {
    /** One flight reads at most this many days. */
    const val DAY_LIMIT = 530
    /** Above the limit a flight takes only this many marked older days, so it can finish and store its token. */
    const val MARKED_BATCH = 100

    class Checkpoint(
        val scope: String = "", val token: String = "", val initialized: Boolean = false,
        val revision: Long = 0
    ) {
        override fun toString(): String = "Health checkpoint (private)"
    }
    class ChangePage(val nextToken: String, val hasMore: Boolean, val days: Set<LocalDate>, val deleted: Boolean = false) {
        override fun toString(): String = "Health change page (private)"
    }
    enum class Stage { PREPARING, CHANGES, DAYS, COMPLETE }
    data class Progress(val stage: Stage, val completed: Int = 0, val total: Int = 0, val pages: Int = 0,
        val publishedDay: LocalDate? = null)
    data class Report(val full: Boolean, val completedDays: Int, val failedDays: List<LocalDate>, val retryable: Boolean = false,
        val changeTrackingUnavailable: Boolean = false, val pendingDays: Int = 0) {
        val successful: Boolean get() = failedDays.isEmpty() && !changeTrackingUnavailable && pendingDays == 0
    }
    interface Provider {
        val changesSupported: Boolean
        suspend fun createToken(): String
        /** Applies exactly one page durably under the publication guard before returning it. */
        suspend fun pollPage(token: String): ChangePage
        fun invalidToken(error: Throwable): Boolean
        fun changeLogUnavailable(error: Throwable): Boolean = false
        /** Returns false for a partial read; received fields are still durable and visible. */
        suspend fun readDay(day: LocalDate): Boolean
        suspend fun requireIdentity()
    }
    interface Journal {
        suspend fun checkpoint(): Checkpoint
        /** Every day durably marked for another read. A complete read removes the mark. */
        suspend fun dirtyDays(): Set<LocalDate>
        /** Restores the mark of a day whose read was interrupted. */
        suspend fun keepDirty(day: LocalDate) {}
        /** The last marked day of the previous batch: the next one continues below it. */
        suspend fun batchCursor(): LocalDate? = null
        suspend fun saveBatchCursor(day: LocalDate) {}
        suspend fun attempt(at: Instant)
        suspend fun commit(expected: Checkpoint, next: Checkpoint, full: Boolean, at: Instant)
        /** Days were read completely without a usable change feed: record the sync time only (no token). */
        suspend fun dataSynced(at: Instant) {}
    }

    fun recentDays(today: LocalDate, count: Int): List<LocalDate> {
        require(count in 1..30)
        return (count - 1 downTo 0).map { today.minusDays(it.toLong()) }
    }

    /** Local dates, not multiples of 24 hours. Today ends at the captured current instant. */
    fun window(day: LocalDate, zone: ZoneId, now: Instant): Pair<Instant, Instant> {
        val start = day.atStartOfDay(zone).toInstant()
        val end = minOf(day.plusDays(1).atStartOfDay(zone).toInstant(), now)
        require(end.isAfter(start)) { "Health day has not started yet" }
        return start to end
    }

    /** Whole-day step records must not be prorated by an elapsed-time cutoff. */
    fun stepAggregateEnd(day: LocalDate, zone: ZoneId): Instant =
        day.plusDays(1).atStartOfDay(zone).toInstant()

    suspend fun run(
        provider: Provider, journal: Journal, scope: String, today: LocalDate,
        explicitFull: Boolean, guard: () -> Unit, progress: suspend (Progress) -> Unit,
        now: () -> Instant = Instant::now
    ): Report {
        guard()
        progress(Progress(Stage.PREPARING))
        journal.attempt(now())
        val old = journal.checkpoint()
        var full = explicitFull || !old.initialized || old.scope != scope ||
            (provider.changesSupported && old.token.isEmpty())
        var changesAvailable = provider.changesSupported
        var changeTrackingUnavailable = false
        fun fallback(error: Exception): Boolean {
            guard()
            if (!provider.changeLogUnavailable(error)) return false
            changesAvailable = false
            changeTrackingUnavailable = true
            full = true
            return true
        }
        var candidate = old.token
        var pages = 0
        val changed = sortedSetOf<LocalDate>()
        suspend fun poll() {
            do {
                guard()
                provider.requireIdentity()
                val page = provider.pollPage(candidate)
                guard()
                require(page.nextToken.isNotEmpty()) { "Missing change token" }
                check(!page.hasMore || page.nextToken != candidate) { "Change log made no progress" }
                if (page.deleted) full = true // Unknown/legacy record IDs may lack a local day: reconcile the full window.
                candidate = page.nextToken
                changed.addAll(page.days.filter { it <= today })
                progress(Progress(Stage.CHANGES, pages = ++pages))
                // A bounded flight never silently truncates/acknowledges an unfinished log.
                check(pages <= 500) { "Change log exceeds foreground budget; retry full sync" }
            } while (page.hasMore)
        }
        if (provider.changesSupported) {
            if (!full) {
                try { poll() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    guard()
                    if (!fallback(error)) {
                        if (!provider.invalidToken(error)) throw error
                        full = true
                    }
                }
            }
            if (full && changesAvailable) {
                provider.requireIdentity()
                try {
                    candidate = provider.createToken() // Before snapshot: concurrent SDK writes cannot fall in a gap.
                    require(candidate.isNotEmpty()) { "Missing change token" }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { if (!fallback(error)) throw error }
            }
        } else candidate = "" // Samsung SDK has no change-log contract.

        val failures = sortedSetOf<LocalDate>()
        val completed = mutableSetOf<LocalDate>()
        val transientDays = mutableSetOf<LocalDate>()
        val recent = recentDays(today, if (full) 30 else 2).toSet()
        val deferred = mutableSetOf<LocalDate>()
        var marked = emptySet<LocalDate>()
        suspend fun markedDays(): Set<LocalDate> =
            if (provider.changesSupported) journal.dirtyDays().filter { it <= today }.toSet() else emptySet()
        suspend fun read(days: Set<LocalDate>) {
            check(days.size <= DAY_LIMIT) { "Too many unmarked Health days for one sync" }
            var done = 0
            progress(Progress(Stage.DAYS, done, days.size, pages))
            for (day in days.sortedDescending()) {
                guard()
                provider.requireIdentity()
                val result = try { provider.readDay(day) }
                catch (failure: Exception) {
                    // The read clears the mark before the day's workouts are imported.
                    if (day in marked) withContext(NonCancellable) { journal.keepDirty(day) }
                    if (failure is CancellationException) throw failure
                    guard()
                    if (com.repforge.app.ui.health.NativeHealthAppRefreshPolicy.transient(failure)) transientDays.add(day)
                    null
                }
                guard()
                if (result == true) { failures.remove(day); completed.add(day); transientDays.remove(day) }
                else { failures.add(day); completed.remove(day) }
                progress(Progress(Stage.DAYS, ++done, days.size, pages, publishedDay = day.takeIf { result != null }))
            }
        }
        /** Over the limit only marked older days wait: they keep their mark, so no later sync can miss them. */
        suspend fun readWithinLimit(days: Set<LocalDate>) {
            marked = markedDays()
            if (days.size <= DAY_LIMIT) return read(days)
            val (older, required) = days.partition { it in marked && it !in recent }
            val cursor = journal.batchCursor()
            val (next, restart) = older.sortedDescending().partition { cursor == null || it < cursor }
            val batch = (next + restart).take(MARKED_BATCH)
            deferred.addAll(older - batch.toSet())
            read((required + batch).toSet())
            // Days that keep failing must not hold back the ones after them.
            batch.lastOrNull()?.let { journal.saveBatchCursor(it) }
        }
        readWithinLimit(recent + markedDays() + changed)
        if (full && changesAvailable) {
            changed.clear()
            try { poll() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { if (!fallback(error)) throw error }
            // Include deletes/updates that happened while reading the 30-day snapshot.
            readWithinLimit(changed.toSet())
        }
        deferred.removeAll(completed)
        guard()
        provider.requireIdentity() // Permission IPC outside the local publication lease.
        // The token may pass an unread day only while the journal still marks it; recent days must be read.
        val unread = failures + deferred
        val settled = unread.isEmpty() || unread.none { it in recent } && markedDays().containsAll(unread)
        // A snapshot cannot acknowledge unseen deletes/older changes from a broken change feed.
        if (settled && !changeTrackingUnavailable) journal.commit(old, Checkpoint(scope, candidate, true), full, now())
        else if (settled) journal.dataSynced(now()) // 2774: data is current; the token stays unset.
        progress(Progress(Stage.COMPLETE, completed.size, completed.size + failures.size, pages))
        return Report(full, completed.size, failures.toList(), failures.any { it in transientDays }, changeTrackingUnavailable,
            pendingDays = deferred.size)
    }
}
