package com.example

import com.example.ui.theme.LiquidGlassPalettes
import com.example.ui.theme.MatcherBackdropCache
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
        assertSame(first, cache.source(p, 1080, 2400, 0f))
        val nextPhase = cache.source(p, 1080, 2400, .5f)
        assertNotSame(first, nextPhase)
        assertSame(nextPhase, cache.source(p, 1080, 2400, .5f))
        val resized = cache.source(p, 2400, 1080, .5f)
        assertNotSame(nextPhase, resized)
        val changed = cache.source(LiquidGlassPalettes.all.last(), 2400, 1080, .5f)
        assertNotSame(resized, changed)
        assertSame(changed, cache.source(LiquidGlassPalettes.all.last(), 2400, 1080, .5f))
    }
}
