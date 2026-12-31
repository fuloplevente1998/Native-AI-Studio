package com.example.ui.components
import com.example.ui.theme.liquidWindowMaterial
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassScene
import com.example.ui.theme.LocalKyantScene
import com.example.ui.theme.LocalKyantHeader
import com.example.ui.theme.LocalPinnedGlassChrome
import com.example.ui.theme.KyantGlass
import com.example.ui.theme.KyantSceneBackground
import com.example.ui.theme.rememberKyantSceneBackdrop
import com.example.ui.theme.rememberKyantScene
import com.example.ui.theme.freezeSheetScene
import com.example.ui.theme.drawGlassSceneCompose
import com.example.ui.theme.sheetSceneOpacity
import com.example.ui.theme.sheetSceneLumaCap
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.clip
import com.example.ui.theme.LocalGlassOverlay
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalGlassOpticsEnabled
import com.example.ui.theme.LocalGlassPowerSave
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.sheetUsesGlass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.collapse
import androidx.compose.material3.SheetValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.example.ui.theme.LocalTrainPilotPalette
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.repforge.app.ui.theme.TrainPilotFrames

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrainPilotModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    containerColor: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = contentColorFor(containerColor),
    outlineColor: Color = contentColor,
    dragHandle: @Composable (() -> Unit)? = {
        val p = LocalTrainPilotPalette.current
        if (p.isLiquidGlass) BottomSheetDefaults.DragHandle(color = p.cardBorder)
        else BottomSheetDefaults.DragHandle()
    },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    @Suppress("UNUSED_PARAMETER") staticGlass: Boolean = false,
    cacheFrozenScene: Boolean = false,
    /** 1.7.5: a floating sheet keeps the 12 dp page margin and a 26 dp corner on all sides. */
    floating: Boolean = false,
    wideLibrary: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = if (floating) com.repforge.app.ui.theme.SoftShape(26.dp) else BottomSheetDefaults.ExpandedShape
    val palette = LocalTrainPilotPalette.current
    // Only the frozen scene is composited over the actual parent window.
    val customPaint = palette.customCardPaint != null && containerColor == palette.surface
    val glass = sheetUsesGlass(palette, containerColor)
    val parentScene = LocalGlassScene.current
    // Pause the parent drift; inherit its scene parameters, never pixels of another window.
    if (glass && parentScene != null) {
        DisposableEffect(parentScene) {
            parentScene.sheetOpened()
            onDispose { parentScene.sheetClosed() }
        }
    }
    val scope = rememberCoroutineScope()
    val fill = if (glass) Color.Transparent else if (customPaint) palette.background else containerColor
    // Material owns measurement, anchors, drag and settling; the background alone is translucent.
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = if (floating) modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp) else modifier,
        sheetState = sheetState,
        sheetMaxWidth = if (wideLibrary) 960.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = shape,
        containerColor = fill,
        tonalElevation = androidx.compose.ui.unit.Dp(0f),
        contentColor = contentColor,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        val frozen = if (glass) remember(parentScene, parentScene?.image) { freezeSheetScene(parentScene) } else null
        val cap = sheetSceneLumaCap(palette.glassClarity)
        // Static scene layer is reused by the one opt-in local scrolling capture, if present.
        // A bundled bitmap is already frozen. Reuse its window-local layer for the
        // journal/library frame instead of recording a second copy of the sheet.
        val sharedWallpaper = frozen?.bundledWallpaper == true && frozen.image != null &&
            androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated
        val awaitingWallpaper = frozen?.image == null &&
            (frozen?.bundledWallpaper == true || com.example.ui.theme.liquidWallpaperResource(palette.key) != null)
        val layer = if (glass && !awaitingWallpaper && (!cacheFrozenScene || sharedWallpaper) && KyantGlass.active(palette) &&
            LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current)
            rememberKyantSceneBackdrop(palette, frozen, cap) else null
        val scene = if (layer != null) rememberKyantScene(layer) else null
        CompositionLocalProvider(
            LocalGlassScene provides (frozen ?: parentScene),
            LocalKyantScene provides scene,
            LocalKyantHeader provides null,
            LocalPinnedGlassChrome provides null,
            LocalGlassOverlay provides glass,
            LocalTrainPilotSheetMotion provides true
        ) {
            Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
            if (glass) {
                val background = Modifier.matchParentSize().clip(shape)
                    .graphicsLayer { alpha = sheetSceneOpacity(palette.glassClarity) }
                if (awaitingWallpaper) {
                    // A wallpaper that has not decoded yet uses this palette's glass surface.
                    Box(background.liquidWindowMaterial(palette, shape))
                } else if (cacheFrozenScene && layer == null) {
                    // One display list, owned by this sheet. A size / palette / frozen source
                    // change invalidates drawWithCache; scrolling children never rerecord it.
                    val cachedLayer = rememberGraphicsLayer()
                    Box(background.drawWithCache {
                        var recorded = false
                        onDrawBehind {
                            var hardware = false
                            drawIntoCanvas { hardware = it.nativeCanvas.isHardwareAccelerated }
                            if (hardware) {
                                if (!recorded) {
                                    cachedLayer.record(this, layoutDirection, androidx.compose.ui.unit.IntSize(
                                        size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))) {
                                        drawGlassSceneCompose(palette, frozen, Offset.Zero,
                                            size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f), cap)
                                    }
                                    recorded = true
                                }
                                drawLayer(cachedLayer)
                            } else drawGlassSceneCompose(palette, frozen, Offset.Zero,
                                size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f), cap)
                        }
                    })
                } else if (layer != null) KyantSceneBackground(layer, background)
                else Box(background.drawWithCache {
                    onDrawBehind {
                        drawGlassSceneCompose(palette, frozen, Offset.Zero,
                            size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f), cap)
                    }
                })
            }
            Column(
                modifier = Modifier.fillMaxWidth()
                    .then(if (customPaint && !palette.isLiquidGlass) Modifier.background(palette.pageBrush).background(palette.cardPaint) else Modifier)
                    .then(if (glass && LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current)
                        Modifier.trainPilotGlassRim(palette, shape, GlassMaterialRole.Overlay) else Modifier)
                    .drawWithCache {
                        val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
                        val color = outlineColor.copy(alpha = outlineColor.alpha * 0.22f)
                        val framed = !com.repforge.app.ui.theme.liquidGlassDropsFrame(palette, outlineColor)
                        val stroke = Stroke(width = TrainPilotFrames.pageWidth.toPx() * 2f)
                        onDrawWithContent {
                            drawContent()
                            if (glass || framed) clipPath(path) {
                                drawPath(path, if (glass) palette.cardBorder.copy(alpha = .40f) else color, style = stroke)
                            }
                        }
                    }
                    .windowInsetsPadding(contentWindowInsets().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            ) {
                // A fixed handle inside the paint surface needs no separate size observer.
                if (dragHandle != null) {
                    Box(Modifier.fillMaxWidth().semantics {
                        dismiss {
                            scope.launch { sheetState.hide(); if (!sheetState.isVisible) onDismissRequest() }
                            true
                        }
                        if (sheetState.currentValue == SheetValue.PartiallyExpanded) {
                            expand { scope.launch { sheetState.expand() }; true }
                        } else if (sheetState.hasPartiallyExpandedState) {
                            collapse { scope.launch { sheetState.partialExpand() }; true }
                        }
                    }, contentAlignment = Alignment.Center) { dragHandle() }
                }
                content()
            }
            }
        }
    }
}
