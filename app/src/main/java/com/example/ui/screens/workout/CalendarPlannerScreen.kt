package com.example.ui.screens

import com.repforge.app.localization.I18nOverlay
import com.repforge.app.ui.theme.TrainPilotIconButtonShape
import com.example.ui.components.TrainPilotIconButton

import com.example.ui.theme.liquidDropMaterial
import com.example.model.StudioCalendarDates
import com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton

import com.example.ui.theme.glassCardFill
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassTile
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassRim
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import com.repforge.app.ui.theme.trainPilotClickable
import com.example.ui.components.TrainPilotAlertDialog as AlertDialog

import com.repforge.app.ui.theme.TrainPilotCardSpacing

import com.repforge.app.ui.theme.TrainPilotOutlinedButton

import com.repforge.app.ui.theme.TrainPilotFrames

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.components.StudioAdaptiveControlRow
import com.example.ui.components.useLandscapePanes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalendarEventStatus
import com.example.model.AppLanguage
import com.example.model.SubScreen
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState

internal val calendarDurationOptions = (15..240 step 15).map(Int::toString)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarPlannerScreen(
    state: TrainPilotUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onOpenReplanModal: (Boolean) -> Unit,
    onApplyReplan: (String, String, String) -> Unit,
    onOpenWorkoutDetail: (String) -> Unit = {},
    onUpdatePlanningParams: (String, String, String, String, Int, Int) -> Unit = { _, _, _, _, _, _ -> },
    onPlanMonthlyWorkouts: () -> Unit = {},
    onModifyCalendarEvent: (String, String, String, String, Int) -> Unit = { _, _, _, _, _ -> },
    onMoveCalendarEvent: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    onDeleteCalendarEvent: (String) -> Unit = {},
    onAddPlannedWorkoutOnDay: (Int, String, String, Int) -> Unit = { _, _, _, _ -> },
    onUndoCalendarAction: () -> Unit = {},
    onSelectMonth: (String) -> Unit = {},
    onActivateProgram: (String) -> Unit = {},
    onRequestClearCalendar: () -> Unit = {},
    onConfirmClearCalendar: () -> Unit = {},
    onCancelClearCalendar: () -> Unit = {},
    onStartPlannedWorkout: ((String) -> Unit)? = null
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val today = com.example.ui.components.rememberToday()
    val displayedYearMonth = java.time.YearMonth.parse(state.calendarYearMonth)

    val huMonthNames = when (state.language) {
        com.example.model.AppLanguage.HU -> listOf("Január", "Február", "Március", "Április", "Május", "Június", "Július", "Augusztus", "Szeptember", "Október", "November", "December")
        com.example.model.AppLanguage.EN -> listOf(I18nOverlay.en("January"), I18nOverlay.en("February"), I18nOverlay.en("March"), I18nOverlay.en("April"), I18nOverlay.en("May"), I18nOverlay.en("June"), I18nOverlay.en("July"), I18nOverlay.en("August"), I18nOverlay.en("September"), I18nOverlay.en("October"), I18nOverlay.en("November"), I18nOverlay.en("December"))
        com.example.model.AppLanguage.DE -> listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
        com.example.model.AppLanguage.RO -> listOf("Ianuarie", "Februarie", "Martie", "Aprilie", "Mai", "Iunie", "Iulie", "August", "Septembrie", "Octombrie", "Noiembrie", "Decembrie")
    }
    val monthHeaderText = if (state.language == AppLanguage.HU) {
        "${displayedYearMonth.year}. ${huMonthNames[displayedYearMonth.monthValue - 1]}"
    } else {
        displayedYearMonth.format(java.time.format.DateTimeFormatter.ofPattern("LLLL yyyy",
            java.util.Locale.forLanguageTag(state.language.code)))
    }
    var openedDay by rememberSaveable(state.calendarYearMonth) { mutableStateOf<Int?>(null) }
    val selectedDay = openedDay ?: state.selectedCalendarDay
    val dayEvents = state.calendarEvents.filter { it.dayOfMonth == selectedDay && it.dateIso.startsWith(displayedYearMonth.toString()) }
    val activeProgram = state.programs.firstOrNull { it.isActive } ?: state.programs.firstOrNull()
    val activeProgramTitle = activeProgram?.localizedName(state.language) ?: trW(state.language, "Otthoni A/B (személyre szabott)", "Home A/B (personalized)", "Zuhause A/B (personalisiert)", "Acasă A/B (personalizat)")

    var editingEventId by rememberSaveable(state.calendarYearMonth) { mutableStateOf<String?>(null) }
    var movingEventId by rememberSaveable(state.calendarYearMonth) { mutableStateOf<String?>(null) }
    var activeFieldDialog by remember { mutableStateOf<String?>(null) }

    val localizeCadenceLabel: (String) -> String = { raw ->
        when {
            raw.contains("Minden második", ignoreCase = true) -> trW(state.language, "Minden második nap", "Every second day", "Jeden zweiten Tag", "La fiecare două zile")
            raw.contains("Heti 3", ignoreCase = true) -> trW(state.language, "Heti 3 nap (H-Sze-P)", "3 days/week (M-W-F)", "3 Tage/Woche (Mo-Mi-Fr)", "3 zile/săpt. (L-Mi-V)")
            raw.contains("Heti 4", ignoreCase = true) -> trW(state.language, "Heti 4 nap", "4 days/week", "4 Tage/Woche", "4 zile/săpt.")
            raw.contains("Minden nap", ignoreCase = true) -> trW(state.language, "Minden nap", "Every day", "Jeden Tag", "În fiecare zi")
            else -> raw
        }
    }
    val localizeFirstDayLabel: (String) -> String = { raw ->
        when {
            raw.contains("Automatikus", ignoreCase = true) -> trW(state.language, "Automatikus", "Automatic", "Automatisch", "Automat")
            raw.contains("B", ignoreCase = true) -> trW(state.language, "B nap", "Day B", "Tag B", "Ziua B")
            else -> trW(state.language, "A nap", "Day A", "Tag A", "Ziua A")
        }
    }

    // 1. Modify Event Dialog
    editingEventId?.let { id -> state.calendarEvents.firstOrNull { it.id == id } }?.let { ev ->
        var splitSel by rememberSaveable(ev.id) { mutableStateOf(ev.splitBadge) }
        var timeSel by rememberSaveable(ev.id) { mutableStateOf(ev.timeLabel) }
        var durSel by rememberSaveable(ev.id) { mutableIntStateOf(ev.durationMinutes) }
        com.example.ui.components.TrainPilotFormSheet(
            onDismissRequest = { editingEventId = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            title = {
                Text(
                    text = trW(
                        state.language,
                        "Edzésnap módosítása (${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${ev.dayOfMonth}.)",
                        "Edit workout day (${displayedYearMonth.year}-${displayedYearMonth.monthValue.toString().padStart(2, '0')}-${ev.dayOfMonth.toString().padStart(2, '0')})",
                        "Trainingstag bearbeiten (${ev.dayOfMonth.toString().padStart(2, '0')}.${displayedYearMonth.monthValue.toString().padStart(2, '0')}.${displayedYearMonth.year})",
                        "Modifică ziua de antrenament (${ev.dayOfMonth.toString().padStart(2, '0')}.${displayedYearMonth.monthValue.toString().padStart(2, '0')}.${displayedYearMonth.year})"
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(trW(state.language, "Edzésnap típusa (A / B):", "Workout day type (A / B):", "Trainingstag-Typ (A / B):", "Tipul zilei de antrenament (A / B):"), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    if (palette.isLiquidGlass) {
                        val splits = listOf("A", "B")
                        com.example.ui.components.LiquidSegmentedTabs(splits.map { sp -> trW(state.language, "Alap $sp", "Day $sp", "Tag $sp", "Ziua $sp") },
                            splits.indexOf(splitSel), { splitSel = splits[it] }, "calendar_split_track") { _, label, _ ->
                            com.example.ui.components.TrainPilotFitText(label)
                        }
                    } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B").forEach { sp ->
                            val isSel = splitSel == sp
                            Surface(
                                shape = SoftShape(10.dp),
                                color = if (isSel) palette.primary else palette.surfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .trainPilotClickable(SoftShape(10.dp)) { splitSel = sp }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text(trW(state.language, "Alap $sp", "Day $sp", "Tag $sp", "Ziua $sp"), fontWeight = FontWeight.Bold, color = if (isSel) palette.onPrimary else palette.textPrimary)
                                }
                            }
                        }
                    }
                    Text(trW(state.language, "Időpont:", "Time:", "Uhrzeit:", "Ora:"), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    if (palette.isLiquidGlass) {
                        val times = listOf("08:00", "10:00", "16:00", "18:00")
                        com.example.ui.components.LiquidSegmentedTabs(times, times.indexOf(timeSel),
                            { timeSel = times[it] }, "calendar_time_track") { _, label, _ ->
                            com.example.ui.components.TrainPilotFitText(label, style = MaterialTheme.typography.labelSmall)
                        }
                    } else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("08:00", "10:00", "16:00", "18:00").forEach { tm ->
                            val isSel = timeSel == tm
                            Surface(
                                shape = SoftShape(12.dp),
                                color = if (isSel) palette.primary else palette.surfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .trainPilotClickable(SoftShape(12.dp)) { timeSel = tm }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(tm, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isSel) palette.onPrimary else palette.textPrimary)
                                }
                            }
                        }
                    }
                    PlannerFieldTile(
                        label = trW(state.language, "Időtartam (perc)", "Duration (min)", "Dauer (Min.)", "Durată (min)"),
                        value = durSel.toString(),
                        dropdownOptions = calendarDurationOptions,
                        onSelectOption = { durSel = it.toInt() }
                    )
                }
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotSaveButton(
                    onClick = {
                        onModifyCalendarEvent(ev.id, "$activeProgramTitle • ${trW(state.language, "Alap", "Day", "Tag", "Ziua")} $splitSel", splitSel, timeSel, durSel)
                        editingEventId = null
                    }) {
                    Text(strings.saveBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TrainPilotOutlinedButton(onClick = { editingEventId = null }) {
                    Text(strings.cancelBtn, color = palette.textPrimary)
                }
            }
        )
    }

    // 2. Move / Reschedule Day Event Dialog
    movingEventId?.let { id -> state.calendarEvents.firstOrNull { it.id == id } }?.let { ev ->
        var targetDay by rememberSaveable(ev.id) { mutableIntStateOf((ev.dayOfMonth + 1).coerceAtMost(displayedYearMonth.lengthOfMonth())) }
        var shiftAllFollowing by rememberSaveable(ev.id) { mutableStateOf(true) }
        com.example.ui.components.TrainPilotFormSheet(
            onDismissRequest = { movingEventId = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            title = {
                Text(
                    text = trW(
                        state.language,
                        "Edzés áthelyezése (${ev.dayOfMonth}. napról)",
                        "Move workout (from day ${ev.dayOfMonth})",
                        "Training verschieben (von Tag ${ev.dayOfMonth})",
                        "Mută antrenamentul (din ziua ${ev.dayOfMonth})"
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(trW(state.language, "Válaszd ki az új napot ebben a hónapban:", "Select the new day in this month:", "Wähle den neuen Tag in diesem Monat:", "Selectează noua zi din această lună:"), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    EditorStepperBox(
                        label = trW(state.language, "Új naptári nap (1–${displayedYearMonth.lengthOfMonth()})", "New calendar day (1–${displayedYearMonth.lengthOfMonth()})", "Neuer Kalendertag (1–${displayedYearMonth.lengthOfMonth()})", "Zi calendaristică nouă (1–${displayedYearMonth.lengthOfMonth()})"),
                        valueText = "${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${targetDay.toString().padStart(2, '0')}.",
                        onMinus = { targetDay = (targetDay - 1).coerceAtLeast(1) },
                        onPlus = { targetDay = (targetDay + 1).coerceAtMost(displayedYearMonth.lengthOfMonth()) }
                    )
                    Surface(
                        shape = SoftShape(10.dp),
                        color = palette.glassTile(palette.surfaceElevated, elevated = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .trainPilotClickable(SoftShape(10.dp)) { shiftAllFollowing = !shiftAllFollowing }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (shiftAllFollowing) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = null,
                                tint = palette.primary
                            )
                            Text(
                                text = trW(
                                    state.language,
                                    "Következő tervezett edzések automatikus eltolása",
                                    "Automatically shift following planned workouts",
                                    "Folgende geplante Trainings automatisch verschieben",
                                    "Decalează automat următoarele antrenamente planificate"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
                    onClick = {
                        onMoveCalendarEvent(ev.id, targetDay, shiftAllFollowing)
                        movingEventId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                ) {
                    Text(trW(state.language, "Áthelyezés", "Move", "Verschieben", "Mută"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TrainPilotOutlinedButton(onClick = { movingEventId = null }) {
                    Text(strings.cancelBtn, color = palette.textPrimary)
                }
            }
        )
    }

    // 3. Planner Field Picker Dialog
    activeFieldDialog?.let { fieldKey ->
        com.example.ui.components.TrainPilotFormSheet(scrollText = false,
            onDismissRequest = { activeFieldDialog = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            title = {
                Text(
                    text = when (fieldKey) {
                        "cadence" -> trW(state.language, "Tervezési ritmus", "Planning cadence", "Planungsrhythmus", "Ritm de planificare")
                        "firstDay" -> trW(state.language, "Első edzésnap", "First workout day", "Erster Trainingstag", "Prima zi de antrenament")
                        "startDate" -> trW(state.language, "Kezdőnap kiválasztása", "Select start date", "Startdatum wählen", "Selectează data de început")
                        "time" -> trW(state.language, "Edzés időpontja", "Workout time", "Trainingszeit", "Ora antrenamentului")
                        "duration" -> trW(state.language, "Időtartam (perc)", "Duration (min)", "Dauer (Min.)", "Durată (min)")
                        else -> trW(state.language, "Hetek száma", "Number of weeks", "Anzahl der Wochen", "Număr de săptămâni")
                    },
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                )
            },
            text = {
                val options: List<Pair<String, String>> = when (fieldKey) {
                    "cadence" -> listOf("Minden második nap", "Heti 3 nap (H-Sze-P)", "Heti 4 nap", "Minden nap").map { it to localizeCadenceLabel(it) }
                    "firstDay" -> listOf("Alap A", "Alap B").map { it to localizeFirstDayLabel(it) }
                    "startDate" -> (1..displayedYearMonth.lengthOfMonth()).map { d ->
                        val dateStr = "${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${d.toString().padStart(2, '0')}."
                        dateStr to dateStr
                    }
                    "time" -> listOf("07:00", "08:30", "10:00", "16:00", "17:30", "18:00", "19:30").map { it to it }
                    "duration" -> calendarDurationOptions.map { it to it }
                    else -> listOf("1", "2", "4", "6", "8", "12").map { it to it }
                }
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { (canonicalVal, displayLabel) ->
                        Surface(
                            shape = SoftShape(10.dp),
                            color = palette.glassTile(palette.surfaceElevated, elevated = true),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .trainPilotClickable(SoftShape(10.dp)) {
                                    when (fieldKey) {
                                        "cadence" -> onUpdatePlanningParams(canonicalVal, state.planningFirstDayHu, state.planningStartDate, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                                        "firstDay" -> onUpdatePlanningParams(state.planningCadenceHu, canonicalVal, state.planningStartDate, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                                        "startDate" -> onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, canonicalVal, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                                        "time" -> onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, canonicalVal, state.planningDurationMin, state.planningWeeksCount)
                                        "duration" -> onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, state.planningTime, canonicalVal.toIntOrNull() ?: 60, state.planningWeeksCount)
                                        "weeks" -> onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, state.planningTime, state.planningDurationMin, canonicalVal.toIntOrNull() ?: 4)
                                    }
                                    activeFieldDialog = null
                                }
                        ) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TrainPilotOutlinedButton(onClick = { activeFieldDialog = null }) {
                    Text(trW(strings.language, "Bezárás", "Close", "Schließen", "Închide"), color = palette.textPrimary)
                }
            }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale
        val landscape = useLandscapePanes(maxWidth, maxHeight, fontScale)
        val pageScroll = rememberScrollState()
        val monthScroll = rememberScrollState()
        val plannerScroll = rememberScrollState()
        val cardPadding = if (landscape) 8.dp else 6.dp
        val daysInMonth = displayedYearMonth.lengthOfMonth()
        val firstDayOffset = displayedYearMonth.atDay(1).dayOfWeek.value - 1
        val calendarWeeks = if (palette.isLiquidGlass) (firstDayOffset + daysInMonth + 6) / 7 else 6
        // Keep the tap targets equally sized across month changes.
        val largeFont = fontScale > 1.2f
        val calendarCellHeight = if (landscape) landscapeCalendarCellHeight(maxHeight, calendarWeeks)
        else ((maxHeight - 410.dp) / 6f).coerceIn(
            if (largeFont) 48.dp else 40.dp, if (largeFont) 52.dp else 44.dp)

        val monthPanel: @Composable () -> Unit = {
            Surface(
                shape = SoftShape(22.dp),
                color = palette.glassCardFill(palette.surfaceCard),
                modifier = Modifier
                    .fillMaxWidth().testTag("calendar_month_panel")
                    .trainPilotGlassMaterial(palette, SoftShape(22.dp))
                    .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(22.dp))
                    // Horizontal swipe changes month (left = next, right = previous); the arrows stay.
                    // Only horizontal drags past the touch slop are consumed: day taps and vertical
                    // page scrolling keep working.
                    .pointerInput(displayedYearMonth) {
                        val threshold = 56.dp.toPx()
                        var dragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragX = 0f },
                            onDragCancel = { dragX = 0f },
                            onDragEnd = {
                                when {
                                    dragX <= -threshold -> { openedDay = null; onSelectMonth(displayedYearMonth.plusMonths(1).toString()) }
                                    dragX >= threshold -> { openedDay = null; onSelectMonth(displayedYearMonth.minusMonths(1).toString()) }
                                }
                                dragX = 0f
                            },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                dragX += amount
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = cardPadding, vertical = if (landscape) landscapeCalendarVerticalPadding else cardPadding),
                    verticalArrangement = Arrangement.spacedBy(if (landscape) landscapeCalendarSectionGap else 3.dp)
                ) {
                    // Header row: [ < ]   2026. Október 01.   [ > ]   [ X ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = TrainPilotIconButtonShape,
                            color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceElevated,
                            modifier = Modifier
                                .size(48.dp)
                                .liquidDropMaterial(palette, TrainPilotIconButtonShape, GlassMaterialRole.Button)
                                .trainPilotBorder(1.dp, palette.cardBorder, TrainPilotIconButtonShape)
                                .trainPilotClickable(TrainPilotIconButtonShape) { openedDay = null; onSelectMonth(displayedYearMonth.minusMonths(1).toString()) }
                                .testTag("calendar_prev_month")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Előző hónap",
                                    tint = palette.textPrimary
                                )
                            }
                        }

                        Text(
                            text = monthHeaderText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary, maxLines = if (landscape) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis, modifier = if (landscape) Modifier.weight(1f, fill = false) else Modifier
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = TrainPilotIconButtonShape,
                                color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceElevated,
                                modifier = Modifier
                                    .size(48.dp)
                                .liquidDropMaterial(palette, TrainPilotIconButtonShape, GlassMaterialRole.Button)
                                    .trainPilotBorder(1.dp, palette.cardBorder, TrainPilotIconButtonShape)
                                    .trainPilotClickable(TrainPilotIconButtonShape) { openedDay = null; onSelectMonth(displayedYearMonth.plusMonths(1).toString()) }
                                    .testTag("calendar_next_month")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Következő hónap",
                                        tint = palette.textPrimary
                                    )
                                }
                            }

                            if (state.currentSubScreen == SubScreen.CALENDAR_PLANNER) {
                                Surface(
                                    shape = TrainPilotIconButtonShape,
                                    color = palette.danger.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .border(1.dp, palette.danger.copy(alpha = 0.5f), TrainPilotIconButtonShape)
                                        .trainPilotClickable(TrainPilotIconButtonShape) { onBack() }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "✕",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Weekday headers
                    val weekdayShortHeaders = when (state.language) {
                        com.example.model.AppLanguage.HU -> listOf("H", "K", "Sze", "Cs", "P", "Szo", "V")
                        com.example.model.AppLanguage.EN -> listOf(I18nOverlay.en("Mon"), I18nOverlay.en("Tue"), I18nOverlay.en("Wed"), I18nOverlay.en("Thu"), I18nOverlay.en("Fri"), I18nOverlay.en("Sat"), I18nOverlay.en("Sun"))
                        com.example.model.AppLanguage.DE -> listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
                        com.example.model.AppLanguage.RO -> listOf("Lun", "Mar", "Mie", "Joi", "Vin", "Sâm", "Dum")
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdayShortHeaders.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(if (landscape) landscapeCalendarDayRowGap else calendarDayRowGap)) {
                        repeat(calendarWeeks) { weekIdx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(calendarDayColumnGap)
                            ) {
                                for (dow in 0..6) {
                                    val cellIndex = weekIdx * 7 + dow
                                    val dayNumber = cellIndex - firstDayOffset + 1
                                    if (dayNumber !in 1..daysInMonth) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(calendarCellHeight)
                                        )
                                    } else {
                                        val isSelected = dayNumber == state.selectedCalendarDay
                                        val evs = state.calendarEvents.filter { it.dayOfMonth == dayNumber && it.dateIso.startsWith(displayedYearMonth.toString()) }
                                        val completedEv = evs.firstOrNull { it.status == CalendarEventStatus.COMPLETED }
                                        val plannedEv = evs.firstOrNull { it.status == CalendarEventStatus.PLANNED }
                                        val isToday = displayedYearMonth.atDay(dayNumber) == today
                                        val dayStyle = calendarDayAppearance(palette, isSelected, isToday, plannedEv != null)
                                        Surface(
                                            shape = calendarDayShape,
                                            color = dayStyle.fill,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(calendarCellHeight)
                                                .calendarDayFrame(palette, dayStyle, isSelected, isToday)
                                                .then(if (palette.isLiquidGlass) Modifier.semantics {
                                                    selected = isSelected
                                                    if (isToday) stateDescription = trW(state.language, "Ma", "Today", "Heute", "Astăzi")
                                                } else Modifier)
                                                .testTag("calendar_day_$dayNumber")
                                                .trainPilotClickable(calendarDayShape) { onSelectDay(dayNumber); openedDay = dayNumber }
                                        ) {
                                            val dayContent: @Composable () -> Unit = {
                                                Text(
                                                    text = "$dayNumber",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold, lineHeight = 17.sp
                                                    ),
                                                    textDecoration = if (dayStyle.underlineToday) TextDecoration.Underline else TextDecoration.None,
                                                    color = if (palette.isLiquidGlass && isToday) palette.primary else palette.textPrimary
                                                )
                                                when {
                                                    completedEv != null -> {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = trW(state.language, "Teljesítve", "Completed", "Abgeschlossen", "Finalizat"),
                                                            tint = palette.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    plannedEv != null -> {
                                                        Text(
                                                            text = plannedEv.splitBadge,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Bold, lineHeight = 12.sp
                                                            ),
                                                            color = palette.primary,
                                                            maxLines = 1,
                                                            modifier = Modifier
                                                                .background(palette.primary.copy(alpha = .14f), RoundedCornerShape(50))
                                                                .padding(horizontal = if (landscape) 2.dp else 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (landscape) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)) { dayContent() }
                                            else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                                                horizontalAlignment = Alignment.CenterHorizontally) { dayContent() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // The planner follows the month panel in the compact layout.
        val plannerPanel: @Composable () -> Unit = {
            Surface(
                shape = SoftShape(22.dp),
                color = palette.glassCardFill(palette.surfaceCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (landscape || palette.isLiquidGlass) 0.dp else 4.dp)
                    .testTag("calendar_planning_block")
                    .trainPilotGlassMaterial(palette, SoftShape(22.dp))
                    .trainPilotBorder(TrainPilotFrames.panelWidth, palette.cardBorder, SoftShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(cardPadding),
                    verticalArrangement = Arrangement.spacedBy(if (landscape) 6.dp else 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(activeProgramTitle, color = palette.textPrimary,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = if (landscape) 2 else 1, overflow = TextOverflow.Ellipsis)
                            Text("${localizeCadenceLabel(state.planningCadenceHu)} • ${state.planningTime}",
                                color = palette.textSecondary, style = MaterialTheme.typography.labelSmall,
                                maxLines = if (landscape || palette.isLiquidGlass) 2 else 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (state.calendarUndoStack.isNotEmpty()) TrainPilotIconButton(onClick = onUndoCalendarAction,
                            modifier = Modifier.size(48.dp).testTag("calendar_undo_action")) {
                            Icon(Icons.AutoMirrored.Filled.Undo,
                                contentDescription = trW(state.language, "Visszavonás (${state.calendarUndoStack.size})", "Undo (${state.calendarUndoStack.size})", "Rückgängig (${state.calendarUndoStack.size})", "Anulează (${state.calendarUndoStack.size})"),
                                tint = palette.textSecondary)
                        }
                        CalendarPrimaryGlassButton(
                            onClick = { onOpenReplanModal(true) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("calendar_replan_action"),
                            shape = SoftShape(14.dp)
                        ) {
                            Text(
                                text = trW(state.language, "Újratervezés", "Replan", "Neu planen", "Replanificare"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    val monthDates = remember(displayedYearMonth) {
                        (1..displayedYearMonth.lengthOfMonth()).map { d ->
                            "${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${d.toString().padStart(2, '0')}."
                        }
                    }

                    val cadenceMap = listOf("Minden második nap", "Heti 3 nap (H-Sze-P)", "Heti 4 nap", "Minden nap").associateBy { localizeCadenceLabel(it) }
                    val firstDayMap = listOf("Alap A", "Alap B").associateBy { localizeFirstDayLabel(it) }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_cadence"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Tervezési ritmus", "Planning cadence", "Planungsrhythmus", "Ritm de planificare"),
                            value = localizeCadenceLabel(state.planningCadenceHu),
                            showChevron = true,
                            dropdownOptions = cadenceMap.keys.toList(),
                            onSelectOption = { opt ->
                                val canonical = cadenceMap[opt] ?: opt
                                onUpdatePlanningParams(canonical, state.planningFirstDayHu, state.planningStartDate, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                            }
                        )
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_first_day"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Első edzésnap", "First workout day", "Erster Trainingstag", "Prima zi de antrenament"),
                            value = localizeFirstDayLabel(state.planningFirstDayHu),
                            showChevron = true,
                            dropdownOptions = firstDayMap.keys.toList(),
                            onSelectOption = { opt ->
                                val canonical = firstDayMap[opt] ?: opt
                                onUpdatePlanningParams(state.planningCadenceHu, canonical, state.planningStartDate, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_start_date"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Kezdőnap", "Start date", "Startdatum", "Data de început"),
                            value = state.planningStartDate,
                            showCalendarIcon = true,
                            dropdownOptions = monthDates,
                            onSelectOption = { opt ->
                                onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, opt, state.planningTime, state.planningDurationMin, state.planningWeeksCount)
                            }
                        )
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_time"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Időpont", "Time", "Uhrzeit", "Ora"),
                            value = state.planningTime,
                            dropdownOptions = listOf("07:00", "08:30", "10:00", "16:00", "17:30", "18:00", "19:30"),
                            onSelectOption = { opt ->
                                onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, opt, state.planningDurationMin, state.planningWeeksCount)
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_duration"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Időtartam (perc)", "Duration (min)", "Dauer (Min.)", "Durată (min)"),
                            value = "${state.planningDurationMin}",
                            dropdownOptions = calendarDurationOptions,
                            onSelectOption = { opt ->
                                onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, state.planningTime, opt.toIntOrNull() ?: 60, state.planningWeeksCount)
                            }
                        )
                        PlannerFieldTile(
                            modifier = Modifier.weight(1f).testTag("calendar_field_weeks"),
                            compact = true,
                            multiline = landscape,
                            label = trW(state.language, "Hetek száma", "Weeks count", "Anzahl Wochen", "Număr săptămâni"),
                            value = "${state.planningWeeksCount}",
                            dropdownOptions = listOf("1", "2", "4", "6", "8", "12"),
                            onSelectOption = { opt ->
                                onUpdatePlanningParams(state.planningCadenceHu, state.planningFirstDayHu, state.planningStartDate, state.planningTime, state.planningDurationMin, opt.toIntOrNull() ?: 4)
                            }
                        )
                    }

                    StudioAdaptiveControlRow(minimumWidth = 88.dp) {
                        com.repforge.app.ui.theme.TrainPilotNegativeButton(
                            onClick = onRequestClearCalendar, enabled = !state.calendarClearBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                .trainPilotGlassRim(palette, SoftShape(12.dp), GlassMaterialRole.Button)
                                .semantics { contentDescription = trW(state.language, "Naptár ürítése", "Clear calendar", "Kalender leeren", "Șterge calendarul") }.testTag("calendar_clear_action")) {
                            Text(trW(state.language, "Ürítés", "Clear", "Leeren", "Șterge"), maxLines = 1)
                        }
                        CalendarPrimaryGlassButton(onClick = onPlanMonthlyWorkouts, enabled = !state.calendarClearBusy,
                            shape = SoftShape(16.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("calendar_plan_action")) {
                            Text(trW(state.language, "Tervezés", "Plan workouts", "Trainings planen", "Planifică"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (landscape) {
            val pagePadding = 8.dp
            val paneGap = 12.dp
            val availableWidth = maxWidth - pagePadding * 2 - paneGap
            val minMonthWidth = 48.dp * 7 + calendarDayColumnGap * 6 + cardPadding * 2
            val monthWidth = (availableWidth * .53f).coerceAtLeast(minMonthWidth)
            Row(Modifier.fillMaxSize().padding(horizontal = pagePadding, vertical = landscapeCalendarVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(paneGap)) {
                Column(Modifier.width(monthWidth).fillMaxHeight().verticalScroll(monthScroll)) { monthPanel() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(plannerScroll)) { plannerPanel() }
            }
        } else {
            val plannerGroup = if (palette.isLiquidGlass) Modifier else Modifier.heightIn(min = maxHeight - 8.dp)
            Column(Modifier.fillMaxSize().verticalScroll(pageScroll)
                .padding(horizontal = TrainPilotCardSpacing.ScreenGutter, vertical = 4.dp)
                .testTag("calendar_compact_page"), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Column(Modifier.fillMaxWidth().then(plannerGroup).testTag("calendar_pinned_layout"),
                    verticalArrangement = if (palette.isLiquidGlass) Arrangement.spacedBy(8.dp) else Arrangement.SpaceBetween) {
                    monthPanel()
                    plannerPanel()
                }
            }
        }
    }
    if (state.showCalendarClearDialog) {
        AlertDialog(onDismissRequest = onCancelClearCalendar,
            title = { Text(trW(state.language, "Naptár ürítése?", "Clear calendar?", "Kalender leeren?", "Ștergi calendarul?")) },
            text = { Text(trW(state.language,
                "Az összes tervezett és kihagyott edzés törlődik a naptárból. A befejezett edzések és a napló megmaradnak. Ez nem vonható vissza.",
                "All planned and skipped workouts will be removed from the calendar. Completed workouts and your log will be kept. This cannot be undone.",
                "Alle geplanten und ausgelassenen Trainings werden aus dem Kalender entfernt. Abgeschlossene Trainings und das Protokoll bleiben erhalten. Dies kann nicht rückgängig gemacht werden.",
                "Toate antrenamentele planificate și omise vor fi șterse din calendar. Antrenamentele finalizate și jurnalul rămân. Acțiunea nu poate fi anulată.")) },
            confirmButton = { com.repforge.app.ui.theme.TrainPilotNegativeButton(
                onClick = onConfirmClearCalendar, enabled = !state.calendarClearBusy,
                modifier = Modifier.testTag("calendar_clear_confirm")) {
                Text(trW(state.language, "Ürítés", "Clear", "Leeren", "Șterge"))
            } },
            dismissButton = { com.repforge.app.ui.theme.TrainPilotTextButton(
                onClick = onCancelClearCalendar, modifier = Modifier.testTag("calendar_clear_cancel")) {
                Text(trW(state.language, "Mégse", "Cancel", "Abbrechen", "Anulează"))
            } })
    }
    if (openedDay != null) {
        com.example.ui.components.CompactCalendarDialog(
            title = "${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${selectedDay.toString().padStart(2, '0')}.",
            tag = "calendar_day_dialog", onClose = { openedDay = null }, asSheet = true
        ) {
            // 2. INTERACTIVE DAY ACTIONS CARD (Módosítás, Áthelyezés, Törlés, Visszavonás)
            Surface(
                shape = SoftShape(18.dp),
                color = palette.glassCardFill(palette.surfaceCard),
                modifier = Modifier
                    .fillMaxWidth().testTag("calendar_day_actions")
                    .trainPilotGlassMaterial(palette, SoftShape(18.dp))
                    .trainPilotBorder(TrainPilotFrames.panelWidth, palette.cardBorder, SoftShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (dayEvents.isEmpty()) {
                        Text(trW(state.language, "Nincs tervezett edzés ezen a napon.", "No planned workout on this day.", "Kein geplantes Training an diesem Tag.", "Niciun antrenament planificat în această zi."), style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary, modifier = Modifier.fillMaxWidth().testTag("calendar_empty_day"))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (split in listOf("A", "B")) {
                                TrainPilotOutlinedButton(onClick = {
                                    onAddPlannedWorkoutOnDay(selectedDay, split, state.planningTime, state.planningDurationMin)
                                }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("calendar_add_$split")) {
                                    Text(trW(state.language, "+ Alap $split", "+ Day $split", "+ Tag $split", "+ Ziua $split"))
                                }
                            }
                        }
                    } else {
                        dayEvents.forEach { ev ->
                            val isDone = ev.status == CalendarEventStatus.COMPLETED
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SoftShape(14.dp).contentSafeShape())
                                    .background(palette.glassTile(palette.surfaceElevated, elevated = true))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.localizedTitle(state.language, state.programs),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${ev.timeLabel} • ~${ev.durationMinutes} ${trW(state.language, "perc", "min", "Min.", "min")} • ${if (isDone) trW(state.language, "Teljesítve ✓", "Completed ✓", "Abgeschlossen ✓", "Finalizat ✓") else trW(state.language, "Tervezett (${ev.splitBadge} nap)", "Planned (Day ${ev.splitBadge})", "Geplant (Tag ${ev.splitBadge})", "Planificat (Ziua ${ev.splitBadge})")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDone) palette.success else palette.primary
                                        )
                                    }
                                    if (isDone) {
                                        Surface(
                                            shape = SoftShape(12.dp),
                                            color = palette.primary.copy(alpha = 0.16f),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .trainPilotClickable(SoftShape(12.dp)) {
                                                    openedDay = null
                                                    onOpenWorkoutDetail(ev.id)
                                                }
                                                .testTag("calendar_open_workout_detail_${ev.id}")
                                        ) {
                                            Text(
                                                text = "${strings.navLog} >",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (onStartPlannedWorkout != null && StudioCalendarDates.canStart(ev)) {
                                    TrainPilotGlassPrimaryButton(
                                        onClick = {
                                            openedDay = null
                                            onStartPlannedWorkout(ev.id)
                                        },
                                        enabled = !state.isWorkoutSessionActive && !state.isSavingWorkout,
                                        shape = SoftShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            .testTag("calendar_start_planned_${ev.id}")
                                    ) {
                                        Text(strings.startPlannedBtn)
                                    }
                                }

                                // 4-button Action row: Módosítás | Áthelyezés | Törlés | Visszavonás
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CalendarActionChip(
                                        label = trW(state.language, "Módosítás", "Modify", "Ändern", "Modifică"),
                                        color = palette.primary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { openedDay = null; editingEventId = ev.id }
                                    )
                                    CalendarActionChip(
                                        label = trW(state.language, "Áthelyezés", "Move", "Verschieben", "Mută"),
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { openedDay = null; movingEventId = ev.id }
                                    )
                                    CalendarActionChip(
                                        label = trW(state.language, "Törlés", "Delete", "Löschen", "Șterge"),
                                        color = palette.danger,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onDeleteCalendarEvent(ev.id) }, negative = true
                                    )
                                    CalendarActionChip(
                                        label = trW(state.language, "Visszavonás", "Undo", "Rückgängig", "Anulează"),
                                        color = if (state.calendarUndoStack.isNotEmpty()) palette.secondary else palette.textSecondary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUndoCalendarAction() }, negative = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    // 4. EXACT SCREENSHOT 8 "Edzések újratervezése" MODAL DIALOG
    if (state.showReplanModal) {
        var selectedProgId by rememberSaveable { mutableStateOf(activeProgram?.id ?: "") }
        var selectedFirstDay by rememberSaveable { mutableStateOf("Automatikus") }
        val defaultTomorrow = remember {
            today.plusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("yyyy. MM. dd."))
        }
        var selectedNewStartDate by rememberSaveable { mutableStateOf(defaultTomorrow) }

        val selectedProgObj = state.programs.firstOrNull { it.id == selectedProgId } ?: activeProgram
        val selectedProgName = selectedProgObj?.localizedName(state.language) ?: activeProgramTitle
        val monthDatesForReplan = remember(displayedYearMonth) {
            (1..displayedYearMonth.lengthOfMonth()).map { d ->
                "${displayedYearMonth.year}. ${displayedYearMonth.monthValue.toString().padStart(2, '0')}. ${d.toString().padStart(2, '0')}."
            }
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { onOpenReplanModal(false) },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CalendarReplanSurface {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header: Edzések újratervezése + red X close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trW(state.language, "Edzések újratervezése", "Replan workouts", "Trainings neu planen", "Replanificare antrenamente"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        com.example.ui.components.TrainPilotRedCloseButton(
                            onClick = { onOpenReplanModal(false) }, size = 36.dp, testTag = "calendar_replan_close"
                        )
                    }

                    Text(
                        text = trW(
                            state.language,
                            "A naplózott edzések megmaradnak.",
                            "Logged workouts are kept.",
                            "Protokollierte Trainings bleiben erhalten.",
                            "Antrenamentele salvate rămân."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )

                    // Keep selection local until the plan is applied. Disambiguate duplicate names
                    // so each option still maps to its stable program ID.
                    val programNames = state.programs.map { it.localizedName(state.language) }
                    val hasDuplicateProgramNames = programNames.distinct().size != programNames.size
                    val programOptions = state.programs.mapIndexed { index, program ->
                        val name = programNames[index]
                        val label = if (hasDuplicateProgramNames) "${index + 1}. $name" else name
                        label to program.id
                    }
                    PlannerFieldTile(
                        modifier = Modifier.testTag("calendar_replan_program"),
                        label = trW(state.language, "Program", "Program", "Programm", "Program"),
                        value = selectedProgName,
                        showChevron = true,
                        dropdownOptions = programOptions.map { it.first },
                        onSelectOption = { label ->
                            programOptions.firstOrNull { it.first == label }?.let { selectedProgId = it.second }
                        }
                    )

                    // Első edzésnap selector (floating dropdown)
                    val firstDayOptionsMap = listOf("Automatikus", "Alap A", "Alap B").associateBy { localizeFirstDayLabel(it) }
                    PlannerFieldTile(
                        label = trW(state.language, "Első edzésnap", "First workout day", "Erster Trainingstag", "Prima zi de antrenament"),
                        value = localizeFirstDayLabel(selectedFirstDay),
                        showChevron = true,
                        dropdownOptions = firstDayOptionsMap.keys.toList(),
                        onSelectOption = { selectedFirstDay = firstDayOptionsMap[it] ?: it }
                    )

                    // Új kezdőnap selector (floating dropdown)
                    PlannerFieldTile(
                        label = trW(state.language, "Új kezdőnap", "New start date", "Neues Startdatum", "Noua dată de început"),
                        value = selectedNewStartDate,
                        showCalendarIcon = true,
                        showChevron = true,
                        dropdownOptions = monthDatesForReplan,
                        onSelectOption = { selectedNewStartDate = it }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${trW(state.language, "Program", "Program", "Programm", "Program")}: $selectedProgName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )

                    CalendarReplanPreview(
                        state, selectedNewStartDate, selectedFirstDay, selectedProgObj?.id
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    TrainPilotGlassPrimaryButton(
                        onClick = { onApplyReplan(selectedNewStartDate, selectedFirstDay, selectedProgObj?.id ?: "") },
                        enabled = selectedProgObj != null && !state.libraryMutationBusy,
                        shape = SoftShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp).testTag("calendar_replan_apply")
                    ) {
                        Text(
                            text = trW(state.language, "Terv frissítése", "Update plan", "Plan aktualisieren", "Actualizează planul"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
