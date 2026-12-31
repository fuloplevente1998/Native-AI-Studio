package com.example.ui.theme

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.repforge.app.R
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/** One image per stable theme key. Android selects the independently composed landscape asset. */
internal fun liquidWallpaperResource(key: String): Int? = when (key) {
    "glass_graphite" -> R.drawable.liquid_fekete_ezust
    "glass_ice" -> R.drawable.liquid_aurora
    "glass_sapphire" -> R.drawable.liquid_zafir
    "glass_turquoise" -> R.drawable.liquid_turkiz
    "glass_emerald" -> R.drawable.liquid_smaragd
    "glass_amethyst" -> R.drawable.liquid_ametiszt
    "glass_rose" -> R.drawable.liquid_feketecseresznye
    "glass_amber" -> R.drawable.liquid_arany
    else -> null
}

private val linearChannel = FloatArray(256) { GlassScene.linear(it / 255f) }

/**
 * Decode off the UI thread. The soft-focus artwork is sampled to 720 x 1600 (~4.4 MiB).
 * Preserve dark tones and compress only the highlights, once, before the scene is published.
 * Reserve headroom for 8-bit rounding. No second full-size bitmap or per-frame pixel work.
 */
internal suspend fun loadLiquidWallpaper(resources: Resources, id: Int): Bitmap? {
    val bitmap = BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply {
        inMutable = true
        inScaled = false
        inSampleSize = 2
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }) ?: return null
    val width = bitmap.width
    val block = 32
    val pixels = IntArray(width * block)
    val limit = GlassScene.lumaCap - .003f
    for (y in 0 until bitmap.height step block) {
        coroutineContext.ensureActive()
        val rows = minOf(block, bitmap.height - y)
        bitmap.getPixels(pixels, 0, width, 0, y, width, rows)
        for (i in 0 until width * rows) {
            val rgb = pixels[i]
            val luminance = .2126f * linearChannel[(rgb ushr 16) and 255] +
                .7152f * linearChannel[(rgb ushr 8) and 255] + .0722f * linearChannel[rgb and 255]
            if (luminance > limit * GlassScene.KNEE) {
                pixels[i] = GlassScene.guard(Color(rgb), limit).toArgb()
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, y, width, rows)
    }
    bitmap.prepareToDraw()
    return bitmap
}
