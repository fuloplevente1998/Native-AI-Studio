package com.example.ui.components

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.theme.selectionColors
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.overlayRoleFill
import com.example.ui.theme.overlayRoleRim
import com.example.ui.theme.MarkedSelectionPaint
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.glassTile
import com.example.ui.theme.liquidDropMaterial
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.fieldOutline
import com.example.ui.theme.readablePrimaryLabel
import androidx.compose.runtime.remember
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotFrameStroke
import com.repforge.app.ui.theme.trainPilotPressIndication

/**
 * 2785: the app's own chip. Rounded, theme (palette) colours only: card background, thin card border;
 * selected = primary border, primary text and a light primary fill. Replaces Material FilterChip, whose
 * default white, square outline ignored the theme. [colors]/[border]/[shape] are accepted only so old
 * call sites compile; the look always comes from the palette.
 */
@Composable
fun TrainPilotFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") shape: Shape? = null,
    @Suppress("UNUSED_PARAMETER") colors: SelectableChipColors? = null,
    @Suppress("UNUSED_PARAMETER") border: BorderStroke? = null,
    @Suppress("UNUSED_PARAMETER") interactionSource: MutableInteractionSource? = null,
    /** FIXES 190: kept for call sites; a selected Liquid chip is always the marked paint, never a live lens. */
    @Suppress("UNUSED_PARAMETER") liveGlass: Boolean = true,
    @Suppress("UNUSED_PARAMETER") prominentSelection: Boolean = false,
    /** Gap between icon and label; the library filter row narrows it so long labels stay on one line. */
    contentSpacing: androidx.compose.ui.unit.Dp = 6.dp,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp,
    /** A ✓ before a selected text label (Liquid). Off by default: fixed-size and single-line chip rows keep their width. */
    selectionCheck: Boolean = false
) {
    val p = LocalTrainPilotPalette.current
    val shape = HeaderCapsuleShape
    val selection = remember(p) { p.selectionColors() }
    // Use bounded translucent control paint even during active measurement.
    val glassChip = enabled && p.isLiquidGlass
    val marked = glassChip && selected
    val paint = remember(p) { p.markedSelectionPaint() }
    val content = when {
        !enabled -> p.textSecondary.copy(alpha = 0.5f)
        marked -> paint.onFill
        selected -> selection.foreground
        else -> p.textPrimary
    }
    Surface(
        shape = shape,
        color = when {
            glassChip -> Color.Transparent
            selected -> selection.surface
            else -> p.surfaceCard
        },
        border = if (marked) null
            else trainPilotFrameStroke(BorderStroke(1.dp, if (selected) selection.border else p.cardBorder)),
        modifier = modifier.heightIn(min = if (p.isLiquidGlass) 48.dp else 40.dp)
            .semantics { this.selected = selected }
            .trainPilotClickable(shape, enabled = enabled, stretchOnDrag = true) { onClick() }
            .then(if (marked) Modifier.markedSelectionSurface(paint, shape)
                else if (glassChip) Modifier.liquidDropMaterial(p, shape, GlassMaterialRole.Button, live = false)
                else Modifier)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides content,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                color = content, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        ) {
            Row(Modifier.padding(horizontal = horizontalPadding, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(contentSpacing, Alignment.CenterHorizontally)) {
                leadingIcon?.invoke()
                if (marked && selectionCheck && leadingIcon == null && trailingIcon == null) SelectionCheckBadge(paint)
                label()
                trailingIcon?.invoke()
            }
        }
    }
}

internal const val CHIP_SELECTION_CHECK_TAG = "chip_selection_check"

/** The non-colour cue of a selected text chip: a filled disc with a check, in the label colours. */
@Composable
private fun SelectionCheckBadge(paint: MarkedSelectionPaint) {
    Box(Modifier.size(18.dp).background(paint.badgeDisc, CircleShape).testTag(CHIP_SELECTION_CHECK_TAG), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Check, contentDescription = null, tint = paint.badgeCheck, modifier = Modifier.size(13.dp))
    }
}

