package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * FIXES 198: a planned date line ("Holnap, 08:30") with a themed line calendar icon instead of the
 * colour 📅 emoji. The cycle line keeps its own "↻" symbol and gets no icon. The test tag stays on
 * the text, so its exact wording remains checkable.
 */
@Composable
internal fun PlannedDateLineText(
    text: String,
    timing: HomePlanTiming,
    style: TextStyle,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 2
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (timing != HomePlanTiming.CYCLE) Icon(Icons.Outlined.CalendarToday, contentDescription = null,
            tint = color, modifier = Modifier.size(14.dp))
        Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag))
    }
}
