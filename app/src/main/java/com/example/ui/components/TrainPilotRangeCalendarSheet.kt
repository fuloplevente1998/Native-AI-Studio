package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassStateTile
import com.example.ui.theme.overlayRoleRim
import com.example.ui.theme.programDaySelectionAccent
import com.example.ui.screens.calendarDayAppearance
import com.example.ui.screens.calendarDayColumnGap
import com.example.ui.screens.calendarDayFrame
import com.example.ui.screens.calendarDayRowGap
import com.example.ui.screens.calendarDayShape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable
import java.time.LocalDate
import java.time.YearMonth

/**
 * Shared period picker of the journal (Progress → Log) and the Health journal: a bottom sheet with
 * two emphasized actions (Today, Clear filter), a Monday-first month grid that always has 6 rows
 * (constant height), sideways swipe to change month, two taps = interval, and a Done button.
 * Cells share the width, so every weekday fits on narrow phones.
 */
@Composable
fun TrainPilotRangeCalendarSheet(
    tagPrefix: String,
    title: String,
    monthTitle: String,
    hint: String,
    weekdayHeaders: List<String>,
    month: YearMonth,
    start: LocalDate?,
    end: LocalDate?,
    today: LocalDate,
    hasMark: (LocalDate) -> Boolean,
    todayLabel: String,
    clearLabel: String,
    doneLabel: String,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val primaryActionFill = if (palette.isLiquidGlass)
        palette.glassStateTile(programDaySelectionAccent, palette.primary, strong = true) else palette.primary
    val primaryActionText = if (palette.isLiquidGlass) palette.textPrimary else palette.onPrimary
    val rangeMin = if (start != null && end != null) minOf(start, end) else start
    val rangeMax = if (start != null && end != null) maxOf(start, end) else start
    TrainPilotScreenSheet(onDismiss = onDismiss, testTag = "${tagPrefix}_calendar_sheet") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .pointerInput(month) {
                    val threshold = 56.dp.toPx()
                    var dragX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragX = 0f },
                        onDragCancel = { dragX = 0f },
                        onDragEnd = {
                            if (dragX <= -threshold) onMonthChange(month.plusMonths(1))
                            else if (dragX >= threshold) onMonthChange(month.minusMonths(1))
                            dragX = 0f
                        },
                        onHorizontalDrag = { change, amount -> change.consume(); dragX += amount }
                    )
                }
                .testTag("${tagPrefix}_calendar_swipe_area"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.example.ui.components.TrainPilotSheetTitleFrame {
                Column(Modifier.fillMaxWidth().testTag("${tagPrefix}_interval_calendar_header")) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text(monthTitle, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    Text(hint, style = MaterialTheme.typography.labelSmall, color = palette.primary)
                }
            }
            // Emphasized actions: Today = filled primary, Clear = red tonal (2772).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val shape = SoftShape(12.dp)
                Surface(shape = shape, color = primaryActionFill, modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    .overlayRoleRim(palette, shape, GlassMaterialRole.Selection)
                    .trainPilotClickable(shape, stretchOnDrag = true) { onToday() }.testTag("${tagPrefix}_jump_today_button")) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Today, null, tint = primaryActionText, modifier = Modifier.size(18.dp))
                        Text(" $todayLabel", color = primaryActionText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(shape = shape, color = palette.glassStateTile(palette.danger, palette.danger.copy(alpha = 0.12f)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    .overlayRoleRim(palette, shape, GlassMaterialRole.Button)
                    .trainPilotBorder(1.5.dp, palette.danger.copy(alpha = 0.45f), shape)
                    .trainPilotClickable(shape, stretchOnDrag = true) { onClear() }.testTag("${tagPrefix}_clear_filter_button")) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Close, null, tint = palette.danger, modifier = Modifier.size(18.dp))
                        Text(" $clearLabel", color = palette.danger, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge,
                            maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(calendarDayColumnGap)) {
                weekdayHeaders.forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.textSecondary,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            val offset = month.atDay(1).dayOfWeek.value - 1
            Column(verticalArrangement = Arrangement.spacedBy(calendarDayRowGap)) {
                for (row in 0..5) {
                    Row(Modifier.fillMaxWidth().testTag("${tagPrefix}_calendar_week_$row"), horizontalArrangement = Arrangement.spacedBy(calendarDayColumnGap)) {
                        for (col in 0..6) {
                            val dayNum = row * 7 + col - offset + 1
                            if (dayNum !in 1..month.lengthOfMonth()) {
                                Spacer(Modifier.weight(1f).height(44.dp))
                            } else {
                                val date = month.atDay(dayNum)
                                val isEdge = date == start || date == end
                                val inRange = rangeMin != null && rangeMax != null && date in rangeMin..rangeMax
                                val isToday = date == today
                                val style = calendarDayAppearance(
                                    palette, selected = isEdge, today = isToday, planned = false,
                                    rangePicker = true, rangeInterior = inRange && !isEdge
                                )
                                val foreground = if (isEdge) primaryActionText else palette.textPrimary
                                Surface(
                                    shape = calendarDayShape,
                                    color = style.fill,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                        .calendarDayFrame(palette, style, isEdge, isToday)
                                        .semantics {
                                            selected = isEdge || inRange
                                            if (isToday) stateDescription = todayLabel
                                        }
                                        .testTag("${tagPrefix}_calendar_day_$dayNum")
                                        .trainPilotClickable(calendarDayShape) { onDayClick(date) }
                                ) {
                                    Row(
                                        Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TrainPilotFitText("$dayNum", modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDecoration = if (style.underlineToday) TextDecoration.Underline else TextDecoration.None
                                            ),
                                            minSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = foreground)
                                        if (hasMark(date)) Box(Modifier.size(4.dp).clip(CircleShape)
                                            .background(if (isEdge) foreground else palette.primary))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            com.repforge.app.ui.theme.TrainPilotButton(
                onClick = onDismiss,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = primaryActionFill, contentColor = primaryActionText),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${tagPrefix}_calendar_done")
            ) { Text(doneLabel, fontWeight = FontWeight.Bold) }
        }
    }
}