/** 2785: text field colours taken only from the palette (no white Material outline). */
@Composable
fun trainPilotFieldColors(p: TrainPilotPalette = LocalTrainPilotPalette.current): TextFieldColors {
    val selection = remember(p) { p.selectionColors() }
    val outline = remember(p) { p.fieldOutline() }
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.textPrimary, unfocusedTextColor = p.textPrimary,
        disabledTextColor = p.textSecondary, errorTextColor = p.textPrimary,
        focusedContainerColor = p.glassTile(p.surfaceCard, elevated = true), unfocusedContainerColor = p.glassTile(p.surfaceCard),
        disabledContainerColor = p.glassTile(p.surfaceCard), errorContainerColor = p.glassTile(p.surfaceCard),
        cursorColor = p.primary, errorCursorColor = p.danger,
        // Input boundaries are functional, not decorative: keep a visible quiet outline, focus and error.
        focusedBorderColor = if (p.isLiquidGlass) p.primary else selection.border,
        unfocusedBorderColor = if (p.isLiquidGlass) p.cardBorder.copy(alpha = .60f) else outline,
        disabledBorderColor = if (p.isLiquidGlass) Color.Transparent else p.cardBorder.copy(alpha = 0.5f), errorBorderColor = p.danger,
        focusedLabelColor = selection.foreground, unfocusedLabelColor = p.textSecondary,
        disabledLabelColor = p.textSecondary, errorLabelColor = p.danger,
        focusedPlaceholderColor = p.textSecondary, unfocusedPlaceholderColor = p.textSecondary,
        focusedLeadingIconColor = selection.foreground, unfocusedLeadingIconColor = p.textSecondary,
        focusedTrailingIconColor = selection.foreground, unfocusedTrailingIconColor = p.textSecondary,
        focusedSupportingTextColor = p.textSecondary, unfocusedSupportingTextColor = p.textSecondary,
        errorSupportingTextColor = p.danger,
        focusedPrefixColor = p.textSecondary, unfocusedPrefixColor = p.textSecondary,
        focusedSuffixColor = p.textSecondary, unfocusedSuffixColor = p.textSecondary
    )
}

/** 2785: the app's own text field (rounded, palette colours). Same parameters as OutlinedTextField. */
@Composable
fun TrainPilotTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    @Suppress("UNUSED_PARAMETER") shape: Shape? = null,
    @Suppress("UNUSED_PARAMETER") colors: TextFieldColors? = null
) {
    val p = LocalTrainPilotPalette.current
    // Single-line Liquid controls are capsules; multiline fields keep readable corner space.
    val fieldShape = if (p.isLiquidGlass) {
        if (singleLine) RoundedCornerShape(50) else SoftShape(20.dp)
    } else SoftShape(14.dp)
    OutlinedTextField(value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
        readOnly = readOnly, textStyle = textStyle, label = label, placeholder = placeholder, leadingIcon = leadingIcon,
        trailingIcon = trailingIcon, prefix = prefix, suffix = suffix, supportingText = supportingText, isError = isError,
        visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        singleLine = singleLine, maxLines = maxLines, minLines = minLines, interactionSource = interactionSource,
        shape = fieldShape, colors = trainPilotFieldColors(p))
}

@Composable
fun TrainPilotTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    @Suppress("UNUSED_PARAMETER") shape: Shape? = null,
    @Suppress("UNUSED_PARAMETER") colors: TextFieldColors? = null
) {
    val p = LocalTrainPilotPalette.current
    // Single-line Liquid controls are capsules; multiline fields keep readable corner space.
    val fieldShape = if (p.isLiquidGlass) {
        if (singleLine) RoundedCornerShape(50) else SoftShape(20.dp)
    } else SoftShape(14.dp)
    OutlinedTextField(value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
        readOnly = readOnly, textStyle = textStyle, label = label, placeholder = placeholder, leadingIcon = leadingIcon,
        trailingIcon = trailingIcon, prefix = prefix, suffix = suffix, supportingText = supportingText, isError = isError,
        visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        singleLine = singleLine, maxLines = maxLines, minLines = minLines, interactionSource = interactionSource,
        shape = fieldShape, colors = trainPilotFieldColors(p))
}

