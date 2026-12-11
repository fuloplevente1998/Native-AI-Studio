package com.repforge.app.ui.journal

import com.example.ui.components.TrainPilotMenuItem

import com.example.ui.components.trainPilotMenuSelection
import com.example.ui.theme.*
import androidx.compose.ui.graphics.Color

import com.example.ui.components.TrainPilotDropdownMenu as DropdownMenu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.repforge.app.ui.theme.LocalTrainPilotColors
import com.repforge.app.ui.theme.TrainPilotFrames

@Composable
internal fun JournalEffortDropdown(selected: String?, choices: List<Pair<String, String>>, prompt: String,
    enabled: Boolean, onSelect: (String) -> Unit, tag: String = "journal_editor_feedback_selector",
    optionTagPrefix: String = "journal_editor_feedback") {
    val colors = LocalTrainPilotColors.current
    val palette = LocalTrainPilotPalette.current
    val selectedFill = colors.accent.copy(alpha = 0.16f).compositeOver(colors.card)
    var expanded by remember { mutableStateOf(false) }
    val answer = choices.firstOrNull {
        it.first == selected ||
            (selected == "right" && it.first == "good") ||
            (selected == "good" && it.first == "right")
    }
    Box(Modifier.fillMaxWidth()) {
        Surface(onClick = { expanded = true }, enabled = enabled,
            shape = if (palette.isLiquidGlass) RoundedCornerShape(50) else SoftShape(12.dp),
            color = if (palette.isLiquidGlass) Color.Transparent else if (answer != null) selectedFill else colors.card2,
            border = com.repforge.app.ui.theme.trainPilotFrameStroke(TrainPilotFrames.control(if (answer != null) colors.accent else colors.line, selected = answer != null)),
            modifier = Modifier.fillMaxWidth().then(if (palette.isLiquidGlass)
                Modifier.liquidDropMaterial(palette, RoundedCornerShape(50), GlassMaterialRole.Input) else Modifier).testTag(tag)) {
            Row(Modifier.heightIn(min = 48.dp).then(if (palette.isLiquidGlass) Modifier else Modifier.background(Brush.horizontalGradient(listOf(
                if (answer != null) selectedFill else colors.card2, colors.card))))
                .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (answer != null) Icon(Icons.Default.Check, null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                Text(answer?.second ?: prompt, Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (answer != null) colors.accentText else colors.text)
                Icon(Icons.Default.ExpandMore, prompt, tint = colors.accentText)
            }
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false },
            modifier = if (LocalTrainPilotPalette.current.isLiquidGlass) Modifier else Modifier.background(colors.card)) {
            choices.forEach { (key, label) ->
                val chosen = answer?.first == key
                TrainPilotMenuItem(text = { Text(label, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                    color = if (chosen) colors.accentText else colors.text) },
                    trailingIcon = { if (chosen) Icon(Icons.Default.Check, null, tint = colors.accentText) },
                    onClick = { onSelect(key); expanded = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                        .trainPilotMenuSelection(chosen, selectedFill)
                        .testTag("${optionTagPrefix}_$key"))
            }
        }
    }
}
