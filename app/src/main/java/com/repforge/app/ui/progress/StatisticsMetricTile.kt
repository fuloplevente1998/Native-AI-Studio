package com.repforge.app.ui.progress

import androidx.compose.foundation.layout.*
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassTile
import com.example.ui.theme.trainPilotGlassRim
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.repforge.app.ui.theme.LocalTrainPilotColors
import com.repforge.app.ui.theme.trainPilotBorder

/** Shared daily-activity and cardio metric presentation. */
@Composable
internal fun StatisticsMetricTile(label: String, value: String, modifier: Modifier = Modifier,
    valueTag: String = "") {
    val compact = com.example.ui.components.landscapeWindow()
    val colors = LocalTrainPilotColors.current
    val palette = LocalTrainPilotPalette.current
    val shape = MaterialTheme.shapes.large
    Surface(shape = shape, color = palette.glassTile(colors.card2, elevated = true),
        modifier = modifier.trainPilotGlassRim(palette, shape)
            .trainPilotBorder(1.dp, colors.line, shape)) {
        Column(Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = colors.muted, style = MaterialTheme.typography.bodySmall)
            Text(value, color = colors.text, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                modifier = if (valueTag.isEmpty()) Modifier else Modifier.testTag(valueTag))
        }
    }
}

/** Keep selection state above the two panes so rotation preserves the selected day or week. */
@Composable
internal fun StatisticsPanes(
    metrics: @Composable () -> Unit,
    chart: @Composable () -> Unit,
    selection: @Composable () -> Unit,
    selectionFirst: Boolean = false
) {
    if (!com.example.ui.components.landscapeWindow()) {
        metrics()
        if (selectionFirst) selection()
        chart()
        if (!selectionFirst) selection()
        return
    }
    Row(Modifier.fillMaxWidth().testTag("statistics_panes"), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            metrics()
            selection()
        }
        Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(4.dp)) { chart() }
    }
}
