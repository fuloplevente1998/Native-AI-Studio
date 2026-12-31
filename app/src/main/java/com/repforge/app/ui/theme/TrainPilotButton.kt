package com.repforge.app.ui.theme

import com.example.ui.theme.glassTouchBubble
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.pinnedListGlassMaterial
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.trainPilotGlassRim
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp

/** Shared compact insets leave more space for translated labels without changing touch targets. */
object TrainPilotButtonLayout {
    val ContentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    val TextContentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
}

/**
 * Reserve Material's minimum interactive slot outside all decorative paint. The inner
 * native button and its rim/lens/glow then share the same size and shape. Keep native
 * semantics and expanded touch handling; preserve explicitly constrained button sizes.
 */
@Composable
internal fun TrainPilotPaintedButtonSurface(
    modifier: Modifier,
    separateTouchSlot: Boolean,
    content: @Composable (Modifier) -> Unit
) {
    if (!separateTouchSlot) {
        content(modifier)
        return
    }
    val minimumTouchSize = LocalMinimumInteractiveComponentSize.current
    val painted = modifier.layout { measurable, constraints ->
        val child = measurable.measure(constraints)
        val minimumPx = if (!minimumTouchSize.value.isNaN()) {
            minimumTouchSize.roundToPx().coerceAtLeast(0)
        } else 0
        val width = maxOf(child.width, minimumPx).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(child.height, minimumPx).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            child.placeRelative((width - child.width) / 2, (height - child.height) / 2)
        }
    }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        content(painted)
    }
}

/** Material filled button with feedback spanning its painted surface. */
@Composable
fun TrainPilotButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = TrainPilotButtonLayout.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    @Suppress("NAME_SHADOWING") val shape = com.example.ui.components.unifiedButtonShape(shape)
    val palette = com.example.ui.theme.LocalTrainPilotPalette.current
    val paintedGlow = enabled && palette.hasGlow && colors.containerColor == palette.primary
    TrainPilotPaintedButtonSurface(modifier, paintedGlow || (enabled && palette.isLiquidGlass)) { painted ->
        val surface = if (paintedGlow) painted.trainPilotSoftGlow(palette.primary, shape) else painted
        TrainPilotPressFeedback(colors, enabled, interactionSource) { feedbackColors, source ->
            Button(onClick, surface.glassPressMotion(source, enabled, shape, stretchOnDrag = true)
                .then(if (enabled) Modifier.trainPilotGlassRim(palette, shape, GlassMaterialRole.Button) else Modifier), enabled, shape, feedbackColors, elevation, border, contentPadding, source, content)
        }
    }
}

/**
 * Only audited primary actions opt in. Color equality alone cannot identify semantic intent:
 * contrast adjustment can make danger/success and primary colors identical.
 */
internal fun useGlassPrimaryAction(
    palette: TrainPilotPalette, enabled: Boolean, colors: ButtonColors,
    preserveSemanticPaint: Boolean = false,
): Boolean = !preserveSemanticPaint && palette.isLiquidGlass && enabled &&
    colors.containerColor == palette.primary && colors.contentColor == palette.onPrimary

internal fun glassPrimaryActionColors(
    palette: TrainPilotPalette, enabled: Boolean, colors: ButtonColors,
    preserveSemanticPaint: Boolean = false,
): ButtonColors = if (useGlassPrimaryAction(palette, enabled, colors, preserveSemanticPaint))
    colors.copy(containerColor = Color.Transparent, contentColor = palette.textPrimary)
else colors

/**
 * Shared primary action material for audited call sites. Uses the same Button/press feedback and
 * native accessibility semantics. Custom/semantic and disabled paints keep their exact colors.
 * Content must inherit its foreground, not hard-code onPrimary (which can be dark).
 */
@Composable
fun TrainPilotGlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = LocalTrainPilotPalette.current.primary,
        contentColor = LocalTrainPilotPalette.current.onPrimary),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = TrainPilotButtonLayout.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    preserveSemanticPaint: Boolean = false,
    liveMaterial: Boolean = true,
    pinnedChrome: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    @Suppress("NAME_SHADOWING") val shape = com.example.ui.components.unifiedButtonShape(shape)
    val palette = LocalTrainPilotPalette.current
    val glass = useGlassPrimaryAction(palette, enabled, colors, preserveSemanticPaint)
    if (!glass) {
        TrainPilotButton(onClick, modifier, enabled, shape, colors, elevation, border,
            contentPadding, interactionSource, content)
        return
    }
    val paint = glassPrimaryActionColors(palette, enabled, colors, preserveSemanticPaint)
    TrainPilotPaintedButtonSurface(modifier, separateTouchSlot = true) { painted ->
        TrainPilotPressFeedback(paint, enabled, interactionSource) { feedbackColors, source ->
            val surface = if (pinnedChrome) painted.pinnedListGlassMaterial(palette, shape)
                else painted.liquidDropMaterial(palette, shape, GlassMaterialRole.Selection,
                    accent = palette.primary, live = liveMaterial, allowMeasurement = true, pressSource = source)
            Button(onClick, surface.glassTouchBubble(source, enabled, shape, domeLens = liveMaterial && !pinnedChrome), enabled, shape,
                feedbackColors, null, border, contentPadding, source, content)
        }
    }
}

/** Text actions use the same native shape and full-surface interaction feedback. */
@Composable
fun TrainPilotTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = TrainPilotButtonLayout.TextContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    TrainPilotPressFeedback(colors, enabled, interactionSource) { feedbackColors, source ->
        TextButton(onClick, modifier.glassPressMotion(source, enabled, shape, stretchOnDrag = true), enabled, shape, feedbackColors, elevation, border, contentPadding, source, content)
    }
}

/** Camera and gallery share a neutral drop, including in the frozen sheet window. */
@Composable
internal fun TrainPilotPhotoButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape, outlined: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalTrainPilotPalette.current
    if (p.isLiquidGlass && enabled) {
        TrainPilotOutlinedButton(onClick, modifier, shape = shape, content = content)
    } else if (outlined) {
        TrainPilotOutlinedButton(onClick, modifier, enabled, shape, colors = ButtonDefaults.outlinedButtonColors(
            containerColor = p.surfaceElevated, contentColor = p.textPrimary), content = content)
    } else {
        TrainPilotButton(onClick, modifier, enabled, shape, colors = ButtonDefaults.buttonColors(
            containerColor = p.surfaceElevated, contentColor = p.textPrimary), content = content)
    }
}
