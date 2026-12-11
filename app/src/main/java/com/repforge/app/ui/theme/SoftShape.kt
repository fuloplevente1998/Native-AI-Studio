package com.repforge.app.ui.theme

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** App-wide soft corner (1.7.4): panels, cards, windows and their thin frames share one 26 dp radius. */
val TrainPilotSoftCorner: Dp = 26.dp

/** Square icon buttons (48 dp): soft 20 dp corner, deliberately not a full circle. */
val TrainPilotIconButtonShape: RoundedCornerShape = RoundedCornerShape(20.dp)

/**
 * A corner that grows with the element: legacy radii below 10 dp (tiny tags, emblem details) stay as they are;
 * wide controls and rows become capsules up to [TrainPilotSoftCorner]; squarer tiles get 30% of their short side.
 * Because it is an ordinary [CornerSize] every clip, frame, ripple and press indication that receives the shape follows it.
 */
data class SoftCorner(val base: Dp) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float {
        val basePx = with(density) { base.toPx() }
        if (base < 10.dp) return basePx
        val cap = with(density) { TrainPilotSoftCorner.toPx() }
        val short = minOf(shapeSize.width, shapeSize.height)
        if (short <= 0f) return basePx
        val wide = shapeSize.width >= shapeSize.height * 1.6f
        // Small wide controls (inputs, chips) become capsules; taller rows (up to ~72 dp) reach the full corner and panels grow gently so content keeps clear of the corners.
        val grown = if (wide && short <= with(density) { 56.dp.toPx() }) minOf(cap, short / 2f)
            else if (wide) minOf(cap, maxOf(basePx, short * 0.36f)) else minOf(cap, maxOf(basePx, short * 0.3f))
        return maxOf(basePx, grown)
    }
    override fun toString(): String = "SoftCorner($base)"
}

fun SoftShape(base: Dp): RoundedCornerShape = RoundedCornerShape(SoftCorner(base))

/** The legacy fixed-radius twin of a soft shape: what content (text, icons) may be clipped to without losing glyph edges. */
fun Shape.contentSafeShape(): Shape {
    if (this !is RoundedCornerShape) return this
    if (listOf(topStart, topEnd, bottomEnd, bottomStart).none { it is SoftCorner }) return this
    fun safe(c: CornerSize): CornerSize = (c as? SoftCorner)?.let { CornerSize(it.base) } ?: c
    return RoundedCornerShape(safe(topStart), safe(topEnd), safe(bottomEnd), safe(bottomStart))
}
