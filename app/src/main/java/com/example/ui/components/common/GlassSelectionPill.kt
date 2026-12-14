package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.ui.theme.GlassContrast
import com.example.ui.theme.GlassOptics
import com.example.ui.theme.LocalGlassOpticsEnabled
import com.example.ui.theme.LocalGlassPowerSave
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.GlassMotion
import com.example.ui.theme.GlassControlDrag
import com.example.ui.theme.glassDragTransform
import com.example.ui.theme.glassDragStretch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.theme.glassHeaderControl
import com.example.ui.theme.rememberGlassMotionEnabled
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One retained track. Local rows report row coordinates; the global header reports root
 * coordinates so a single drop can move between differently sized rows. */
@Stable
internal class GlassPillTrack(val commonCoordinates: Boolean = false) {
    val drag = GlassControlDrag()
    // The host can own the motion state above a measured/subcomposed header.
    internal val left = Animatable(0f)
    internal val right = Animatable(0f)
    internal val top = Animatable(0f)
    internal val bottom = Animatable(0f)
    internal var origin by mutableStateOf(Offset.Zero)
    internal val verticalBounds = mutableStateMapOf<Int, Pair<Float, Float>>()
    internal val rowBounds = mutableStateMapOf<Int, Rect>()
    internal var placed by mutableStateOf(false)
    internal val bounds = mutableStateMapOf<Int, Pair<Float, Float>>()
}

/** Signed reflection displacement, constrained to the moving pill and zero at rest. */
internal fun pillReflection(remaining: Float, drag: Float, width: Float, enabled: Boolean): Float {
    if (!enabled || width <= 0f) return 0f
    val movement = (remaining / (width * .65f) + drag / (width * .12f)).coerceIn(-1f, 1f)
    return movement * (2f - kotlin.math.abs(movement))
}

/** The common header owns the coordinate origin, independent of either row's padding. */
internal fun Modifier.glassPillHost(track: GlassPillTrack?): Modifier =
    if (track == null) this else onGloballyPositioned { track.origin = it.positionInRoot() }

/** Reports the actual, unpadded item bounds; local tracks keep their original row coordinates. */
internal fun Modifier.glassPillSlot(track: GlassPillTrack?, index: Int): Modifier = when {
    track == null || index < 0 -> this
    track.commonCoordinates -> onGloballyPositioned { coordinates ->
        val p = coordinates.positionInRoot()
        val x = p.x to p.x + coordinates.size.width
        val y = p.y to p.y + coordinates.size.height
        if (track.bounds[index] != x) track.bounds[index] = x
        if (track.verticalBounds[index] != y) track.verticalBounds[index] = y
    }
    else -> onPlaced { coordinates ->
        val left = coordinates.positionInParent().x
        val bounds = left to left + coordinates.size.width
        if (track.bounds[index] != bounds) track.bounds[index] = bounds
    }
}

/** Row backgrounds are separate siblings beneath the one travelling drop and sharp labels. */
internal fun Modifier.glassPillRow(track: GlassPillTrack, row: Int): Modifier =
    onGloballyPositioned { coordinates ->
        val p = coordinates.positionInRoot()
        val rect = Rect(p.x, p.y, p.x + coordinates.size.width, p.y + coordinates.size.height)
        if (track.rowBounds[row] != rect) track.rowBounds[row] = rect
    }

@Composable
internal fun BoxScope.GlassPillRowBackground(
    track: GlassPillTrack, row: Int, shape: Shape, palette: TrainPilotPalette
) {
    val rect = track.rowBounds[row] ?: return
    Box(Modifier.matchParentSize().layout { measurable, constraints ->
        val p = measurable.measure(Constraints.fixed(rect.width.roundToInt().coerceAtLeast(0),
            rect.height.roundToInt().coerceAtLeast(0)))
        layout(constraints.maxWidth, constraints.maxHeight) {
            p.place((rect.left - track.origin.x).roundToInt(), (rect.top - track.origin.y).roundToInt())
        }
    }.glassHeaderControl(palette, shape, GlassMaterialRole.Navigation).testTag("glass_pill_row_background_$row"))
}

/** Own the travel coroutine at the same lifetime as the retained track, not a subcomposed header. */
@Composable
internal fun GlassPillTrackMotion(track: GlassPillTrack, selectedIndex: Int) {
    val target = track.bounds[selectedIndex]
    val vertical = track.verticalBounds[selectedIndex]
    val motion = rememberGlassMotionEnabled() && !LocalGlassPowerSave.current
    val left = track.left
    val right = track.right
    LaunchedEffect(target, vertical, motion) {
        val (toLeft, toRight) = target ?: return@LaunchedEffect
        if (track.commonCoordinates && vertical == null) return@LaunchedEffect
        if (!GlassMotion.animateTravel(motion, track.placed)) {
            left.snapTo(toLeft)
            right.snapTo(toRight)
            if (vertical != null) {
                track.top.snapTo(vertical.first)
                track.bottom.snapTo(vertical.second)
            }
            track.placed = true
            return@LaunchedEffect
        }
        val towardsEnd = toLeft + toRight > left.value + right.value
        launch { left.animateTo(toLeft, spring(GlassMotion.EDGE_DAMPING, GlassMotion.edgeStiffness(leading = !towardsEnd))) }
        launch { right.animateTo(toRight, spring(GlassMotion.EDGE_DAMPING, GlassMotion.edgeStiffness(leading = towardsEnd))) }
        if (vertical != null) {
            val (toTop, toBottom) = vertical
            val down = toTop + toBottom > track.top.value + track.bottom.value
            launch { track.top.animateTo(toTop, spring(GlassMotion.EDGE_DAMPING, GlassMotion.edgeStiffness(leading = !down))) }
            launch { track.bottom.animateTo(toBottom, spring(GlassMotion.EDGE_DAMPING, GlassMotion.edgeStiffness(leading = down))) }
        }
    }
}

