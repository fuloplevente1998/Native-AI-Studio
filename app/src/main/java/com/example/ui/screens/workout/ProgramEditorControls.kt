package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.components.trainPilotSelectable
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassStateTile
import com.example.ui.theme.glassTile
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.TrainPilotSaveButton
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable

/**
 * FIXES 192: the controls of an expanded program exercise (Home card and Programs list share them). A Liquid
 * theme draws real, visible edges and the approved marked selection (theme colour as glass, glossy rim, white
 * label); every other palette keeps its previous paint unchanged.
 */

/** Save fill of the Liquid editor: white label is >= 4.5:1 on both gradient ends (checked by Fixes192RegressionTest). */
internal val EditorSaveFillTop = Color(0xFF1D8658)
internal val EditorSaveFillBottom = Color(0xFF187A4E)
internal val EditorSaveRim = Color(0xFF5FE0A0)

/** Neutral edge of an unselected editor tile on glass: visible, but not a competing accent. */
internal fun editorTileEdge(textPrimary: Color): Color = textPrimary.copy(alpha = .32f)

/** Number disc of an exercise card: the marked selection while the card is open, a quiet disc otherwise. */
@Composable
internal fun EditorNumberBadge(number: Int, selected: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    val marked = remember(palette) { palette.markedSelectionPaint() }
    val liquid = palette.isLiquidGlass
    val fill = when {
        selected && liquid -> Modifier.markedSelectionSurface(marked, CircleShape, 2.dp)
        selected -> Modifier.background(palette.primary, CircleShape)
        else -> Modifier.background(palette.textPrimary.copy(alpha = .12f), CircleShape)
            .border(1.dp, palette.textPrimary.copy(alpha = .38f), CircleShape)
    }
    Box(modifier.size(28.dp).then(fill).testTag("editor_exercise_badge_$number"), contentAlignment = Alignment.Center) {
        Text(
            text = "$number",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = when {
                selected && liquid -> marked.onFill
                selected -> palette.onPrimary
                else -> palette.textPrimary
            },
            maxLines = 1
        )
    }
}

/** "3 × 12", "20 kg", "90 s" as small chips under the exercise name (wraps instead of cutting a long load label). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditorSummaryChips(texts: List<String>, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        texts.forEach { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                color = palette.textPrimary.copy(alpha = .92f),
                maxLines = 1,
                modifier = Modifier
                    .background(palette.textPrimary.copy(alpha = .10f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/** One of the four value fields (Sorozat / Ismétlés / Súly / Pihenő); the chosen one is the marked selection. */
@Composable
internal fun EditorFieldTile(
    label: String,
    value: String,
    chosen: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val marked = remember(palette) { palette.markedSelectionPaint() }
    val shape = SoftShape(12.dp)
    val liquid = palette.isLiquidGlass
    val chosenLiquid = chosen && liquid
    val look = if (!liquid) Modifier else if (chosen) Modifier.markedSelectionSurface(marked, shape, 2.dp)
        else Modifier.clip(shape).background(palette.textPrimary.copy(alpha = .07f), shape)
            .border(1.dp, editorTileEdge(palette.textPrimary), shape)
    val content: @Composable () -> Unit = {
        Column(
            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                label, style = MaterialTheme.typography.labelSmall,
                color = if (chosenLiquid) marked.onFill else palette.textSecondary,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                value,
                style = (if (liquid) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall)
                    .copy(fontWeight = FontWeight.Bold),
                color = if (chosenLiquid) marked.onFill else palette.textPrimary, maxLines = 1
            )
        }
    }
    if (liquid) Box(
        modifier.heightIn(min = 52.dp).then(look)
            .trainPilotSelectable(chosen, shape, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
    else Surface(
        shape = shape,
        color = if (chosen) palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .18f), strong = true)
            else palette.glassTile(palette.surfaceElevated, elevated = true),
        modifier = modifier.heightIn(min = 48.dp)
            .trainPilotBorder(if (chosen) 1.5.dp else 1.dp, if (chosen) palette.primary else palette.cardBorder, shape)
            .trainPilotSelectable(chosen, shape, role = Role.RadioButton, onClick = onClick)
    ) { content() }
}

/**
 * The shared stepper (program editor and the calendar move dialog). The oval −/+ buttons are unchanged. With
 * [prominent] (the program editor, Liquid) the panel is a darker inset with a visible edge and the value is larger;
 * the dialog keeps its previous look.
 */
@Composable
internal fun EditorStepperBox(
    modifier: Modifier = Modifier,
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    prominent: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val liquid = palette.isLiquidGlass && prominent
    val shape = SoftShape(if (liquid) 12.dp else 10.dp)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Surface(
            shape = shape,
            color = if (liquid) Color.Black.copy(alpha = .20f) else palette.glassTile(palette.surfaceElevated, elevated = true),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (liquid) Modifier.border(1.dp, palette.textPrimary.copy(alpha = .22f), shape)
                    else Modifier.trainPilotBorder(1.dp, palette.cardBorder, shape))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.example.ui.components.CapsuleStepperButton(onMinus, Icons.Default.Remove, strings.decreaseValueDesc,
                    "editor_stepper_minus", filled = false, glow = prominent)
                Text(
                    text = valueText,
                    style = (if (liquid) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall)
                        .copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                com.example.ui.components.CapsuleStepperButton(onPlus, Icons.Default.Add, strings.increaseValueDesc,
                    "editor_stepper_plus", filled = true, glow = prominent)
            }
        }
    }
}

/** Neutral glass "Mégse": no scene tint shining through, a visible edge and the primary text colour. */
@Composable
internal fun EditorCancelButton(onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    if (!palette.isLiquidGlass) {
        TrainPilotOutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = SoftShape(18.dp)) {
            Text(label, color = palette.textPrimary)
        }
        return
    }
    val shape = SoftShape(18.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(shape)
            .background(palette.textPrimary.copy(alpha = .10f), shape)
            .border(1.5.dp, palette.textPrimary.copy(alpha = .45f), shape)
            .trainPilotClickable(shape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp))
    }
}

/** Green save with a check: solid fill and white label instead of a dark-green tile with green text. */
@Composable
internal fun EditorSaveButton(onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    if (!palette.isLiquidGlass) {
        TrainPilotSaveButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = SoftShape(18.dp)) {
            Text(label, fontWeight = FontWeight.Bold)
        }
        return
    }
    val shape = SoftShape(18.dp)
    Row(
        modifier.heightIn(min = 48.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(EditorSaveFillTop, EditorSaveFillBottom)), shape)
            .border(1.5.dp, EditorSaveRim, shape)
            .trainPilotClickable(shape, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White, maxLines = 1)
    }
}
