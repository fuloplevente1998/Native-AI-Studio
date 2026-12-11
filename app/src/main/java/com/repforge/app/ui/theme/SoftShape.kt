package com.repforge.app.ui.theme

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** App-wide soft corner (1.7.4): panels, cards, windows and their thin frames share one 26 dp radius. */
val TrainPilotSoftCorner: Dp = 26.dp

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
        val grown = if (wide) minOf(cap, short / 2f) else minOf(cap, maxOf(basePx, short * 0.3f))
        return maxOf(basePx, grown)
    }
    override fun toString(): String = "SoftCorner($base)"
}

fun SoftShape(base: Dp): RoundedCornerShape = RoundedCornerShape(SoftCorner(base))