/**
 * One glass selection pill shared by a row of items. Its two edges ride separate springs: the
 * edge facing the travel direction is stiffer, the trailing one follows, so the pill stretches
 * and slightly squashes like a drop of liquid, then settles. Reduced motion: it jumps.
 * Must be the first child of the Box that also holds the item row (drawn behind the labels).
 */
@Composable
internal fun BoxScope.GlassSelectionPill(
    track: GlassPillTrack,
    selectedIndex: Int,
    shape: Shape,
    palette: TrainPilotPalette,
    @Suppress("UNUSED_PARAMETER") outline: Color,
    driveMotion: Boolean = true
) {
    if (driveMotion) GlassPillTrackMotion(track, selectedIndex)
    val target = track.bounds[selectedIndex]
    val vertical = track.verticalBounds[selectedIndex]
    val motion = rememberGlassMotionEnabled() && !LocalGlassPowerSave.current
    val dragProgress = animateFloatAsState(if (motion && track.drag.held) 1f else 0f,
        spring(dampingRatio = .62f, stiffness = 520f), label = "Liquid navigation touch")
    val left = track.left
    val right = track.right

    if (target == null || !track.placed || (track.commonCoordinates && vertical == null)) return
    val restWidth = target.second - target.first
    val restHeight = vertical?.let { it.second - it.first }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val reflect = motion && LocalGlassOpticsEnabled.current && !LocalGlassPowerSave.current &&
        lifecycle.isAtLeast(Lifecycle.State.STARTED)
    val reflection = if (reflect) Modifier.drawWithCache {
        // The brush is retained per draw size. Moving the highlight only changes its
        // position and alpha, with no additional backdrop capture or clock.
        val radius = size.height * .62f
        val tint = GlassContrast.limit(palette.primary, GlassOptics.SURFACE_LUMA_MAX - .006f)
        val light = Brush.radialGradient(listOf(tint, tint.copy(alpha = 0f)), Offset.Zero,
            radius.coerceAtLeast(1f))
        onDrawWithContent {
            drawContent()
            val remaining = (target.first + target.second - left.value - right.value) * .5f
            val drag = glassDragTransform(track.drag.offset, 4.dp.toPx(), dragProgress.value).x
            val direction = pillReflection(remaining, drag, restWidth, enabled = true)
            val verticalDirection = if (vertical != null && restHeight != null)
                pillReflection((vertical.first + vertical.second - track.top.value - track.bottom.value) * .5f,
                    glassDragTransform(track.drag.offset, 4.dp.toPx(), dragProgress.value).y,
                    restHeight, enabled = true) else 0f
            val intensity = maxOf(kotlin.math.abs(direction), kotlin.math.abs(verticalDirection))
            if (intensity > 0f) {
                translate(size.width * (.5f + .32f * direction),
                    size.height * (if (verticalDirection == 0f) .13f else .5f + .32f * verticalDirection)) {
                    drawCircle(light, radius, center = Offset.Zero, alpha = intensity * .22f)
                }
            }
        }
    } else Modifier
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val start = left.value
                val end = maxOf(right.value, start)
                val common = track.commonCoordinates
                val y = if (common) track.top.value else 0f
                val height = if (common) (track.bottom.value - y).roundToInt().coerceAtLeast(0) else constraints.maxHeight
                val placeable = measurable.measure(Constraints.fixed((end - start).roundToInt().coerceAtLeast(0), height))
                val x = start - if (common) track.origin.x else 0f
                val offsetY = y - if (common) track.origin.y else 0f
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x.roundToInt(), offsetY.roundToInt()) }
            }
            .graphicsLayer {
                val travel = glassDragTransform(track.drag.offset, 4.dp.toPx(), if (motion) dragProgress.value else 0f)
                translationX = travel.x
                translationY = travel.y
                scaleX = (if (motion && restHeight != null) GlassMotion.squash(track.bottom.value - track.top.value, restHeight) else 1f) +
                    glassDragStretch(travel.x, restWidth)
                scaleY = if (motion) GlassMotion.squash(right.value - left.value, restWidth) +
                    glassDragStretch(travel.y, size.height) else 1f
            }
            .clip(shape)
            .then(reflection)
            .glassHeaderControl(palette, shape, GlassMaterialRole.Selection)
            .testTag("glass_selection_pill")
    )
}
