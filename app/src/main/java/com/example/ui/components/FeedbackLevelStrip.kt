package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.repforge.app.ui.theme.SoftShape

/** Signal-bar level (1..5) of a stored effort key; pain is not a level. Stored keys are unchanged. */
internal fun feedbackLevel(effort: String?): Int = when (effort) {
    "easy" -> 1; "light" -> 2; "right", "good" -> 3; "challenging" -> 4; "hard" -> 5; else -> 0
}

internal fun feedbackPlainLabel(effort: String?, language: String): String =
    feedbackChoiceLabel(effort, language).let { if (effort != null && effort in com.repforge.app.StudioWorkoutFeedback.efforts || effort == "good") it.substringAfter(' ') else it }

private fun levelColor(level: Int): Color = when (level) {
    1 -> Color(0xFF3DDC97); 2 -> Color(0xFF4AC9C0); 3 -> Color(0xFF4AA3FF)
    4 -> Color(0xFFF0A23A); else -> Color(0xFFEF6A6A)
}

/** Mini signal bars: [level] of 5 filled; reused by the choice buttons and the list badge. */
@Composable
internal fun FeedbackLevelBars(level: Int, modifier: Modifier = Modifier, on: Color = levelColor(level),
    off: Color = Color.Gray.copy(alpha = .35f), height: androidx.compose.ui.unit.Dp = 22.dp) {
    Canvas(modifier.size(height)) {
        val gap = size.width * .06f
        val bw = (size.width - gap * 4) / 5f
        for (i in 0 until 5) {
            val h = size.height * (0.28f + 0.72f * i / 4f)
            drawRoundRect(if (i < level) on else off, Offset(i * (bw + gap), size.height - h),
                Size(bw, h), CornerRadius(bw / 2f))
        }
    }
}

/**
 * One shared feedback row: five level buttons (signal bars) + a separate pain button.
 * The selected name is shown below, so the buttons carry no language-dependent text.
 */
@Composable
internal fun FeedbackLevelStrip(effort: String?, language: String, enabled: Boolean,
    onEffort: (String?) -> Unit, tag: String, modifier: Modifier = Modifier, toggleClear: Boolean = false) {
    val p = LocalTrainPilotPalette.current
    val selected = if (effort == "good") "right" else effort
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            com.repforge.app.StudioWorkoutFeedback.efforts.forEach { key ->
                val pain = key == "pain"
                val chosen = selected == key
                val paint = workoutFeedbackPaint(p, key, chosen)
                val shape = SoftShape(14.dp)
                if (pain) Spacer(Modifier.width(2.dp))
                Surface(shape = shape, color = paint.fill, border = BorderStroke(if (chosen) 2.dp else 1.dp, paint.border),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .trainPilotGlassRim(p, shape, if (chosen) GlassMaterialRole.Selection else GlassMaterialRole.Button)
                        .trainPilotSelectable(chosen, shape, enabled = enabled, role = Role.RadioButton, onClick = { onEffort(if (toggleClear && chosen) null else key) })
                        .semantics { contentDescription = feedbackPlainLabel(key, language) }
                        .testTag("${tag}_$key")) {
                    Box(Modifier.fillMaxSize().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        // FIXES 198: a line warning icon in the pain tile's own colour, not the yellow ⚠️ emoji.
                        if (pain) Icon(Icons.Outlined.WarningAmber, contentDescription = null,
                            tint = paint.border.copy(alpha = 1f), modifier = Modifier.size(24.dp))
                        else FeedbackLevelBars(feedbackLevel(key), on = if (chosen) p.textPrimary else levelColor(feedbackLevel(key)))
                    }
                }
            }
        }
        Text(if (selected == null) feedbackText(language, "Válassz szintet", "Pick a level", "Stufe wählen", "Alege nivelul")
            else feedbackPlainLabel(selected, language),
            modifier = Modifier.fillMaxWidth().testTag("${tag}_selected_label"),
            color = if (selected == null) p.textSecondary else p.primary,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * Collapsed one-line feedback header: [title] over mini bars (a warning icon for pain) + the plain level name, with a
 * chevron. Tapping it toggles the full [FeedbackLevelStrip]. An unanswered level reads "—", never a value.
 */
@Composable
internal fun FeedbackSummaryHeader(title: String, effort: String?, language: String, expanded: Boolean,
    onToggle: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    val p = LocalTrainPilotPalette.current
    val level = feedbackLevel(effort)
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp)
        .toggleable(expanded, role = Role.Button, onValueChange = { onToggle() }).testTag("${tag}_toggle"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (effort == "pain") Icon(Icons.Outlined.WarningAmber, contentDescription = null,
                    tint = workoutFeedbackPaint(p, "pain", false).border.copy(alpha = 1f), modifier = Modifier.size(18.dp))
                else if (level > 0) FeedbackLevelBars(level, height = 18.dp)
                Text(if (effort == null) "—" else feedbackPlainLabel(effort, language),
                    modifier = Modifier.testTag("${tag}_summary"), style = MaterialTheme.typography.bodyMedium,
                    color = if (effort == null) p.textSecondary else p.primary, fontWeight = FontWeight.SemiBold)
            }
        }
        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null,
            tint = p.primary, modifier = Modifier.size(22.dp))
    }
}
