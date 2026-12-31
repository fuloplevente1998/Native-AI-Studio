package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Allow for two phone-width cards, the gutter and larger accessibility text.
// The window (not the remaining height over the IME) determines orientation.
internal fun useLandscapePanes(width: Dp, height: Dp, fontScale: Float): Boolean =
    width > height && width >= 680.dp * fontScale.coerceAtLeast(1f)

@Composable
internal fun landscapeWindow(): Boolean {
    val window = LocalConfiguration.current
    return useLandscapePanes(window.screenWidthDp.dp - LocalWorkoutRailInset.current,
        window.screenHeightDp.dp, LocalDensity.current.fontScale)
}

// Use semantic groups for the default order. User-arranged blocks keep their
// reading order down the first pane, then down the second. Editing stays linear.
@Composable
internal fun LandscapeBlocks(
    layout: PageLayoutState?,
    order: List<String>,
    leading: List<String>,
    gap: Dp,
    block: @Composable (String) -> Unit
) {
    if (layout?.draft != null || order.size < 2 || !landscapeWindow()) {
        order.forEach { id -> key(id) { block(id) } }
        return
    }
    val first = if (layout != null && layout.defaults != order) order.take((order.size + 1) / 2)
        else leading.filter { it in order }
    val second = order.filterNot { it in first }
    Row(Modifier.fillMaxWidth().testTag("landscape_${layout?.page ?: "overview"}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (pane in listOf(first, second)) {
            if (pane.isNotEmpty()) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                pane.forEach { id -> key(id) { block(id) } }
            }
        }
    }
}

// Keep caller-owned list state on the pane that handles programmatic scrolling.
// Portrait uses the same LazyColumn, keys, content padding and scroll callbacks.
@Composable
internal fun AdaptiveLazyPage(
    modifier: Modifier,
    contentPadding: PaddingValues,
    verticalArrangement: Arrangement.Vertical,
    state: LazyListState = rememberLazyListState(),
    stateOnRight: Boolean = false,
    alreadyInPane: Boolean = false,
    leading: LazyListScope.() -> Unit,
    trailing: LazyListScope.() -> Unit
) {
    if (alreadyInPane || !landscapeWindow() || LocalTrainPilotInSheet.current) {
        LazyColumn(modifier, state, contentPadding,
            verticalArrangement = verticalArrangement) {
            leading()
            trailing()
        }
        return
    }
    val other = rememberLazyListState()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyColumn(Modifier.weight(1f).testTag("landscape_leading"),
            state = if (stateOnRight) other else state, contentPadding = contentPadding,
            verticalArrangement = verticalArrangement, content = leading)
        LazyColumn(Modifier.weight(1f).testTag("landscape_trailing"),
            state = if (stateOnRight) state else other, contentPadding = contentPadding,
            verticalArrangement = verticalArrangement, content = trailing)
    }
}
