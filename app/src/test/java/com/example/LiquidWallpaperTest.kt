package com.example

import com.example.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RuntimeEnvironment
import android.content.res.Configuration
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidWallpaperTest {
    @Test fun eightStableKeysHaveTwoRealCompositionsAndFrozenSheetsKeepTheSameBitmap() {
        val palettes = LiquidGlassPalettes.all
        assertEquals(8, palettes.map { requireNotNull(liquidWallpaperResource(it.key)) }.distinct().size)
        assertNull(liquidWallpaperResource("custom"))
        assertEquals("Liquid Glass – Fekete–ezüst", TrainPilotPalettes.getById(33).nameHu)
        assertEquals("Liquid Glass – Feketecseresznye", TrainPilotPalettes.getById(39).nameHu)
        val app = RuntimeEnvironment.getApplication()
        for (landscape in listOf(false, true)) {
            val resources = app.createConfigurationContext(Configuration().apply {
                orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
            }).resources
            for (p in palettes) {
                val id = requireNotNull(liquidWallpaperResource(p.key))
                val bitmap = requireNotNull(runBlocking { loadLiquidWallpaper(resources, id) })
                try {
                    assertEquals(if (landscape) 1600 else 720, bitmap.width)
                    assertEquals(if (landscape) 720 else 1600, bitmap.height)
                    val state = GlassSceneState(true).apply { image = bitmap }
                    val frozen = freezeSheetScene(state)
                    assertTrue(frozen.bundledWallpaper)
                    assertSame(bitmap, frozen.image)
                    for (y in 0 until bitmap.height step 11) for (x in 0 until bitmap.width step 11) {
                        val rgb = bitmap.getPixel(x, y)
                        assertTrue(android.graphics.Color.luminance(rgb) <= GlassScene.lumaCap)
                    }
                } finally { bitmap.recycle() }
            }
        }
    }

    @Test fun onlyASupportedStationaryDecorativeSourceMayUseTheSharedLens() {
        for (mask in 0..31) {
            fun bit(n: Int) = (mask and (1 shl n)) != 0
            assertEquals(mask == 11, useViewportLens(bit(0), bit(1), bit(2), bit(3), bit(4)))
        }
    }
}
