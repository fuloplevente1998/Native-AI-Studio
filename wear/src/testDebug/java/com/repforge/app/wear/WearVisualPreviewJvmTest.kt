package com.repforge.app.wear

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File
import java.util.Locale

/**
 * Fallback for the wear visual preview when no Wear OS emulator boots (debug unit tests only, the
 * preview host lives in src/debug). Renders the same debug-only states through Robolectric native
 * graphics and writes PNGs to build/wear-visual-preview-jvm/<size>/. These are not emulator pixels.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WearVisualPreviewJvmTest {
    private fun capture(size: Int) {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("hu"))
            val dir = File("build/wear-visual-preview-jvm/$size").apply { mkdirs() }
            for (state in WEAR_VISUAL_PREVIEW_STATES) {
                val intent = WearVisualPreviewActivity.intent(ApplicationProvider.getApplicationContext(), state)
                val controller = Robolectric.buildActivity(WearVisualPreviewActivity::class.java, intent).setup()
                val activity = controller.get()
                repeat(6) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250)) }
                // Same gate as the emulator test: a fresh, resumed instance that composed exactly this state.
                assertEquals("not resumed: $state", Lifecycle.State.RESUMED, activity.lifecycle.currentState)
                assertEquals("state not composed", state, activity.renderedState)
                val view = activity.window.decorView
                assertTrue("preview not laid out: $state", view.width > 0 && view.height > 0)
                val raw = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(raw))
                val round = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                val layer = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                Canvas(layer).apply {
                    drawCircle(view.width / 2f, view.height / 2f, minOf(view.width, view.height) / 2f, paint)
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN); drawBitmap(raw, 0f, 0f, paint)
                }
                Canvas(round).apply { drawColor(Color.rgb(40, 40, 40)); drawBitmap(layer, 0f, 0f, null) }
                File(dir, "$state.png").outputStream().use { check(round.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                controller.pause().stop().destroy()
            }
            val written = dir.listFiles { file -> file.extension == "png" && file.length() > 0 }?.size ?: 0
            assertEquals(WEAR_VISUAL_PREVIEW_STATES.size, written)
        } finally { Locale.setDefault(previous) }
    }

    @Config(sdk = [34], qualifiers = "w176dp-h176dp-round-watch-xhdpi")
    @Test fun round176() = capture(176)

    @Config(sdk = [34], qualifiers = "w192dp-h192dp-round-watch-xhdpi")
    @Test fun round192() = capture(192)

    @Config(sdk = [34], qualifiers = "w216dp-h216dp-round-watch-xhdpi")
    @Test fun round216() = capture(216)
}
