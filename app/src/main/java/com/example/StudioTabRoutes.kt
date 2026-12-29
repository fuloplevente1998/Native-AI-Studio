package com.example

import androidx.compose.runtime.Composable
import com.example.localization.LocalizedStrings
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.screens.CalendarPlannerScreen
import com.example.ui.screens.CoachDetailScreen
import com.example.ui.screens.HealthTabScreen
import com.example.ui.screens.LogTabScreen
import com.example.ui.screens.ProgressTabScreen
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.activateProgram
import com.example.ui.viewmodel.addPlannedWorkoutOnDay
import com.example.ui.viewmodel.applyCalendarReplan
import com.example.ui.viewmodel.cancelCalendarClear
import com.example.ui.viewmodel.clearCalendarPlans
import com.example.ui.viewmodel.deleteBodyWeightLog
import com.example.ui.viewmodel.deleteCalendarEvent
import com.example.ui.viewmodel.modifyCalendarEvent
import com.example.ui.viewmodel.moveCalendarEvent
import com.example.ui.viewmodel.navigateBack
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.onLoggedWorkoutDeleted
import com.example.ui.viewmodel.openCalendarEventWorkoutDetail
import com.example.ui.viewmodel.openExerciseDetail
import com.example.ui.viewmodel.openLogWorkoutDetail
import com.example.ui.viewmodel.openLoggedWorkoutRouteMap
import com.example.ui.viewmodel.planMonthlyWorkouts
import com.example.ui.viewmodel.refreshAfterCloudSync
import com.example.ui.viewmodel.refreshPrivatePhotoCount
import com.example.ui.viewmodel.requestCalendarClear
import com.example.ui.viewmodel.saveNewBodyWeight
import com.example.ui.viewmodel.selectCalendarDay
import com.example.ui.viewmodel.selectCalendarMonth
import com.example.ui.viewmodel.selectExpandedStatsCard
import com.example.ui.viewmodel.selectProgressExercise
import com.example.ui.viewmodel.selectProgressMainSection
import com.example.ui.viewmodel.selectProgressRange
import com.example.ui.viewmodel.selectStatsSubTab
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.selectVolumeBar
import com.example.ui.viewmodel.selectWeightRange
import com.example.ui.viewmodel.startCalendarWorkout
import com.example.ui.viewmodel.startCoachWorkout
import com.example.ui.viewmodel.startPlannedWorkout
import com.example.ui.viewmodel.toggleAddWeightDialog
import com.example.ui.viewmodel.toggleCardioFilterStepsMode
import com.example.ui.viewmodel.toggleGoalsDialog
import com.example.ui.viewmodel.toggleHealthSection
import com.example.ui.viewmodel.togglePalettePickerSheet
import com.example.ui.viewmodel.toggleReplanModal
import com.example.ui.viewmodel.undoCalendarAction
import com.example.ui.viewmodel.updateLogSearch
import com.example.ui.viewmodel.updatePlanningParameters

@Composable
internal fun StudioLogTabRoute(
    viewModel: TrainPilotViewModel,
    uiState: TrainPilotUiState,
    strings: LocalizedStrings
) {
    LogTabScreen(
        uiState = uiState,
        strings = strings,
        onSearchChange = viewModel::updateLogSearch,
        onOpenWorkoutDetail = viewModel::openLogWorkoutDetail,
        onOpenRouteMap = viewModel::openLoggedWorkoutRouteMap,
        onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
        onOpenPalettePicker = { viewModel.togglePalettePickerSheet(true) },
        onDeletedWorkout = viewModel::onLoggedWorkoutDeleted
    )
}

@Composable
internal fun StudioProgressTabRoute(
    viewModel: TrainPilotViewModel,
    uiState: TrainPilotUiState,
    strings: LocalizedStrings
) {
    ProgressTabScreen(
        uiState = uiState,
        strings = strings,
        onSelectMainSection = { viewModel.selectProgressMainSection(it) },
        onSelectExercise = { viewModel.selectProgressExercise(it) },
        onSelectRange = { viewModel.selectProgressRange(it) },
        onSelectVolumeBar = { viewModel.selectVolumeBar(it) },
        onSelectExpandedStatsCard = { viewModel.selectExpandedStatsCard(it) },
        onSelectStatsSubTab = { viewModel.selectStatsSubTab(it) },
        onToggleCardioFilterStepsMode = { viewModel.toggleCardioFilterStepsMode(it) },
        onOpenWorkoutDetail = { id -> viewModel.openLogWorkoutDetail(id) },
        onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
        onOpenPalettePicker = { viewModel.togglePalettePickerSheet(true) },
        onOpenPhotos = { viewModel.navigateToSubScreen(SubScreen.PRIVATE_PHOTOS) }
    )
}

