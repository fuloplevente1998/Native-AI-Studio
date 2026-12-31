package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView

/** Only a stationary group may sample the window's decorative scene. Never sample list content. */
internal fun useViewportLens(
    supported: Boolean, optics: Boolean, powerSave: Boolean, decorativeSource: Boolean, resizing: Boolean
): Boolean = supported && optics && !powerSave && decorativeSource && !resizing

@Composable
internal fun Modifier.liquidViewport(
    palette: TrainPilotPalette, shape: Shape, resizing: Boolean = false
): Modifier {
    if (!palette.isLiquidGlass) return this
    val scene = LocalKyantScene.current.forThisWindow()
    val eligible = useViewportLens(
        KyantGlass.active(palette) && LocalView.current.isHardwareAccelerated,
        LocalGlassOpticsEnabled.current, LocalGlassPowerSave.current,
        scene != null && !scene.samplesContent, resizing
    )
    return if (eligible && scene != null) kyantGlass(scene, palette, shape, GlassMaterialRole.Panel)
    else liquidDropMaterial(palette, shape, GlassMaterialRole.Panel, live = false)
}
