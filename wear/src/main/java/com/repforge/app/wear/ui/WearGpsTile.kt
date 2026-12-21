package com.repforge.app.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

internal fun WearWorkout.hasRouteControl() = ownershipProtocol193 == 1 && WearGps193.distance(exercise)

internal fun WearWorkout.canStartRoute() = WearGps193.owns(this) && WearGps193.distance(exercise) &&
    currentSet?.let { !it.done && it.setId.isNotBlank() } == true

@Composable
internal fun WearGpsTile(workout: WearWorkout) {
    val shortcut = LocalGpsShortcut216.current ?: return
    if (!workout.hasRouteControl()) return
    val motion = WearGpsRouteService193.motionState.collectAsState().value
    val code = if (motion?.matches(workout) == true && motion.paused) "paused" else shortcut.state.takeIf { it in listOf("idle","acquiring","recording","paused","stopped",
        "permission","locationOff","storage","unavailable","interrupted","deleted") } ?: "idle"
    val start = shortcut.start?.takeIf { workout.canStartRoute() && code in listOf("idle","stopped","deleted") }
    val symbol = when {
        start != null -> "+"
        code == "recording" -> "●"
        code == "acquiring" -> "…"
        code == "paused" -> "Ⅱ"
        code in listOf("permission","locationOff","storage","unavailable","interrupted") -> "!"
        else -> "›"
    }
    val scale = LocalDensity.current.fontScale.let { it.coerceAtMost(1.15f) / it }
    val accent = if (code == "recording") SaveText else if (symbol == "!") DangerText else Gold
    Column(Modifier.size(48.dp).background(if (code == "recording") SaveTone else Secondary, CircleShape)
        .clickable(role = Role.Button, onClick = start ?: shortcut.open)
        .testTag("wear-gps-shortcut216").semantics {
            contentDescription = "GPS " + WearGpsText193.text(if (start != null) "start" else code)
        }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("GPS", color = accent, fontSize = (11 * scale).sp, lineHeight = (13 * scale).sp, maxLines = 1)
        Text(symbol, color = accent, fontSize = (15 * scale).sp, lineHeight = (16 * scale).sp, maxLines = 1)
    }
}
