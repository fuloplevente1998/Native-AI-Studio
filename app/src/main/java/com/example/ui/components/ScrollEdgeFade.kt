package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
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
 * scroll, so the first and last lines stay fully visible. It fades the viewport's own content only
 * (privacy text, FIXES 198; the Programs list above its "Új program" action, FIXES 200) and never
 * a glass material.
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

/** Apply before the scrolling modifier, never to the pinned controls or a live glass backdrop. */
internal fun Modifier.viewportFade(
    state: androidx.compose.foundation.gestures.ScrollableState,
    enabled: Boolean,
    top: Boolean = true
): Modifier = if (!enabled) this else scrollEdgeFade(
    top = if (top && state.canScrollBackward) 16.dp else 0.dp,
    bottom = if (state.canScrollForward) 24.dp else 0.dp
)

internal fun Modifier.chipEdgeFade(
    state: androidx.compose.foundation.gestures.ScrollableState,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val start = state.canScrollBackward
    val end = state.canScrollForward
    if (!start && !end) return this
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val edge = 12.dp.toPx().coerceAtMost(size.width / 2f)
        if (edge > 0 && (if (rtl) end else start)) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = edge),
                size = Size(edge, size.height), blendMode = BlendMode.DstIn)
        }
        if (edge > 0 && (if (rtl) start else end)) {
            drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent),
                startX = size.width - edge, endX = size.width), topLeft = Offset(size.width - edge, 0f),
                size = Size(edge, size.height), blendMode = BlendMode.DstIn)
        }
    }
}

@androidx.compose.runtime.Composable
internal fun Modifier.scrollableChipRow(): Modifier {
    val scroll = androidx.compose.foundation.rememberScrollState()
    return chipEdgeFade(scroll).horizontalScroll(scroll)
}
