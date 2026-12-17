package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.trainPilotGlassRim

import com.example.ui.theme.glassStateTile

import com.example.ui.theme.glassCardFill
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassTile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable

private fun qw(lang: AppLanguage, hu: String, en: String, de: String, ro: String) = when (lang) {
    AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
}

/**
 * Quick workout (2772): one bottom sheet with three tabs instead of separate pages.
 * Strength and Timed host the exercise picker 1:1 ([strengthContent], [timedContent]); Outdoor
 * picks the activity here and only then switches to the full live GPS screen ([onStartOutdoor]),
 * which owns location permission and the native tracking engine.
 */
@Composable
fun QuickWorkoutHubSheet(
    language: AppLanguage,
    tab: Int,
    onSelectTab: (Int) -> Unit,
    onDismiss: () -> Unit,
    onStartOutdoor: (activityName: String) -> Unit,
    strengthContent: @Composable () -> Unit,
    timedContent: @Composable () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    TrainPilotScreenSheet(onDismiss = onDismiss, testTag = "quick_workout_sheet", fillHeight = true, cacheFrozenScene = true) {
        Column(Modifier.fillMaxSize()) {
            // Segmented tabs: Strength · Timed · Outdoor.
            val modes = listOf(QuickWorkoutMode.REPS, QuickWorkoutMode.TIMED, QuickWorkoutMode.OUTDOOR)
            val tabs = listOf(
                qw(language, "Ismétléses", "Reps", "Wiederholungen", "Repetări"),
                qw(language, "Időzített", "Timed", "Zeit", "Cronometrat"),
                qw(language, "Kültéri", "Outdoor", "Outdoor", "Exterior")
            )
            val segShape = SoftShape(14.dp)
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("quick_workout_header")) {
                val inline = maxWidth >= 344.dp && LocalDensity.current.fontScale <= 1.2f
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (palette.isLiquidGlass) {
                        LiquidSegmentedTabs(tabs, tab, onSelectTab, "quick_workout_track",
                            modifier = Modifier.weight(1f), itemTag = { "quick_tab_$it" },
                            weights = tabs.map { trainPilotLabelWeight(it, tabs) }) { i, label, selected ->
                            QuickWorkoutTabLabel(modes[i], i, label, selected, inline)
                        }
                    } else Surface(shape = segShape, color = palette.glassCardFill(palette.surfaceCard),
                        modifier = Modifier.weight(1f).trainPilotGlassMaterial(palette, segShape)
                            .trainPilotBorder(1.dp, palette.cardBorder, segShape)) {
                        Row(Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            tabs.forEachIndexed { i, label ->
                                val selected = i == tab
                                val shape = SoftShape(11.dp)
                                Surface(
                                    shape = shape,
                                    color = if (selected) palette.glassStateTile(palette.primary, palette.primary, strong = true)
                                        else palette.glassTile(palette.surfaceCard),
                                    modifier = Modifier.weight(trainPilotLabelWeight(label, tabs)).heightIn(min = 48.dp)
                                        .semantics { this.selected = selected }
                                        .trainPilotClickable(shape) { onSelectTab(i) }.testTag("quick_tab_$i")
                                ) {
                                    Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                        QuickWorkoutTabLabel(modes[i], i, label, selected, inline,
                                            if (selected) palette.onPrimary else palette.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                    TrainPilotRedCloseButton(onClick = onDismiss, modifier = Modifier.testTag("quick_workout_close"))
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f).testTag("quick_workout_body")) {
                when (tab) {
                    0 -> strengthContent()
                    1 -> timedContent()
                    else -> QuickOutdoorTab(language, onStartOutdoor)
                }
            }
        }
    }
}

@Composable
private fun QuickWorkoutTabLabel(
    mode: QuickWorkoutMode,
    index: Int,
    label: String,
    selected: Boolean,
    inline: Boolean,
    color: Color = Color.Unspecified
) {
    val text: @Composable (Modifier) -> Unit = { modifier ->
        TrainPilotFitText(label, style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color, textAlign = TextAlign.Center, modifier = modifier.testTag("quick_tab_label_$index"))
    }
    if (inline) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            WorkoutModeArt(mode, Modifier.width(21.dp), height = 21.dp, selected = selected)
            text(Modifier.weight(1f))
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WorkoutModeArt(mode, Modifier.width(21.dp), height = 21.dp, selected = selected)
            text(Modifier)
        }
    }
}

@Composable
private fun QuickOutdoorTab(language: AppLanguage, onStartOutdoor: (String) -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val activities = listOf(
        qw(language, "Futás", "Running", "Laufen", "Alergare") to "Kültéri futás",
        qw(language, "Séta", "Walking", "Gehen", "Mers") to "Kültéri séta",
        qw(language, "Kerékpár", "Cycling", "Radfahren", "Ciclism") to "Kerékpározás",
        qw(language, "Görkorcsolya", "Skating", "Inlineskaten", "Role") to "Görkorcsolyázás",
        qw(language, "Túrázás", "Hiking", "Wandern", "Drumeție") to "Kültéri túrázás",
        qw(language, "Egyéb", "Other", "Sonstiges", "Altele") to "Egyéb kültéri edzés"
    )
    var selected by rememberSaveable { mutableStateOf(activities.first().second) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        activities.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, name) ->
                    val on = name == selected
                    val shape = SoftShape(14.dp)
                    Surface(shape = shape, color = if (on) palette.glassStateTile(palette.primary, palette.primary, strong = true) else palette.glassTile(palette.surfaceCard),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            .trainPilotGlassRim(palette, shape)
                            .trainPilotBorder(1.dp, if (on) palette.primary else palette.cardBorder, shape)
                            .trainPilotClickable(shape) { selected = name }
                            .testTag("quick_outdoor_${name.lowercase()}")) {
                        val ink = if (on && !palette.isLiquidGlass) palette.onPrimary else palette.textPrimary
                        // FIXES 198: a themed line icon in place of the colour emoji before the label.
                        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(outdoorActivityIcon(name), contentDescription = null,
                                tint = if (on) ink else palette.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                color = ink, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
            onClick = { onStartOutdoor(selected) },
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("quick_outdoor_start")
        ) { Text(qw(language, "▶ Tovább a GPS-méréshez", "▶ Continue to GPS tracking", "▶ Weiter zur GPS-Messung", "▶ Continuă la GPS"), fontWeight = FontWeight.Bold) }
    }
}
