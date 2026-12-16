package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * FIXES 198: a soft fade on the edges of a plain scrolling viewport, so text that runs on beyond a
 * pinned button ends in a fade instead of a half-cut line. Pass 0.dp for an edge with nothing more to
 * scroll, so the first and last lines stay fully visible. Meant for plain content (text); it is not
 * used over glass materials, which keep their own layering.
 */
internal fun Modifier.scrollEdgeFade(top: Dp = 0.dp, bottom: Dp = 0.dp): Modifier =
    if (top <= 0.dp && bottom <= 0.dp) this else this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val t = top.toPx().coerceAtMost(size.height / 2f)
            val b = bottom.toPx().coerceAtMost(size.height / 2f)
            if (t > 0f) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = t),
                size = Size(size.width, t), blendMode = BlendMode.DstIn)
            if (b > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent),
                startY = size.height - b, endY = size.height),
                topLeft = Offset(0f, size.height - b), size = Size(size.width, b), blendMode = BlendMode.DstIn)
        }