/** 2785: main action of a form (theme accent fill, e.g. gold "Mentés"). */
@Composable
fun TrainPilotPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = LocalTrainPilotPalette.current
    val glass = enabled && p.isLiquidGlass
    val shape = HeaderCapsuleShape
    Surface(shape = shape, color = if (glass) Color.Transparent else if (enabled) p.primary else p.primary.copy(alpha = 0.4f),
        border = if (glass) BorderStroke(1.dp, p.selectionColors().border) else null,
        modifier = modifier.heightIn(min = 48.dp)
            .then(if (glass) Modifier.liquidDropMaterial(p, shape, GlassMaterialRole.Selection,
                accent = p.primary, allowMeasurement = true) else Modifier)
            .trainPilotClickable(shape, enabled = enabled) { onClick() }) {
        androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                color = if (glass) p.textPrimary else p.readablePrimaryLabel(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** 2785: secondary action of a form (dark/elevated surface, e.g. "Mégse"). */
@Composable
fun TrainPilotSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = LocalTrainPilotPalette.current
    val glass = enabled && p.isLiquidGlass
    val shape = HeaderCapsuleShape
    Surface(shape = shape, color = if (glass) Color.Transparent else p.surfaceElevated, border = com.repforge.app.ui.theme.trainPilotFrameStroke(BorderStroke(1.dp, p.cardBorder)),
        modifier = modifier.heightIn(min = 48.dp)
            .then(if (glass) Modifier.liquidDropMaterial(p, shape, GlassMaterialRole.Button) else Modifier)
            .trainPilotClickable(shape, enabled = enabled) { onClick() }) {
        androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                color = if (enabled) p.textPrimary else p.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** Keep native switch semantics and layout; a small shaped thumb highlight is drawn inside
 * the Material thumb, not over the hit area or the track. No independent backdrop. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun TrainPilotSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: androidx.compose.material3.SwitchColors? = null
) {
    val p = LocalTrainPilotPalette.current
    val marked = remember(p) { p.markedSelectionPaint() }
    // FIXES 198: flat themes take both switch states from the palette, not from the Material scheme.
    val paletteColors = androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = p.onPrimary,
        checkedTrackColor = p.primary,
        checkedBorderColor = p.primary,
        uncheckedThumbColor = p.textSecondary,
        uncheckedTrackColor = p.surfaceElevated,
        uncheckedBorderColor = p.cardBorder
    )
    // FIXES 191: a switched-on Liquid switch is the same marked paint as a selected chip: deep glass track in the theme's
    // colour, glossy accent rim, white thumb.
    val glassColors = if (p.isLiquidGlass) androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = marked.onFill,
        checkedTrackColor = marked.glassTop,
        checkedBorderColor = marked.rim,
        // FIXES 198: Liquid lifts textSecondary to near-white; the off thumb is dimmed so on/off read apart.
        uncheckedThumbColor = p.textSecondary.copy(alpha = .62f),
        uncheckedTrackColor = p.glassTile(p.surfaceElevated),
        uncheckedBorderColor = p.cardBorder
    ) else colors ?: paletteColors
    val source = if (p.isLiquidGlass && onCheckedChange != null) remember { MutableInteractionSource() } else null
    val visual = if (source != null) modifier.trainPilotPressIndication(RoundedCornerShape(50), source, enabled)
        else modifier
    val nativeSwitch: @Composable () -> Unit = {
    androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange,
        modifier = visual, enabled = enabled, colors = glassColors, interactionSource = source,
        // FIXES 198: the shine only on the on thumb; with content Material keeps an off thumb full size (white disc).
        thumbContent = if (p.isLiquidGlass && enabled && checked) ({
            // A small inset shine; the native thumb retains the checked/unchecked color.
            androidx.compose.foundation.Canvas(Modifier.size(10.dp)) {
                drawCircle(Color.White.copy(alpha = .42f), radius = size.minDimension * .24f,
                    center = androidx.compose.ui.geometry.Offset(size.width * .35f, size.height * .30f))
                drawCircle(Color.Black.copy(alpha = .20f), radius = size.minDimension * .20f,
                    center = androidx.compose.ui.geometry.Offset(size.width * .69f, size.height * .72f))
            }
        }) else null)
    }
    if (source != null) CompositionLocalProvider(androidx.compose.material3.LocalRippleConfiguration provides null) { nativeSwitch() }
    else nativeSwitch()
}
