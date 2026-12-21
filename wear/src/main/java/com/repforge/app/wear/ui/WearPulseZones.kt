package com.repforge.app.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

// User input is scoped to the current workout UI. A session peak is not a personal maximum.
internal val LocalZoneLimit = compositionLocalOf<MutableState<String>?> { null }
private val bandColors = listOf(Color(0xffc7cfda), Color(0xff83c7ff), Color(0xff69edc2),
    Color(0xffffd66b), Color(0xffffa260), Color(0xffff8089))

internal fun liveZone(pulse: WearWorkoutPulse, limit: String?): Int? {
    val bpm = pulse.bpm ?: return null
    if (!pulse.live) return null
    return com.repforge.shared.pulseZone(bpm.toDouble(), limit?.toIntOrNull())
}

internal fun zoneColor(zone: Int) = bandColors[zone]

@Composable
internal fun WearZoneControl(limit: MutableState<String>, zone: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 1..5) {
                val color = zoneColor(i)
                Box(Modifier.size(21.dp).background(if (zone == i) color else color.copy(alpha = .16f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text("Z$i", fontSize = 10.sp, color = if (zone == i) Color.Black else color)
                }
            }
        }
        Label(wearText("Saját maxpulzus"), size = 11)
        BasicTextField(value = limit.value, onValueChange = { value ->
            limit.value = value.filter { it in '0'..'9' }.take(3)
        }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(Gold), textStyle = TextStyle(color = White, textAlign = TextAlign.Center, fontSize = 15.sp),
            modifier = Modifier.width(110.dp).height(48.dp).background(Card, CircleShape),
            decorationBox = { input ->
                Box(Modifier.fillMaxSize().padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    if (limit.value.isEmpty()) Label("80–250 bpm", size = 11)
                    input()
                }
            })
        if (limit.value.isNotBlank() && (limit.value.toIntOrNull() ?: 0) !in 80..250) Label("80–250 bpm", size = 11)
    }
}