@Composable
internal fun StudioCalendarTabRoute(
    viewModel: TrainPilotViewModel,
    uiState: TrainPilotUiState
) {
    CalendarPlannerScreen(
        state = uiState,
        onBack = { viewModel.navigateBack() },
        onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
        onSelectDay = { viewModel.selectCalendarDay(it) },
        onSelectMonth = { viewModel.selectCalendarMonth(it) },
        onOpenReplanModal = { viewModel.toggleReplanModal(it) },
        onStartPlannedWorkout = { viewModel.startCalendarWorkout(it) },
        onApplyReplan = { dateStr, firstDay, programId ->
            viewModel.applyCalendarReplan(dateStr, firstDay, programId)
        },
        onOpenWorkoutDetail = { eventId ->
            viewModel.openCalendarEventWorkoutDetail(eventId)
        },
        onUpdatePlanningParams = { rhythm, firstDay, startDate, time, dur, weeks ->
            viewModel.updatePlanningParameters(rhythm, firstDay, startDate, time, dur, weeks)
        },
        onPlanMonthlyWorkouts = { viewModel.planMonthlyWorkouts() },
        onRequestClearCalendar = viewModel::requestCalendarClear,
        onConfirmClearCalendar = viewModel::clearCalendarPlans,
        onCancelClearCalendar = viewModel::cancelCalendarClear,
        onModifyCalendarEvent = { id, title, split, time, dur ->
            viewModel.modifyCalendarEvent(id, title, split, time, dur)
        },
        onMoveCalendarEvent = { id, targetDay, cascade ->
            viewModel.moveCalendarEvent(id, targetDay, cascade)
        },
        onDeleteCalendarEvent = { id -> viewModel.deleteCalendarEvent(id) },
        onAddPlannedWorkoutOnDay = { day, split, time, dur ->
            viewModel.addPlannedWorkoutOnDay(day, split, time, dur)
        },
        onUndoCalendarAction = { viewModel.undoCalendarAction() },
        onActivateProgram = { id -> viewModel.activateProgram(id) }
    )
}

@Composable
internal fun StudioCoachTabRoute(
    viewModel: TrainPilotViewModel,
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    context: android.content.Context
) {
    CoachDetailScreen(
        uiState = uiState,
        strings = strings,
        onBack = { viewModel.navigateBack() },
        onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
        onStartSuggestedWorkout = {
            viewModel.startPlannedWorkout()
        },
        onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
        onStartCoachTarget = viewModel::startCoachWorkout,
        onOpenWorkout = { viewModel.selectTab(MainTab.WORKOUT) },
        onCoachProgramChanged = { viewModel.refreshAfterCloudSync(context) }
    )
}

@Composable
internal fun StudioHealthTabRoute(
    viewModel: TrainPilotViewModel,
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    health: com.repforge.app.ui.health.HealthDashboardUiState,
    homeJournalFocus: Pair<String, String>?,
    consumeFocus: () -> Unit,
    requestPlatformPermission: (String) -> Unit,
    syncHealth: () -> Unit
) {
    HealthTabScreen(
        requestedJournalFocus = homeJournalFocus,
        onJournalFocusConsumed = consumeFocus,
        onOpenLoggedWorkout = viewModel::openLogWorkoutDetail,
        uiState = uiState.copy(primaryHealthSourceSamsung = false,
            lastHealthSyncLabel = health.lastSyncByProvider[com.repforge.app.HealthJournalStore.HC] ?: "—",
            lastHealthReadLabel = com.repforge.app.HealthSyncText.readAt(health.lastReadAt, uiState.language.code),
            healthLastSyncByProvider = health.lastSyncByProvider,
            healthRefreshRevision = health.refreshRevision,
            healthAutoOnOpen = health.autoOnOpen,
            healthBackgroundOptedIn = health.hcBackground,
            healthBackgroundScheduled = health.hcBackgroundScheduled,
            samsungGrantedCount = health.samsungGrantedCount,
            healthProviderStatus = com.repforge.app.HealthSyncText.providerStatus(health.hcSupported && health.hcGranted, health.language) + health.providerReadDetails.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()),
        strings = strings,
        onToggleHealthSection = { section ->
            val returnToLog = section == "connect" && uiState.expandedHealthConnect &&
                uiState.backStack.lastOrNull()?.subScreen == SubScreen.LOG_WORKOUT_DETAIL
            viewModel.toggleHealthSection(section)
            if (returnToLog) viewModel.navigateBack()
        },
        onSelectWeightRange = { viewModel.selectWeightRange(it) },
        onToggleAddWeightDialog = { viewModel.toggleAddWeightDialog(it) },
        onSaveNewWeight = { kg, dateStr -> viewModel.saveNewBodyWeight(kg, dateStr) },
        onUpdateWeight = { id, kg, dateStr -> viewModel.saveNewBodyWeight(kg, dateStr, editingId = id) },
        onWeightPhotosUpdated = viewModel::refreshPrivatePhotoCount,
        onTogglePrimaryHealthSource = { requestPlatformPermission(if (uiState.permissionSamsungHealthEnabled) "samsung_off" else "samsung_on") },
        onTriggerHealthSync = syncHealth,
        onNavigateToSubScreen = { viewModel.navigateToSubScreen(it) },
        onOpenPalettePicker = { viewModel.togglePalettePickerSheet(true) },
        onOpenGoalsDialog = { viewModel.toggleGoalsDialog(true) },
        onDeleteWeightLog = { id -> viewModel.deleteBodyWeightLog(id) },
        onSelectHealthSource = { enabled -> requestPlatformPermission(if (enabled) "samsung_on" else "samsung_off") },
        onRequestHealthPermissions = {
            requestPlatformPermission(
                com.example.ui.components.StudioHealthPermissionRouting.sourceManageAction(com.repforge.app.HealthJournalStore.HC)
            )
        }
    )
}
