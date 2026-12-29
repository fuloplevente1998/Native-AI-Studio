package com.example.ui.components

import com.repforge.shared.WeightUnit
import com.repforge.app.localization.I18nOverlay
import com.repforge.app.ui.theme.TrainPilotIconButtonShape
import com.example.ui.components.WorkoutEditorDropdownMenu as DropdownMenu

import com.example.ui.theme.glassCardFill
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassTile
import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.GlassMaterialRole
import androidx.compose.ui.graphics.Color
import com.repforge.app.ui.theme.trainPilotClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExerciseSetItem
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.fieldOutline
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.TrainPilotNegativeButton
import com.repforge.app.ui.theme.TrainPilotFrames
import com.repforge.app.ui.theme.TrainPilotInsets
import java.text.NumberFormat
import java.util.Locale

/** One-line set rows (number, three values, check, menu) fit only on a wide card at normal font scale. */
internal fun setRowsSingleLine(cardWidth: androidx.compose.ui.unit.Dp, fontScale: Float): Boolean =
    cardWidth - 12.dp >= 324.dp && fontScale <= 1.3f

/** Column heads shown once above the first set when the rows are one-line ([setRowsSingleLine]). */
@Composable
internal fun StudioStrengthSetHeader(weightLabel: String, repsLabel: String, modifier: Modifier = Modifier) {
    val p = LocalTrainPilotPalette.current
    Row(modifier.fillMaxWidth().padding(start = 6.dp + 20.dp + 4.dp, end = 6.dp).testTag("active_set_header"),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(weightLabel, repsLabel, "RIR").forEach {
            Text(it, color = p.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        }
        Spacer(Modifier.width(100.dp))
    }
}

/** Presentation only: values and completion still use the existing canonical callbacks. */
@Composable
internal fun StudioStrengthSetCard(
    item: ExerciseSetItem,
    identity: String,
    language: AppLanguage,
    weightLabel: String,
    repsLabel: String,
    enabled: Boolean,
    active: Boolean,
    onValues: (Float, Int, Int?) -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    /** 2775: "legutóbb: 5,5 × 12" from a saved workout; null = no history, nothing is shown. */
    lastLabel: String? = null,
    /** The column heads live in [StudioStrengthSetHeader]; one-line rows then drop their per-field labels. */
    columnarLabels: Boolean = false
) {
    val p = LocalTrainPilotPalette.current
    fun tr(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    val number = remember(language) { NumberFormat.getNumberInstance(Locale.forLanguageTag(language.name.lowercase())).apply {
        maximumFractionDigits = 6; isGroupingUsed = false
    } }
    val selectedRir = item.rir.takeIf { item.actualRirProvided }
    val unit = LocalMeasurementUnits.current.weight
    val shownWeight = if (unit == WeightUnit.KG) item.weightKg.toString() else unit.fromKilograms(item.weightKg.toDouble()).toString()
    val weights = remember(shownWeight, unit) {
        // Suggestions do not round or replace unusual imported/previous weights.
        val presets = if (unit == WeightUnit.KG) {
            (0..80).map { (it / 2f).toString() } + listOf(50f, 60f, 70f, 80f, 100f, 120f, 150f, 200f).map(Float::toString)
        } else {
            (0..80).map(Int::toString) + listOf(85, 90, 95, 100, 120, 150, 200, 300, 400).map(Int::toString)
        }
        (presets + shownWeight).distinctBy(String::toDouble).sortedBy(String::toDouble)
    }
    val shape = SoftShape(14.dp)
    Surface(
        // 2775: a completed set reads green at a glance.
        // 2810/3: Liquid Glass rows are glass over the workout backdrop (the green state is the frame).
        color = p.glassCardFill(if (item.completed) androidx.compose.ui.graphics.lerp(p.surfaceElevated, p.success, 0.14f) else p.surfaceElevated),
        shape = shape,
        // 2809/2: the active-set frame is a state marker and stays; neutral frames follow the glass gate.
        // 2810/4: in Liquid Glass it is the plain accent (semantic), not the neutral page gradient.
        border = when {
            item.completed -> BorderStroke(1.dp, p.success.copy(alpha = 0.75f))
            active -> if (p.isLiquidGlass) BorderStroke(1.dp, p.primary.copy(alpha = 0.75f)) else TrainPilotFrames.page(p.cardBorder, p.primary)
            else -> com.repforge.app.ui.theme.trainPilotFrameStroke(BorderStroke(0.75.dp, p.cardBorder.copy(alpha = 0.55f)))
        },
        modifier = Modifier.fillMaxWidth().trainPilotGlassMaterial(p, shape).testTag("active_strength_set_${item.setNumber}")
    ) {
        Column {
        BoxWithConstraints(Modifier.padding(if (columnarLabels) 10.dp else 8.dp)) {
            val stacked = maxWidth < 270.dp || LocalDensity.current.fontScale > 1.5f
            val singleRow = setRowsSingleLine(maxWidth + 12.dp, LocalDensity.current.fontScale)
            val hideLabels = columnarLabels && singleRow
                val fields: @Composable (Modifier) -> Unit = { field ->
                    WorkoutSetValuePicker(identity + "/weight/" + unit.name, weightLabel, shownWeight, weights,
                        enabled, language, "active_set_weight_${item.setNumber}", field, showLabel = !hideLabels, stacked = stacked,
                        display = { it.toDoubleOrNull()?.let { n -> number.format(n) } ?: it },
                        customValid = { it.toDoubleOrNull()?.let { n -> unit.toKilograms(n).toFloat().let { kg -> kg.isFinite() && kg >= 0f } } == true },
                        onSelect = { entered ->
                            val kg = if (entered == shownWeight) item.weightKg else unit.toKilograms(entered.toDouble()).toFloat()
                            onValues(kg, item.reps, selectedRir)
                        })
                    WorkoutSetValuePicker(identity + "/reps", repsLabel, item.reps.toString(),
                        ((1..100).map(Int::toString) + item.reps.toString()).distinct(), enabled, language,
                        "active_set_reps_${item.setNumber}", field, showLabel = !hideLabels, stacked = stacked,
                        onSelect = { onValues(item.weightKg, it.toInt(), selectedRir) })
                    WorkoutSetValuePicker(identity + "/rir", "RIR", selectedRir?.toString() ?: "—",
                        listOf("—") + (0..10).map(Int::toString), enabled, language,
                        "active_set_rir_${item.setNumber}", field, showLabel = !hideLabels, stacked = stacked,
                        onSelect = { onValues(item.weightKg, item.reps, it.toIntOrNull()) })
                }

            val actions: @Composable () -> Unit = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val toggleShape = SoftShape(12.dp)
                Surface(
                    shape = toggleShape,
                    color = if (p.isLiquidGlass) Color.Transparent else if (item.completed) p.success else p.glassTile(p.surface),
                    border = com.repforge.app.ui.theme.trainPilotFrameStroke(BorderStroke(1.dp, if (item.completed) p.success else p.cardBorder)),
                    modifier = Modifier.size(48.dp).liquidDropMaterial(p, toggleShape,
                        if (item.completed) GlassMaterialRole.Selection else GlassMaterialRole.Button,
                        accent = if (item.completed) p.success else null, live = false).clip(toggleShape.contentSafeShape())
                        .toggleable(value = item.completed, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
                        .semantics { contentDescription = tr("Sorozat teljesítve", "Set completed", "Satz abgeschlossen", "Serie finalizată") }
                        .testTag("toggle_set_${item.setNumber}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Check, contentDescription = null,
                            tint = (if (item.completed && p.isLiquidGlass) p.success else if (item.completed) com.repforge.app.ui.theme.NativeThemeTokens.onFill(p.success) else p.textSecondary)
                                .copy(alpha = if (enabled) 1f else 0.5f),
                            modifier = Modifier.size(22.dp))
                    }
                }
                // 2775: deletion moved into a ⋮ menu instead of a red "−" button on every row.
                var menuOpen by remember { mutableStateOf(false) }
                LaunchedEffect(enabled) { if (!enabled) menuOpen = false }
                Box {
                    Box(Modifier.size(48.dp).clip(TrainPilotIconButtonShape)
                        .trainPilotClickable(TrainPilotIconButtonShape, enabled = enabled) { menuOpen = true }
                        .semantics { contentDescription = tr("Sorozat műveletek", "Set actions", "Satzaktionen", "Acțiuni serie") }
                        .testTag("set_menu_${item.setNumber}"), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MoreVert, null, tint = p.textSecondary.copy(alpha = if (enabled) 1f else 0.5f),
                            modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(expanded = menuOpen && enabled, onDismissRequest = { menuOpen = false },
                        modifier = Modifier.testTag("set_menu_${item.setNumber}_menu")) {
                        TrainPilotMenuItem(
                            text = { Text(tr("Sorozat törlése", "Delete set", "Satz löschen", "Șterge seria"), color = p.danger) },
                            enabled = enabled,
                            onClick = { menuOpen = false; onDelete() },
                            modifier = Modifier.testTag("delete_set_${item.setNumber}"))
                    }
                }
                }
            }
            if (singleRow) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("${item.setNumber}.", color = p.textPrimary, style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp)
                            .semantics { contentDescription = "${item.setNumber}. " + tr("sorozat", "set", "Satz", "serie") })
                    fields(Modifier.weight(1f))
                    actions()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${item.setNumber}. " + tr("sorozat", "set", "Satz", "serie"),
                            modifier = Modifier.weight(1f), color = p.textPrimary, fontWeight = FontWeight.Bold)
                        actions()
                    }
                    if (!stacked)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { fields(Modifier.weight(1f)) }
                    else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { fields(Modifier.fillMaxWidth()) }
                }
            }
        }
        lastLabel?.let {
            Text(it, color = p.textSecondary, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 30.dp, end = 8.dp, bottom = 6.dp).testTag("active_set_last_${item.setNumber}"))
        }
        }
    }
}

