package com.example

import com.repforge.app.appendDriveFilePage
import com.repforge.app.checkedSnapshotData
import com.repforge.app.pruneCheckedSnapshots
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
