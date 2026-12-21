package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.glassTile
import com.example.ui.theme.expandableGlassMaterial
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.GlassMaterialRole

import com.example.ui.components.trainPilotAnimatedExpansion

import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.repforge.app.ui.theme.trainPilotPressIndication
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotSoftGlow

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalDensity
import com.repforge.app.ui.theme.TrainPilotInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette

import com.example.model.AppLanguage

data class MuscleLoadItem(
    val id: String,
    val nameHu: String,
    val setsText: String,
    val percentage: Int,
    val ratio: Float,
    val levelLabelHu: String,
    val topExercisesHu: List<Pair<String, String>>, // ExerciseName to sets/load
    val exerciseIdToOpen: String,
    val setsCount: Int = 0,
    val workoutRows: List<com.repforge.app.data.db.ProgressMuscleWorkoutRow> = emptyList()
) {
    fun localizedName(lang: AppLanguage): String = when (id.lowercase()) {
        "chest" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Mell" }
            AppLanguage.EN -> I18nOverlay.en("Chest")
            AppLanguage.DE -> "Brust"
            AppLanguage.RO -> "Piept"
        }
        "back" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Hát" }
            AppLanguage.EN -> I18nOverlay.en("Back")
            AppLanguage.DE -> "Rücken"
            AppLanguage.RO -> "Spate"
        }
        "shoulders" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Váll" }
            AppLanguage.EN -> I18nOverlay.en("Shoulders")
            AppLanguage.DE -> "Schultern"
            AppLanguage.RO -> "Umeri"
        }
        "legs" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Láb" }
            AppLanguage.EN -> I18nOverlay.en("Legs")
            AppLanguage.DE -> "Beine"
            AppLanguage.RO -> "Picioare"
        }
        "arms" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Kar" }
            AppLanguage.EN -> I18nOverlay.en("Arms")
            AppLanguage.DE -> "Arme"
            AppLanguage.RO -> "Brațe"
        }
        "core" -> when (lang) {
            AppLanguage.HU -> nameHu.ifBlank { "Törzs" }
            AppLanguage.EN -> I18nOverlay.en("Core")
            AppLanguage.DE -> "Rumpf"
            AppLanguage.RO -> "Trunchi"
        }
        "quads", "hamstrings", "glutes", "calves", "biceps", "triceps", "forearms" ->
            if (lang == AppLanguage.HU) nameHu else com.example.model.translateSingleMuscleLabel(id, lang)
        else -> com.example.model.translateSingleMuscleLabel(nameHu, lang)
    }

    fun localizedSetsText(lang: AppLanguage): String = when (lang) {
        AppLanguage.HU -> setsText.ifBlank { "$setsCount sorozat" }
        AppLanguage.EN -> I18nOverlay.en("$setsCount sets")
        AppLanguage.DE -> "$setsCount Sätze"
        AppLanguage.RO -> "$setsCount serii"
    }

    fun localizedLevelLabel(lang: AppLanguage): String {
        if (lang == AppLanguage.HU) return levelLabelHu
        return when {
            setsCount <= 0 -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("No load")
                AppLanguage.DE -> "Keine Belastung"
                AppLanguage.RO -> "Fără încărcare"
                AppLanguage.HU -> levelLabelHu
            }
            percentage >= 70 -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("Higher load")
                AppLanguage.DE -> "Höhere Belastung"
                AppLanguage.RO -> "Încărcare mare"
                AppLanguage.HU -> levelLabelHu
            }
            percentage >= 40 -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("Moderate load")
                AppLanguage.DE -> "Mittlere Belastung"
                AppLanguage.RO -> "Încărcare medie"
                AppLanguage.HU -> levelLabelHu
            }
            else -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("Lower load")
                AppLanguage.DE -> "Geringere Belastung"
                AppLanguage.RO -> "Încărcare mică"
                AppLanguage.HU -> levelLabelHu
            }
        }
    }
}

