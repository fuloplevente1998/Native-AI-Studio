package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.ui.components.TrainPilotRedCloseButton
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.ui.theme.TrainPilotActionAppearance
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class RoundedPressFeedbackRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pressFeedbackStaysInsideThePaintedButtonAndTheLargerHitTargetStillClicks() {
        var clicks = 0
        var captureView: View? = null
        var negativeBackground = Color.Unspecified
        compose.setContent { TrainPilotTheme {
            val view = LocalView.current
            val themed = TrainPilotActionAppearance.negativeBackground
            SideEffect { captureView = view; negativeBackground = themed }
            Box(Modifier.size(100.dp).background(Color.White).testTag("canvas")) {
                TrainPilotRedCloseButton(onClick = { clicks++ }, modifier = Modifier.align(Alignment.Center), testTag = "close")
            }
        } }
        val target = compose.onNodeWithTag("close")
        val bounds = target.getUnclippedBoundsInRoot()
        assertTrue(bounds.right - bounds.left >= 48.dp && bounds.bottom - bounds.top >= 48.dp)
        val canvas = compose.onNodeWithTag("canvas")
        val canvasBounds = canvas.fetchSemanticsNode().boundsInRoot
        val painted = compose.onNodeWithTag("close_visual", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        // Flat capsule: 58x40 visual inside a 58x48 hit target (the margin is vertical only).
        val hit = target.fetchSemanticsNode().boundsInRoot
        assertTrue(painted.width <= hit.width && painted.height < hit.height)
        // Draw the actual Compose host synchronously: PixelCopy's forceRedraw callback does
        // not run reliably on a paused Robolectric window. Pixel boundary checks are unchanged.
        fun capturePixels() = compose.runOnIdle {
            val view = requireNotNull(captureView)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            Bitmap.createBitmap(bitmap, canvasBounds.left.roundToInt(), canvasBounds.top.roundToInt(),
                canvasBounds.width.roundToInt(), canvasBounds.height.roundToInt()).asImageBitmap().toPixelMap()
        }
        val before = capturePixels()
        val probeX = (painted.left - canvasBounds.left + 6f).roundToInt()
        val probeY = (painted.center.y - canvasBounds.top).roundToInt()
        assertEquals("The real visual must be present in the captured Compose host",
            negativeBackground.toArgb(), before[probeX, probeY].toArgb())
        compose.mainClock.autoAdvance = false
        var pointerDown = false
        try {
            target.performTouchInput { down(center) }
            pointerDown = true
            compose.mainClock.advanceTimeBy(200)
            compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200)) }
            val pressed = capturePixels()
            var changedInside = false
            for (y in 0 until before.height) for (x in 0 until before.width) {
                val screen = Offset(canvasBounds.left + x + 0.5f, canvasBounds.top + y + 0.5f)
                val outside = screen.x < painted.left - 1f || screen.x > painted.right + 1f ||
                    screen.y < painted.top - 1f || screen.y > painted.bottom + 1f
                if (outside) assertEquals("Press leaked into hit-box pixel $x,$y", before[x,y].toArgb(), pressed[x,y].toArgb())
                else if (before[x,y].toArgb() != pressed[x,y].toArgb()) changedInside = true
            }
            assertTrue("The visual button must retain visible press feedback", changedInside)
        } finally {
            if (pointerDown) target.performTouchInput { up() }
            compose.mainClock.autoAdvance = true
        }
        compose.runOnIdle { assertEquals(1, clicks) }
    }
    @Test fun compactDeleteRetainsItsLargerHitTargetWithoutPaintingItsTransparentMargin() {
        var host: View? = null
        var clicks = 0
        compose.setContent { TrainPilotTheme {
            val view = LocalView.current
            SideEffect { host = view }
            Box(Modifier.size(100.dp).background(Color.White)) {
                com.example.ui.components.TrainPilotDeleteIcon(
                    onClick = { clicks++ }, enabled = true, tag = "compact_delete", description = "Remove set"
                )
            }
        } }
        fun pixels() = compose.runOnIdle {
            val view = requireNotNull(host)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            bitmap.asImageBitmap().toPixelMap()
        }
        val target = compose.onNodeWithTag("compact_delete")
        target.assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        val bounds = target.fetchSemanticsNode().boundsInRoot
        val visual = compose.onNodeWithTag("compact_delete_visual", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(visual.width < bounds.width)
        val before = pixels()
        compose.mainClock.autoAdvance = false
        try {
            // Even a press in the transparent, accessible margin must light only the visual.
            target.performTouchInput { down(Offset(1f, centerY)) }
            compose.mainClock.advanceTimeBy(160)
            val held = pixels()
            val y = bounds.center.y.roundToInt()
            val outside = (bounds.left + 1).roundToInt()
            assertEquals(before[outside,y].toArgb(), held[outside,y].toArgb())
            val inside = (visual.left + 4).roundToInt()
            assertNotEquals(before[inside,y].toArgb(), held[inside,y].toArgb())
            target.performTouchInput { up() }
            compose.mainClock.advanceTimeBy(400)
        } finally { compose.mainClock.autoAdvance = true }
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun transparentPartOfTheLargerHitTargetStillInvokesClose() {
        var clicks = 0
        compose.setContent { TrainPilotTheme {
            Box(Modifier.size(100.dp).background(Color.White)) {
                TrainPilotRedCloseButton(onClick = { clicks++ }, modifier = Modifier.align(Alignment.Center), testTag = "close")
            }
        } }
        val target = compose.onNodeWithTag("close")
        target.performTouchInput { click(Offset(1f, centerY)) }
        compose.runOnIdle { assertEquals(1, clicks) }
    }

}
