package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.runtime.remember
import com.example.ui.theme.glassTouchBubble
import com.repforge.app.ui.theme.trainPilotPressIndication
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.theme.LocalTrainPilotPalette

/** Use the active palette's contrast for a neutral measurement and its accent for selection. */
fun trainPilotChartMarkColor(isSelected: Boolean, accent: Color, neutral: Color): Color {
    if (isSelected) return accent
    val gray = 0.2126f * neutral.red + 0.7152f * neutral.green + 0.0722f * neutral.blue
    return Color(gray, gray, gray, neutral.alpha * 0.7f)
}

fun Modifier.trainPilotChartSelection(isSelected: Boolean, label: String): Modifier = semantics {
    selected = isSelected
    contentDescription = label
}

/** Nearest of [count] evenly spaced points (first at x = 0, last at x = width) to the tap at [x]. */
fun chartNearestIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    return Math.round(x.coerceIn(0f, width) / width * (count - 1)).coerceIn(0, count - 1)
}

/** Nearest point when points sit at their own horizontal fractions (0..1), e.g. a time axis. */
fun chartNearestByFraction(x: Float, width: Float, fractions: List<Float>): Int {
    if (fractions.isEmpty() || width <= 0f) return 0
    val f = x.coerceIn(0f, width) / width
    return fractions.indices.minByOrNull { kotlin.math.abs(fractions[it] - f) } ?: 0
}

/** The point a "previous" ([direction] -1) or "next" (+1) action selects; null when that way has no point. */
fun chartStepTarget(count: Int, selected: Int, direction: Int): Int? {
    if (count <= 1) return null
    if (selected !in 0 until count) return if (direction > 0) 0 else count - 1
    return (selected + direction).takeIf { it in 0 until count }
}

fun chartStepLabel(language: AppLanguage, next: Boolean): String = when (language) {
    AppLanguage.HU -> if (next) "Következő pont" else "Előző pont"
    AppLanguage.EN -> if (next) I18nOverlay.en("Next point") else I18nOverlay.en("Previous point")
    AppLanguage.DE -> if (next) "Nächster Punkt" else "Vorheriger Punkt"
    AppLanguage.RO -> if (next) "Punctul următor" else "Punctul anterior"
}

/**
 * Tap on a line chart selects the nearest point; [nearest] maps (x, width) to an index. A tap is not the
 * only way in: with [pointCount] and [selectedIndex] the chart also offers previous/next point actions to
 * assistive technology (screen reader, switch access), which cannot aim at a drawn point.
 */
@Composable
fun Modifier.trainPilotChartTap(
    key: Any?,
    nearest: (Float, Float) -> Int,
    selectedLabel: String? = null,
    pointCount: Int = 0,
    selectedIndex: Int = -1,
    onSelect: (Int) -> Unit
): Modifier {
    val currentNearest = rememberUpdatedState(nearest)
    val currentOnSelect = rememberUpdatedState(onSelect)
    val language = LocalTrainPilotStrings.current.language
    val glass = LocalTrainPilotPalette.current.isLiquidGlass
    val source = if (glass) remember { MutableInteractionSource() } else null
    val visual = if (source != null) glassTouchBubble(source, true, SoftShape(6.dp)) else this
    return visual.pointerInput(key, source) {
        if (source == null) {
            detectTapGestures { tap -> currentOnSelect.value(currentNearest.value(tap.x, size.width.toFloat())) }
        } else {
            detectTapGestures(onPress = { point ->
                val press = PressInteraction.Press(point)
                source.emit(press)
                var released = false
                try { released = tryAwaitRelease() }
                finally {
                    source.tryEmit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                }
            }, onTap = { tap -> currentOnSelect.value(currentNearest.value(tap.x, size.width.toFloat())) })
        }
    }.semantics {
        if (selectedLabel != null) stateDescription = selectedLabel
        if (pointCount > 1) customActions = listOfNotNull(
            chartStepTarget(pointCount, selectedIndex, -1)?.let { target ->
                CustomAccessibilityAction(chartStepLabel(language, next = false)) { currentOnSelect.value(target); true }
            },
            chartStepTarget(pointCount, selectedIndex, 1)?.let { target ->
                CustomAccessibilityAction(chartStepLabel(language, next = true)) { currentOnSelect.value(target); true }
            }
        )
    }
}

/** Localised medium date for chart info lines ("2026. nov. 18.", "Nov 18, 2026"). */
fun chartDateLabel(date: java.time.LocalDate, lang: String): String =
    date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
        .withLocale(java.util.Locale.forLanguageTag(lang.lowercase().take(2))))

/** Keep a compact minimum while allowing selected measurements to wrap at large text sizes. */
@Composable
fun TrainPilotChartInfoLine(text: String, modifier: Modifier = Modifier) {
    val p = LocalTrainPilotPalette.current
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = p.primary,
        modifier = modifier.fillMaxWidth().heightIn(min = 22.dp).semantics { liveRegion = LiveRegionMode.Polite })
}

/** A bar retains the original clickable semantics, including no extra role or optical layer. */
@Composable
internal fun Modifier.trainPilotChartClick(onClick: () -> Unit): Modifier {
    if (!LocalTrainPilotPalette.current.isLiquidGlass) return clickable(onClick = onClick)
    val source = remember { MutableInteractionSource() }
    return trainPilotPressIndication(SoftShape(6.dp), source)
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}
