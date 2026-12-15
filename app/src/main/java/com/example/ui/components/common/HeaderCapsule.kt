package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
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
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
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

/** Every rounded-rectangle request for a button resolves to the app's one capsule form. */
internal fun unifiedButtonShape(requested: Shape): Shape = if (requested is CornerBasedShape) HeaderCapsuleShape else requested

/** V1 icon capsule: flat themes 58x40 dp, Liquid keeps its established 48x28 dp. The touch target is always >= 48 dp tall. */
internal fun iconCapsuleWidth(glass: Boolean): Dp = if (glass) 48.dp else 58.dp
internal fun iconCapsuleHeight(glass: Boolean): Dp = if (glass) 28.dp else 40.dp

/** Framed +/- stepper button, same capsule as the close and add buttons. [filled] = primary action (the +). */
@Composable
internal fun CapsuleStepperButton(
    onClick: () -> Unit,
    icon: ImageVector,
    description: String,
    testTag: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    glow: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val glass = palette.isLiquidGlass
    // FIXES 193: the editor steppers keep the oval but get the marked glow + glossy rim in Liquid.
    val marked = remember(palette) { palette.markedSelectionPaint() }
    val glowing = glow && glass
    TrainPilotIconButton(onClick = onClick,
        modifier = modifier.size(iconCapsuleWidth(glass), 48.dp).testTag(testTag)) {
        Box(Modifier.size(iconCapsuleWidth(glass), iconCapsuleHeight(glass))
            .then(if (glowing) Modifier.markedSelectionSurface(marked, HeaderCapsuleShape, 1.5.dp)
                else Modifier.clip(HeaderCapsuleShape)
                    .background(if (filled) palette.primary else palette.surfaceElevated)
                    .border(1.5.dp, if (filled) palette.primary else palette.cardBorder, HeaderCapsuleShape)),
            contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description,
                tint = if (glowing) marked.onFill else if (filled) palette.onPrimary else palette.textPrimary, modifier = Modifier.size(18.dp))
        }
    }
}
