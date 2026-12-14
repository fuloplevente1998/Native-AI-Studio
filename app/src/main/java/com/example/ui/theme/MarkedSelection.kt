package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repforge.app.ui.theme.NativeThemeTokens
import kotlin.math.pow

/**
 * FIXES 190/191: the selected state of a Liquid selector (chip, tab, mode tile). The earlier Selection paint was the
 * background-derived dark tint at a slightly higher alpha, which disappeared on saturated scenes and inside sheets
 * (separate windows, no lens). The marked paint is the palette's own colour, a bright rim and a halo; static vector
 * paint only, so it is safe in any window and adds no capture layer.
 *
 * Every dark (Liquid) theme gets the look of the Sapphire one: a deep, saturated version of its own accent with a white
 * label, a white rim and a halo in the accent. The label colour is chosen with the fill, so it stays at 4.5:1 on both
 * ends of the gradient on every palette.
 */
internal data class MarkedSelectionPaint(
    val top: Color,
    val bottom: Color,
    val rim: Color,
    val halo: Color,
    /** Label / icon colour on the fill. */
    val onFill: Color,
    val style: MarkedSelectionStyle = MarkedSelectionStyle.Deep,
    val glassTop: Color = top,
    val glassBottom: Color = bottom,
    val glow: Color = halo,
    val glossRim: Color = rim,
    val badgeDisc: Color = onFill,
    val badgeCheck: Color = bottom
)

/** PREVIEW ONLY (FIXES 191 comparison): the look of a selected Liquid control. */
internal enum class MarkedSelectionStyle { Deep, Glass, Glossy, GlassPlus }

/** PREVIEW ONLY hook; production code never writes it. */
@Volatile internal var markedSelectionStyle: MarkedSelectionStyle = MarkedSelectionStyle.Deep

private const val MARKED_MIN_CONTRAST = 4.5f
private const val MARKED_TOP_LIFT = .05f
/**
 * Deepening an accent for a white label lowers its lightness (Oklab) fully but its chroma only by this share, so the
 * fill stays a rich jewel tone of the theme's own hue instead of turning into a dull grey-brown.
 */
private const val MARKED_CHROMA_KEEP = .35f
/** A light palette may lighten its accent by at most this share to keep dark text; beyond it the label turns white. */
private const val MARKED_MAX_LIGHTENING_STEPS = 18

/**
 * The seed is the theme's vivid accent. A Liquid palette's [TrainPilotPalette.primary] is lifted towards white for small
 * text, so using it made every selected chip an almost white pill (device-independent preview, FIXES 190).
 */
private fun TrainPilotPalette.markedSeed(): Color =
    (if (isLiquidGlass) LiquidGlassPalettes.swatchColor(id) else null) ?: primary.copy(alpha = 1f)

private fun markedTop(base: Color): Color = lerp(base, Color.White, MARKED_TOP_LIFT)

private fun markedWorstContrast(text: Color, base: Color): Float =
    minOf(NativeThemeTokens.contrast(text, base), NativeThemeTokens.contrast(text, markedTop(base)))

private fun srgbToLinear(c: Float): Float = if (c <= .04045f) c / 12.92f else ((c + .055f) / 1.055f).pow(2.4f)

private fun linearToSrgb(c: Float): Float {
    val x = c.coerceIn(0f, 1f)
    return if (x <= .0031308f) 12.92f * x else 1.055f * x.pow(1f / 2.4f) - .055f
}

/** Oklab (lightness, a, b) of an sRGB colour. */
private fun oklabOf(color: Color): FloatArray {
    val r = srgbToLinear(color.red)
    val g = srgbToLinear(color.green)
    val b = srgbToLinear(color.blue)
    val l = (.4122214708f * r + .5363325363f * g + .0514459929f * b).coerceAtLeast(0f).pow(1f / 3f)
    val m = (.2119034982f * r + .6806995451f * g + .1073969566f * b).coerceAtLeast(0f).pow(1f / 3f)
    val s = (.0883024619f * r + .2817188376f * g + .6299787005f * b).coerceAtLeast(0f).pow(1f / 3f)
    return floatArrayOf(
        .2104542553f * l + .7936177850f * m - .0040720468f * s,
        1.9779984951f * l - 2.4285922050f * m + .4505937099f * s,
        .0259040371f * l + .7827717662f * m - .8086757660f * s
    )
}

/** sRGB colour of an Oklab triple; an out-of-gamut result is clamped per channel. */
private fun colorOfOklab(lightness: Float, a: Float, b: Float): Color {
    val l = (lightness + .3963377774f * a + .2158037573f * b).let { it * it * it }
    val m = (lightness - .1055613458f * a - .0638541728f * b).let { it * it * it }
    val s = (lightness - .0894841775f * a - 1.2914855480f * b).let { it * it * it }
    return Color(
        linearToSrgb(4.0767416621f * l - 3.3077115913f * m + .2309699292f * s),
        linearToSrgb(-1.2684380046f * l + 2.6097574011f * m - .3413193965f * s),
        linearToSrgb(-.0041960863f * l - .7034186147f * m + 1.7076147010f * s)
    )
}

