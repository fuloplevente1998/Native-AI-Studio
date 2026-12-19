package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.WearCommandQueueStore
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class AuditWearInboxTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = context.getSharedPreferences("trainpilot_wear_commands", 0)
    private val inbox = WearCommandQueueStore
    private fun command(id: String) = JSONObject().put("commandId", id)
        .put("workoutId", "workout").put("action", "requestHome").put("sequence", 1L)

    @Before @After fun reset() {
        check(prefs.edit().clear().commit())
    }

    @Test fun brokenPendingOrSeenCannotBeOverwrittenOrAcknowledged() {
        for (key in listOf("pending", "seen")) {
            for (bad in listOf("[", "{}", "[null]", "[{}]", "[]garbage")) {
                check(prefs.edit().clear().putString(key, bad).commit())
                assertThrows(Exception::class.java) { inbox.enqueue(context, command("new"), null) }
                assertThrows(Exception::class.java) { inbox.seen(context, "new") }
                assertFalse(inbox.ack(context, command("new"), "processed"))
                assertFalse(inbox.ack(context, "new"))
                assertEquals(mapOf(key to bad), prefs.all)
            }
        }
    }

    @Test fun legacyReceiptIdsStillPreventDuplicates() {
        check(prefs.edit().putString("seen", JSONArray().put("old").toString()).commit())
        inbox.enqueue(context, command("old"), null)
        assertTrue(inbox.seen(context, "old"))
        assertEquals(0, inbox.pending(context).length())
        inbox.enqueue(context, command("new"), null)
        assertEquals(1, inbox.pending(context).length())
    }

    @Test fun overflowKeepsExistingRowsAndAcceptsRedeliveryAfterSpaceIsFreed() {
        val rows = JSONArray()
        repeat(63) { rows.put(command("c$it")) }
        check(prefs.edit().putString("pending", rows.toString()).commit())
        inbox.enqueue(context, command("c63"), null)
        val full = prefs.getString("pending", null)
        inbox.enqueue(context, command("c63"), null)
        assertThrows(IllegalStateException::class.java) { inbox.enqueue(context, command("c64"), null) }
        assertEquals(full, prefs.getString("pending", null))
        assertFalse(inbox.seen(context, "c64"))
        assertTrue(inbox.ack(context, command("c0"), "processed"))
        inbox.enqueue(context, command("c64"), null)
        val retained = inbox.pending(context)
        assertEquals(64, retained.length())
        assertEquals((1..64).map { "c$it" }, (0 until 64).map { retained.getJSONObject(it).getString("commandId") })
    }

    // Model Android's memory update preceding a failed disk write. Allow the rollback through.
    private fun failFirstWrite(): Context {
        val backing = prefs
        var fail = true
        val faulty = object : SharedPreferences by backing {
            override fun edit(): SharedPreferences.Editor {
                val editor = backing.edit()
                return object : SharedPreferences.Editor by editor {
                    override fun commit(): Boolean {
                        val success = editor.commit()
                        if (!fail) return success
                        fail = false
                        return false
                    }
                }
            }
        }
        return object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                if (name == "trainpilot_wear_commands") faulty else super.getSharedPreferences(name, mode)
        }
    }

    @Test fun failedInsertRestoresPreviousCommandsAndAllowsRetry() {
        inbox.enqueue(context, command("one"), null)
        val before = prefs.all
        val failing = failFirstWrite()
        assertThrows(IllegalStateException::class.java) { inbox.enqueue(failing, command("two"), null) }
        assertEquals(before, prefs.all)
        inbox.enqueue(context, command("two"), null)
        assertEquals(2, inbox.pending(context).length())
    }

    @Test fun failedReceiptRollsBackBothLists() {
        inbox.enqueue(context, command("one"), null)
        val before = prefs.all
        assertFalse(inbox.ack(failFirstWrite(), command("one"), "processed"))
        assertEquals(before, prefs.all)
        assertFalse(inbox.seen(context, "one"))
        assertTrue(inbox.ack(context, command("one"), "processed"))
        assertTrue(inbox.seen(context, "one"))
        assertEquals(0, inbox.pending(context).length())
    }
}
