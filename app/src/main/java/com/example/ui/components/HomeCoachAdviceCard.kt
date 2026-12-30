package com.example.ui.components
import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.glassTile

import com.repforge.app.ui.theme.trainPilotClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotSoftGlow
import kotlin.math.roundToInt

/** A larger presentation of the existing readiness score; no separate Coach calculation. */
@Composable
internal fun HomeCoachAdviceCard(state: TrainPilotUiState, strings: LocalizedStrings, onOpen: () -> Unit) {
    val compact = landscapeWindow()
    val p = LocalTrainPilotPalette.current
    val lang = strings.language
    fun tr(hu: String, en: String, de: String, ro: String) = when (lang) {
        com.example.model.AppLanguage.HU -> hu
        com.example.model.AppLanguage.EN -> I18nOverlay.en(en)
        com.example.model.AppLanguage.DE -> de
        com.example.model.AppLanguage.RO -> ro
    }
    val score = state.todayRecoveryReading?.coachScore?.takeIf { it.isFinite() && it in 0.0..100.0 }?.roundToInt()
        ?: state.coachReadinessScore.takeIf { it in 1..100 }
    val heading = when {
        score == null -> tr("Mai edzésjavaslat", "Today's Workout Advice", "Heutige Trainingsempfehlung", "Recomandarea de antrenament de azi")
        score < 55 -> tr("Könnyített terhelés", "Lighter Load", "Leichtere Belastung", "Sarcină ușoară")
        score < 75 -> tr("Kissé visszafogott terhelés", "Moderated Load", "Etwas reduzierte Belastung", "Sarcină moderată")
        else -> tr("Tartható a megszokott terhelés", "Normal Load Ready", "Normale Belastung möglich", "Sarcină normală recomandată")
    }
    val summary = when {
        score == null -> tr(
            "Még nincs elég friss adat. A Coach oldalon megnézheted az előzményeket és a részleteket.",
            "Not enough recent data yet. Open Coach to view history and detailed recommendations.",
            "Noch nicht genügend aktuelle Daten. Auf der Coach-Seite findest du Verlauf und Details.",
            "Încă nu există suficiente date recente. Pe pagina Coach poți vedea istoricul și detaliile."
        )
        score < 55 -> tr(
            "Ma könnyebb terhelés javasolt. Ne erőltesd a súlyemelést; nézd meg a gyakorlatonkénti korlátozásokat a Coach oldalon.",
            "A lighter session is advised today. Do not force weight increases; check per-exercise limits on the Coach page.",
            "Heute wird eine leichtere Belastung empfohlen. Erzwinge keine Steigerung; prüfe die Hinweise auf der Coach-Seite.",
            "Astăzi se recomandă o sarcină mai ușoară. Nu forța creșterea greutății; verifică limitele pe pagina Coach."
        )
        score < 75 -> tr(
            "Kezdj óvatosabban, alapos bemelegítéssel. Kövesd a Coach gyakorlatonkénti javaslatait; most ne erőltesd az emelést.",
            "Start cautiously with a thorough warm-up. Follow Coach per-exercise advice and avoid forcing progression today.",
            "Beginne vorsichtig mit gründlichem Aufwärmen. Folge den Übungsempfehlungen des Coachs.",
            "Începe prudent, cu o încălzire temeinică. Urmează sfaturile Coach pe exerciții; nu forța progresia acum."
        )
        else -> tr(
            "Kezdj bemelegítéssel, és kövesd a Coach gyakorlatonkénti javaslatait. A súlyváltoztatást a részletes előnézetben ellenőrizheted.",
            "Start with a warm-up and follow Coach per-exercise advice. You can review weight adjustments in the detailed preview.",
            "Beginne mit dem Aufwärmen und folge den Übungsempfehlungen des Coachs. Gewichtsänderungen sind in der Vorschau sichtbar.",
            "Începe cu încălzirea și urmează recomandările Coach pe exerciții. Poți verifica ajustările de greutate în previzualizare."
        )
    }
    var summaryExpanded by rememberSaveable(summary) { mutableStateOf(false) }
    // 2779: not reset when the advice text changes (that hid the button for a frame and made the card jump);
    // every layout recomputes it.
    var summaryOverflow by remember { mutableStateOf(false) }
    val shape = SoftShape(18.dp)
    // 2810/2: Liquid Glass = the page-backdrop glass card (its own rim), no opaque inner gradient.
    Surface(shape = shape, color = p.glassCardFill(p.surface),
        modifier = Modifier.fillMaxWidth().trainPilotSoftGlow(p.primary, shape)
            .then(if (p.isLiquidGlass) Modifier.trainPilotGlassMaterial(p, shape) else Modifier.trainPilotGlassRim(p, shape))
            .trainPilotBorder(1.dp, Brush.linearGradient(listOf(p.primary.copy(alpha = 0.7f), p.cardBorder)), shape)
            .trainPilotClickable(shape, onClick = onOpen).testTag("home_coach_advice_card")) {
        Column(Modifier.then(if (p.isLiquidGlass) Modifier else Modifier.background(Brush.verticalGradient(listOf(p.surfaceElevated.copy(alpha = 0.65f), p.surface))))
            .padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(TrainPilotCoachIcon, null, tint = p.primary, modifier = Modifier.padding(end = 6.dp).size(16.dp))
                Text(strings.coachSuggestionHeader, color = p.primary, style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (compact && score != null) Text("${strings.readinessTodayLabel}  $score/100",
                    color = p.textPrimary, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(end = 4.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.primary, modifier = Modifier.size(18.dp))
            }
            Text(if (compact && score == null) summary.substringBefore(". ") else heading, color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (!compact) {
                Text(summary, color = p.textSecondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = if (summaryExpanded) Int.MAX_VALUE else 4,
                    minLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!summaryExpanded) summaryOverflow = it.hasVisualOverflow },
                    modifier = Modifier.testTag("home_coach_summary"))
                if (summaryOverflow || summaryExpanded) {
                    TextButton(
                        onClick = { summaryExpanded = !summaryExpanded },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home_coach_expand_summary")
                    ) {
                        Text(if (summaryExpanded) tr("Kevesebb", "Show less", "Weniger", "Mai puțin")
                            else tr("Teljes javaslat", "Full advice", "Vollständiger Rat", "Recomandarea completă"),
                            color = p.primary)
                    }
                }
                Surface(color = p.glassTile(p.surfaceElevated, elevated = true), shape = SoftShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.readinessTodayLabel, color = p.textSecondary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        Text(score?.let { "$it/100" } ?: "—", color = p.textPrimary,
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
