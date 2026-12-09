package com.repforge.app.wear

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Wear visual preview on a real Wear OS emulator (trainpilot-wear-visual-preview.yml). For every state
 * a fresh, debug-only [WearVisualPreviewActivity] is launched; a screenshot is saved only when that
 * Activity is RESUMED, focused, has composed the requested state and owns the focused window before and
 * after the capture. A watch face or any other window fails the test instead of becoming evidence.
 * Writes only to this app's private files/wear-visual-preview directory (pulled by the CI script).
 */
@RunWith(AndroidJUnit4::class)
class WearVisualPreviewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    private fun save(bitmap: Bitmap, file: File) {
        file.parentFile?.let { check(it.isDirectory || it.mkdirs()) { "Cannot create ${it.name}" } }
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "PNG encoding failed: ${file.name}" } }
    }

    /** What a round display actually shows: pixels outside the circle are painted dark grey. */
    private fun roundMask(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val layer = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        Canvas(layer).apply {
            drawCircle(source.width / 2f, source.height / 2f, minOf(source.width, source.height) / 2f, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            drawBitmap(source, 0f, 0f, paint)
        }
        Canvas(out).apply { drawColor(Color.rgb(40, 40, 40)); drawBitmap(layer, 0f, 0f, null) }
        layer.recycle()
        return out
    }

    private fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }
    }

    /** The focused window line from dumpsys, e.g. "mCurrentFocus=Window{… com.TrainPilot.com/…WearVisualPreviewActivity}". */
    private fun focusedWindow(): String =
        shell("dumpsys window").lineSequence().map { it.trim() }
            .firstOrNull { it.startsWith("mCurrentFocus=") } ?: "mCurrentFocus=<missing>"

    private fun ownsFocus(focus: String) =
        focus.contains(context.packageName + "/") && focus.contains("WearVisualPreviewActivity")

    private fun waitUntil(timeoutMs: Long, what: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (!condition()) {
            check(SystemClock.uptimeMillis() < deadline) { "Timed out waiting for $what" }
            SystemClock.sleep(100)
        }
    }

    @Test
    fun wearScreenshots() {
        val size = InstrumentationRegistry.getArguments().getString("sizeDp") ?: "device"
        require(size == "device" || size.matches(Regex("[0-9]{3}"))) { "Invalid sizeDp" }
        val root = File(context.filesDir, "wear-visual-preview")
        val metrics = context.resources.displayMetrics
        val shots = JSONArray()
        for (state in WEAR_VISUAL_PREVIEW_STATES) {
            ActivityScenario.launch<WearVisualPreviewActivity>(WearVisualPreviewActivity.intent(context, state)).use { scenario ->
                check(scenario.state == Lifecycle.State.RESUMED) { "$state: activity is ${scenario.state}, not RESUMED" }
                waitUntil(5_000, "$state composed and focused") {
                    var ready = false
                    scenario.onActivity { ready = it.renderedState == state && it.hasWindowFocus() && it.window.decorView.isLaidOut }
                    ready
                }
                instrumentation.waitForIdleSync()
                SystemClock.sleep(900) // page/overlay transitions are at most 180 ms; spinner keeps running
                val before = focusedWindow()
                check(ownsFocus(before)) { "$state: preview is not the focused window ($before)" }
                val full = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Emulator screenshot failed: $state" }
                try {
                    val after = focusedWindow()
                    check(ownsFocus(after)) { "$state: focus changed during capture ($after)" }
                    check(scenario.state == Lifecycle.State.RESUMED) { "$state: activity left RESUMED during capture" }
                    save(full, File(root, "raw/$size-$state.png"))
                    val round = roundMask(full)
                    try { save(round, File(root, "round/$size-$state.png")) } finally { round.recycle() }
                    shots.put(JSONObject().put("state", state).put("width", full.width).put("height", full.height)
                        .put("focus", after))
                    Log.i("TrainPilotWearPreview", "captured $size $state")
                } finally { full.recycle() }
            }
        }
        val meta = JSONObject().put("sizeDp", size).put("widthPx", metrics.widthPixels).put("heightPx", metrics.heightPixels)
            .put("densityDpi", metrics.densityDpi).put("isScreenRound", context.resources.configuration.isScreenRound)
            .put("smallestWidthDp", context.resources.configuration.smallestScreenWidthDp).put("shots", shots)
        File(root, "meta-$size.json").writeText(meta.toString(2))
    }
}
