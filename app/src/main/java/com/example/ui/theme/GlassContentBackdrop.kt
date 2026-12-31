package com.example.ui.theme

import android.graphics.RenderEffect
import androidx.compose.foundation.background
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Explicit, local backdrop capture. The caller identifies the source content and the lens.
 * The captured layer excludes the lens and all foreground labels, preventing a feedback loop.
 * No screenshots, window capture, bitmaps, readback, or external rendering library.
 */
@Stable
internal class GlassBackdrop internal constructor(internal val layer: GraphicsLayer,
    internal val kyant: LayerBackdrop?, internal val view: android.view.View) {
    internal var origin by mutableStateOf(Offset.Zero)
}

internal val LocalGlassHeaderBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }
internal val LocalGlassTopInset = compositionLocalOf { 0.dp }
/** Height of the bottom navigation bar when the route's scrolling content runs under it, else 0 (FIXES 189). */
internal val LocalGlassBottomInset = compositionLocalOf { 0.dp }

/** Frosted chrome obscures more of the scrolling body; clear chrome reveals a little more.
 * Use a colored, luminance-bounded coat instead of multiplying the lens by black.
 * The high opacity suppresses ghost text without crushing the surface to black.
 */
internal fun fixedGlassChromeShadeAlpha(clarity: Int): Float =
    .88f - .06f * (clarity.coerceIn(0, 100) / 100f)

/** A shared, visibly colored midtone for all eight Liquid families. The darker clear
 * endpoint still has a minimum luminance; the bright frosted endpoint stays below
 * the existing glass contrast ceiling. Only the coat, not foreground, is tinted.
 */
internal fun liquidChromeTint(palette: TrainPilotPalette): Color {
    val t = palette.glassClarity.coerceIn(0, 100) / 100f
    return palette.glassBackgroundTint(.105f - .025f * t)
}

internal fun fixedGlassChromeMinimumBlurDp(clarity: Int): Float =
    26f - 4f * (clarity.coerceIn(0, 100) / 100f)

/** Full API-33+ refraction exposes the captured detail through a thinner, still
 * luminance-bounded coat. Padded routes and cheap chrome retain their old matt finish. */
internal fun refractiveChromeShadeAlpha(clarity: Int): Float =
    .72f - .16f * (clarity.coerceIn(0, 100) / 100f)

internal fun refractiveChromeMinimumBlurDp(clarity: Int): Float =
    12f - 7f * (clarity.coerceIn(0, 100) / 100f)

/** 1.9 (#631): the coat of the fixed workout bars is almost opaque, so content only glimmers through. */
internal fun stickyBarShadeAlpha(clarity: Int): Float = fixedGlassChromeShadeAlpha(clarity)
private const val STICKY_BAR_BLUR_DP = 8f

/** Fixed workout bars: near-opaque Liquid glass that slightly refracts what scrolls under it.
 * The measuring routes keep the general optics gate closed, so this asks only for their captured
 * content. Without that capture (older API, battery saver, padded layout) the opaque paint stays. */
@Composable
internal fun Modifier.stickyBarGlass(palette: TrainPilotPalette, shape: Shape): Modifier {
    if (!palette.isLiquidGlass) return this
    val scene = (LocalPinnedGlassChrome.current ?: LocalKyantHeader.current).forThisWindow()
    if (scene == null || !scene.samplesContent || !LocalGlassChromeUnderlap.current ||
        LocalGlassPowerSave.current || Build.VERSION.SDK_INT < 33) return paletteGradientChrome(palette, shape)
    val coat = remember(palette) { liquidChromeTint(palette).copy(alpha = stickyBarShadeAlpha(palette.glassClarity)) }
    return kyantGlass(scene, palette, shape, GlassMaterialRole.Navigation,
        minimumBlurDp = STICKY_BAR_BLUR_DP, chromeCoat = coat, pinnedRefraction = true)
}

/** One lens over the local scrolling viewport; retain the cheap palette paint when no local capture is active. */
@Composable
internal fun Modifier.pinnedListGlassMaterial(palette: TrainPilotPalette, shape: Shape,
    showRim: Boolean = true): Modifier =
    if (LocalPinnedGlassChrome.current.forThisWindow() != null &&
        LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current)
        glassHeaderMaterial(palette, shape, showRim = showRim)
    else paletteGradientChrome(palette, shape, showRim = showRim)

