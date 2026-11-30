package com.repforge.app

import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ui.theme.TrainPilotPalettes
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class VisualPreviewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val output = File(context.filesDir, "visual-preview")

    private fun save(bitmap: Bitmap, name: String) {
        File(output, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "PNG encoding failed: $name" }
        }
    }

    private fun screen(): Bitmap {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(400)
        return checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Emulator screenshot failed" }
    }

    @Test
    fun widgetAndAppScreenshots() {
        val args = InstrumentationRegistry.getArguments()
        val paletteId = (args.getString("paletteId") ?: "9").toInt()
        val language = args.getString("language") ?: "hu"
        require(language in setOf("hu", "en", "de", "ro"))
        val palette = TrainPilotPalettes.allPalettes.single { it.id == paletteId }
        check(output.isDirectory || output.mkdirs())

        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        ActivityScenario.launch(VisualPreviewActivity::class.java).use { scenario ->
            fun capture(name: String, width: Int, height: Int, state: WorkoutWidgetState) {
                val position = IntArray(2)
                var widget: View? = null
                scenario.onActivity { activity ->
                    val host = FrameLayout(activity).apply { setBackgroundColor(Color.rgb(54, 59, 66)) }
                    val size = WorkoutWidgetSize.from(width, height, activity.resources.configuration.fontScale)
                    val view = WorkoutWidgetViews.create(activity, state, size, palette, language)
                        .apply(activity, host)
                    host.addView(view, FrameLayout.LayoutParams(dp(width), dp(height), Gravity.CENTER))
                    activity.setContentView(host)
                    widget = view
                }
                val full = screen()
                try {
                    var w = 0
                    var h = 0
                    scenario.onActivity {
                        val view = checkNotNull(widget)
                        assertTrue("Widget is not laid out", view.isLaidOut)
                        view.getLocationOnScreen(position)
                        w = view.width
                        h = view.height
                    }
                    check(w == dp(width) && h == dp(height)) { "Unexpected widget size" }
                    check(position[0] >= 0 && position[1] >= 0 &&
                        position[0] + w <= full.width && position[1] + h <= full.height) { "Widget outside screenshot" }
                    // Crop actual emulator pixels, not a separately drawn bitmap or mockup.
                    val cropped = Bitmap.createBitmap(full, position[0], position[1], w, h)
                    try {
                        save(full, "host-$name")
                        save(cropped, "widget-$name")
                    } finally {
                        if (cropped !== full) cropped.recycle()
                    }
                } finally {
                    full.recycle()
                }
            }

            capture("compact-idle", 110, 52, WorkoutWidgetState())
            capture("wide-idle", 200, 60, WorkoutWidgetState())
            capture("large-idle", 300, 120, WorkoutWidgetState())
            capture("tall-idle", 180, 156, WorkoutWidgetState())

            // Explicit synthetic states exercise real RemoteViews + Chronometer on Android.
            // No saved workout, health record, fake sensor data or second timer owner.
            val now = SystemClock.elapsedRealtime()
            capture("tall-active-fixture", 180, 156, WorkoutWidgetState(
                hasWorkout = true, elapsed = WidgetCounter.Running(now - 1_478_000L)))
            capture("tall-rest-fixture", 180, 156, WorkoutWidgetState(
                hasWorkout = true, elapsed = WidgetCounter.Running(now - 1_478_000L),
                rest = WidgetCounter.Running(now + 45_000L)))
            capture("tall-paused-fixture", 180, 156, WorkoutWidgetState(
                hasWorkout = true, elapsed = WidgetCounter.Frozen(1478),
                rest = WidgetCounter.Frozen(45), paused = true))
        }

        // Real app launch on a clean emulator; onboarding/permission UI may be visible.
        ActivityScenario.launch(MainActivity::class.java).use {
            SystemClock.sleep(1500)
            val bitmap = screen()
            try { save(bitmap, "app-fresh-launch") } finally { bitmap.recycle() }
        }
    }
}
