package com.example

import com.example.ui.theme.LiquidGlassPalettes
import com.example.ui.theme.MatcherBackdropCache
import com.example.ui.theme.matcherBlurPixels
import com.example.ui.theme.matcherSoftTextureSize
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real bitmap/shader identity, without pretending Robolectric can execute AGSL. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MatcherCrystalRimCacheTest {
    @Test fun staticTextureIsReusedAndInvalidatedByActualSceneChanges() {
        val cache = MatcherBackdropCache()
        val p = LiquidGlassPalettes.all.first()
        val first = cache.source(p, 1080, 2400, 0f)
        assertNotSame(first.sharp, first.soft)
        assertSame(first, cache.source(p, 1080, 2400, 0f))
        assertSame(first.soft, cache.source(p, 1080, 2400, 0f).soft)
        val nextPhase = cache.source(p, 1080, 2400, .5f)
        assertNotSame(first, nextPhase)
        assertNotSame(first.sharp, nextPhase.sharp)
        assertNotSame(first.soft, nextPhase.soft)
        assertSame(nextPhase, cache.source(p, 1080, 2400, .5f))
        val resized = cache.source(p, 2400, 1080, .5f)
        assertNotSame(nextPhase, resized)
        val changed = cache.source(LiquidGlassPalettes.all.last(), 2400, 1080, .5f)
        assertNotSame(resized, changed)
        assertSame(changed, cache.source(LiquidGlassPalettes.all.last(), 2400, 1080, .5f))
    }

    @Test fun smallSoftTextureBudgetAndTentFilterPreserveBoundaries() {
        assertEquals(72 to 160, matcherSoftTextureSize(1080, 2400))
        assertEquals(160 to 72, matcherSoftTextureSize(2400, 1080))
        assertEquals(1 to 160, matcherSoftTextureSize(1, 20000))
        val constant = 0xff224466.toInt()
        assertArrayEquals(IntArray(9) { constant }, matcherBlurPixels(IntArray(9) { constant }, 3, 3))
        val black = 0xff000000.toInt()
        val white = 0xffffffff.toInt()
        val input = intArrayOf(black, black, black, black, white, black, black, black, black)
        val blurred = matcherBlurPixels(input, 3, 3)
        assertEquals(63, blurred[4] and 255)
        assertEquals(31, blurred[1] and 255)
        assertEquals(15, blurred[0] and 255)
        assertEquals(white, input[4])
        assertEquals(black, input[0])
        assertArrayEquals(intArrayOf(constant), matcherBlurPixels(intArrayOf(constant), 1, 1))
    }
}
