package com.repforge.app

import com.repforge.app.data.db.NativeBuiltinCatalog
import com.repforge.shared.LegacySyncIdentity18
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sparse per-ID revisions travel with the accepted Drive snapshot and its owner-scoped cloudBase.
 * No wall clock: an old device can return after months. Only a missing row in a complete local
 * export relative to this phone's base creates a deletion. Remote omission alone is not evidence.
 */
internal object DriveCollectionMerge {
    const val META = "driveCollectionRevisions1"
    private const val LIMIT = 50000
    private val catalog by lazy { NativeBuiltinCatalog.exercises.mapTo(hashSetOf()) { it.id } }
    private data class Version(val revision: Long, val value: Any?) {
        val content by lazy { LegacySyncIdentity18.canonical(value) }
    }
    private data class Snapshot(val rows: Map<String, Version>, val complete: Boolean)

    private fun read(doc: JSONObject?, key: String): Snapshot? {
        val rows = linkedMapOf<String, Version>()
        val complete = doc?.has(key) == true
        if (complete) {
            val array = doc?.optJSONArray(key) ?: return null
            if (key == NativeExerciseFavorites.KEY) {
                for (id in NativeExerciseFavorites.decode(array)) rows[id] = Version(0, id)
            } else for (i in 0 until array.length()) {
                val row = array.optJSONObject(i) ?: return null
                val id = (row.opt("id") as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                if (rows.put(id, Version(0, row)) != null) return null
            }
        }
        if (doc == null || !doc.has(META)) return Snapshot(rows, complete)
        val meta = doc.getJSONObject(META)
        if (!meta.has(key)) return Snapshot(rows, complete)
        val versions = meta.getJSONArray(key)
        require(complete && versions.length() <= LIMIT)
        for (i in 0 until versions.length()) {
            val entry = versions.getJSONObject(i)
            val id = entry.get("id") as? String ?: error("Invalid Drive row ID")
            val rev = entry.get("revision")
            require(rev is Int || rev is Long)
            val revision = (rev as Number).toLong()
            val old = rows[id]
            require(id.isNotBlank() && id.length <= 1000 && revision in 1..Long.MAX_VALUE / 2)
            require(old == null || old.revision == 0L)
            require(entry.get("deleted") == (old == null))
            rows[id] = Version(revision, old?.value)
        }
        return Snapshot(rows, true)
    }

    /** Null means an unkeyed legacy collection: let the historical whole-key resolver handle it. */
    fun merge(key: String, local: JSONObject, base: JSONObject?, remotes: List<JSONObject>,
              preferLocal: Boolean, metadata: JSONObject): JSONArray? {
        val before = read(base, key) ?: return null
        val phone = read(local, key) ?: return null
        val devices = remotes.map { read(it, key) ?: return null }
        if (!phone.complete && devices.none { it.complete }) return null
        val ids = linkedSetOf<String>()
        ids.addAll(phone.rows.keys)
        devices.forEach { ids.addAll(it.rows.keys) }
        ids.addAll(before.rows.keys)
        val result = JSONArray()
        val revisions = JSONArray()
        for (id in ids) {
            val original = before.rows[id]
            val localRow = if (phone.complete) phone.rows[id] else original
            val baseRev = original?.revision ?: 0L
            val protected = key == "exercises" && id in catalog
            val changed = before.complete && phone.complete && localRow?.content != original?.content &&
                !(original?.value == null && localRow == null) && !(protected && localRow == null)
            val candidates = devices.mapNotNull { it.rows[id] }.filter { remote ->
                remote.revision >= baseRev && !(protected && remote.value == null) &&
                    (remote.revision > baseRev || remote.content != original?.content)
            }
            val latest = candidates.maxOfOrNull { it.revision } ?: baseRev
            val newest = candidates.filter { it.revision == latest }
            // All replicas must settle already published conflicts identically, even if they
            // receive the device heads in opposite order. Prefer a live edit over deletion.
            val remote = if (latest == 0L) newest.lastOrNull() else
                (newest + listOfNotNull(original?.takeIf { latest == baseRev && newest.isNotEmpty() }))
                    .maxWithOrNull(compareBy<Version> { it.value != null }.thenBy { it.content })
            // Equal nonzero revisions with different payloads are concurrent writes.
            val hasLocalClaim = changed || (!before.complete && localRow != null && latest == 0L)
            val winner = when {
                remote == null -> if (changed) localRow else original ?: localRow
                !hasLocalClaim -> remote
                localRow?.value == null -> remote
                remote.value == null || preferLocal -> localRow
                else -> remote
            }
            val value = winner?.value
            if (value != null) result.put(value)
            // Advance once for an edit or a resolved tie. Never bump merely for re-reading a snapshot.
            val disputed = newest.any { it.content != winner?.content } ||
                (hasLocalClaim && remote != null && localRow?.content != remote.content)
            val revision = if (changed || disputed || (remote != null && latest == baseRev && before.complete))
                latest + 1 else latest
            if (revision > 0) {
                require(id.length <= 1000 && revision <= Long.MAX_VALUE / 2)
                revisions.put(JSONObject().put("id", id).put("revision", revision).put("deleted", value == null))
            }
        }
        require(revisions.length() <= LIMIT)
        if (revisions.length() > 0) metadata.put(key, revisions)
        if (key == NativeExerciseFavorites.KEY) NativeExerciseFavorites.decode(result)
        return result
    }
}
