package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.ThemeSelectionColors
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable

/** Capsule form of the flat-theme header controls (Liquid themes already use it). */
internal val HeaderCapsuleShape = RoundedCornerShape(50)

/** Visible capsule height, 5% under the 48 dp touch target. The touch target itself stays 48 dp. */
internal val HeaderCapsuleHeight: Dp = 46.dp

/** Warm gradient for the active header control: a lighter top over the theme's selection surface. */
internal fun activeCapsuleBrush(selection: ThemeSelectionColors): Brush =
    Brush.verticalGradient(listOf(lerp(selection.surface, Color.White, 0.12f), selection.surface))

/**
 * Icon-only header button for flat themes: a 48 dp touch target (the tagged node) holding a 46 dp capsule.
 * [enabled] only dims it; the tap is still delivered (the ✎ explains why a page has no layout editing).
 */
@Composable
internal fun FlatHeaderIconButton(
    icon: ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val selection = remember(palette) { palette.selectionColors() }
    Box(
        modifier = modifier.size(48.dp).alpha(if (dimmed) 0.4f else 1f)
            .trainPilotClickable(HeaderCapsuleShape) { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = HeaderCapsuleShape,
            color = if (active) Color.Transparent else palette.surfaceElevated,
            modifier = Modifier.fillMaxWidth().height(HeaderCapsuleHeight)
                .then(if (active) Modifier.background(activeCapsuleBrush(selection), HeaderCapsuleShape) else Modifier)
                .trainPilotBorder(if (active) 1.5.dp else 1.dp, if (active) selection.border else palette.cardBorder, HeaderCapsuleShape)
        ) {
            Box(Modifier.fillMaxWidth().height(HeaderCapsuleHeight), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = description,
                    tint = if (active) selection.foreground else palette.textPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
