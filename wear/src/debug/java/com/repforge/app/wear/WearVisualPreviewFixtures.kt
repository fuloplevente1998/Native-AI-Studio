package com.repforge.app.wear

import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import androidx.annotation.RequiresApi
import java.util.concurrent.Executor
import org.json.JSONArray
import org.json.JSONObject

/**
 * Debug-only wear visual preview (CI screenshots). Fixed DEMO workout states, held only in this
 * process' memory: nothing here is saved to a store, published to the phone or logged. There is no
 * heart-rate sample at all: workout pages show the real "♥ Mérés indul…" start state (the wait clock is
 * reset per Activity), and `j-workout-no-signal` carries only an availability flag ("unavailable"), so it
 * shows "♥ – nincs jel". Never 0 or an invented number.
 */
val WEAR_VISUAL_PREVIEW_STATES: List<String> = listOf(
    "a-home-idle",
    "b-home-phone-controls",
    "c-home-watch-controls",
    "d-workout-watch",
    "e-workout-phone",
    "e2-workout-phone-awaiting",
    "f-overlay-watch",
    "g-overlay-phone",
    "h-handover-requesting",
    "i-workout-paused",
    "j-workout-no-signal",
    "k-quick-modes",
    "l-walk-timer",
    "m-zone-control",
    "n-metrics-large",
)

internal data class WearVisualPreviewFixture(
    val route: String,
    val workout: WearWorkout?,
    val overlay: Boolean = false,
    /** Health status only (no bpm/kcal value): drives the pulse line's "no signal" state. */
    val health: JSONObject? = null,
)

internal object WearVisualPreviewFixtures {
    private const val WORKOUT_ID = "visual-preview-fixture"

    private fun exercise(id: String, name: String, unit: String, load: String, sets: Int, weight: Double, reps: String) =
        JSONObject().put("id", id).put("name", name).put("loadType", load).put("repUnit", unit).put("targetReps", reps)
            .put("sets", JSONArray().apply { repeat(sets) { put(JSONObject().put("set", it + 1).put("weight", weight).put("reps", reps)) } })

    /** Program snapshot as the phone would send it (current protocol levels), no journal or health values. */
    fun home(): WatchHomeSnapshot {
        val day = JSONObject().put("id", "a").put("name", "A nap").put("programId", "preview").put("programName", "Előnézet A/B")
            .put("exercises", JSONArray()
                .put(exercise("goblet", "Goblet guggolás", "ism.", "dumbbell", 3, 12.5, "12"))
                .put(exercise("floor-press", "Nyomás kézisúlyzóval", "ism.", "dumbbell", 3, 10.0, "10"))
                .put(exercise("row", "Evezés kézisúlyzóval", "ism.", "dumbbell", 3, 12.5, "10")))
        return checkNotNull(WatchHomeStore.parse(JSONObject().put("schema", 1).put("restSeconds", 90)
            .put("activeProgramId", "preview").put("activeProgramName", "Előnézet A/B")
            .put("days", JSONArray().put(day))
            .put("quickExercises", JSONArray()
                .put(exercise("walking", "Séta / gyaloglás", "mp", "bodyweight", 1, 0.0, "")
                    .put("measurementType", "distance"))
                .put(exercise("plank", "Plank", "mp", "bodyweight", 1, 0.0, ""))
                .put(day.getJSONArray("exercises").getJSONObject(0)))
            .put("recommended", JSONObject().put("scheduleId", "").put("plannedStart", "").put("day", day))
            .put("ownershipProtocol193", 1).put("controlProtocol367", 6)
            .toString())) { "Preview home fixture did not parse" }
    }

    /** Second set of the first exercise is current; the first set is marked done (workout fixture, not a measurement). */
    private fun baseWorkout(home: WatchHomeSnapshot, now: Long): WearWorkout {
        val started = java.time.Instant.ofEpochMilli(now - 14 * 60_000L).toString()
        val created = home.createWorkout(home.days.first(), "", started)
        val first = created.exercises.first()
        val sets = first.sets.mapIndexed { index, set -> if (index == 0) set.copy(done = true) else set }
        return created.copy(workoutId = WORKOUT_ID, exercises = listOf(first.copy(sets = sets)) + created.exercises.drop(1))
    }

    /** Watch owns the timer (#193 committed), as after a watch start or a takeover. */
    private fun watchOwned(home: WatchHomeSnapshot, now: Long) = baseWorkout(home, now).copy(timerOwner = "watch", ownerEpoch193 = 2)

    /**
     * Phone owns the timer in the state the watch keeps after a committed handover to the phone:
     * WorkoutOwnership193 drops nativeExecutionProtocol/generation, so no remote pause target exists.
     */
    private fun phoneOwned(home: WatchHomeSnapshot, now: Long) = baseWorkout(home, now).copy(timerOwner = "phone", ownerEpoch193 = 3)

