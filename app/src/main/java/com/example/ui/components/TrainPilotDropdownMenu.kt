package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidWindowMaterial
import com.repforge.app.ui.theme.trainPilotPressIndication

/** Popup windows share the static Liquid surface. */
@Composable
internal fun TrainPilotDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    shape: Shape? = null,
    containerColor: Color? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalTrainPilotPalette.current
    if (p.isLiquidGlass) {
        val popupShape = shape ?: SoftShape(12.dp)
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest,
            modifier = modifier.liquidWindowMaterial(p, popupShape), scrollState = scrollState,
            shape = popupShape,
            containerColor = Color.Transparent, tonalElevation = 0.dp,
            border = border ?: BorderStroke(1.dp, p.cardBorder.copy(alpha = .60f))) {
            CompositionLocalProvider(LocalContentColor provides p.textPrimary) { content() }
        }
    } else if (shape != null && containerColor != null) {
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest,
            modifier = modifier, scrollState = scrollState, shape = shape,
            containerColor = containerColor, border = border, content = content)
    } else {
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest,
            modifier = modifier, scrollState = scrollState, shape = shape ?: SoftShape(14.dp), border = border, content = content)
    }
}

/** The workout value/action menus are real shaped popup surfaces, not a square background
 * modifier on the scrolling content. The gradient border is a cheap edge light, not live blur. */
@Composable
internal fun WorkoutEditorDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalTrainPilotPalette.current
    val popupShape = SoftShape(14.dp)
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest,
        modifier = modifier.liquidWindowMaterial(p, popupShape), scrollState = scrollState,
        shape = popupShape,
        containerColor = if (p.isLiquidGlass) Color.Transparent else workoutEditorFill(p, p.surfaceElevated),
        tonalElevation = 0.dp,
        border = workoutEditorFrame(p)) {
        CompositionLocalProvider(LocalContentColor provides p.textPrimary) { content() }
    }
}

private val menuSelectionShape = SoftShape(10.dp)

internal fun Modifier.trainPilotMenuSelection(isSelected: Boolean, selectedFill: Color): Modifier =
    // 1.7.5: the selection follows the popup's soft outer corner (concentric): inset 6 dp, capsule-like radius.
    padding(horizontal = 6.dp, vertical = 2.dp)
        .clip(menuSelectionShape)
        .background(if (isSelected) selectedFill else Color.Transparent)
        .semantics { selected = isSelected }

/** Keep Material menu semantics and sizing; only Liquid replaces the built-in ripple. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun TrainPilotMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    if (!LocalTrainPilotPalette.current.isLiquidGlass) {
        androidx.compose.material3.DropdownMenuItem(text, onClick, modifier, leadingIcon, trailingIcon, enabled)
        return
    }
    val source = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    CompositionLocalProvider(androidx.compose.material3.LocalRippleConfiguration provides null) {
        androidx.compose.material3.DropdownMenuItem(text, onClick,
            modifier.trainPilotPressIndication(menuSelectionShape, source, enabled),
            leadingIcon, trailingIcon, enabled, interactionSource = source)
    }
}
