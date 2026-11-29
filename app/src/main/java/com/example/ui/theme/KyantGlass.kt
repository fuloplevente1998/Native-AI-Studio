package com.example.ui.theme

import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import android.os.Build
import android.view.View
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorFilter
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/**
 * Kyant Backdrop 2.0.1 (Apache-2.0). Only public APIs; one guarded backdrop per window,
 * with a separate combined source for scrolling header content. Legacy palettes never use it.
 */
internal object KyantGlass {
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 31
    fun active(palette: TrainPilotPalette): Boolean = palette.isLiquidGlass && supported
}

/**
 * A Kyant backdrop bound to the window (view) that records it; other windows fall back.
 * [samplesContent]: the backdrop also holds app content (white text possible) → stronger guard.
 */
@Stable
internal class KyantScene(val backdrop: Backdrop, val view: View, val samplesContent: Boolean)

/** Page backdrop of the current window (root scaffold or a sheet panel). */
internal val LocalKyantScene = staticCompositionLocalOf<KyantScene?> { null }

/** Header / nav backdrop: page backdrop plus the content scrolled under the header. */
internal val LocalKyantHeader = staticCompositionLocalOf<KyantScene?> { null }

/** The scene local only if it belongs to this window (sheets and dialogs are separate windows). */
@Composable
internal fun KyantScene?.forThisWindow(): KyantScene? {
    val view = LocalView.current
    return this?.takeIf { it.view === view }
}

/**
 * The page backdrop layer: the guarded living scene (or user image) in this node's own
 * coordinates. Only the scene is recorded, never the children, so no glass samples itself.
 */
@Composable
internal fun rememberKyantSceneBackdrop(
    palette: TrainPilotPalette,
    scene: GlassSceneState? = LocalGlassScene.current,
    cap: Float = GlassScene.lumaCap
): LayerBackdrop {
    val onDraw: ContentDrawScope.() -> Unit = remember(palette, scene, cap) { { drawKyantScene(palette, scene, cap) } }
    return rememberLayerBackdrop(rememberGraphicsLayer(), onDraw)
}

private fun DrawScope.drawKyantScene(palette: TrainPilotPalette, scene: GlassSceneState?, cap: Float) =
    drawGlassSceneCompose(palette, scene, Offset.Zero, size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f), cap)

/**
 * One root scene, drawn as an empty sibling behind the scaffold, never around its content.
 * Backdrop 2.0.1 LayerBackdropNode.draw calls drawContent then records its custom onDraw.
 * Our outer draw modifier runs that recording first, then displays the very same GraphicsLayer.
 * No second procedural/photo draw, no additional graphics layer or bitmap, and no child capture.
 */
@Composable
internal fun KyantSceneBackground(backdrop: LayerBackdrop, modifier: Modifier = Modifier) {
    Box(modifier.drawWithContent {
        drawContent()
        drawLayer(backdrop.graphicsLayer)
    }.layerBackdrop(backdrop))
}

/** Render a single role using the shared source; tiles stay on the inexpensive paint/rim path. */
@Composable
internal fun Modifier.kyantGlass(
    scene: KyantScene, palette: TrainPilotPalette, shape: Shape, role: GlassMaterialRole,
    accent: Color? = null,
    pressSource: MutableInteractionSource? = null,
    minimumBlurDp: Float = 0f,
    showRim: Boolean = true,
    chromeCoat: Color? = null,
    pinnedRefraction: Boolean = false
): Modifier {
    val density = LocalDensity.current
    val spec = remember(role, palette.glassClarity) { KyantMaterialSpec.forRole(role, palette.glassClarity) }
    if (!spec.usesBackdrop) return if (showRim) trainPilotGlassRim(palette, shape) else this
    val clarity = palette.glassClarity
    val scale = if (scene.samplesContent) spec.colorScale else spec.sceneScale
    val fullOptics = LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current
    // Experimental optics: independently tuned curved glass within the existing Kyant pass.
    // No new capture, blur pass, timer or layer; never strengthen measurement or overlay optics.
    val crystal = glassCrystalProfile(role, clarity, fullOptics && palette.isLiquidGlass &&
        !LocalGlassOverlay.current && LocalView.current.isHardwareAccelerated && Build.VERSION.SDK_INT >= 33)
    val effects = remember(spec, density, shape, clarity, scale, minimumBlurDp, showRim, pinnedRefraction, fullOptics, crystal) {
        val filter = ColorMatrixColorFilter(ColorMatrix(glassVibrancyMatrix(spec.saturation, scale)))
        val blurPx = with(density) { maxOf(spec.blurDp, minimumBlurDp).dp.toPx() }
        val t = clarity.coerceIn(0, 100) / 100f
        val h = if (fullOptics) spec.lensHeightDp else spec.lensHeightDp * (6f + 18f * t) / (7f + 19f * t)
        val a = if (fullOptics) spec.lensAmountDp else spec.lensAmountDp * (10f + 38f * t) / (12f + 42f * t)
        val height = with(density) { (if (pinnedRefraction) maxOf(14f, h * 1.25f) else h).times(crystal.heightScale).dp.toPx() }
        val amount = with(density) { (if (pinnedRefraction) maxOf(22f, a * 1.45f) else a).times(crystal.amountScale).dp.toPx() }
        val block: com.kyant.backdrop.BackdropEffectScope.() -> Unit = {
            colorFilter(filter)
            blur(blurPx)
            if ((showRim || pinnedRefraction) && Build.VERSION.SDK_INT >= 33 && spec.usesLens && this.shape is CornerBasedShape && size.minDimension > 1f) {
                lens(height.coerceAtMost(size.minDimension / 2f), amount,
                    depthEffect = pinnedRefraction || role == GlassMaterialRole.Button || role == GlassMaterialRole.Selection || clarity > 50,
                    chromaticAberration = clarity > 60 || crystal.dispersion)
            }
        }
        block
    }
    val interactiveSurface = pressSource != null
    val prism = glassPrismaticRimRole(role) && LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current
    val highlight = remember(spec, interactiveSurface, prism, showRim, crystal) {
        val value = Highlight(
            width = (if (prism) (1.05f + 1.65f * spec.highlightAlpha) * crystal.rimScale else 0.5f + 0.8f * spec.highlightAlpha).dp,
            alpha = if (prism) (spec.highlightAlpha * 1.20f * crystal.rimAlphaScale).coerceAtMost(1f) else spec.highlightAlpha,
            style = if (interactiveSurface || prism) HighlightStyle.Default(angle = crystal.angle, falloff = crystal.falloff) else HighlightStyle.Default)
        val provider: () -> Highlight? = { value.takeIf { showRim } }
        provider
    }
    val shadow: (() -> Shadow?)? = remember(spec.shadow, role) {
        if (!spec.shadow) null else {
            val control = role == GlassMaterialRole.Button || role == GlassMaterialRole.Selection
            val value = Shadow(radius = if (control) 6.dp else 12.dp, color = Color.Black.copy(alpha = if (control) .22f else .14f))
            val provider: () -> Shadow? = { value }
            provider
        }
    }
    val surface: DrawScope.() -> Unit = remember(palette, role, accent, chromeCoat) {
        val coat = kyantSurfaceCoat(palette, role, accent, chromeCoat)
        val drawSurface: DrawScope.() -> Unit = { drawRect(coat) }
        drawSurface
    }
    val shapeProvider = remember(shape) { { shape } }
    val innerShadow = remember(interactiveSurface) {
        if (interactiveSurface) {
            val value = InnerShadow(radius = 4.dp, offset = androidx.compose.ui.unit.DpOffset(0.dp, 1.dp),
                color = Color.Black.copy(alpha = .15f))
            val style: () -> InnerShadow? = { value }
            style
        } else null
    }
    // The optical layer and its resting rim remain stable during a touch. The shared
    // control indication draws the local bubble; selection-pill motion remains separate.
    return drawBackdrop(backdrop = scene.backdrop, shape = shapeProvider, effects = effects,
        highlight = highlight, shadow = shadow, innerShadow = innerShadow, onDrawSurface = surface)
}

