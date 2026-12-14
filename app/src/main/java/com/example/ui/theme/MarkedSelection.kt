package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repforge.app.ui.theme.NativeThemeTokens

/**
 * FIXES 190: the selected state of a Liquid selector (chip, tab, mode tile). The earlier Selection paint was the
 * background-derived dark tint at a slightly higher alpha, which disappeared on saturated scenes and inside sheets
 * (separate windows, no lens). The marked paint is the palette accent itself, a bright rim and a halo; static vector
 * paint only, so it is safe in any window and adds no capture layer.
 *
 * The label colour is chosen with the fill, so it stays at 4.5:1 on both ends of the gradient on every palette.
 */
internal data class MarkedSelectionPaint(
    val top: Color,
    val bottom: Color,
    val rim: Color,
    val halo: Color,
    /** Label / icon colour on the fill. */
    val onFill: Color
)

private const val MARKED_MIN_CONTRAST = 4.5f
private const val MARKED_TOP_LIFT = .08f
/**
 * A dark palette may deepen its accent by at most this share to keep light text; beyond it the accent stays vivid and the
 * label turns dark (a mid accent turned into a dull dark fill read worse than a bright one with dark text).
 */
private const val MARKED_MAX_DEEPENING_STEPS = 18

/**
 * The seed is the theme's vivid accent. A Liquid palette's [TrainPilotPalette.primary] is lifted towards white for small
 * text, so using it made every selected chip an almost white pill (device-independent preview, FIXES 190).
 */
private fun TrainPilotPalette.markedSeed(): Color =
    (if (isLiquidGlass) LiquidGlassPalettes.swatchColor(id) else null) ?: primary.copy(alpha = 1f)

private fun markedTop(base: Color): Color = lerp(base, Color.White, MARKED_TOP_LIFT)

private fun markedWorstContrast(text: Color, base: Color): Float =
    minOf(NativeThemeTokens.contrast(text, base), NativeThemeTokens.contrast(text, markedTop(base)))

internal fun TrainPilotPalette.markedSelectionPaint(): MarkedSelectionPaint {
    val seed = markedSeed()
    val preferred = if (isDark) Color.White else Color.Black
    val other = if (isDark) Color.Black else Color.White
    var base = seed
    var text = preferred
    var found = false
    // The theme's own text side first: a dark palette keeps light text on a slightly deepened accent.
    for (step in 0..MARKED_MAX_DEEPENING_STEPS) {
        val candidate = lerp(seed, other, step / 100f)
        if (markedWorstContrast(preferred, candidate) >= MARKED_MIN_CONTRAST) { base = candidate; found = true; break }
    }
    if (!found) {
        // A bright accent (Gold, Turquoise, Emerald…): keep it vivid and switch the label to the opposite side.
        text = other
        base = seed
        for (step in 0..100) {
            val candidate = lerp(seed, preferred, step / 100f)
            base = candidate
            if (markedWorstContrast(other, candidate) >= MARKED_MIN_CONTRAST) break
        }
    }
    val rim = if (isDark) Color.White.copy(alpha = .92f) else Color.Black.copy(alpha = .72f)
    return MarkedSelectionPaint(markedTop(base), base, rim, base.copy(alpha = .38f), text)
}

/** A soft ring outside the control; drawn behind, so the control's own fill stays crisp. */
internal fun Modifier.markedSelectionHalo(color: Color, shape: Shape, width: Dp = 3.dp): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width.toPx() * 2f)
        onDrawBehind { drawOutline(outline, color, style = stroke) }
    }

/** Fill, bright rim and halo of a selected Liquid tile/tab/chip. The caller sets the label colour from the paint. */
internal fun Modifier.markedSelectionSurface(paint: MarkedSelectionPaint, shape: Shape, rimWidth: Dp = 2.dp): Modifier =
    markedSelectionHalo(paint.halo, shape)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(paint.top, paint.bottom)), shape)
        .border(rimWidth, paint.rim, shape)
