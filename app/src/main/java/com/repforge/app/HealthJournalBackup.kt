package com.repforge.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import com.repforge.app.HealthJournalStore.Companion.HC
import com.repforge.app.HealthJournalStore.Companion.BLE
import com.repforge.app.HealthJournalStore.Companion.LEGACY
import com.repforge.app.HealthJournalStore.Companion.SAMSUNG
import com.repforge.app.HealthJournalStore.Companion.LOCK
import com.repforge.app.HealthJournalStore.Companion.time
import com.repforge.app.HealthJournalStore.Companion.text

/** Largest health journal a portable backup may carry: the one limit that export and restore share. */
private const val PORTABLE_CHARS = 18 * 1024 * 1024
private val SYNC_KEYS = arrayOf("lastSyncAt", "lastFullSyncAt", "lastAttemptAt", "lastSyncAt_$HC", "lastSyncAt_$SAMSUNG")
private val ROLLBACK_TABLES = arrayOf("records", "days", "deletions", "dirty_days")

internal class HealthJournalTooLargeException : IOException("Health journal exceeds 18 MB")

private fun HealthJournalStore.readSyncMeta(db: SQLiteDatabase): JSONObject {
    val sync = JSONObject()
    for (key in SYNC_KEYS) {
        val value = meta(db, key, "")
        if (value.isNotEmpty()) sync.put(key, value)
    }
    return sync
}

private fun HealthJournalStore.writeSyncMeta(db: SQLiteDatabase, sync: JSONObject?) {
    for (key in SYNC_KEYS) {
        if (sync != null && !sync.isNull(key)) putMeta(db, key, sync.getString(key))
        else db.delete("meta", "key=?", arrayOf(key))
    }
}

private fun dropRollbackCopy(db: SQLiteDatabase) {
    for (table in ROLLBACK_TABLES) db.execSQL("DROP TABLE IF EXISTS rollback_$table")
}

@Throws(Exception::class)
internal fun HealthJournalStore.exportSnapshot(): JSONObject {
    return transaction { db ->
        val out = JSONObject().put("schemaVersion", 1)
        val records = JSONArray()
        val days = JSONArray()
        val deleted = JSONArray()
        var size = 0
        db.rawQuery("SELECT json FROM records ORDER BY row_id", null).use { c ->
            while (c.moveToNext()) {
                val json = c.getString(0)
                size += json.length
                if (size > PORTABLE_CHARS) throw HealthJournalTooLargeException()
                records.put(JSONObject(json))
            }
        }
        db.rawQuery("SELECT day,channel,source,json FROM days ORDER BY day", null).use { c ->
            while (c.moveToNext()) {
                days.put(
                    JSONObject()
                        .put("day", c.getString(0))
                        .put("channel", c.getString(1))
                        .put("source", c.getString(2))
                        .put("data", JSONObject(c.getString(3)))
                )
            }
        }
        db.rawQuery("SELECT record_id,deleted_ms FROM deletions", null).use { c ->
            while (c.moveToNext()) {
                deleted.put(JSONObject().put("recordId", c.getString(0)).put("deletedMs", c.getLong(1)))
            }
        }
        out.put("records", records).put("days", days).put("deletions", deleted).put("syncMeta", readSyncMeta(db))
        try {
            BackupJsonIO.requireWithinCharacters(out, PORTABLE_CHARS)
        } catch (_: IOException) {
            throw HealthJournalTooLargeException()
        }
        out
    }
}

@Throws(Exception::class)
private fun HealthJournalStore.replace(db: SQLiteDatabase, snapshot: JSONObject) {
    if (snapshot.getInt("schemaVersion") != 1) {
        throw IllegalArgumentException("Unsupported health backup")
    }
    val records = snapshot.getJSONArray("records")
    val days = snapshot.getJSONArray("days")
    val deleted = snapshot.optJSONArray("deletions")
    // No separate row limit: export does not have one, so such a backup could never be restored.
    BackupJsonIO.requireWithinCharacters(snapshot, PORTABLE_CHARS)
    db.delete("records", null, null)
    db.delete("days", null, null)
    db.delete("deletions", null, null)
    if (deleted != null) {
        for (i in 0 until deleted.length()) {
            val d = deleted.getJSONObject(i)
            val v = ContentValues().apply {
                put("record_id", text(d, "recordId", 200))
                put("deleted_ms", time(d, "deletedMs"))
            }
            db.insertOrThrow("deletions", null, v)
        }
    }
    for (i in 0 until records.length()) {
        upsert(db, records.getJSONObject(i))
    }
    for (i in 0 until days.length()) {
        val d = days.getJSONObject(i)
        val channel = d.getString("channel")
        val source = d.getString("source")
        if (channel !in listOf(HC, BLE, LEGACY, SAMSUNG) || source.isEmpty() || source.length > 255) {
            throw IllegalArgumentException("Invalid day source")
        }
        saveDay(db, d.getString("day"), channel, source, d.getJSONObject("data"))
    }
    writeSyncMeta(db, snapshot.optJSONObject("syncMeta"))
    putMeta(db, "migrated_v1", "true")
}

