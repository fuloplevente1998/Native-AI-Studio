package com.example

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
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
import org.robolectric.annotation.GraphicsMode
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
        assertEquals(WorkoutWidgetSize.TALL, WorkoutWidgetSize.from(180, 156, 1f))
        assertEquals(WorkoutWidgetSize.LARGE, WorkoutWidgetSize.from(180, 125, 1f))
        assertNotEquals(WorkoutWidgetSize.TALL, WorkoutWidgetSize.from(180, 156, 1.4f))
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

    // Real Android text metrics, rather than Robolectric legacy synthetic glyph widths.
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun tallWidgetRendersIconAndPrimaryActionWithoutClippingAndPreservesLiveCounters() {
        val widthDp = 180
        val heightDp = 156
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        val size = WorkoutWidgetSize.from(widthDp, heightDp, 1f)
        fun render(state: WorkoutWidgetState, language: String, paletteId: Int): ViewGroup {
            val root = WorkoutWidgetViews.create(context, state, size, TrainPilotPalettes.getById(paletteId), language)
                .apply(context, FrameLayout(context)) as ViewGroup
            root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            root.layout(0, 0, width, height)
            return root
        }
        fun bounds(root: ViewGroup, id: Int): Rect {
            val child = root.findViewById<View>(id)
            val rect = Rect(0, 0, child.width, child.height)
            root.offsetDescendantRectToMyCoords(child, rect)
            assertTrue("Widget child must be visible inside host: ${child.resources.getResourceEntryName(id)} $rect / ${root.width}x${root.height}", rect.width() > 0 && rect.height() > 0 &&
                rect.left >= 0 && rect.top >= 0 && rect.right <= root.width && rect.bottom <= root.height)
            return rect
        }

        for (language in listOf("hu", "en", "de", "ro")) {
            for (paletteId in listOf(9, 11)) {
                val idle = render(WorkoutWidgetState(), language, paletteId)
                val icon = bounds(idle, R.id.widget_icon)
                val title = bounds(idle, R.id.widget_header)
                val action = bounds(idle, R.id.widget_action)
                assertEquals(View.VISIBLE, idle.findViewById<View>(R.id.widget_icon).visibility)
                assertTrue(icon.bottom <= title.top && title.bottom <= action.top)
                assertEquals(action, bounds(idle, R.id.widget_action_background))
                assertEquals(View.GONE, idle.findViewById<View>(R.id.widget_counters).visibility)

                val active = render(WorkoutWidgetState.read(frame(), live, epoch, 20_000L), language, paletteId)
                assertEquals(View.GONE, active.findViewById<View>(R.id.widget_icon).visibility)
                val elapsed = active.findViewById<Chronometer>(R.id.widget_elapsed)
                val rest = active.findViewById<Chronometer>(R.id.widget_rest)
                assertEquals(12_000L, elapsed.base)
                assertEquals(26_000L, rest.base)
                assertTrue(elapsed.textSize > rest.textSize)
                assertTrue(bounds(active, R.id.widget_elapsed).bottom <= bounds(active, R.id.widget_rest).top)
                assertTrue(bounds(active, R.id.widget_rest).bottom <= bounds(active, R.id.widget_action).top)
            }
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun smallIdleWidgetKeepsActionInsideItsHostInAllLanguages() {
        val density = context.resources.displayMetrics.density
        for ((widthDp, heightDp) in listOf(110 to 52, 180 to 52, 180 to 125)) {
            for (language in listOf("hu", "en", "de", "ro")) {
                val root = WorkoutWidgetViews.create(context, WorkoutWidgetState(),
                    WorkoutWidgetSize.from(widthDp, heightDp, 1f), TrainPilotPalettes.getById(9), language)
                    .apply(context, FrameLayout(context)) as ViewGroup
                val width = (widthDp * density).toInt()
                val height = (heightDp * density).toInt()
                root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                root.layout(0, 0, width, height)
                val action = root.findViewById<TextView>(R.id.widget_action)
                val rect = Rect(0, 0, action.width, action.height)
                root.offsetDescendantRectToMyCoords(action, rect)
                assertTrue("$widthDp x $heightDp ($language): action outside host",
                    rect.top >= 0 && rect.bottom <= root.height && rect.height() > 0)
                val layout = action.layout
                assertTrue("Action text must fit: $widthDp x $heightDp ($language), text=${action.text}, lines=${layout.lineCount}, layoutHeight=${layout.height}, viewHeight=${action.height}", layout.lineCount > 0 &&
                    layout.getLineEnd(layout.lineCount - 1) >= action.text.length &&
                    layout.height <= action.height - action.compoundPaddingTop - action.compoundPaddingBottom)
            }
        }
    }
}
