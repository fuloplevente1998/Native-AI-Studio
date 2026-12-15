package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import kotlinx.coroutines.delay

/** The shared disclosure motion is 220 ms; the card stays on the bounded paint a little longer than that. */
internal const val EXPANDABLE_GLASS_CLOSE_MOTION_MS: Long = 240L

/** Live lens only for a card that is closed and no longer moving. Open or still shrinking = bounded paint. */
internal fun expandableGlassIsLive(expanded: Boolean, settled: Boolean): Boolean = !expanded && settled

/**
 * Glass for a card whose height animates between a compact header and its opened content. A live lens
 * (backdrop sampling and refraction) over that moving area made opening and closing lag; the Home hero
 * (FIXES 192) already avoids it. While [expanded], and during the close motion after it, the card keeps the
 * bounded Panel paint; the settled closed card keeps the normal glass, so its closed look does not change.
 */
@Composable
internal fun Modifier.expandableGlassMaterial(palette: TrainPilotPalette, shape: Shape, expanded: Boolean): Modifier {
    var settled by remember { mutableStateOf(!expanded) }
    LaunchedEffect(expanded) {
        if (expanded) settled = false
        else {
            delay(EXPANDABLE_GLASS_CLOSE_MOTION_MS)
            settled = true
        }
    }
    return if (expandableGlassIsLive(expanded, settled)) trainPilotGlassMaterial(palette, shape)
    else liquidDropMaterial(palette, shape, GlassMaterialRole.Panel, live = false)
}
