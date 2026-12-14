package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.TrainPilotSlider as Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.theme.*
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/** One transient preview and one durable commit per completed slider interaction. */
internal data class GlassThemeAccess(
    val clarity: Int,
    val preview: (Int) -> Unit,
    val commit: (Int) -> Unit
)
internal val LocalGlassThemeAccess = staticCompositionLocalOf<GlassThemeAccess?> { null }

@Composable
internal fun LiquidGlassControl(language: AppLanguage, selectedId: Int) {
    val access = LocalGlassThemeAccess.current
    var local by remember { mutableIntStateOf(DEFAULT_GLASS_CLARITY) }
    val clarity = access?.clarity ?: local
    val palette = LocalTrainPilotPalette.current
    val candidate = remember(selectedId, clarity) {
        TrainPilotPalettes.getById(selectedId.takeIf { it in 33..40 } ?: 35).withGlassClarity(clarity)
    }
    var latest by remember { mutableIntStateOf(clarity) }
    // The thumb follows the finger continuously; every crossed 1% step previews live (the whole
    // app re-tints), and only the release writes the durable value once.
    var dragging by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(clarity) { if (dragging == null) latest = clarity }
    val label = customThemeText(language, "Üveghatás", "Glass clarity", "Glas-Klarheit", "Claritatea sticlei")
    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label: $clarity%", color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
        Slider(dragging ?: clarity.toFloat(), { value ->
            dragging = value
            val next = glassClarityStep(value)
            if (next != latest) {
                latest = next
                if (access == null) local = next else access.preview(next)
            }
        }, valueRange = 0f..100f, onValueChangeFinished = {
            dragging = null
            if (access == null) local = latest else access.commit(latest)
        }, modifier = Modifier.testTag("liquid_glass_clarity").semantics { contentDescription = label })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Frosted", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
            Text("Clear Liquid", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        LiquidGlassMaterialPreview(candidate, language)
    }
}

@Composable
private fun LiquidGlassMaterialPreview(p: TrainPilotPalette, language: AppLanguage) {
    val shape = SoftShape(18.dp)
    val kyant = KyantGlass.active(p) && LocalGlassOpticsEnabled.current
    val kyantLayer = if (kyant) rememberLayerBackdrop() else null
    val previewScene = kyantLayer?.let { rememberKyantScene(it, samplesContent = true) }
    val compatibilityLayer = if (kyant) null else rememberGlassBackdrop()
    val scroll = androidx.compose.foundation.rememberScrollState()
    // FIXES 189: compact preview (92 dp instead of 164 dp, two text lines); the drag hint is a short arrow with the full
    // text kept as the accessibility description.
    val hint = customThemeText(language, "Húzd oldalra a hátteret", "Drag the background sideways",
        "Hintergrund seitlich ziehen", "Trage fundalul lateral")
    Box(Modifier.fillMaxWidth().height(92.dp).clip(shape.contentSafeShape()).testTag("liquid_glass_preview")
        .semantics { contentDescription = hint }) {
        val capture = when {
            kyantLayer != null -> Modifier.layerBackdrop(kyantLayer)
            compatibilityLayer != null -> Modifier.captureGlassBackdrop(compatibilityLayer)
            else -> Modifier
        }
        Row(Modifier.fillMaxSize().then(capture).background(p.background)
            .horizontalScroll(scroll).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            repeat(12) { i ->
                Box(Modifier.width(30.dp).height((26 + (i * 37 % 46)).dp)
                    .background(if (i % 2 == 0) p.primary else p.secondary.copy(alpha = .65f), SoftShape(12.dp)))
            }
        }
        val glass = when {
            previewScene != null -> Modifier.kyantGlass(previewScene, p, shape, GlassMaterialRole.Panel)
            compatibilityLayer != null -> Modifier.clip(shape.contentSafeShape()).liveGlassLens(compatibilityLayer, p, shape)
            else -> Modifier
        }
        Column(Modifier.align(Alignment.Center).fillMaxWidth(.82f).then(glass).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(customThemeText(language, "Élő üvegelőnézet", "Live glass preview",
                    "Live-Glasvorschau", "Previzualizare sticlă"), color = Color.White,
                    style = MaterialTheme.typography.labelMedium)
                Text("↔", color = Color.White, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clearAndSetSemantics {})
            }
            Text(customThemeText(language, "Aktív program", "Active program", "Aktives Programm", "Program activ"),
                color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}
