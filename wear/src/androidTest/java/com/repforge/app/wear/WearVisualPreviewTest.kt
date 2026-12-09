package com.repforge.app.wear

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Wear visual preview on a real Wear OS emulator (trainpilot-wear-visual-preview.yml). Takes real
 * emulator screenshots of the debug-only [WearVisualPreviewActivity]; writes only to this app's
 * private files/wear-visual-preview directory, which the CI script pulls with run-as.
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

    @Test
    fun wearScreenshots() {
        val size = InstrumentationRegistry.getArguments().getString("sizeDp") ?: "device"
        require(size == "device" || size.matches(Regex("[0-9]{3}"))) { "Invalid sizeDp" }
        val root = File(context.filesDir, "wear-visual-preview")
        val metrics = context.resources.displayMetrics
        val shots = JSONArray()
        ActivityScenario.launch(WearVisualPreviewActivity::class.java).use { scenario ->
            for (state in WEAR_VISUAL_PREVIEW_STATES) {
                scenario.onActivity { it.show(state) }
                instrumentation.waitForIdleSync()
                SystemClock.sleep(900) // page/overlay transitions are at most 180 ms; spinner keeps running
                val full = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "Emulator screenshot failed: $state" }
                try {
                    save(full, File(root, "raw/$size-$state.png"))
                    val round = roundMask(full)
                    try { save(round, File(root, "round/$size-$state.png")) } finally { round.recycle() }
                    shots.put(JSONObject().put("state", state).put("width", full.width).put("height", full.height))
                } finally { full.recycle() }
            }
        }
        val meta = JSONObject().put("sizeDp", size).put("widthPx", metrics.widthPixels).put("heightPx", metrics.heightPixels)
            .put("densityDpi", metrics.densityDpi).put("isScreenRound", context.resources.configuration.isScreenRound)
            .put("smallestWidthDp", context.resources.configuration.smallestScreenWidthDp).put("shots", shots)
        File(root, "meta-$size.json").writeText(meta.toString(2))
    }
}