@Composable
internal fun Modifier.glassHeaderMaterial(palette: TrainPilotPalette, shape: Shape,
    role: GlassMaterialRole = GlassMaterialRole.Navigation,
    preserveOriginalMaterial: Boolean = false,
    showRim: Boolean = true,
    softenUnderlap: Boolean = false): Modifier {
    if (!palette.isLiquidGlass) return this
    val fullOptics = LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current
    val pinned = LocalPinnedGlassChrome.current.forThisWindow()
    val chrome = LocalKyantHeader.current.forThisWindow()
    val underlap = LocalGlassChromeUnderlap.current
    val refractive = fullOptics && Build.VERSION.SDK_INT >= 33 &&
        (pinned != null || (underlap && chrome?.samplesContent == true))
    val fixedBlur = if (refractive) refractiveChromeMinimumBlurDp(palette.glassClarity)
        else fixedGlassChromeMinimumBlurDp(palette.glassClarity) - if (fullOptics) 0f else 4f
    val minBlur = when {
        preserveOriginalMaterial && !underlap -> 0f
        softenUnderlap -> fixedBlur + 2f
        else -> fixedBlur
    }
    val backdrop = LocalGlassHeaderBackdrop.current
    val shade = if (refractive) refractiveChromeShadeAlpha(palette.glassClarity)
        else fixedGlassChromeShadeAlpha(palette.glassClarity)
    val coatAlpha = shade * if (softenUnderlap) .88f else 1f
    val coat = if (preserveOriginalMaterial) null else remember(palette, coatAlpha) {
        liquidChromeTint(palette).copy(alpha = coatAlpha)
    }
    // Live chrome uses the same one Kyant surface as the body material. Fuse the
    // protective coat into its body fill and retain only the original Kyant rim.
    // Tile/Performance never acquire a live backdrop.
    val optical = if (KyantMaterialSpec.forRole(role, palette.glassClarity).usesBackdrop) when {
        pinned != null -> kyantGlass(pinned, palette, shape, role, minimumBlurDp = minBlur, showRim = showRim, chromeCoat = coat, pinnedRefraction = refractive)
        LocalGlassOverlay.current -> null
        // Keep the existing chrome-only optics exception on scrolling measurement routes.
        underlap && chrome != null ->
            kyantGlass(chrome, palette, shape, role, minimumBlurDp = minBlur, showRim = showRim, chromeCoat = coat,
                pinnedRefraction = refractive)
        else -> kyantGlassOrNull(palette, shape, role, minimumBlurDp = minBlur, showRim = showRim, chromeCoat = coat)
    } else null
    if (optical != null) return optical

    // Older APIs / window-isolated / software fallback keep their current safe paint path.
    val material = when {
        LocalGlassOverlay.current -> if (showRim) trainPilotGlassMaterial(palette, shape, role) else Modifier
        backdrop != null && KyantMaterialSpec.forRole(role, palette.glassClarity).usesBackdrop ->
            liveGlassLens(backdrop, palette, shape, minimumBlurDp = minBlur, showRim = showRim)
        else -> if (showRim) trainPilotGlassMaterial(palette, shape, role) else Modifier
    }
    return if (coat == null) material else material.background(coat, shape)
        .then(if (showRim) Modifier.trainPilotGlassRim(palette, shape, role) else Modifier)
}

@Composable
internal fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    val kyant = if (KyantGlass.supported && LocalGlassOpticsEnabled.current) rememberLayerBackdrop(layer) else null
    val view = LocalView.current
    return remember(layer, kyant, view) { GlassBackdrop(layer, kyant, view) }
}

@Composable
internal fun Modifier.captureGlassBackdrop(backdrop: GlassBackdrop): Modifier =
    if (backdrop.kyant != null && backdrop.view === LocalView.current) layerBackdrop(backdrop.kyant)
    else onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            var hardware = false
            drawIntoCanvas { hardware = it.nativeCanvas.isHardwareAccelerated }
            if (!hardware) { drawContent(); return@drawWithContent }
            val parent = this
            backdrop.layer.record(this, layoutDirection, IntSize(
                size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))) {
                parent.drawContent()
            }
            drawLayer(backdrop.layer)
        }

/**
 * Render actual captured Compose content inside an independently positioned glass surface.
 * API 33+: platform blur chained into the TrainPilot lens shader (cached program, uniforms only).
 * API 31–32 (2810/6): platform blur + colour matrix (vibrancy, then the contrast scale
 * [GlassOptics.blurOnlyScale]) + white-ish tint + vector rim. Older / software: opaque paint.
 */
