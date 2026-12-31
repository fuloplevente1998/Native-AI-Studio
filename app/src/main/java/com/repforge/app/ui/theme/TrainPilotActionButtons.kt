package com.repforge.app.ui.theme

import com.example.ui.theme.GlassContrast
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.components.HeaderCapsuleShape
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.GlassMaterialRole

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Action colors (save = green, negative = red) independent of the decorative accent. Dark themes keep
 * the deep tonal look; light themes get light tonal containers with dark text (2772: no dark blocks
 * on light screens).
 */
object TrainPilotActionAppearance {
    private val dark: Boolean @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = com.example.ui.theme.LocalTrainPilotPalette.current.isDark
    val saveBackground: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) Color(0xFF19382C) else Color(0xFFDDF3E8)
    val saveForeground: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) Color(0xFF88E5B3) else Color(0xFF146C43)
    /** Semantic save/delete outlines of dark palettes; Liquid Glass keeps them (2809/2). */
    val DARK_SAVE_OUTLINE = Color(0xFF3ECF87)
    val DARK_NEGATIVE_OUTLINE = Color(0xFFEF6670)
    val saveOutline: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) DARK_SAVE_OUTLINE else Color(0xFF4FB985)
    val negativeBackground: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) Color(0xFF3E2024) else Color(0xFFFBE3E3)
    val negativeForeground: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) Color(0xFFFFB4B4) else Color(0xFFB3261E)
    val negativeOutline: Color @Composable @androidx.compose.runtime.ReadOnlyComposable
        get() = if (dark) DARK_NEGATIVE_OUTLINE else Color(0xFFD9878A)
    @Composable fun saveColors() = ButtonDefaults.outlinedButtonColors(
        containerColor = saveBackground, contentColor = saveForeground,
        disabledContainerColor = saveBackground.copy(alpha = 0.5f), disabledContentColor = saveForeground.copy(alpha = 0.38f))
    @Composable fun negativeColors() = ButtonDefaults.outlinedButtonColors(
        containerColor = negativeBackground, contentColor = negativeForeground,
        disabledContainerColor = negativeBackground.copy(alpha = 0.5f), disabledContentColor = negativeForeground.copy(alpha = 0.38f))
    @Composable fun saveBorder(enabled: Boolean = true) = BorderStroke(1.dp, saveOutline.copy(alpha = if (enabled) 0.7f else 0.3f))
    @Composable fun negativeBorder(enabled: Boolean = true) = BorderStroke(1.dp, negativeOutline.copy(alpha = if (enabled) 0.7f else 0.3f))
}

/** For a confirmation dialog whose committed action can be either save or delete. */
@Composable
fun TrainPilotActionButton(positive: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, shape: Shape = SoftShape(12.dp),
    contentPadding: PaddingValues = TrainPilotButtonLayout.ContentPadding, content: @Composable RowScope.() -> Unit) {
    TrainPilotSemanticButton(positive, onClick, modifier, enabled, shape, contentPadding, null, content)
}

@Composable
fun TrainPilotSaveButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = SoftShape(12.dp), contentPadding: PaddingValues = TrainPilotButtonLayout.ContentPadding,
    interactionSource: MutableInteractionSource? = null, content: @Composable RowScope.() -> Unit) {
    TrainPilotSemanticButton(true, onClick, modifier, enabled, shape, contentPadding, interactionSource, content)
}

@Composable
fun TrainPilotNegativeButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = SoftShape(12.dp), contentPadding: PaddingValues = TrainPilotButtonLayout.ContentPadding,
    interactionSource: MutableInteractionSource? = null, content: @Composable RowScope.() -> Unit) {
    TrainPilotSemanticButton(false, onClick, modifier, enabled, shape, contentPadding, interactionSource, content)
}

@Composable
private fun TrainPilotSemanticButton(
    positive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val buttonShape = if (palette.isLiquidGlass) HeaderCapsuleShape else shape
    val glass = palette.isLiquidGlass && enabled
    val appearance = TrainPilotActionAppearance
    val colors = if (positive) appearance.saveColors() else appearance.negativeColors()
    val accent = if (positive) appearance.saveOutline else appearance.negativeOutline
    val paint = if (glass) colors.copy(containerColor = Color.Transparent) else colors
    TrainPilotPressFeedback(paint, enabled, interactionSource) { feedbackColors, source ->
        val surface = modifier.heightIn(min = 48.dp)
            .glassPressMotion(source, enabled, buttonShape, stretchOnDrag = true)
            .then(if (glass) Modifier.liquidActionMaterial(palette, buttonShape, colors.containerColor, accent) else Modifier)
        OutlinedButton(onClick, surface, enabled, buttonShape, colors = feedbackColors,
            border = if (positive) appearance.saveBorder(enabled) else appearance.negativeBorder(enabled),
            contentPadding = contentPadding, interactionSource = source, content = content)
    }
}

/** Opaque semantic tint with the same edge treatment as other Liquid controls. */
@Composable
internal fun Modifier.liquidActionMaterial(
    palette: TrainPilotPalette, shape: Shape, fill: Color, accent: Color
): Modifier {
    if (!palette.isLiquidGlass) return this
    val brush = remember(fill, accent) {
        val highlight = GlassContrast.limit(accent, .125f)
        Brush.verticalGradient(
            0f to lerp(fill, highlight, .70f),
            .33f to lerp(fill, highlight, .22f),
            .74f to lerp(fill, Color.Black, .20f),
            1f to lerp(fill, highlight, .32f)
        )
    }
    return background(brush, shape).trainPilotGlassRim(palette, shape, GlassMaterialRole.Button)
}

@Composable
fun TrainPilotNegativeIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null, content: @Composable () -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val appearance = TrainPilotActionAppearance
    val glass = palette.isLiquidGlass && enabled
    val fill = appearance.negativeBackground
    OutlinedIconButton(onClick, modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .then(if (glass) Modifier.liquidActionMaterial(palette, CircleShape, fill, appearance.negativeOutline) else Modifier),
        enabled, shape = CircleShape,
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = if (glass) Color.Transparent else fill,
            contentColor = appearance.negativeForeground,
            disabledContainerColor = fill.copy(alpha = 0.5f),
            disabledContentColor = appearance.negativeForeground.copy(alpha = 0.38f)),
        border = appearance.negativeBorder(enabled), interactionSource = interactionSource, content = content)
}
