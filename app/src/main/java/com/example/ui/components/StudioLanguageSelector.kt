package com.example.ui.components
import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.repforge.app.localization.AppLanguageOptions
import com.example.ui.theme.*
import com.repforge.app.ui.theme.trainPilotClickable

/**
 * Shared settings/first-run language choices.
 * FIXES 202 (approved mockup A): with [auto] non-null a "Telefon nyelve" switch row sits above the language choice.
 * FIXES 205 (approved mockup A, 20 languages): the four segments became one "App language" row (flag, own name, ›)
 * that opens a searchable list of the built-in and shipped extra languages. While auto mode is on the row is dimmed;
 * picking a language still works and turns auto mode off (manual choice). [onSelectCode] receives every code;
 * without it only the built-in languages reach [onSelectLanguage].
 */
@Composable
internal fun StudioLanguageSelector(language: AppLanguage, onSelectLanguage: (AppLanguage) -> Unit,
    tag: String = "settings_language", enabled: Boolean = true,
    auto: Boolean? = null, onSelectAuto: (Boolean) -> Unit = {},
    onSelectCode: ((String) -> Unit)? = null) {
    val palette = LocalTrainPilotPalette.current
    val current = I18nOverlay.code?.takeIf { language == AppLanguage.EN } ?: language.code.lowercase()
    val option = AppLanguageOptions.option(current)
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (auto != null) PhoneLanguageRow(language, option.nativeName, auto, onSelectAuto, tag, enabled)
    val shape = SoftShape(12.dp)
    Surface(shape = shape, color = palette.glassCardFill(palette.surfaceElevated),
        modifier = Modifier.fillMaxWidth().alpha(if (auto == true) .55f else 1f)
            .liquidDropMaterial(palette, shape, GlassMaterialRole.Button)
            .testTag("${tag}_row").trainPilotClickable(shape) { if (enabled) open = true }) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(appLanguageTitle(language), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary)
            Text("${option.flag} ${option.nativeName}", style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = palette.textPrimary, modifier = Modifier.testTag("${tag}_current"))
            Text("›", style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
        }
    }
    }
    if (open) LanguageListSheet(language, current, tag, onDismiss = { open = false }) { code ->
        open = false
        if (onSelectCode != null) onSelectCode(code)
        else AppLanguage.entries.firstOrNull { it.code.equals(code, true) }?.let(onSelectLanguage)
    }
}

private fun appLanguageTitle(language: AppLanguage) = when (language) {
    AppLanguage.HU -> "Az app nyelve"; AppLanguage.EN -> I18nOverlay.en("App language")
    AppLanguage.DE -> "App-Sprache"; AppLanguage.RO -> "Limba aplicației"
}

/** FIXES 205: searchable language list; each row shows the language in its own name. */
@Composable
private fun LanguageListSheet(language: AppLanguage, current: String, tag: String, onDismiss: () -> Unit,
    onPick: (String) -> Unit) {
    val palette = LocalTrainPilotPalette.current
    var query by remember { mutableStateOf("") }
    val searchLabel = when (language) {
        AppLanguage.HU -> "Nyelv keresése"; AppLanguage.EN -> I18nOverlay.en("Search language")
        AppLanguage.DE -> "Sprache suchen"; AppLanguage.RO -> "Caută limba"
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        val shape = SoftShape(20.dp)
        Surface(shape = shape, color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceCard,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
                .liquidWindowMaterial(palette, shape).testTag("${tag}_sheet")) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(appLanguageTitle(language), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = palette.textPrimary)
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("${tag}_search"),
                    singleLine = true, placeholder = { Text(searchLabel) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary, focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.textSecondary.copy(alpha = .5f), cursorColor = palette.primary,
                        focusedPlaceholderColor = palette.textSecondary, unfocusedPlaceholderColor = palette.textSecondary))
                val options = AppLanguageOptions.available.filter { AppLanguageOptions.matches(it, query) }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(options.size) { index ->
                        val item = options[index]
                        val selected = item.code == current
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .semantics { this.selected = selected }
                            .testTag("${tag}_${item.code.uppercase()}")
                            .trainPilotClickable(SoftShape(10.dp)) { onPick(item.code) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(item.flag, style = MaterialTheme.typography.titleMedium)
                            Text(item.nativeName, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = palette.textPrimary)
                            if (selected) Text("✓", color = palette.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneLanguageRow(language: AppLanguage, shownName: String, auto: Boolean, onSelectAuto: (Boolean) -> Unit, tag: String, enabled: Boolean) {
    val palette = LocalTrainPilotPalette.current
    val title = when (language) {
        AppLanguage.HU -> "Telefon nyelve"; AppLanguage.EN -> I18nOverlay.en("Phone language")
        AppLanguage.DE -> "Telefonsprache"; AppLanguage.RO -> "Limba telefonului"
    }
    val status = if (auto) when (language) {
        AppLanguage.HU -> "Automatikus · most: $shownName"; AppLanguage.EN -> I18nOverlay.en("Automatic · now: $shownName")
        AppLanguage.DE -> "Automatisch · jetzt: $shownName"; AppLanguage.RO -> "Automat · acum: $shownName"
    } else when (language) {
        AppLanguage.HU -> "Kikapcsolva · a választott nyelv marad"; AppLanguage.EN -> I18nOverlay.en("Off · your chosen language stays")
        AppLanguage.DE -> "Aus · die gewählte Sprache bleibt"; AppLanguage.RO -> "Oprit · limba aleasă rămâne"
    }
    val fallback = when (language) {
        AppLanguage.HU -> "Más nyelvű telefonon angol"; AppLanguage.EN -> I18nOverlay.en("Other phone languages use English")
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
