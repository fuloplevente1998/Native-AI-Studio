package com.repforge.app.wear

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import android.view.PixelCopy
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Wear visual preview on a real Wear OS emulator (trainpilot-wear-visual-preview.yml). For every state
 * a fresh, debug-only [WearVisualPreviewActivity] is launched; a screenshot is saved only when that
 * Activity is RESUMED, focused, has composed the requested state and owns the focused window before and
 * after the capture. A watch face or any other window fails the test instead of becoming evidence.
 * Exception: the Wear OS 4/5 emulator's SysUI keeps an (invisible) "TrayInitializationOverlay" focused
 * after first boot. Then the capture is accepted only if the emulator screenshot is pixel-identical (within
 * a small tolerance) to this Activity's own window surface (PixelCopy), i.e. nothing covers the preview.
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

    /** Known emulator SysUI overlay that keeps focus without drawing over the app (verified by [surfaceMatch]). */
    private fun tolerated(focus: String) = ownsFocus(focus) || focus.contains("TrayInitializationOverlay")

    /** Fraction of pixels where the emulator screenshot equals the preview window's own surface (±24 per channel). */
    private fun surfaceMatch(activity: WearVisualPreviewActivity, screen: Bitmap): Double {
        val view = activity.window.decorView
        if (view.width != screen.width || view.height != screen.height) return 0.0
        val own = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val thread = HandlerThread("wear-preview-pixelcopy").apply { start() }
        try {
            val done = CountDownLatch(1)
            var result = PixelCopy.ERROR_UNKNOWN
            PixelCopy.request(activity.window, own, { code -> result = code; done.countDown() }, Handler(thread.looper))
            check(done.await(5, TimeUnit.SECONDS) && result == PixelCopy.SUCCESS) { "PixelCopy failed ($result)" }
            val soft = if (screen.config == Bitmap.Config.HARDWARE) screen.copy(Bitmap.Config.ARGB_8888, false) else screen
            val a = IntArray(own.width * own.height); val b = IntArray(a.size)
            own.getPixels(a, 0, own.width, 0, 0, own.width, own.height)
            soft.getPixels(b, 0, soft.width, 0, 0, soft.width, soft.height)
            if (soft !== screen) soft.recycle()
            var same = 0
            for (i in a.indices) {
                val x = a[i]; val y = b[i]
                if (abs(Color.red(x) - Color.red(y)) <= 24 && abs(Color.green(x) - Color.green(y)) <= 24 &&
                    abs(Color.blue(x) - Color.blue(y)) <= 24) same++
            }
            return same.toDouble() / a.size
        } finally { thread.quitSafely(); own.recycle() }
    }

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
        var focusWaitMs = 15_000L // shortened after the first miss, so a persistent overlay does not stall every state
        for (state in WEAR_VISUAL_PREVIEW_STATES) {
            ActivityScenario.launch<WearVisualPreviewActivity>(WearVisualPreviewActivity.intent(context, state)).use { scenario ->
                check(scenario.state == Lifecycle.State.RESUMED) { "$state: activity is ${scenario.state}, not RESUMED" }
                waitUntil(10_000, "$state composed") {
                    var ready = false
                    scenario.onActivity { ready = it.renderedState == state && it.window.decorView.isLaidOut }
                    ready
                }
                // Prefer real window focus; the overlay case is decided by the pixel check below.
                val focused = runCatching {
                    waitUntil(focusWaitMs, "$state focused") {
                        var ready = false
                        scenario.onActivity { ready = it.hasWindowFocus() }
                        ready && ownsFocus(focusedWindow())
                    }
                }.isSuccess
                if (!focused) focusWaitMs = 2_000L
                instrumentation.waitForIdleSync()
                SystemClock.sleep(900) // page/overlay transitions are at most 180 ms; spinner keeps running
                val before = focusedWindow()
                check(tolerated(before)) { "$state: preview is not the focused window ($before)" }
                val full = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Emulator screenshot failed: $state" }
                try {
                    val after = focusedWindow()
                    val mode = if (ownsFocus(before) && ownsFocus(after)) "window-focus" else {
                        check(tolerated(after)) { "$state: focus changed during capture ($after)" }
                        var activity: WearVisualPreviewActivity? = null
                        scenario.onActivity { activity = it }
                        val match = surfaceMatch(checkNotNull(activity), full)
                        check(match >= 0.97) { "$state: screenshot is not the preview window (match=$match, focus=$after)" }
                        "pixel-verified:" + String.format(java.util.Locale.ROOT, "%.4f", match)
                    }
                    check(scenario.state == Lifecycle.State.RESUMED) { "$state: activity left RESUMED during capture" }
                    save(full, File(root, "raw/$size-$state.png"))
                    val round = roundMask(full)
                    try { save(round, File(root, "round/$size-$state.png")) } finally { round.recycle() }
                    shots.put(JSONObject().put("state", state).put("width", full.width).put("height", full.height)
                        .put("focus", after).put("verification", mode))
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
