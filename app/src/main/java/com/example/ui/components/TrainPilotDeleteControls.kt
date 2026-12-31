package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.repforge.app.ui.theme.trainPilotPressIndication
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassHeaderControl
import com.example.ui.theme.GlassMaterialRole

@Composable
internal fun TrainPilotDeleteButton(onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier, label: String? = null) {
    val lang = com.example.localization.LocalTrainPilotStrings.current.language
    val resolvedLabel = label ?: when (lang) {
        com.example.model.AppLanguage.HU -> "Edzés törlése"
        com.example.model.AppLanguage.EN -> I18nOverlay.en("Delete workout")
        com.example.model.AppLanguage.DE -> "Training löschen"
        com.example.model.AppLanguage.RO -> "Șterge antrenamentul"
    }
    com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick, modifier.heightIn(min = 48.dp), enabled = enabled,
        shape = SoftShape(11.dp)) {
        Icon(Icons.Default.Delete, null, Modifier.size(18.dp))
        Text(" $resolvedLabel")
    }
}

/** Small removal affordance for a draft row, with the full touch target. */
@Composable
internal fun TrainPilotDeleteIcon(onClick: () -> Unit, enabled: Boolean, tag: String, description: String) {
    val palette = LocalTrainPilotPalette.current
    val foreground = com.repforge.app.ui.theme.TrainPilotActionAppearance.negativeForeground
    val interaction = remember { MutableInteractionSource() }
    val shape = SoftShape(12.dp)
    Box(
        Modifier.size(48.dp).testTag(tag)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(30.dp).testTag("${tag}_visual").trainPilotPressIndication(shape, interaction, enabled)
                .then(if (enabled) Modifier.glassHeaderControl(palette, shape, GlassMaterialRole.Button) else Modifier)
                .border(1.dp, palette.cardBorder.copy(alpha = if (enabled) .35f else .16f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Delete, description, tint = foreground.copy(alpha = if (enabled) 1f else .38f),
                modifier = Modifier.size(16.dp))
        }
    }
}