@Composable
private fun WorkoutSetValuePicker(
    identity: String, label: String, value: String, choices: List<String>, enabled: Boolean,
    language: AppLanguage, tag: String, modifier: Modifier = Modifier, showLabel: Boolean = true, stacked: Boolean,
    display: (String) -> String = { it }, customValid: ((String) -> Boolean)? = null,
    onSelect: (String) -> Unit
) {
    val p = LocalTrainPilotPalette.current
    val selection = remember(p) { p.selectionColors() }
    val outline = remember(p) { p.fieldOutline() }
    var expanded by remember(identity, enabled) { mutableStateOf(false) }
    var custom by remember(identity, enabled) { mutableStateOf(false) }
    var draft by remember(identity, value) { mutableStateOf(value) }
    fun tr(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    val canonical = draft.trim().replace(',', '.')
    val valid = customValid?.invoke(canonical) == true
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Surface(color = if (p.isLiquidGlass) Color.Transparent else p.glassTile(p.surface), shape = SoftShape(10.dp),
                border = com.repforge.app.ui.theme.trainPilotFrameStroke(BorderStroke(0.5.dp, outline)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .liquidDropMaterial(p, SoftShape(10.dp), GlassMaterialRole.Input, live = false)
                    .trainPilotClickable(SoftShape(10.dp), enabled = enabled) { custom = false; expanded = true }
                    .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = label })
                    .testTag(tag)) {
                val inset = if (stacked) Modifier.padding(TrainPilotInsets.dense)
                    else Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                Row(inset, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        if (showLabel) Text(label, color = p.textSecondary, style = MaterialTheme.typography.labelSmall,
                            maxLines = 1)
                        Text(display(value), color = p.textPrimary.copy(alpha = if (enabled) 1f else 0.5f),
                            fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Icon(Icons.Default.ExpandMore, null, tint = p.textSecondary, modifier = Modifier.size(14.dp))
                }
            }
            val density = LocalDensity.current
            val scroll = rememberScrollState()
            LaunchedEffect(expanded, value) {
                if (expanded && customValid == null) scroll.scrollTo(with(density) { (choices.indexOf(value).coerceAtLeast(0) * 48).dp.roundToPx() })
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false },
                scrollState = scroll, modifier = Modifier.heightIn(max = 300.dp).testTag("${tag}_menu")) {
                if (customValid != null) TrainPilotMenuItem(
                    text = { Text(tr("Egyedi érték…", "Custom value…", "Eigener Wert…", "Valoare personalizată…"), color = selection.foreground) },
                    modifier = Modifier.testTag("${tag}_custom"),
                    onClick = { expanded = false; draft = value; custom = true })
                choices.forEach { option ->
                    TrainPilotMenuItem(text = { Text(display(option), color = if (option == value) selection.foreground else p.textPrimary,
                        fontWeight = if (option == value) FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("${tag}_option_$option"),
                        onClick = { expanded = false; onSelect(option) })
                }

            }
        }
        if (custom && enabled) {
            com.example.ui.components.TrainPilotTextField(value = draft, onValueChange = { draft = it }, singleLine = true,
                isError = !valid, modifier = Modifier.fillMaxWidth().testTag("${tag}_custom_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) { onSelect(canonical); custom = false } }))
            TextButton(onClick = { if (valid) { onSelect(canonical); custom = false } }, enabled = valid,
                modifier = Modifier.testTag("${tag}_custom_apply")) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                Text(tr("Beállít", "Apply", "Übernehmen", "Aplică"))
            }
        }
    }
}
