package com.example.ui.components
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.theme.*
import com.repforge.app.ui.theme.trainPilotClickable

/**
 * Shared settings/first-run language choices; ordinary themes retain individual buttons.
 * FIXES 202 (approved mockup A): with [auto] non-null a "Telefon nyelve" switch row sits above the four
 * languages. While it is on, the language detected from the phone is marked and the row is dimmed; tapping
 * a language still works and turns auto mode off (manual choice). Only the four built-in languages exist,
 * other phone languages use English.
 */
@Composable
internal fun StudioLanguageSelector(language: AppLanguage, onSelectLanguage: (AppLanguage) -> Unit,
    tag: String = "settings_language", enabled: Boolean = true,
    auto: Boolean? = null, onSelectAuto: (Boolean) -> Unit = {}) {
    val palette = LocalTrainPilotPalette.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (auto != null) PhoneLanguageRow(language, auto, onSelectAuto, tag, enabled)
    val dim = if (auto == true) .55f else 1f
    if (palette.isLiquidGlass) {
        val languages = AppLanguage.entries
        com.example.ui.components.LiquidSegmentedTabs(languages.map { "${it.flag} ${it.code}" },
            languages.indexOf(language), { onSelectLanguage(languages[it]) }, "${tag}_track", enabled = enabled, itemTag = { "${tag}_${languages[it].code}" }) { _, label, _ ->
            // Only the labels are dimmed: the glass track and pill keep their own rendering.
            com.example.ui.components.TrainPilotFitText(label, Modifier.alpha(dim), style = MaterialTheme.typography.labelMedium)
        }
    } else Row(
        modifier = Modifier.fillMaxWidth().alpha(dim),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = language == lang
            Surface(
                shape = SoftShape(10.dp),
                color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else if (selected) palette.primary else palette.surfaceElevated,
                border = if (palette.isLiquidGlass && selected) BorderStroke(1.dp, palette.primary) else null,
                modifier = Modifier
                    .weight(1f)
                    .liquidDropMaterial(palette, SoftShape(10.dp), if (selected) GlassMaterialRole.Selection else GlassMaterialRole.Button,
                        accent = if (selected) palette.primary else null, live = selected)
                    .semantics { this.selected = selected }
                    .testTag("${tag}_${lang.code}")
                    .trainPilotClickable(SoftShape(10.dp)) { if (enabled) onSelectLanguage(lang) }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "${lang.flag} ${lang.code}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected && !palette.isLiquidGlass) palette.onPrimary else palette.textPrimary
                    )
                }
            }
        }
    }
}
}

@Composable
private fun PhoneLanguageRow(language: AppLanguage, auto: Boolean, onSelectAuto: (Boolean) -> Unit, tag: String, enabled: Boolean) {
    val palette = LocalTrainPilotPalette.current
    val title = when (language) {
        AppLanguage.HU -> "Telefon nyelve"; AppLanguage.EN -> "Phone language"
        AppLanguage.DE -> "Telefonsprache"; AppLanguage.RO -> "Limba telefonului"
    }
    val status = if (auto) when (language) {
        AppLanguage.HU -> "Automatikus · most: ${language.label}"; AppLanguage.EN -> "Automatic · now: ${language.label}"
        AppLanguage.DE -> "Automatisch · jetzt: ${language.label}"; AppLanguage.RO -> "Automat · acum: ${language.label}"
    } else when (language) {
        AppLanguage.HU -> "Kikapcsolva · a választott nyelv marad"; AppLanguage.EN -> "Off · your chosen language stays"
        AppLanguage.DE -> "Aus · die gewählte Sprache bleibt"; AppLanguage.RO -> "Oprit · limba aleasă rămâne"
    }
    val fallback = when (language) {
        AppLanguage.HU -> "Más nyelvű telefonon angol"; AppLanguage.EN -> "Other phone languages use English"
        AppLanguage.DE -> "Andere Telefonsprachen: Englisch"; AppLanguage.RO -> "Alte limbi ale telefonului: engleză"
    }
    Row(Modifier.fillMaxWidth().testTag("${tag}_auto"), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Text(status, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                modifier = Modifier.testTag("${tag}_auto_status"))
            if (auto) Text(fallback, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        TrainPilotSwitch(auto, { if (enabled) onSelectAuto(it) }, Modifier.testTag("${tag}_auto_switch"), enabled = enabled)
    }
}
