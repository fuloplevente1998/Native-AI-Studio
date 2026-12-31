package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
    internal data class Band(val path: Path, val brush: Brush, val stroke: Stroke)
    private val satin = Slot<Triple<Float, Float, Float>, List<Band>>()

    // Root-space paths match the two cubic profiles in SCENE. Relative coordinates
    // keep the same highlight behind every panel, including a frozen sheet.
    fun satin(width: Float, height: Float, cap: Float): List<Band> =
        satin.get(Triple(width, height, cap)) {
            fun curve(start: Float, a: Float, b: Float, end: Float) = Path().apply {
                moveTo(0f, height * start)
                cubicTo(width / 3, height * a, width * 2 / 3, height * b, width, height * end)
            }
            val lower = curve(.98f, .59f, 1.12f, .37f)
            val upper = curve(.44f, -.06f, .54f, .08f)
            val wine = GlassScene.guard(Color(0xFF450924), cap)
            val berry = GlassScene.guard(Color(0xFFDC164F), cap)
            val peach = GlassScene.guard(Color(0xFFFF926E), cap)
            fun band(path: Path, scale: Float, color: Color, strength: Float) =
                Band(path, Brush.horizontalGradient(
                    0f to color.copy(alpha = strength * .28f),
                    .48f to color.copy(alpha = strength * .55f),
                    .82f to color.copy(alpha = strength),
                    1f to color.copy(alpha = strength * .60f), endX = width),
                    Stroke((height * scale).coerceAtLeast(1f)))
            listOf(band(upper, .32f, wine, .48f), band(upper, .065f, berry, .27f),
                band(upper, .009f, peach, .27f), band(lower, .48f, wine, .56f),
                band(lower, .19f, berry, .52f), band(lower, .068f, berry, .67f),
                band(lower, .026f, peach, .62f), band(lower, .005f, peach, .82f))
        }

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

    fun photoFilter(cap: Float): ColorFilter = photo.get(cap) {
        val dim = GlassScene.imageScaleFor(cap)
        ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(dim, dim, dim, 1f) })
    }
}