@Throws(Exception::class)
internal fun HealthJournalStore.prepareRestore(snapshot: JSONObject): String {
    return transaction { db ->
        if (meta(db, "restore_pending", "").isNotEmpty()) {
            throw IllegalStateException("Restore already pending")
        }
        db.execSQL("SAVEPOINT validate_health")
        try {
            replace(db, snapshot)
        } finally {
            db.execSQL("ROLLBACK TO validate_health")
            db.execSQL("RELEASE validate_health")
        }
        val token = UUID.randomUUID().toString()
        // The device's own journal is kept as table copies: it has no portable size limit
        // and is never held in memory, so a large journal does not block a restore.
        dropRollbackCopy(db)
        for (table in ROLLBACK_TABLES) db.execSQL("CREATE TABLE rollback_$table AS SELECT * FROM $table")
        putMeta(db, "restore_old_sync", readSyncMeta(db).toString())
        putSnapshot(db, "restore_next", snapshot)
        putMeta(db, "restore_pending", token)
        token
    }
}

@Throws(Exception::class)
internal fun HealthJournalStore.installRestore(token: String) {
    transaction { db ->
        if (token != meta(db, "restore_pending", "")) {
            throw IllegalArgumentException("Invalid restore token")
        }
        replace(db, readSnapshot(db, "restore_next"))
        db.delete("dirty_days", null, null) // They describe the replaced journal.
        putMeta(db, "generation", (generation() + 1L).toString())
        null
    }
}

private fun HealthJournalStore.rollBack(db: SQLiteDatabase) {
    // An older version's pending restore lacks some copies (1.8.2: dirty_days) or all of them (a JSON snapshot).
    // Its dirty_days then stay as they are: a pending restore blocks every other journal write.
    val copied = ROLLBACK_TABLES.filter { table ->
        db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", arrayOf("rollback_$table"))
            .use { it.moveToFirst() }
    }
    if (copied.isEmpty()) return replace(db, readSnapshot(db, "restore_old"))
    for (table in copied) {
        db.delete(table, null, null)
        db.execSQL("INSERT INTO $table SELECT * FROM rollback_$table")
    }
    writeSyncMeta(db, JSONObject(meta(db, "restore_old_sync", "{}")))
    putMeta(db, "migrated_v1", "true")
}

@Throws(Exception::class)
internal fun HealthJournalStore.finishRestore(token: String, commit: Boolean) {
    transaction { db ->
        if (token != meta(db, "restore_pending", "")) {
            throw IllegalArgumentException("Invalid restore token")
        }
        if (!commit) rollBack(db)
        dropRollbackCopy(db)
        db.delete("meta_parts", "key IN ('restore_old','restore_next','restore_old_sync')", null)
        db.delete("meta", "key IN ('restore_pending','restore_old','restore_next','restore_old_sync')", null)
        putMeta(db, "generation", (generation() + 1L).toString())
        null
    }
}

internal fun HealthJournalStore.pendingRestore(): String {
    synchronized(LOCK) {
        return meta(readableDatabase, "restore_pending", "")
    }
}

@Throws(Exception::class)
internal fun HealthJournalStore.erase() {
    transaction { db ->
        val epoch = generation() + 1L
        db.delete("records", null, null)
        db.delete("days", null, null)
        db.delete("meta", null, null)
        db.delete("deletions", null, null)
        db.delete("dirty_days", null, null)
        dropRollbackCopy(db)
        putMeta(db, "generation", epoch.toString())
        putMeta(db, "migrated_v1", "true")
        null
    }
}
