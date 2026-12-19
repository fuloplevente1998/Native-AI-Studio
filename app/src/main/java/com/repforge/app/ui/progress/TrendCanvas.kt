package com.repforge.app.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.components.trainPilotChartMarkColor
import com.repforge.app.ui.theme.LocalTrainPilotColors
import kotlin.math.max

@Composable
fun TrendCanvas(points: List<Double>, selected: Int = -1) {
    val colors = LocalTrainPilotColors.current
    val interactive = selected in points.indices
    val lineColor = if (interactive) trainPilotChartMarkColor(false, colors.accentText, colors.muted) else colors.accentText
    val pointColor = if (interactive) lineColor else colors.accent2
    Canvas(modifier = Modifier.fillMaxSize()) {
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val span = max(0.1, maxVal - minVal)

        val stepX = size.width / max(1, points.size - 1)
        val path = Path()
        val offsets = points.mapIndexed { i, v ->
            val x = i * stepX
            val y = (size.height - ((v - minVal) / span * (size.height - 20.dp.toPx())) - 10.dp.toPx()).toFloat()
            Offset(x, y)
        }

        offsets.forEachIndexed { i, o ->
            if (i == 0) path.moveTo(o.x, o.y) else {
                val previous = offsets[i - 1]
                val middle = (previous.x + o.x) / 2f
                // Both controls stay within this pair's range: no invented extrema.
                path.cubicTo(middle, previous.y, middle, o.y, o.x, o.y)
            }
        }

        for (line in 0..4) {
            val y = 10.dp.toPx() + (size.height - 20.dp.toPx()) * line / 4f
            drawLine(colors.line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        offsets.forEach { o ->
            drawCircle(color = pointColor, radius = 3.dp.toPx(), center = o)
        }
        // 2785: the tapped point is highlighted with a guide line and a larger dot.
        offsets.getOrNull(selected)?.let { o ->
            drawLine(colors.accentText.copy(alpha = 0.5f), Offset(o.x, 0f), Offset(o.x, size.height), strokeWidth = 1.5.dp.toPx())
            drawCircle(color = colors.accentText, radius = 6.dp.toPx(), center = o)
            drawCircle(color = colors.card, radius = 3.dp.toPx(), center = o)
        }
    }
}
