package com.example

import com.repforge.app.IncompleteDriveSnapshot
import com.repforge.app.appendDriveFilePage
import com.repforge.app.checkedSnapshotData
import com.repforge.app.pruneCheckedSnapshots
import com.repforge.app.selectSnapshots18
import com.repforge.app.snapshotsToPrune
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditDriveRetentionTest {
    private val device = "12345678-1234-1234-1234-123456789012"
    private fun files() = JSONArray().apply {
        for (i in listOf(4, 1, 2, 3)) {
            put(JSONObject().put("id", "f$i").put("name", "repforge-sync-$device-f$i.json")
                .put("createdTime", "2026-12-0${i}T00:00:00Z"))
        }
    }

    private fun snapshot() = JSONObject().put("app", "RepForgeSync").put("schema", 1)
        .put("owner", "account").put("device", device)
        .put("data", JSONObject().put("history", JSONArray()).put("weights", JSONArray()))

    @Test fun incompleteSearchCannotBeTreatedAsAnEmptyDrive() {
        val all = JSONArray()
        appendDriveFilePage(all, JSONObject().put("files", JSONArray()))
        assertThrows(IOException::class.java) { appendDriveFilePage(all, JSONObject()) }
        assertThrows(IOException::class.java) {
            appendDriveFilePage(all, JSONObject().put("files", files()).put("incompleteSearch", true))
        }
        assertEquals(0, all.length())
    }

    @Test fun missingDataCannotBecomeAnEmptyCurrentSnapshot() {
        for (value in listOf(JSONObject.NULL, JSONObject(), JSONArray(), "invalid")) {
            assertThrows(IOException::class.java) {
                checkedSnapshotData(snapshot().put("data", value), "account")
            }
        }
        assertThrows(IOException::class.java) {
            checkedSnapshotData(snapshot().apply { remove("data") }, "account")
        }
        assertEquals(0, checkedSnapshotData(snapshot(), "account").getJSONArray("history").length())
    }

    @Test fun malformedCollectionHasALocalizedFailureWithoutPayload() {
        for (key in listOf("history", "weights")) {
            for (bad in listOf(JSONObject.NULL, JSONObject(), JSONArray().put("private-record"))) {
                val envelope = snapshot()
                envelope.getJSONObject("data").put(key, bad)
                val failure = assertThrows(IncompleteDriveSnapshot::class.java) {
                    checkedSnapshotData(envelope, "account")
                }
                val translations = listOf("hu", "en", "de", "ro").map { failure.messageFor(it) }
                assertEquals(4, translations.toSet().size)
                assertTrue(translations.none { it.isBlank() || it.contains("private-record") })
                assertEquals(failure.messageFor("en"), failure.messageFor("unknown"))
            }
        }
    }

    @Test fun corruptRetainedCopyOrLateReadFailurePreventsEveryDelete() {
        for (id in listOf("f4", "f1", "f2", "f3")) {
            val deleted = mutableListOf<String>()
            assertThrows(IOException::class.java) {
                pruneCheckedSnapshots(files(), "account", { key ->
                    if (key != id) snapshot()
                    else if (key == "f4") snapshot().apply { remove("data") }
                    else throw IOException("read failed")
                }, { deleted.add(it) })
            }
            assertTrue(deleted.isEmpty())
        }
    }

    @Test fun duplicateListEntryCannotDisplaceAValidCopy() {
        val rows = files()
        rows.put(rows.getJSONObject(0))
        assertThrows(IOException::class.java) {
            pruneCheckedSnapshots(rows, "account", { snapshot() }, { fail("unexpected delete") })
        }
    }

    @Test fun wrongOwnerOrDeviceBlocksPruning() {
        for (field in listOf("owner", "device")) {
            assertThrows(IOException::class.java) {
                pruneCheckedSnapshots(files(), "account", { id ->
                    if (id == "f3") snapshot().put(field, "different") else snapshot()
                }, { fail("unexpected delete") })
            }
        }
    }

    private fun row(id: String, time: String, origin: String = device) = JSONObject()
        .put("id", id).put("name", "repforge-sync-$origin-$id.json").put("createdTime", time)

    @Test fun fractionalSecondsOrderMatchesRetentionEvenAcrossTimeZones() {
        val rows = listOf(row("new", "2026-12-01T00:00:00.001Z"),
            row("old", "2026-12-01T01:00:00+01:00"), row("same", "2026-12-01T00:00:00Z"))
        for (input in listOf(rows, rows.reversed())) {
            val (current, older) = selectSnapshots18(JSONArray(input))
            assertEquals("new", current.single().getString("id"))
            assertEquals(listOf("old", "same"), older.map { it.getString("id") })
            assertEquals(listOf("old", "same"), snapshotsToPrune(input, 1).map { it.getString("id") })
        }
    }

    @Test fun equalTimestampsHaveStableWinnersRegardlessOfPageOrder() {
        val rows = listOf("c", "a", "b").map { row(it, "2026-12-01T00:00:00Z") }
        for (input in listOf(rows, rows.reversed())) {
            assertEquals("c", selectSnapshots18(JSONArray(input)).first.single().getString("id"))
            assertEquals(listOf("a", "b"), snapshotsToPrune(input, 1).map { it.getString("id") })
        }
    }

    @Test fun archiveCapPreservesOldestPerDeviceThenNewestAcrossDevices() {
        val other = "22345678-1234-1234-1234-123456789012"
        val rows = (0..51).map { row("a$it", java.time.Instant.ofEpochSecond(100L + it).toString()) } +
            listOf(row("b0", "2026-12-01T00:00:00Z", other), row("b1", "2026-12-02T00:00:00Z", other),
                row("b2", "2026-12-03T00:00:00Z", other), JSONObject().put("name", "other.json"))
        for (input in listOf(rows, rows.reversed())) {
            val (current, archive) = selectSnapshots18(JSONArray(input))
            assertEquals(listOf("a51", "b2"), current.map { it.getString("id") })
            assertEquals(listOf("a0", "b0", "b1") + (50 downTo 6).map { "a$it" }, archive.map { it.getString("id") })
        }
    }

    @Test fun invalidTimestampPreventsSelectionAndDeletion() {
        val rows = files()
        rows.getJSONObject(2).put("createdTime", "yesterday")
        assertThrows(java.time.format.DateTimeParseException::class.java) { selectSnapshots18(rows) }
        assertThrows(java.time.format.DateTimeParseException::class.java) {
            pruneCheckedSnapshots(rows, "account", { snapshot() }, { fail("unexpected delete") })
        }
    }

    @Test fun healthyRunChecksAllCopiesThenDeletesOnlyOldest() {
        val checked = mutableSetOf<String>()
        val deleted = mutableListOf<String>()
        val result = pruneCheckedSnapshots(files(), "account", { checked.add(it); snapshot() }, {
            assertEquals(4, checked.size)
            deleted.add(it)
        })
        assertEquals(listOf("f1"), deleted)
        assertEquals(1, result.getInt("deleted"))
    }
}
