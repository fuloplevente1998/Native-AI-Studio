package com.repforge.app.ui.onboarding

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.components.TrainPilotFitText
import com.example.ui.theme.*

/** Language and theme share one screen, but each retains its numbered milestone. */
@Composable
internal fun OnboardingProgress(language: AppLanguage, stage: Int, profileSkipped: Boolean = false) {
    val palette = LocalTrainPilotPalette.current
    val labels = when (language) {
        AppLanguage.HU -> listOf("Nyelv", "Téma", "Profil", "Engedélyek")
        AppLanguage.EN -> listOf(I18nOverlay.en("Language"), I18nOverlay.en("Theme"), I18nOverlay.en("Profile"), I18nOverlay.en("Permissions"))
        AppLanguage.DE -> listOf("Sprache", "Design", "Profil", "Zugriff")
        AppLanguage.RO -> listOf("Limbă", "Temă", "Profil", "Permisiuni")
    }
    val shape = SoftShape(16.dp)
    Surface(shape = shape, color = palette.glassCardFill(palette.surfaceCard),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
            .trainPilotGlassRim(palette, shape, GlassMaterialRole.Navigation).testTag("onboarding_steps")) {
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            labels.forEachIndexed { index, label ->
                val complete = index + 1 < stage && !(index == 2 && profileSkipped)
                val skipped = index == 2 && profileSkipped
                val active = index + 1 == stage || (stage == 1 && index == 1)
                val stepShape = SoftShape(12.dp)
                Surface(shape = stepShape, color = if (active) palette.glassStateTile(palette.primary, palette.primary, strong = true)
                    else androidx.compose.ui.graphics.Color.Transparent,
                    modifier = Modifier.weight(1f).testTag("onboarding_step_${index + 1}_${if (skipped) "skipped" else if (complete) "done" else if (active) "active" else "pending"}")) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val foreground = if (active && !palette.isLiquidGlass) palette.onPrimary else palette.textPrimary
                        Text(if (complete) "✓" else if (skipped) "–" else "${index + 1}",
                            color = foreground, fontWeight = FontWeight.Bold)
                        TrainPilotFitText(label, style = MaterialTheme.typography.labelSmall,
                            color = foreground, textAlign = TextAlign.Center, minSize = 9.sp)
                    }
                }
            }
        }
    }
}
