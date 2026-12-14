package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.LiquidGlassPalettes
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.markedSelectionPaint
import com.repforge.app.ui.theme.NativeThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * FIXES 191: every Liquid theme's selected chip / tab / tile has the Sapphire look in its own colour: a deep, saturated
 * version of the theme accent, a white label, a white rim and an accent halo (the 1.7.10 paint went bright with a black
 * label on seven of the eight themes).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes191RegressionTest {
    private val liquidPalettes = TrainPilotPalettes.selectablePalettes.filter { it.isLiquidGlass }

    private fun hue(c: Color): Float {
        val hi = max(c.red, max(c.green, c.blue))
        val lo = min(c.red, min(c.green, c.blue))
        val d = hi - lo
        if (d <= 0f) return 0f
        val h = when (hi) {
            c.red -> ((c.green - c.blue) / d).let { if (it < 0f) it + 6f else it }
            c.green -> (c.blue - c.red) / d + 2f
            else -> (c.red - c.green) / d + 4f
        }
        return h * 60f
    }

    private fun hueGap(a: Float, b: Float): Float = abs(a - b).let { if (it > 180f) 360f - it else it }

    @Test fun everyLiquidThemeHasAWhiteLabelOnItsOwnDeepColour() {
        assertTrue("expected the eight built-in Liquid palettes", liquidPalettes.size >= 8)
        val fills = mutableListOf<Pair<String, Color>>()
        for (p in liquidPalettes) {
            val paint = p.markedSelectionPaint()
            val seed = requireNotNull(LiquidGlassPalettes.swatchColor(p.id)) { "${p.key} has no swatch" }
            assertEquals("${p.key} label", Color.White, paint.onFill)
            // Deep, not a bright pill: a white label needs a fill well below mid lightness.
            assertTrue("${p.key} fill luminance ${paint.bottom.luminance()}", paint.bottom.luminance() <= .19f)
            // Still the theme's own colour: same hue family as the accent, visibly saturated.
            val gap = hueGap(hue(seed), hue(paint.bottom))
            assertTrue("${p.key} hue moved by $gap degrees", gap <= 20f)
            val spread = max(paint.bottom.red, max(paint.bottom.green, paint.bottom.blue)) -
                min(paint.bottom.red, min(paint.bottom.green, paint.bottom.blue))
            assertTrue("${p.key} fill is grey (spread $spread)", spread >= .08f)
            fills += p.key to paint.bottom
        }
        // The eight themes must not collapse into the same fill.
        for (i in fills.indices) for (j in i + 1 until fills.size) {
            val a = fills[i].second
            val b = fills[j].second
            val distance = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)
            assertTrue("${fills[i].first} and ${fills[j].first} look alike ($distance)", distance >= .10f)
        }
    }

    @Test fun everyPaletteKeepsAReadableLabelOnBothEndsOfTheFill() {
        for (p in TrainPilotPalettes.selectablePalettes) {
            val paint = p.markedSelectionPaint()
            val onTop = NativeThemeTokens.contrast(paint.onFill, paint.top)
            val onBottom = NativeThemeTokens.contrast(paint.onFill, paint.bottom)
            assertTrue("${p.key} label on top $onTop", onTop >= 4.5f)
            assertTrue("${p.key} label on bottom $onBottom", onBottom >= 4.5f)
            // Dark themes (all Liquid ones) always carry the white label; a light theme keeps a dark one.
            if (p.isDark) assertEquals("${p.key} dark theme label", Color.White, paint.onFill)
        }
    }
}