@Composable
internal fun Modifier.liveGlassLens(backdrop: GlassBackdrop, palette: TrainPilotPalette, shape: Shape,
    minimumBlurDp: Float = 0f, showRim: Boolean = true): Modifier {
    if (!palette.isLiquidGlass) return this
    if (backdrop.view !== LocalView.current) {
        return if (showRim) trainPilotGlassMaterial(palette, shape, GlassMaterialRole.Selection) else this
    }
    val enabled = LocalGlassOpticsEnabled.current
    if (enabled && backdrop.kyant != null && backdrop.view === LocalView.current) {
        return kyantGlass(rememberKyantScene(backdrop.kyant, samplesContent = true), palette, shape,
            GlassMaterialRole.Selection, minimumBlurDp = minimumBlurDp, showRim = showRim)
    }
    val lensLayer = rememberGraphicsLayer()
    // Read only while drawing: moving the lens (scroll, sliding pill) re-records, never recompiles.
    val origin = remember { mutableStateOf(Offset.Zero) }
    val optics = remember(palette.glassClarity, minimumBlurDp) {
        val base = GlassOptics.from(palette.glassClarity)
        base.copy(blurDp = maxOf(base.blurDp, minimumBlurDp))
    }
    return onGloballyPositioned { origin.value = it.positionInRoot() }
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = Path().apply { addOutline(outline) }
            val radii = outline.glassCornerRadii()
            val dimensions = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
            val effect = if (!enabled) null else if (showRim && Build.VERSION.SDK_INT >= 33) runCatching {
                GlassPrograms33.contentEffect(dimensions.width, dimensions.height, radii, optics, density = density, highlight = 0f)
            }.getOrNull() else if (Build.VERSION.SDK_INT >= 31) runCatching {
                createContentBlur31(optics.blurDp.dp.toPx(), optics)
            }.getOrNull() else null
            lensLayer.renderEffect = effect
            val fallback = Brush.verticalGradient(listOf(palette.background, palette.customPageEnd ?: palette.background))
            onDrawWithContent {
                clipPath(path) {
                    var hardware = false
                    drawIntoCanvas { hardware = it.nativeCanvas.isHardwareAccelerated }
                    val live = effect != null && hardware && backdrop.layer.size.width > 0 && backdrop.layer.size.height > 0 &&
                        runCatching {
                            val relative = origin.value - backdrop.origin
                            lensLayer.record(this, layoutDirection, dimensions) {
                                drawRect(palette.surface)
                                translate(left = -relative.x, top = -relative.y) { drawLayer(backdrop.layer) }
                            }
                            drawLayer(lensLayer)
                        }.isSuccess
                    if (live && (!showRim || Build.VERSION.SDK_INT < 33)) {
                        // The colour matrix bounds every channel; the thin tint stays under the ceiling.
                        drawRect(GlassOptics.TINT.copy(alpha = optics.coat))
                        if (showRim) drawGlassHighlights(path, palette, optics, 0f)
                    } else if (!live) {
                        drawRect(fallback)
                        drawRect(glassFallbackPaint(palette, palette.glassClarity))
                        if (showRim) drawGlassHighlights(path, palette, optics, 0f)
                    }
                }
                drawContent()
            }
        }
}

@RequiresApi(31)
private fun createContentBlur31(radius: Float, optics: GlassOptics): androidx.compose.ui.graphics.RenderEffect {
    val blur = RenderEffect.createBlurEffect(radius.coerceAtLeast(.5f), radius.coerceAtLeast(.5f), Shader.TileMode.CLAMP)
    val filter = android.graphics.ColorMatrixColorFilter(glassVibrancyMatrix(optics.saturation, optics.blurOnlyScale))
    // Blur first, then vibrancy + contrast scale (the effect input is applied before the filter).
    return RenderEffect.createColorFilterEffect(filter, blur).asComposeRenderEffect()
}

/** Saturation boost, then every channel scaled by [scale] (the API 31–32 contrast bound). */
internal fun glassVibrancyMatrix(saturation: Float, scale: Float): FloatArray {
    val matrix = android.graphics.ColorMatrix().apply { setSaturation(saturation) }
    matrix.postConcat(android.graphics.ColorMatrix().apply { setScale(scale, scale, scale, 1f) })
    return matrix.array
}

@Composable
internal fun Modifier.glassHeaderControl(palette: TrainPilotPalette, shape: Shape, role: GlassMaterialRole): Modifier =
    if (!palette.isLiquidGlass) this else liquidDropMaterial(palette, shape, role, live = false)
