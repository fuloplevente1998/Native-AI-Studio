package com.repforge.app.wear

import android.view.ViewConfiguration
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.rotary.onPreRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal val wearMainRoutes = listOf("home", "journal", "metrics", "calendar")

internal fun wearAdjacentMainRoute(route: String?, direction: Int): String? {
    val index = wearMainRoutes.indexOf(route)
    if (index < 0 || direction !in listOf(-1, 1)) return null
    return wearMainRoutes.getOrNull(index + direction)
}

/** The outgoing screen is never retained; live workout/lock and power-save paths snap. */
internal fun wearPageTravel(previous: String?, next: String?, allowed: Boolean): Int? {
    if (!allowed || previous == null || next == null || previous == next) return null
    val from = wearMainRoutes.indexOf(previous)
    val to = wearMainRoutes.indexOf(next)
    return if (from >= 0 && to >= 0) if (to > from) 1 else -1 else 0
}

@Composable
internal fun WearMainNavigation(
    route: String?,
    onPage: (String) -> Unit,
    screenRoute: String? = route,
    allowMotion: Boolean = true,
    content: @Composable () -> Unit,
) {
    val index = wearMainRoutes.indexOf(route)
    val currentOnPage = rememberUpdatedState(onPage)
    val theme = LocalWearHomeTheme.current
    val context = LocalContext.current
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val previousScreen = remember { androidx.compose.runtime.mutableStateOf(screenRoute) }
    val motionAllowed = allowMotion && windowFocused &&
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f &&
        context.getSystemService(PowerManager::class.java)?.isPowerSaveMode != true
    val direction = remember(screenRoute) { wearPageTravel(previousScreen.value, screenRoute, motionAllowed) }
    val travel = remember(screenRoute) { Animatable(if (direction == null) 1f else 0f) }
    SideEffect { previousScreen.value = screenRoute }
    LaunchedEffect(travel, motionAllowed) {
        if (!motionAllowed || direction == null) travel.snapTo(1f)
        else travel.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
    }
    val focus = remember { FocusRequester() }
    val rotary = remember(route) { WearRotaryEditor212() }
    val pixelsPerDetent = remember(context) { ViewConfiguration.get(context).scaledVerticalScrollFactor }
    val rotaryModifier = if (index < 0) Modifier else Modifier
        .focusRequester(focus)
        .onPreRotaryScrollEvent { event ->
            if (!windowFocused) false
            else {
                val steps = rotary.steps(event.verticalScrollPixels, pixelsPerDetent)
                if (steps != 0) wearAdjacentMainRoute(route, if (steps > 0) 1 else -1)?.let { currentOnPage.value(it) }
                true
            }
        }.focusable()
    LaunchedEffect(route, windowFocused) {
        rotary.reset()
        if (index >= 0 && windowFocused) focus.requestFocus()
    }
    val gesture = if (index < 0) Modifier else Modifier.pointerInput(route) {
        awaitEachGesture {
            // Taps and vertical drags are never consumed here. The system back direction keeps its
            // left edge band; a leftward drag may start anywhere but the physical rim (#367 3.7/3.8).
            val down = awaitFirstDown(requireUnconsumed = false)
            val pixels = density
            val widthPx = size.width.toFloat()
            val backEdge = WEAR_SWIPE_BACK_EDGE_DP * pixels
            val rim = WEAR_SWIPE_RIM_DP * pixels
            // Total travel from the touch-down point (the touch slop counts as travelled).
            var endX = down.position.x
            var endY = down.position.y
            // Direction decided once, when the slop is crossed and the gesture is claimed.
            var decided = 0
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                val direction = if (over < 0) 1 else -1
                if (wearAdjacentMainRoute(route, direction) != null &&
                    wearSwipeMayStart(down.position.x, widthPx, over, backEdge, rim)) {
                    decided = direction
                    tracker.addPosition(change.uptimeMillis, change.position)
                    endX = change.position.x
                    endY = change.position.y
                    change.consume()
                }
            } ?: return@awaitEachGesture
            val completed = horizontalDrag(slop.id) { change ->
                tracker.addPosition(change.uptimeMillis, change.position)
                endX = change.position.x
                endY = change.position.y
                change.consume()
            }
            val distance = endX - down.position.x
            val committed = if (completed) wearSwipePageDirection(decided, distance / pixels,
                (endY - down.position.y) / pixels, tracker.calculateVelocity().x / pixels) else 0
            if (committed != 0) wearAdjacentMainRoute(route, committed)?.let { currentOnPage.value(it) }
        }
    }
    Box(Modifier.fillMaxSize().background(theme.backgroundColor).then(rotaryModifier).then(gesture)) {
        Box(Modifier.fillMaxSize().padding(bottom = if (index >= 0) 10.dp else 0.dp)
            .then(if (motionAllowed && direction != null && travel.value < 1f)
                Modifier.graphicsLayer {
                    val progress = travel.value
                    alpha = .86f + .14f * progress
                    translationX = (direction ?: 0) * 12.dp.toPx() * (1f - progress)
                } else Modifier)) {
            content()
        }
        if (index >= 0) {
            val pageNames = listOf("home", "journal", "metrics", "calendar")
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                    .testTag("wear-main-page-indicator")
                    .semantics { contentDescription = "${WearMenu216.text(pageNames[index])} · ${index + 1}/4" },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(wearMainRoutes.size) { page ->
                    Box(Modifier.width(if (page == index) 12.dp else 5.dp).height(5.dp).background(
                        if (page == index) theme.accentColor else theme.outlineColor,
                        CircleShape,
                    ))
                }
            }
        }
    }
}