    fun state(id: String, home: WatchHomeSnapshot, now: Long = System.currentTimeMillis()): WearVisualPreviewFixture = when (id) {
        "a-home-idle" -> WearVisualPreviewFixture("home", null)
        "b-home-phone-controls" -> WearVisualPreviewFixture("home", phoneOwned(home, now))
        "c-home-watch-controls" -> WearVisualPreviewFixture("home", watchOwned(home, now))
        "d-workout-watch" -> WearVisualPreviewFixture("workout", watchOwned(home, now))
        "e-workout-phone" -> WearVisualPreviewFixture("workout", phoneOwned(home, now))
        "e2-workout-phone-awaiting" -> WearVisualPreviewFixture("workout", phoneOwned(home, now).copy(
            automation = WearAutomatic(enabled = true, owner = "phone", phase = "ready", paused = true, awaitingPhone = true)))
        "f-overlay-watch" -> WearVisualPreviewFixture("workout", watchOwned(home, now), overlay = true)
        "g-overlay-phone" -> WearVisualPreviewFixture("workout", phoneOwned(home, now), overlay = true)
        "h-handover-requesting" -> WearVisualPreviewFixture(WEAR_HANDOVER_ROUTE, phoneOwned(home, now).copy(
            handoff193 = JSONObject().put("state", "requested").put("source", "phone").put("target", "watch")
                .put("epoch", 4).toString()))
        "i-workout-paused" -> WearVisualPreviewFixture("workout", watchOwned(home, now).copy(workoutPaused = true))
        "j-workout-no-signal" -> WearVisualPreviewFixture("workout", watchOwned(home, now),
            health = JSONObject().put("workoutId", WORKOUT_ID).put("state", "active").put("heartRateAvailability", "unavailable"))
        "k-quick-modes" -> WearVisualPreviewFixture("quick", null)
        "l-walk-timer" -> WearVisualPreviewFixture("workout",
            home.createQuickWorkout(home.quickExercises.first(), java.time.Instant.ofEpochMilli(now).toString()))
        else -> throw IllegalArgumentException("Unknown wear preview state: $id")
    }
}

/**
 * The preview composition sees this context: SharedPreferences live in memory only, so the real UI
 * code (touch lock, feedback, daily health toggles) can neither read nor change the app's stores, and
 * binding or starting services is refused, so no Health Services client (passive listener register/clear)
 * or recording service can be reached from the preview. getApplicationContext() stays this wrapper.
 */
internal class WearVisualPreviewContext(base: Context) : ContextWrapper(base) {
    private val stores = HashMap<String, SharedPreferences>()
    override fun getApplicationContext(): Context = this
    override fun bindService(service: Intent, conn: ServiceConnection, flags: Int): Boolean = false
    override fun bindService(service: Intent, flags: Int, executor: Executor, conn: ServiceConnection): Boolean = false
    @RequiresApi(34) override fun bindService(service: Intent, conn: ServiceConnection, flags: Context.BindServiceFlags): Boolean = false
    @RequiresApi(34) override fun bindService(service: Intent, flags: Context.BindServiceFlags, executor: Executor, conn: ServiceConnection): Boolean = false
    override fun bindIsolatedService(service: Intent, flags: Int, instanceName: String, executor: Executor, conn: ServiceConnection): Boolean = false
    @RequiresApi(34) override fun bindIsolatedService(service: Intent, flags: Context.BindServiceFlags, instanceName: String, executor: Executor,
                                     conn: ServiceConnection): Boolean = false
    override fun startService(service: Intent?): ComponentName? = null
    override fun startForegroundService(service: Intent?): ComponentName? = null
    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
        synchronized(stores) { stores.getOrPut(name.orEmpty()) { MemoryPreferences() } }
    override fun deleteSharedPreferences(name: String?): Boolean = synchronized(stores) { stores.remove(name.orEmpty()) != null }
}

private class MemoryPreferences : SharedPreferences {
    private val values = HashMap<String, Any?>()
    private val listeners = LinkedHashSet<SharedPreferences.OnSharedPreferenceChangeListener>()
    override fun getAll(): Map<String, *> = synchronized(values) { HashMap(values) }
    override fun getString(key: String?, defValue: String?) = synchronized(values) { values[key] as? String ?: defValue }
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: Set<String>?) =
        synchronized(values) { (values[key] as? Set<String>)?.toSet() ?: defValues }
    override fun getInt(key: String?, defValue: Int) = synchronized(values) { values[key] as? Int ?: defValue }
    override fun getLong(key: String?, defValue: Long) = synchronized(values) { values[key] as? Long ?: defValue }
    override fun getFloat(key: String?, defValue: Float) = synchronized(values) { values[key] as? Float ?: defValue }
    override fun getBoolean(key: String?, defValue: Boolean) = synchronized(values) { values[key] as? Boolean ?: defValue }
    override fun contains(key: String?) = synchronized(values) { values.containsKey(key) }
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners += listener }
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners -= listener }
    override fun edit(): SharedPreferences.Editor = MemoryEditor()

    private inner class MemoryEditor : SharedPreferences.Editor {
        private val changes = HashMap<String, Any?>()
        private var clear = false
        private fun put(key: String, value: Any?): SharedPreferences.Editor { changes[key] = value; return this }
        override fun putString(key: String, value: String?) = put(key, value)
        override fun putStringSet(key: String, values: Set<String>?) = put(key, values?.toSet())
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun putLong(key: String, value: Long) = put(key, value)
        override fun putFloat(key: String, value: Float) = put(key, value)
        override fun putBoolean(key: String, value: Boolean) = put(key, value)
        override fun remove(key: String) = put(key, null)
        override fun clear(): SharedPreferences.Editor { clear = true; return this }
        override fun commit(): Boolean {
            synchronized(values) {
                if (clear) values.clear()
                changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
            }
            return true
        }
        override fun apply() { commit() }
    }
}