/** Shared entry: only the matching window may sample a recorded backdrop. */
@Composable
internal fun Modifier.kyantGlassOrNull(palette: TrainPilotPalette, shape: Shape, role: GlassMaterialRole,
    minimumBlurDp: Float = 0f, showRim: Boolean = true, chromeCoat: Color? = null): Modifier? {
    if (LocalGlassOverlay.current || !KyantGlass.active(palette) || !LocalGlassOpticsEnabled.current) return null
    val scene = (if (role == GlassMaterialRole.Navigation || role == GlassMaterialRole.Selection)
        LocalKyantHeader.current ?: LocalKyantScene.current else LocalKyantScene.current).forThisWindow()
        ?: return null
    return kyantGlass(scene, palette, shape, role, minimumBlurDp = minimumBlurDp, showRim = showRim, chromeCoat = chromeCoat)
}

/** Composite of [backdrop] + [content] for content-sampling glass (header, nav pill). */
@Composable
internal fun rememberKyantHeaderScene(scene: LayerBackdrop, content: LayerBackdrop?): KyantScene {
    val view = LocalView.current
    val combined = if (content == null) scene
        else com.kyant.backdrop.backdrops.rememberCombinedBackdrop(scene, content)
    // The same conservative header correction also applies on padded routes (Calendar).
    // Only the source geometry differs; the calendar must not get a brighter scene-only tint.
    return remember(combined, view) { KyantScene(combined, view, samplesContent = true) }
}

@Composable
internal fun rememberKyantScene(backdrop: Backdrop, samplesContent: Boolean = false): KyantScene {
    val view = LocalView.current
    return remember(backdrop, view, samplesContent) { KyantScene(backdrop, view, samplesContent) }
}

/** Bounded, original tuning inspired by Matcher's meniscus / directional optical appearance.
 * Only the sparse live controls are eligible. At 0% clarity and every fallback the
 * established Kyant values are exactly preserved; palette luminance scaling is unchanged.
 */
internal data class GlassCrystalProfile(
    val heightScale: Float = 1f,
    val amountScale: Float = 1f,
    val rimScale: Float = 1f,
    val rimAlphaScale: Float = 1f,
    val dispersion: Boolean = false,
    val angle: Float = 34f,
    val falloff: Float = 1.15f,
)

internal fun glassCrystalProfile(role: GlassMaterialRole, clarity: Int, eligible: Boolean): GlassCrystalProfile {
    if (!eligible || role !in setOf(GlassMaterialRole.Navigation, GlassMaterialRole.Selection,
            GlassMaterialRole.Button)) return GlassCrystalProfile()
    val t = clarity.coerceIn(0, 100) / 100f
    // Smooth ramp, keeping the frosted endpoint and avoiding a thick white border.
    val bend = t * t * (3f - 2f * t)
    return GlassCrystalProfile(
        heightScale = 1f + .12f * bend,
        amountScale = 1f + .18f * bend,
        rimScale = 1f + .14f * bend,
        rimAlphaScale = 1f + .06f * bend,
        dispersion = clarity >= 50,
        angle = 34f - 6f * bend,
        falloff = 1.15f + .20f * bend,
    )
}
