package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.trainPilotGlassRim
import com.repforge.app.ui.theme.trainPilotClickable

/**
 * Szöveg nélküli indító / csere kapszula (jóváhagyott mockup). A látható kapszula kisebb, az érintési terület
 * legalább 48 dp. Liquid témában üveg (perem + fény), minden más témában lapos, a téma főszínével.
 */
@Composable
internal fun ExerciseStartCapsule(
    swap: Boolean,
    description: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 46.dp,
    height: Dp = 32.dp
) {
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
            .trainPilotClickable(shape, stretchOnDrag = true, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag)
    ) {
        ExerciseCapsuleFace(swap, width, height, Modifier.testTag("${tag}_visual"))
    }
}

/** Non-interactive face for menu rows where the whole row handles the click. */
@Composable
internal fun ExerciseCapsuleFace(swap: Boolean, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width, height).clip(shape)
            .background(palette.glassControlFill(palette.primary, GlassMaterialRole.Selection))
            .then(if (palette.isLiquidGlass) Modifier.trainPilotGlassRim(palette, shape, GlassMaterialRole.Selection) else Modifier)
    ) {
        Icon(if (swap) Icons.Default.SwapHoriz else Icons.Rounded.PlayArrow, contentDescription = null,
            tint = if (palette.isLiquidGlass) palette.textPrimary else palette.onPrimary,
            modifier = Modifier.size(if (swap) 20.dp else 22.dp))
    }
}