/**
 * Compact Side-by-Side Front & Back Anatomical Muscle Heatmap ("Izomcsoport-terhelés")
 * Matches the `main` app screenshot (`Screenshot_2026-10-27-15-00-06-481_com.repforge.app.jpg`):
 * - Left: Dual Front & Back Anatomical Muscular Figures
 * - Right: 6 horizontal progress bars (Mell 45%, Hát 66%, Váll 59%, Láb 75%, Kar 100%, Core 61%)
 * - Bottom: Kisebb / Közepes / Nagyobb legend + explanatory caption
 * - Tapping any muscle bar or period pill expands/updates the details inline!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnatomicalMuscleHeatmapCard(
    title: String = "Izomterhelés",
    subtitle: String = "A színek és arányok az időszak legterheltebb izomcsoportjához viszonyítanak, nem fáradtságot mérnek.",
    highlightedMuscleId: String? = null,
    realMuscleLoads: List<MuscleLoadItem> = emptyList(),
    onPeriodSelected: ((Int) -> Unit)? = null,
    periodDays: Int? = 90,
    onOpenWorkout: ((String) -> Unit)? = null,
    /** Single-exercise pages: the tapped muscle gets one line (name · sets), no repeated exercise list. */
    compactSummary: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val lang = strings.language
    // FIXES 209 (#601): these remembered texts call I18nOverlay.en(); the overlay code is a key so
    // switching between two overlay languages (lang stays EN) does not leave stale texts behind.
    val resolvedTitle = remember(title, lang, I18nOverlay.code) {
        if (lang == AppLanguage.HU || title != "Izomterhelés") title
        else when (lang) {
            AppLanguage.EN -> I18nOverlay.en("Muscle Load")
            AppLanguage.DE -> "Muskelbelastung"
            AppLanguage.RO -> "Încărcare musculară"
            AppLanguage.HU -> title
        }
    }
    val resolvedSubtitle = remember(subtitle, lang, I18nOverlay.code) {
        if (lang == AppLanguage.HU) subtitle
        else when {
            subtitle == "A színek és arányok az időszak legterheltebb izomcsoportjához viszonyítanak, nem fáradtságot mérnek." -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("Colors and ratios compare against the most loaded muscle group in the period; they do not measure fatigue.")
                AppLanguage.DE -> "Farben und Verhältnisse beziehen sich auf die am stärksten belastete Muskelgruppe im Zeitraum, nicht auf Ermüdung."
                AppLanguage.RO -> "Culorile și proporțiile se raportează la grupa musculară cea mai încărcată din perioadă, nu măsoară oboseala."
                AppLanguage.HU -> subtitle
            }
            subtitle.startsWith("A kiválasztott edzés izomterhelése") -> when (lang) {
                AppLanguage.EN -> I18nOverlay.en("Muscle load of the selected workout based on recorded sets.")
                AppLanguage.DE -> "Muskelbelastung des ausgewählten Trainings basierend auf erfassten Sätzen."
                AppLanguage.RO -> "Încărcarea musculară a antrenamentului selectat pe baza seriilor înregistrate."
                AppLanguage.HU -> subtitle
            }
            else -> subtitle
        }
    }
    val periodOptions = remember(lang, I18nOverlay.code) {
        when (lang) {
            AppLanguage.HU -> listOf("3 hó", "30 nap", "7 nap", "1 nap")
            AppLanguage.EN -> listOf(I18nOverlay.en("3 mo"), I18nOverlay.en("30 days"), I18nOverlay.en("7 days"), I18nOverlay.en("1 day"))
            AppLanguage.DE -> listOf("3 Mon.", "30 Tage", "7 Tage", "1 Tag")
            AppLanguage.RO -> listOf("3 luni", "30 zile", "7 zile", "1 zi")
        }
    }
    val periodDayOptions = remember { listOf(90, 30, 7, 1) }
    val selectedPeriodIdx = periodDayOptions.indexOf(periodDays ?: 90).coerceAtLeast(0)

    val muscleLoads = remember(realMuscleLoads) {
        if (realMuscleLoads.isNotEmpty()) {
            realMuscleLoads
        } else {
            listOf(
                MuscleLoadItem("chest", "Mell", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), ""),
                MuscleLoadItem("back", "Hát", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), ""),
                MuscleLoadItem("shoulders", "Váll", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), ""),
                MuscleLoadItem("legs", "Láb", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), ""),
                MuscleLoadItem("arms", "Kar", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), ""),
                MuscleLoadItem("core", "Törzs", "0 sorozat", 0, 0f, "Nincs terhelés", emptyList(), "")
            )
        }
    }

    var selectedMuscleId by androidx.compose.runtime.saveable.rememberSaveable(highlightedMuscleId) {
        mutableStateOf(highlightedMuscleId ?: "all")
    }

    val selectedMuscleObj = muscleLoads.find { it.id == selectedMuscleId }
    var showWorkoutRows by remember(selectedMuscleId, periodDays) { mutableStateOf(false) }
    var showExplanation by remember { mutableStateOf(false) }

    val smallHeatColor = studioMuscleLoadColor(0f)   // Yellow-Gold (Kisebb)
    val mediumHeatColor = studioMuscleLoadColor(0.4f)  // Warm Orange (Közepes)
    val highHeatColor = studioMuscleLoadColor(0.7f)    // Coral Red (Nagyobb)
    val legendSmall = when (lang) {
        AppLanguage.HU -> "Kisebb"
        AppLanguage.EN -> I18nOverlay.en("Lower")
        AppLanguage.DE -> "Geringer"
        AppLanguage.RO -> "Mică"
    }
    val legendMedium = when (lang) {
        AppLanguage.HU -> "Közepes"
        AppLanguage.EN -> I18nOverlay.en("Moderate")
        AppLanguage.DE -> "Mittel"
        AppLanguage.RO -> "Medie"
    }
    val legendHigh = when (lang) {
        AppLanguage.HU -> "Nagyobb"
        AppLanguage.EN -> I18nOverlay.en("Higher")
        AppLanguage.DE -> "Höher"
        AppLanguage.RO -> "Mare"
    }

    Surface(
        shape = SoftShape(20.dp),
        color = palette.glassCardFill(palette.surfaceCard),
        modifier = Modifier
            .fillMaxWidth()
            .expandableGlassMaterial(palette, SoftShape(20.dp), showExplanation || selectedMuscleObj != null)
                .trainPilotSoftGlow(palette.primary, SoftShape(20.dp), 3.dp)
            .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(20.dp))
            .trainPilotAnimatedExpansion()
            .testTag("anatomical_muscle_heatmap_card")
    ) {
        Column(modifier = Modifier.padding(TrainPilotInsets.metric)) {
            val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val chartWeight = (0.54f + (scale - 1f) * 0.12f).coerceAtMost(0.7f)
            // Compact header: 41dp visual period pill, but a 48dp tap target.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = resolvedTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                if (onPeriodSelected != null && periodDays != null) {
                    val periodInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier.size(48.dp)
                            .testTag("muscle_heatmap_period_pill")
                            .clickable(interactionSource = periodInteraction, indication = null) {
                                onPeriodSelected(periodDayOptions[(selectedPeriodIdx + 1) % periodOptions.size])
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            color = palette.glassTile(palette.surfaceElevated, elevated = true),
                            modifier = Modifier.size(41.dp)
                                .trainPilotGlassRim(palette, androidx.compose.foundation.shape.RoundedCornerShape(16.dp), GlassMaterialRole.Button)
                                .trainPilotPressIndication(androidx.compose.foundation.shape.RoundedCornerShape(16.dp), periodInteraction)
                                .trainPilotBorder(1.dp, palette.cardBorder, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                .testTag("muscle_heatmap_period_visual")
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = periodOptions[selectedPeriodIdx],
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // No extra header-to-chart gap: preserve all 48dp period-control hit area.

            val labelStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val density = LocalDensity.current
            val nameWidth = with(density) {
                val longest = muscleLoads.maxOfOrNull {
                    measurer.measure(it.localizedName(lang), style = labelStyle, softWrap = false).size.width
                } ?: 0
                (longest.toDp() + 2.dp).coerceIn(74.dp, 142.dp)
            }
            val anatomy: @Composable (Modifier) -> Unit = { slot ->
                Box(
                    modifier = slot
                        .height(114.dp)
                        .clip(SoftShape(10.dp).contentSafeShape()),
                    contentAlignment = Alignment.Center
                ) {
                    val nativeLoads = remember(muscleLoads, lang, selectedMuscleId) {
                        muscleLoads.groupBy { anatomyMuscleKey(it.id) }
                            .map { (region, items) ->
                                val shown = items.firstOrNull { it.id == selectedMuscleId } ?: items.maxBy { it.ratio }
                                com.repforge.app.ui.progress.MuscleLoadUiModel(region, shown.localizedName(lang),
                                    shown.setsCount, shown.ratio)
                            }
                    }
                    com.repforge.app.ui.progress.NativeMuscleLoadVisual(
                        loads = nativeLoads,
                        language = lang.code.lowercase(),
                        modifier = Modifier.fillMaxSize(),
                        highlight = anatomyMuscleKey(selectedMuscleId),
                        loadColor = ::studioMuscleLoadColor
                    )
                }

            }
            val chart: @Composable (Modifier) -> Unit = { slot ->
                Column(
                    modifier = slot,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    muscleLoads.forEach { m ->
                        val isSel = selectedMuscleId == m.id
                        val (levelColor, level) = when {
                            m.percentage >= 70 -> highHeatColor to legendHigh
                            m.percentage >= 40 -> mediumHeatColor to legendMedium
                            else -> smallHeatColor to legendSmall
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) palette.primary.copy(alpha = 0.13f) else Color.Transparent, SoftShape(6.dp))
                                .trainPilotClickable(SoftShape(12.dp)) {
                                    selectedMuscleId = if (selectedMuscleId == m.id) "all" else m.id
                                }
                                .trainPilotChartSelection(isSel, "${m.localizedName(lang)} · ${m.percentage}% · $level")
                                .padding(vertical = 1.dp)
                                .testTag("muscle_chip_${m.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = m.localizedName(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) palette.primary else palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(nameWidth)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(SoftShape(4.dp).contentSafeShape())
                                    .background(palette.surfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(m.ratio)
                                        .height(8.dp)
                                        .clip(SoftShape(4.dp).contentSafeShape())
                                        .background(levelColor)
                                )
                            }
                            Box(Modifier.size(5.dp).background(levelColor, CircleShape))
                            Text(
                                text = "${m.percentage}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) palette.primary else palette.textSecondary,
                                modifier = Modifier.width(34.dp * scale),
                                maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                    }
                }
            }

            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Three gaps, status dot and at least 32 dp for the bar beside the localized name.
                val minimumChart = nameWidth + 34.dp * scale + 61.dp
                if ((maxWidth - 6.dp) * chartWeight >= minimumChart) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        anatomy(Modifier.weight(1f - chartWeight))
                        chart(Modifier.weight(chartWeight))
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    anatomy(Modifier.fillMaxWidth())
                    chart(Modifier.fillMaxWidth())
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot(color = smallHeatColor, label = legendSmall)
                LegendDot(color = mediumHeatColor, label = legendMedium)
                LegendDot(color = highHeatColor, label = legendHigh)
            }

            Spacer(modifier = Modifier.height(2.dp))

            val explanationToggleLabel = when (lang) {
                AppLanguage.HU -> "Terhelés, nem fáradtság · Részletek"
                AppLanguage.EN -> I18nOverlay.en("Set load, not fatigue · Details")
                AppLanguage.DE -> "Satzlast, keine Ermüdung · Details"
                AppLanguage.RO -> "Încărcare, nu oboseală · Detalii"
            }

            // Keep the safety caveat visible; put the longer explanation behind a tap.
            Text(
                text = explanationToggleLabel,
                modifier = Modifier.trainPilotClickable(SoftShape(12.dp)) { showExplanation = !showExplanation }
                    .testTag("muscle_explanation_toggle"),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            if (showExplanation && resolvedSubtitle.isNotBlank()) Text(
                text = resolvedSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("muscle_explanation_text")
            )

            // Expandable Muscle Exercise Breakdown when user taps any muscle bar or body part
            if (selectedMuscleObj != null) {
                val openExLabel = when (lang) {
                    AppLanguage.HU -> "Gyakorlatok"
                    AppLanguage.EN -> I18nOverlay.en("Exercises")
                    AppLanguage.DE -> "Übungen"
                    AppLanguage.RO -> "Exerciții"
                }
                val closeLabel = when (lang) {
                    AppLanguage.HU -> "Bezárás ✕"
                    AppLanguage.EN -> I18nOverlay.en("Close ✕")
                    AppLanguage.DE -> "Schließen ✕"
                    AppLanguage.RO -> "Închide ✕"
                }
                Surface(
                    shape = SoftShape(14.dp),
                    color = palette.glassTile(palette.surfaceElevated, elevated = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .trainPilotGlassRim(palette, SoftShape(14.dp), GlassMaterialRole.Tile)
                        .testTag("muscle_selected_summary")
                        .trainPilotBorder(1.dp, palette.primary.copy(alpha = 0.5f), SoftShape(14.dp))
                        .trainPilotClickable(SoftShape(14.dp)) { selectedMuscleId = "all" }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (compactSummary) "${selectedMuscleObj.localizedName(lang)} · ${selectedMuscleObj.localizedSetsText(lang)}"
                                    else "${selectedMuscleObj.localizedName(lang)} • ${selectedMuscleObj.localizedSetsText(lang)} (${selectedMuscleObj.percentage}%)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (onOpenWorkout != null && selectedMuscleObj.workoutRows.any { it.workoutId.isNotBlank() }) {
                                Text(
                                    text = openExLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                    modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight()
                                        .testTag("muscle_open_workouts")
                                        .trainPilotClickable(SoftShape(12.dp)) { showWorkoutRows = true }
                                )
                            } else {
                                Text(
                                    text = closeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (!compactSummary && selectedMuscleObj.topExercisesHu.isNotEmpty()) HorizontalDivider(color = palette.cardBorder)
                        if (!compactSummary) selectedMuscleObj.topExercisesHu.forEach { (exName, exLoad) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• $exName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = exLoad,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showWorkoutRows && selectedMuscleObj != null && onOpenWorkout != null) {
        TrainPilotScreenSheet(onDismiss = { showWorkoutRows = false },
            testTag = "muscle_workouts_sheet") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                com.example.ui.components.TrainPilotSheetTitleFrame(Modifier.padding(bottom = 6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${selectedMuscleObj.localizedName(lang)} · ${periodOptions[selectedPeriodIdx]}",
                            Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TrainPilotRedCloseButton(onClick = { showWorkoutRows = false })
                    }
                }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    val rows = selectedMuscleObj.workoutRows.filter { it.workoutId.isNotBlank() }
                    items(rows.size) { index ->
                        val entry = rows[index]
                        val date = java.time.Instant.ofEpochMilli(entry.startedEpochMs)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        val group = when (entry.muscleKey.lowercase()) {
                            "biceps" -> if (lang == AppLanguage.HU) "Bicepsz" else "Biceps"
                            "triceps" -> if (lang == AppLanguage.HU) "Tricepsz" else "Triceps"
                            "glutes" -> when (lang) {
                                AppLanguage.HU -> "Far"
                                AppLanguage.EN -> I18nOverlay.en("Glutes")
                                AppLanguage.DE -> "Gesäß"
                                AppLanguage.RO -> "Fesieri"
                            }
                            else -> null
                        }
                        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .testTag("muscle_workout_${entry.workoutId}")
                            .trainPilotClickable(SoftShape(12.dp)) {
                                showWorkoutRows = false
                                onOpenWorkout(entry.workoutId)
                            }.padding(8.dp)) {
                            Text(entry.exerciseName, style = MaterialTheme.typography.bodyLarge)
                            Text(listOfNotNull(chartDateLabel(date, lang.code),
                                selectedMuscleObj.copy(setsCount = entry.setsCount, setsText = "").localizedSetsText(lang), group)
                                .joinToString(" · "), color = palette.textSecondary,
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

}

private fun anatomyMuscleKey(id: String): String = when (id.lowercase()) {
    "calves" -> "calves"
    "abs" -> "abs"
    else -> com.repforge.app.ui.progress.NativeProgressQuery.muscleGroup(id)
}

internal fun studioMuscleLoadColor(ratio: Float): Color = when {
    ratio >= 0.7f -> Color(0xFFE25555)
    ratio >= 0.4f -> Color(0xFFE68A2E)
    else -> Color(0xFFE5B842)
}

@Composable
internal fun LegendDot(color: Color, label: String) {
    val palette = LocalTrainPilotPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}
