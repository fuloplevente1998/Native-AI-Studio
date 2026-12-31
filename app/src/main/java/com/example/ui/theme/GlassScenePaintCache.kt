package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/** UI-thread only, bounded last-value slots. Never retains a bitmap, view or drawing scope.
 * Exact keys preserve geometry, colors and contrast; repeated recording/drawing at the same
 * frame or static photo reuses paint objects. A changed key replaces, rather than grows, a slot.
 */
internal class GlassScenePaintCache {
    private class Slot<K : Any, V : Any> {
        private var key: K? = null
        private var value: V? = null

        fun get(next: K, build: () -> V): V {
            if (next == key) value?.let { return it }
            return build().also { key = next; value = it }
        }
    }

    private data class ToneKey(val paletteId: Int, val primary: Color, val cap: Float)
    private data class BaseKey(val background: Color, val top: Float, val bottom: Float, val cap: Float)
    private data class BlobKey(val tone: ToneKey, val origin: Offset, val width: Float,
        val height: Float, val seconds: Float)
    private data class CropKey(val imageWidth: Int, val imageHeight: Int, val width: Float, val height: Float)
    // Two translucent meshes with continuous fades. Root coordinates match
    // the cubic profiles in SCENE. No new paths or pixel buffers per frame.
    internal class SatinMesh(width: Float, height: Float, cap: Float) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        }
        private val steps = 96
        private val layers = 3
        private val stops = floatArrayOf(-.24f, -.10f, -.045f, -.016f, -.004f, 0f, .008f, .025f, .075f, .18f)
        private val points = FloatArray(layers * (steps + 1) * stops.size * 2)
        private val colors = IntArray(points.size / 2)
        private val triangles = ShortArray(layers * steps * (stops.size - 1) * 6)

        init {
            val wine = GlassScene.guard(Color(0xFF260017), cap)
            val berry = GlassScene.guard(Color(0xFFFC1762), cap)
            val peach = GlassScene.guard(Color(0xFFFF6171), cap)
            val tones = listOf(wine, wine, berry, berry, peach, peach, berry, berry, wine, wine)
            val opacity = floatArrayOf(0f, .82f, .50f, .89f, .92f, 1f, .95f, .70f, .90f, 0f)
            var cursor = 0
            for (layer in 0 until layers) for (i in 0..steps) {
                val x = i.toFloat() / steps
                val y = 1f - x
                val v = when (layer) {
                    0 -> .44f*y*y*y - .18f*y*y*x + 1.62f*y*x*x + .08f*x*x*x
                    1 -> .99f*y*y*y + 3.48f*y*y*x + 2.16f*y*x*x + .31f*x*x*x
                    else -> 1.42f*y*y*y + 1.95f*y*y*x + 3.78f*y*x*x + .56f*x*x*x
                }
                val strength = when (layer) {
                    0 -> .48f
                    1 -> .72f + .28f*x
                    else -> .95f * ((x - .27f) / .32f).coerceIn(0f, 1f)
                }
                for (j in stops.indices) {
                    val n = (layer * (steps + 1) + i) * stops.size + j
                    points[2*n] = width*x
                    points[2*n+1] = height * (v + stops[j])
                    colors[n] = tones[j].copy(alpha = strength * opacity[j]).toArgb()
                    if (i == steps || j == stops.lastIndex) continue
                    val next = n + stops.size
                    triangles[cursor++] = n.toShort()
                    triangles[cursor++] = next.toShort()
                    triangles[cursor++] = (n + 1).toShort()
                    triangles[cursor++] = (n + 1).toShort()
                    triangles[cursor++] = next.toShort()
                    triangles[cursor++] = (next + 1).toShort()
                }
            }
        }

        fun draw(canvas: android.graphics.Canvas) {
            canvas.drawVertices(android.graphics.Canvas.VertexMode.TRIANGLES, points.size, points, 0,
                null, 0, colors, 0, triangles, 0, triangles.size, paint)
        }
    }

    private val satin = Slot<Triple<Float, Float, Float>, SatinMesh>()
    fun satin(width: Float, height: Float, cap: Float): SatinMesh =
        satin.get(Triple(width, height, cap)) { SatinMesh(width, height, cap) }

    private val tones = Slot<ToneKey, List<Color>>()
    private val base = Slot<BaseKey, Brush>()
    private val blobs = Slot<BlobKey, List<Brush>>()
    private val crop = Slot<CropKey, Pair<Float, Offset>>()
    private val photo = Slot<Float, ColorFilter>()
    private val topShade = Slot<Pair<Float, Float>, Brush>()

    fun guardedTones(palette: TrainPilotPalette, cap: Float): List<Color> =
        tones.get(ToneKey(palette.id, palette.primary, cap)) { GlassScene.guardedTones(palette, cap) }

    fun baseBrush(palette: TrainPilotPalette, top: Float, bottom: Float, cap: Float): Brush =
        base.get(BaseKey(palette.background, top, bottom, cap)) {
            Brush.verticalGradient(listOf(GlassScene.base(palette, top, cap), GlassScene.base(palette, bottom, cap)))
        }

    fun blobBrushes(palette: TrainPilotPalette, origin: Offset, width: Float, height: Float,
        seconds: Float, cap: Float): List<Brush> =
        blobs.get(BlobKey(ToneKey(palette.id, palette.primary, cap), origin, width, height, seconds)) {
            val colors = guardedTones(palette, cap)
            GlassScene.blobs(width, height, seconds).mapIndexed { i, blob ->
                val tone = colors[i]
                Brush.radialGradient(
                    0f to tone.copy(alpha = blob.strength),
                    .20f to tone.copy(alpha = blob.strength),
                    .40f to tone.copy(alpha = blob.strength * GlassScene.lightFalloff(.40f)),
                    .60f to tone.copy(alpha = blob.strength * GlassScene.lightFalloff(.60f)),
                    .80f to tone.copy(alpha = blob.strength * GlassScene.lightFalloff(.80f)),
                    1f to tone.copy(alpha = 0f),
                    center = Offset(blob.x - origin.x, blob.y - origin.y), radius = blob.radius.coerceAtLeast(1f))
            }
        }

    fun topShadeBrush(originY: Float, sceneHeight: Float): Brush =
        topShade.get(originY to sceneHeight) {
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = GlassScene.TOP_SHADE_ALPHA),
                1f to Color.Transparent,
                startY = -originY,
                endY = sceneHeight.coerceAtLeast(1f) * GlassScene.TOP_LIGHT_END - originY)
        }

    fun imageCrop(imageWidth: Int, imageHeight: Int, width: Float, height: Float): Pair<Float, Offset> =
        crop.get(CropKey(imageWidth, imageHeight, width, height)) {
            GlassScene.crop(imageWidth, imageHeight, width, height)
        }

    // Bundled art has already passed the luminance guard. Linear sRGB scaling by
    // cap / pageCap is conservative because decoding sRGB is convex and f(0)=0.
    private val wallpaper = Slot<Float, ColorFilter>()
    fun wallpaperFilter(cap: Float): ColorFilter? = if (cap >= GlassScene.lumaCap) null else wallpaper.get(cap) {
        val dim = (cap / GlassScene.lumaCap).coerceIn(0f, 1f)
        ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(dim, dim, dim, 1f) })
    }

    fun photoFilter(cap: Float): ColorFilter = photo.get(cap) {
        val dim = GlassScene.imageScaleFor(cap)
        ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(dim, dim, dim, 1f) })
    }
}
