package com.example

import android.content.Context
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.TrainPilotPalettes
import com.repforge.app.R
import com.repforge.app.WidgetCounter
import com.repforge.app.WorkoutWidgetSession
import com.repforge.app.WorkoutWidgetSize
import com.repforge.app.WorkoutWidgetState
import com.repforge.app.WorkoutWidgetViews
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkoutHomeWidgetTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val epoch = 1_800_000_000_000L
    private val live = WorkoutWidgetSession("example", 3L)

    private fun frame(): JSONObject = JSONObject()
        .put("active", true)
        .put("workoutId", "example")
        .put("generation", 3L)
        .put("timerOwner", "phone")
        .put("started", Instant.ofEpochMilli(epoch - 8_000L).toString())
        .put("restEndAt", epoch + 6_000L)

    @Test fun usesCanonicalClocksAndRejectsAnUnarmedOrReplacedSession() {
        val frame = frame()
        val state = WorkoutWidgetState.read(frame, live, epoch, 20_000L)
        assertEquals(WidgetCounter.Running(12_000L), state.elapsed)
        assertEquals(WidgetCounter.Running(26_000L), state.rest)
        assertNull(WorkoutWidgetState.read(frame, live, epoch + 6_000L, 26_000L).rest)
        assertEquals(WorkoutWidgetState(hasWorkout = true), WorkoutWidgetState.read(frame, live.copy(generation = 2), epoch, 20_000L))
        assertNull(WorkoutWidgetState.read(frame, null, epoch, 20_000L).elapsed)
        frame.put("timerOwner", "watch")
        assertNull(WorkoutWidgetState.read(frame, live, epoch, 20_000L).elapsed)
        frame.put("finalizationPending", true)
        assertEquals(WorkoutWidgetState(), WorkoutWidgetState.read(frame, live, epoch, 20_000L))
    }

    @Test fun displaysFrozenCommittedTimesAndUsesTheRunningIntervalRest() {
        val frame = frame().put("workoutPaused", true).put("pausedRestMillis", 4_200L)
            .put("activeIntervals", JSONArray().put(JSONObject()
                .put("start", Instant.ofEpochMilli(epoch - 8_000L).toString())
                .put("end", Instant.ofEpochMilli(epoch - 2_000L).toString())))
        val paused = WorkoutWidgetState.read(frame, live, epoch, 20_000L)
        assertTrue(paused.paused)
        assertEquals(WidgetCounter.Frozen(6L), paused.elapsed)
        assertEquals(WidgetCounter.Frozen(5L), paused.rest)
        assertEquals(paused, WorkoutWidgetState.read(frame, live, epoch + 60_000L, 80_000L))
        assertEquals(paused, WorkoutWidgetState.read(frame, null, epoch + 60_000L, 80_000L))

        frame.put("workoutPaused", false)
        val interval = live.copy(intervalControlsRest = true, intervalRest = WidgetCounter.Running(25_000L))
        assertEquals(WidgetCounter.Running(25_000L), WorkoutWidgetState.read(frame, interval, epoch, 20_000L).rest)
        assertNull(WorkoutWidgetState.read(frame, interval.copy(intervalRest = null), epoch, 20_000L).rest)
    }

    @Test fun remoteViewsShowStartWhileIdleAndAdaptActiveLayoutAndAccent() {
        fun render(state: WorkoutWidgetState, size: WorkoutWidgetSize, paletteId: Int): View =
            WorkoutWidgetViews.create(context, state, size, TrainPilotPalettes.getById(paletteId), "hu")
                .apply(context, FrameLayout(context))
        val compact = WorkoutWidgetSize.from(120, 60, 1f)
        val wide = WorkoutWidgetSize.from(200, 60, 1f)
        val large = WorkoutWidgetSize.from(300, 120, 1f)
        assertEquals(WorkoutWidgetSize.COMPACT, compact)
        assertEquals(WorkoutWidgetSize.WIDE, wide)
        assertEquals(WorkoutWidgetSize.LARGE, large)
        val idle = render(WorkoutWidgetState(), compact, 9)
        assertTrue(idle.findViewById<TextView>(R.id.widget_action).text.startsWith("Edzés indítása"))
        assertEquals(View.GONE, idle.findViewById<View>(R.id.widget_counters).visibility)

        val state = WorkoutWidgetState.read(frame(), live, epoch, 20_000L)
        val narrow = render(state, compact, 9)
        val expanded = render(state, large, 11)
        assertEquals(12_000L, narrow.findViewById<Chronometer>(R.id.widget_elapsed).base)
        assertEquals(26_000L, narrow.findViewById<Chronometer>(R.id.widget_rest).base)
        assertEquals(View.GONE, narrow.findViewById<View>(R.id.widget_action).visibility)
        assertEquals(View.VISIBLE, expanded.findViewById<View>(R.id.widget_action).visibility)
        assertNotEquals(narrow.findViewById<TextView>(R.id.widget_rest).currentTextColor,
            expanded.findViewById<TextView>(R.id.widget_rest).currentTextColor)

        val paused = render(state.copy(paused = true, elapsed = WidgetCounter.Frozen(8), rest = WidgetCounter.Frozen(6)), compact, 9)
        assertEquals("Szünetel", paused.findViewById<TextView>(R.id.widget_header).text.toString())
        assertEquals("00:06", paused.findViewById<TextView>(R.id.widget_rest_static).text.toString())
        assertEquals(View.GONE, paused.findViewById<Chronometer>(R.id.widget_rest).visibility)
    }
}