/** The lightest deepening of [seed] (same hue, most of its chroma) that carries a white label at 4.5:1 on both ends. */
private fun deepenedForWhiteLabel(seed: Color): Color {
    val lab = oklabOf(seed)
    for (step in 0..100) {
        val share = step / 100f
        val chroma = 1f - share * MARKED_CHROMA_KEEP
        val candidate = colorOfOklab(lab[0] * (1f - share), lab[1] * chroma, lab[2] * chroma)
        if (markedWorstContrast(Color.White, candidate) >= MARKED_MIN_CONTRAST) return candidate
    }
    return Color.Black
}

/** A light palette keeps dark text on a slightly lightened accent, otherwise white text on a darkened one. */
private fun lightPaletteFill(seed: Color): Pair<Color, Color> {
    for (step in 0..MARKED_MAX_LIGHTENING_STEPS) {
        val candidate = lerp(seed, Color.White, step / 100f)
        if (markedWorstContrast(Color.Black, candidate) >= MARKED_MIN_CONTRAST) return candidate to Color.Black
    }
    for (step in 0..100) {
        val candidate = lerp(seed, Color.Black, step / 100f)
        if (markedWorstContrast(Color.White, candidate) >= MARKED_MIN_CONTRAST) return candidate to Color.White
    }
    return Color.Black to Color.White
}

internal fun TrainPilotPalette.markedSelectionPaint(): MarkedSelectionPaint {
    val seed = markedSeed()
    val (base, text) = if (isDark) deepenedForWhiteLabel(seed) to Color.White else lightPaletteFill(seed)
    val rim = if (isDark) Color.White.copy(alpha = .92f) else Color.Black.copy(alpha = .72f)
    val style = if (isDark) markedSelectionStyle else MarkedSelectionStyle.Deep
    val glassy = style == MarkedSelectionStyle.Glass || style == MarkedSelectionStyle.GlassPlus
    val plus = style == MarkedSelectionStyle.GlassPlus
    val lifted = lerp(seed, Color.White, if (plus) .42f else .30f)
    return MarkedSelectionPaint(
        top = markedTop(base), bottom = base,
        rim = if (glassy) lifted else rim,
        halo = base.copy(alpha = .38f), onFill = text, style = style,
        glassTop = base.copy(alpha = if (plus) .90f else .62f), glassBottom = base.copy(alpha = if (plus) .76f else .46f),
        glow = seed.copy(alpha = .50f),
        glossRim = lerp(seed, Color.White, .55f),
        badgeDisc = if (glassy) lifted else text,
        badgeCheck = if (glassy) Color(0xFF0B1020) else base
    )
}

/** A soft ring outside the control; drawn behind, so the control's own fill stays crisp. */
internal fun Modifier.markedSelectionHalo(color: Color, shape: Shape, width: Dp = 3.dp): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width.toPx() * 2f)
        onDrawBehind { drawOutline(outline, color, style = stroke) }
    }

private fun Outline.toPath(): Path = when (this) {
    is Outline.Rectangle -> Path().apply { addRect(rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Generic -> path
}

/** A glow that is drawn only outside the control, so a translucent fill is not tinted by it. */
internal fun Modifier.markedSelectionGlow(color: Color, shape: Shape, width: Dp = 3.dp): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = outline.toPath()
        val outer = Stroke(width.toPx() * 4f)
        val inner = Stroke(width.toPx() * 2f)
        onDrawBehind {
            clipPath(path, ClipOp.Difference) {
                drawOutline(outline, color.copy(alpha = color.alpha * .35f), style = outer)
                drawOutline(outline, color, style = inner)
            }
        }
    }

/** Fill, bright rim and halo of a selected Liquid tile/tab/chip. The caller sets the label colour from the paint. */
internal fun Modifier.markedSelectionSurface(paint: MarkedSelectionPaint, shape: Shape, rimWidth: Dp = 2.dp): Modifier =
    when (paint.style) {
        MarkedSelectionStyle.Glass, MarkedSelectionStyle.GlassPlus -> markedSelectionGlow(paint.glow, shape)
            .clip(shape)
            .background(Color.White.copy(alpha = .06f), shape)
            .background(Brush.verticalGradient(listOf(paint.glassTop, paint.glassBottom)), shape)
            .border((rimWidth.value * .9f).dp, paint.rim, shape)
        MarkedSelectionStyle.Glossy -> markedSelectionHalo(paint.halo, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(paint.top, paint.bottom)), shape)
            .border(rimWidth, Brush.linearGradient(listOf(Color.White, paint.glossRim, Color.White)), shape)
        MarkedSelectionStyle.Deep -> markedSelectionHalo(paint.halo, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(paint.top, paint.bottom)), shape)
            .border(rimWidth, paint.rim, shape)
    }
