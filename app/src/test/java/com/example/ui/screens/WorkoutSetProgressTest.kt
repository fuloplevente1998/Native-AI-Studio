package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.model.ExerciseSetItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class WorkoutSetProgressTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private class CountedSets(val rows: List<ExerciseSetItem>) : AbstractList<ExerciseSetItem>() {
        var reads = 0
        override val size get() = rows.size
        override fun get(index: Int): ExerciseSetItem {
            reads++
            return rows[index]
        }
    }

    @Test fun timerTicksReuseTotalsAndSetChangesRefreshThem() {
        val rows = List(20) { ExerciseSetItem(it + 1, 10f, 5, 1, it < 8) }
        val measured = CountedSets(rows)
        val baseline = CountedSets(rows)
        val sets = mutableStateOf<Map<String, List<ExerciseSetItem>>>(mapOf("a" to measured))
        val tick = mutableIntStateOf(0)
        var renderedTick = -1
        var result = WorkoutSetProgress(0, 0)
        compose.setContent {
            val current = tick.intValue
            val progress = rememberWorkoutSetProgress(sets.value)
            SideEffect {
                renderedTick = current
                result = progress
            }
        }
        compose.runOnIdle {
            assertEquals(WorkoutSetProgress(8, 20), result)
            measured.reads = 0
        }
        for (second in 1..5) {
            compose.runOnIdle { tick.intValue = second }
            compose.runOnIdle {
                assertEquals(second, renderedTick)
                assertEquals(baseline.count { it.completed }, result.completed)
            }
        }
        compose.runOnIdle {
            assertEquals(100, baseline.reads)
            assertEquals(0, measured.reads)
            sets.value = mapOf("a" to rows.map { it.copy(completed = it.setNumber <= 9) })
        }
        compose.runOnIdle {
            assertEquals(WorkoutSetProgress(9, 20), result)
            sets.value = emptyMap()
        }
        compose.runOnIdle { assertEquals(WorkoutSetProgress(0, 0), result) }
    }
}
