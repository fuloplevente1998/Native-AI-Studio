package com.repforge.app

import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DriveCollectionMergeTest {
    private val repo by lazy { GoogleSyncRepository(ApplicationProvider.getApplicationContext()) }
    private fun snapshot(vararg rows: String, key: String = "programs") = JSONObject().put(key,
        JSONArray().apply { rows.forEach { put(JSONObject().put("id", it.take(1)).put("name", it).put("custom", true)) } })
    private fun merge(local: JSONObject, base: JSONObject?, vararg devices: JSONObject, phone: Boolean = true) =
        repo.mergeSync18(local, devices.toList(), base, emptyList(), emptySet(), emptySet(), phone)
    private fun names(doc: JSONObject, key: String = "programs"): List<String> {
        val array = doc.getJSONArray(key)
        return (0 until array.length()).map { array.getJSONObject(it).getString("name") }
    }

    @Test fun independentEditsSurviveThreePhonesAndRoundTrip() {
        for (key in listOf("programs", "exercises")) {
            val base = snapshot("A", "B", "C", key = key)
            val phone = snapshot("A1", "B", "C", key = key)
            val other = snapshot("A", "B2", "C", key = key)
            val last = snapshot("A", "B", "C3", "D", key = key)
            val merged = merge(phone, base, other, last)
            val expected = listOf("A1", "B2", "C3", "D")
            assertEquals(expected, names(merged, key))
            val local = snapshot(*expected.toTypedArray(), key = key)
            assertEquals(expected, names(merge(local, JSONObject(merged.toString()), other, last), key))
            assertEquals(listOf("A1", "B", "C"), names(phone, key))
        }
    }

    @Test fun firstSyncUnionsAndPreferenceOnlyAffectsTheContestedId() {
        for (phone in listOf(true, false)) {
            val result = merge(snapshot("A1", "B"), null, snapshot("A2", "C"), phone = phone)
            assertEquals(listOf(if (phone) "A1" else "A2", "B", "C"), names(result))
        }
    }

    @Test fun deletionSurvivesOldDeviceAndIntentionalRecreation() {
        val previous = snapshot("A", "B")
        val removed = merge(snapshot("B"), previous, previous)
        assertEquals(listOf("B"), names(removed))
        assertEquals(listOf("B"), names(merge(previous, previous, JSONObject(removed.toString()), previous)))
        val restored = merge(snapshot("A2", "B"), removed, removed)
        assertEquals(listOf("A2", "B"), names(merge(previous, previous, restored, removed)))
    }

    @Test fun editSurvivesConcurrentDeletionAndOldSnapshotsCannotEraseByOmission() {
        val base = snapshot("A", "B")
        assertEquals(setOf("A2", "B"), names(merge(snapshot("B"), base, snapshot("A2", "B"))).toSet())
        assertEquals(listOf("A", "B"), names(merge(base, base, snapshot("B"), phone = false)))
        assertEquals(listOf("A", "B"), names(merge(JSONObject(), base, base)))
    }

    @Test fun favoriteRemovalAndIndependentAdditionConverge() {
        fun favorites(vararg ids: String) = JSONObject().put("exerciseFavorites", JSONArray(ids.toList()))
        val old = favorites("a", "b")
        val result = merge(favorites("b"), old, favorites("a", "b", "c"))
        assertEquals(listOf("b", "c"), NativeExerciseFavorites.decode(result.get("exerciseFavorites")))
        assertEquals(listOf("b", "c"), NativeExerciseFavorites.decode(
            merge(old, old, result, old).get("exerciseFavorites")))
    }

    @Test fun publishedConcurrentEditsConvergeRegardlessOfDeviceOrder() {
        val old = snapshot("A")
        val first = merge(snapshot("A1"), old, old)
        val second = merge(snapshot("A2"), old, old)
        val a = merge(snapshot("A1"), first, first, second)
        val b = merge(snapshot("A2"), second, second, first)
        assertEquals(names(a), names(b))
        assertEquals(a.getJSONObject(DriveCollectionMerge.META).toString(),
            b.getJSONObject(DriveCollectionMerge.META).toString())
        val again = merge(snapshot(names(a).single()), a, first, second)
        assertEquals(names(a), names(again))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidDeletionOfPresentRowFailsClosed() {
        val old = snapshot("A")
        val edit = merge(snapshot("A1"), old, old)
        edit.getJSONObject(DriveCollectionMerge.META).getJSONArray("programs")
            .getJSONObject(0).put("deleted", true)
        merge(old, old, edit)
    }

    @Test fun duplicateLegacyIdsDoNotSilentlyCollapse() {
        val local = snapshot("A", "A2")
        assertEquals(listOf("A", "A2"), names(merge(local, null, snapshot("B"))))
    }
}
