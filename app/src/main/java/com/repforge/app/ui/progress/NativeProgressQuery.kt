package com.repforge.app.ui.progress

import com.repforge.app.localization.I18nOverlay
import androidx.room.InvalidationTracker
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.db.ProgressMuscleSummary
import com.repforge.app.data.db.WorkoutHistoryDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.time.ZoneId
import kotlin.math.max

/** Progress-only projections: one exercise at a time; no full journal graphs, photos or GPS. */
internal object NativeProgressQuery {
    private const val PAGE = 256
    private val groups = listOf("chest", "back", "shoulders", "arms", "core", "legs")

    fun muscleGroup(key: String): String = when (key.lowercase()) {
        "biceps", "triceps", "forearms" -> "arms"
        "cardio", "quads", "hamstrings", "glutes", "calves" -> "legs"
        "abs", "abdominals" -> "core"
        "lats" -> "back"
        else -> key.lowercase()
    }

    // The first explicit target is used only to refine a broad catalog key. Each saved
    // set still belongs to just one row; supporting muscles are not added again.
    fun detailedMuscleGroup(key: String, catalogTarget: String): String {
        val normalized = key.trim().lowercase(java.util.Locale.ROOT)
        val primaryTarget = catalogTarget.substringBefore('/').trim().lowercase(java.util.Locale.ROOT)
        return when (normalized) {
            "biceps", "triceps", "forearms", "glutes", "quads", "hamstrings", "calves" -> normalized
            "legs", "arms" -> when (primaryTarget) {
                "bicepsz", "biceps" -> if (normalized == "arms") "biceps" else normalized
                "tricepsz", "triceps" -> if (normalized == "arms") "triceps" else normalized
                "alkar", "forearms" -> if (normalized == "arms") "forearms" else normalized
                "far", "farizom", "glutes" -> if (normalized == "legs") "glutes" else normalized
                "combhajlító", "hamstrings" -> if (normalized == "legs") "hamstrings" else normalized
                "vádli", "calves" -> if (normalized == "legs") "calves" else normalized
                "négyfejű combizom", "quads", "quadriceps" -> if (normalized == "legs") "quads" else normalized
                else -> normalized
            }
            else -> muscleGroup(normalized)
        }
    }

    fun muscle(rows: List<ProgressMuscleSummary>, language: String): List<MuscleLoadUiModel> {
        val counts = groups.associateWith { 0 }.toMutableMap()
        for (row in rows) {
            val key = muscleGroup(row.muscleKey)
            if (key in counts && row.setsCount > 0)
                counts[key] = (counts.getValue(key).toLong() + row.setsCount).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
        val labels = when (language) {
            "en" -> listOf(I18nOverlay.en("Chest"), I18nOverlay.en("Back"), I18nOverlay.en("Shoulders"), I18nOverlay.en("Arms"), I18nOverlay.en("Core"), I18nOverlay.en("Legs"))
            "de" -> listOf("Brust", "Rücken", "Schultern", "Arme", "Rumpf", "Beine")
            "ro" -> listOf("Piept", "Spate", "Umeri", "Brațe", "Trunchi", "Picioare")
            else -> listOf("Mell", "Hát", "Váll", "Kar", "Törzs", "Láb")
        }
        val highest = max(1, counts.values.maxOrNull() ?: 0)
        return groups.mapIndexed { index, key ->
            val count = counts.getValue(key)
            MuscleLoadUiModel(key, labels[index], count, (count.toFloat() / highest).coerceIn(0f, 1f))
        }
    }

    suspend fun trend(
        dao: WorkoutHistoryDao, exerciseId: String,
        range: NativeStrengthRange = NativeStrengthRange.ALL,
        nowEpochMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Exercise1RmPointUiModel> {
        if (exerciseId.isBlank()) return emptyList()
        var beforeEpoch: Long? = null
        var beforeWorkout = ""
        var beforeSet = Long.MAX_VALUE
        val lower = range.startEpochMs(nowEpochMs, zone) ?: Long.MIN_VALUE
        val best = LinkedHashMap<String, Exercise1RmPointUiModel>()
        do {
            currentCoroutineContext().ensureActive()
            val page = dao.pageProgressExerciseSets(exerciseId, beforeEpoch, beforeWorkout, beforeSet, PAGE)
            if (page.isEmpty()) break
            for (row in page) {
                if (row.startedEpochMs < lower) break // descending keyset: all later pages are too old
                if (!range.contains(row.startedEpochMs, nowEpochMs, zone)) continue
                val reps = row.reps.toIntOrNull() ?: continue
                if (reps <= 0 || !row.weightKg.isFinite() || row.weightKg <= 0.0) continue
                val result = row.weightKg * (1.0 + reps / 30.0)
                if (!result.isFinite() || result <= 0.0) continue
                val old = best[row.workoutId]
                if (old == null || result > old.e1rmKg) {
                    // The point is labelled with the local day; the stored start is UTC.
                    best[row.workoutId] = Exercise1RmPointUiModel(
                        java.time.Instant.ofEpochMilli(row.startedEpochMs).atZone(zone).toLocalDate().toString(),
                        row.weightKg, reps, result)
                }
            }
            val last = page.last()
            beforeEpoch = last.startedEpochMs
            beforeWorkout = last.workoutId
            beforeSet = last.setRowId
            if (last.startedEpochMs < lower) break
        } while (page.size == PAGE)
        return best.values.reversed()
    }

    /**
     * Room's *write invalidations*, not a distinct/count cache. Edits to existing rows
     * (including parent raw distanceSource, deleted sets and library names) re-trigger
     * reads even if the number of workouts/sets is unchanged.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun invalidations(db: TrainPilotDatabase) = callbackFlow<Unit> {
        val observer = object : InvalidationTracker.Observer(
            "workout_history", "workout_history_exercises", "workout_history_sets",
            "history_tombstones", "exercise_library", "workout_photos"
        ) {
            override fun onInvalidated(tables: Set<String>) { trySend(Unit) }
        }
        db.invalidationTracker.addObserver(observer)
        trySend(Unit)
        awaitClose { db.invalidationTracker.removeObserver(observer) }
    }.conflate().flowOn(Dispatchers.IO)
}
