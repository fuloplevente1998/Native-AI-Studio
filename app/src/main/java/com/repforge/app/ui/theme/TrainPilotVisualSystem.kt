package com.repforge.app.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Shared presentation constants, independent of data and selected palette. */
object TrainPilotInsets {
    // Inside rounded surfaces, independent of screen gutters and gaps between cards.
    val metric = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    val panel = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    val compact = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    val dense = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
}

object TrainPilotDimensions {
    val Tight = 4.dp
    val Small = 8.dp
    val Gap = 12.dp
    val Page = 16.dp
    val Section = 24.dp
    val Control = 48.dp
    val PrimaryAction = 52.dp
    val Icon = 24.dp
    val CardRadius = 16.dp
    val HeroRadius = 20.dp
}

/**
 * Page-to-card and card-to-card distances only; never use these values for
 * button hit targets, typography, or padding inside an interactive card.
 * Shared by the Studio phone tabs and their detail sheets.
 */
object TrainPilotCardSpacing {
    val ScreenGutter = 4.dp
    val CardGap = 6.dp
    val CardRowGap = 6.dp
}

val TrainPilotShapes = Shapes(
    extraSmall = SoftShape(14.dp),
    small = SoftShape(12.dp),
    medium = SoftShape(TrainPilotDimensions.CardRadius),
    large = SoftShape(TrainPilotDimensions.HeroRadius),
    extraLarge = SoftShape(24.dp)
)
