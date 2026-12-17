package com.example

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.glassOverlayFill
import com.repforge.app.ui.theme.TrainPilotFrames

import com.repforge.app.ui.theme.trainPilotBorder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import com.repforge.app.ui.theme.trainPilotFrame
import com.repforge.app.ui.theme.trainPilotClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.MainTab
import com.example.model.SubScreen
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.ExerciseVideoModal
import com.example.ui.components.GoalsEditDialog
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.components.findExerciseForVideo
import com.example.ui.components.PalettePickerBottomSheet
import com.example.ui.components.TrainPilotGlobalTopHeaderAndNav
import com.example.ui.screens.ActiveBilateralWorkoutScreen
import com.example.ui.screens.ActiveOutdoorGpsScreen
import com.example.ui.screens.ActiveStrengthWorkoutScreen
import com.example.ui.screens.ActiveTimedWorkoutScreen
import com.example.ui.screens.AddCustomExerciseModalDialog
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CalendarPlannerScreen
import com.example.ui.components.sheetHostState
import com.example.ui.screens.ProgramEditorContent
import com.example.ui.screens.CoachDetailScreen
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.HealthTabScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntervalSettingsScreen
import com.example.ui.screens.LogRouteMapScreen
import com.example.ui.screens.LogTabScreen
import com.example.ui.screens.LogWorkoutDetailScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PrivatePhotosScreen
import com.example.ui.screens.ProgramEditorScreen
import com.example.ui.screens.ProgramsListScreen
import com.example.ui.screens.ProgressTabScreen
import com.example.ui.screens.SettingsMainScreen
import com.example.ui.screens.StudioWorkoutModesDialog
import com.example.ui.screens.WatchAndSyncScreen
import com.example.ui.screens.WorkoutSummaryScreen
import com.example.ui.screens.WorkoutTabScreen
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.GlassAwareScaffold
import com.example.ui.theme.LocalGlassBottomInset
import com.example.ui.theme.LocalGlassTopInset
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotViewModel
import kotlinx.coroutines.delay
import com.example.ui.viewmodel.activateProgram
import com.example.ui.viewmodel.saveMyEquipment
import com.example.ui.viewmodel.addCustomExercise
import com.example.ui.viewmodel.addEditorDay
import com.example.ui.viewmodel.addExerciseToActiveProgramDay
import com.example.ui.viewmodel.addExerciseToWorkoutQueue
import com.example.ui.viewmodel.addPlannedWorkoutOnDay
import com.example.ui.viewmodel.addSet
import com.example.ui.viewmodel.adjustRestTimer
import com.example.ui.viewmodel.adjustSetValues
import com.example.ui.viewmodel.applyCalendarReplan
import com.example.ui.viewmodel.approveProgressionSettings
import com.example.ui.viewmodel.awaitStudioProgramWrites
import com.example.ui.viewmodel.cancelCalendarClear
import com.example.ui.viewmodel.clearBannerMessage
import com.example.ui.viewmodel.clearCalendarPlans
import com.example.ui.viewmodel.closeExerciseVideoModal
import com.example.ui.viewmodel.consumeIntervalStart
import com.example.ui.viewmodel.copyEditorProgram
import com.example.ui.viewmodel.copyProgram
import com.example.ui.viewmodel.createNewCustomProgram
import com.example.ui.viewmodel.customExerciseProgramTargetLabel
import com.example.ui.viewmodel.cycleDefaultRestTimer
import com.example.ui.viewmodel.deleteBodyWeightLog
import com.example.ui.viewmodel.deleteCalendarEvent
import com.example.ui.viewmodel.deleteEditorDay
import com.example.ui.viewmodel.deleteEditorProgram
import com.example.ui.viewmodel.deleteProgram
import com.example.ui.viewmodel.deleteSet
import com.example.ui.viewmodel.deleteStudioCustomExercise
import com.example.ui.viewmodel.discardProgressionPreview
import com.example.ui.viewmodel.dismissSheetRoute
import com.example.ui.viewmodel.exportBackup
import com.example.ui.viewmodel.finishAndSaveWorkout
import com.example.ui.viewmodel.importBackup
import com.example.ui.viewmodel.modifyCalendarEvent
import com.example.ui.viewmodel.moveCalendarEvent
import com.example.ui.viewmodel.moveEditorExercise
import com.example.ui.viewmodel.moveProgramOrder
import com.example.ui.viewmodel.navigateBack
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.nextActiveExercise
import com.example.ui.viewmodel.onLoggedWorkoutDeleted
import com.example.ui.viewmodel.onLoggedWorkoutSaved
import com.example.ui.viewmodel.onStudioCustomExerciseDeleted
import com.example.ui.viewmodel.openActiveExerciseLibrary
import com.example.ui.viewmodel.openCalendarEventWorkoutDetail
import com.example.ui.viewmodel.openExerciseDetail
import com.example.ui.viewmodel.openExerciseLibraryForProgramDay
import com.example.ui.viewmodel.openExerciseVideoModal
import com.example.ui.viewmodel.openHealthAndExpand
import com.example.ui.viewmodel.openLogWorkoutDetail
import com.example.ui.viewmodel.openLogWorkoutPhotos
import com.example.ui.viewmodel.openLoggedWorkoutRouteMap
import com.example.ui.viewmodel.openPlannedProgramDetails
import com.example.ui.viewmodel.openProgramEditor
import com.example.ui.viewmodel.openQuickWorkoutSheet
import com.example.ui.viewmodel.launchPendingWatchMeasurement
import com.example.ui.viewmodel.watchMeasurementStaleTick
import com.example.ui.viewmodel.pauseOutdoorMeasurement
import com.example.ui.viewmodel.planMonthlyWorkouts
import com.example.ui.viewmodel.previewProgressionSettings
import com.example.ui.viewmodel.previousActiveExercise
import com.example.ui.viewmodel.recordBilateralSideStop
import com.example.ui.viewmodel.refreshAfterCloudSync
import com.example.ui.viewmodel.refreshPrivatePhotoCount
import com.example.ui.viewmodel.reloadHealthJournal
import com.example.ui.viewmodel.removeEditorExercise
import com.example.ui.viewmodel.removeExerciseFromWorkoutQueue
import com.example.ui.viewmodel.removeCurrentExerciseFromWorkout
import com.example.ui.viewmodel.renameEditorProgram
import com.example.ui.viewmodel.renameProgram
import com.example.ui.viewmodel.requestCalendarClear
import com.example.ui.viewmodel.requestWatchDeviceInfo
import com.example.ui.viewmodel.returnToActiveWorkout
import com.example.ui.viewmodel.consumeFinishWorkoutRequest
import com.example.ui.viewmodel.resumeActiveWorkoutInPlace
import com.example.ui.viewmodel.saveAndStartIntervals
import com.example.ui.viewmodel.saveEditorProgram
import com.example.ui.viewmodel.saveNewBodyWeight
import com.example.ui.viewmodel.selectBackupFormat
import com.example.ui.viewmodel.selectCalendarDay
import com.example.ui.viewmodel.selectCalendarMonth
import com.example.ui.viewmodel.selectEditingDayIndex
import com.example.ui.viewmodel.selectExerciseCategory
import com.example.ui.viewmodel.selectExpandedStatsCard
import com.example.ui.viewmodel.selectLanguage
import com.example.ui.viewmodel.selectLanguageAuto; import com.example.ui.viewmodel.selectLanguageCode
import com.example.ui.viewmodel.selectLibraryExercise
import com.example.ui.viewmodel.selectLogDetailTab
import com.example.ui.viewmodel.selectOutdoorActivityType
import com.example.ui.viewmodel.selectPalette
import com.example.ui.viewmodel.selectProgressExercise
import com.example.ui.viewmodel.selectProgressMainSection
import com.example.ui.viewmodel.selectProgressRange
import com.example.ui.viewmodel.selectQuickWorkoutTab
import com.example.ui.viewmodel.selectStatsSubTab
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.selectVolumeBar
import com.example.ui.viewmodel.selectWeightRange
import com.example.ui.viewmodel.selectWorkoutSummaryMood
import com.example.ui.viewmodel.setFontScaleMultiplier
import com.example.ui.viewmodel.setPaletteFilterCategory
import com.example.ui.viewmodel.setProgramsTabCustomOnly
import com.example.ui.viewmodel.showBannerMessage
import com.example.ui.viewmodel.skipRestTimer
import com.example.ui.viewmodel.startCoachWorkout
import com.example.ui.viewmodel.startGpsTrackingSession
import com.example.ui.viewmodel.startOutdoorWorkout
import com.example.ui.viewmodel.startCalendarWorkout
import com.example.ui.viewmodel.startPlannedWorkout
import com.example.ui.viewmodel.startQueuedWorkout
import com.example.ui.viewmodel.stopActiveWorkoutSession
import com.example.ui.viewmodel.switchCurrentActiveExercise
import com.example.ui.viewmodel.toggleAddCustomExerciseDialog
import com.example.ui.viewmodel.toggleAddWeightDialog
import com.example.ui.viewmodel.toggleAutoMode
import com.example.ui.viewmodel.toggleCardioFilterStepsMode
import com.example.ui.viewmodel.toggleCompactPhoneMode
import com.example.ui.viewmodel.toggleExerciseFavorite
import com.example.ui.viewmodel.toggleExpandedEditorExercise
import com.example.ui.viewmodel.toggleExpandedLogExercise
import com.example.ui.viewmodel.toggleFavoriteExercisesOnly
import com.example.ui.viewmodel.toggleGoalsDialog
import com.example.ui.viewmodel.toggleHealthSection
import com.example.ui.viewmodel.toggleIncludeHealthInBackup
import com.example.ui.viewmodel.toggleInlineProgramEditor
import com.example.ui.viewmodel.togglePalettePickerSheet
import com.example.ui.viewmodel.togglePersonalPlannerModal
import com.example.ui.viewmodel.toggleProgressionModal
import com.example.ui.viewmodel.toggleQuickWorkoutSheet
import com.example.ui.viewmodel.toggleReplanModal
import com.example.ui.viewmodel.toggleRestTimerRunning
import com.example.ui.viewmodel.toggleSetCompleted
import com.example.ui.viewmodel.toggleSoundAlert
import com.example.ui.viewmodel.toggleVibrationAlert
import com.example.ui.viewmodel.toggleWatchControlMode
import com.example.ui.viewmodel.undoCalendarAction
import com.example.ui.viewmodel.undoLastCompletedSet
import com.example.ui.viewmodel.undoProgressionSettings
import com.example.ui.viewmodel.updateBilateralSetExact
import com.example.ui.viewmodel.updateExerciseFeedback
import com.example.ui.viewmodel.updateExerciseSearch
import com.example.ui.viewmodel.updateGoals
import com.example.ui.viewmodel.updateHealthSyncStatus
import com.example.ui.viewmodel.updateLogSearch
import com.example.ui.viewmodel.updateLoggedWorkoutHealthSources
import com.example.ui.viewmodel.updateOutdoorWorkoutMetrics
import com.example.ui.viewmodel.updatePlanningParameters
import com.example.ui.viewmodel.updateProgramExercisePrescription
import com.example.ui.viewmodel.updateSetValuesExact
import com.example.ui.viewmodel.updateWorkoutSummaryNote

class MainActivity : ComponentActivity() {
    private val viewModel: TrainPilotViewModel by viewModels()

    override fun onStop() {
        viewModel.onAppBackground()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = com.repforge.app.data.store.TrainPilotSettingsStore(this)
        val database = com.repforge.app.data.db.TrainPilotDatabase.getInstance(this)
        viewModel.bindNativeEnvironment(
            context = applicationContext,
            settingsStore = settingsStore,
            database = database,
            scope = lifecycleScope
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val currentPalette = TrainPilotPalettes.getById(uiState.selectedPaletteId)

            TrainPilotTheme(
                palette = currentPalette,
                fontScaleMultiplier = uiState.fontScaleMultiplier
            ) {
                com.repforge.app.ui.onboarding.NativeFirstLaunchGate(viewModel) {
                    TrainPilotAppRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun TrainPilotAppRoot(viewModel: TrainPilotViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalTrainPilotPalette.current
    val settingsPanel = if (uiState.currentSubScreen == SubScreen.SETTINGS_MAIN ||
        uiState.backStack.any { it.subScreen == SubScreen.SETTINGS_MAIN }) {
        com.example.ui.screens.settings.rememberSettingsThemePanelState()
    } else null
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = TrainPilotStrings.forLanguage(uiState.language)
    val measurementStart by viewModel.pendingWatchMeasurementStart.collectAsStateWithLifecycle()
    LaunchedEffect(measurementStart) {
        measurementStart?.let { viewModel.launchPendingWatchMeasurement(context as? android.app.Activity, it) }
    }
    // FIXES 209 (#600): while a workout runs, a watch receipt that went stale gets a bounded
    // re-request from the phone instead of waiting forever for the watch to come back on its own.
    LaunchedEffect(uiState.isWorkoutSessionActive, uiState.activeWorkoutId) {
        if (!uiState.isWorkoutSessionActive || uiState.activeWorkoutId.isBlank()) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(15_000L)
            viewModel.watchMeasurementStaleTick()
        }
    }
    val requestPlatformPermission = com.example.ui.components.rememberStudioPermissionRequest(context, viewModel)
    val nativeHealth: com.repforge.app.ui.health.HealthDashboardViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val health by nativeHealth.uiState.collectAsStateWithLifecycle()
    val nativeSettings: com.repforge.app.ui.settings.SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val nativeSettingsState by nativeSettings.uiState.collectAsStateWithLifecycle()
    val hcBackgroundAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) nativeHealth.toggleHcBackground(true)
        else viewModel.showBannerMessage(
            com.repforge.app.NativePrivacyControls.backgroundPermissionMessage(uiState.language.name)
        )
    }
    val hcWorkoutWriteAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) viewModel.showBannerMessage(
            com.repforge.app.NativePrivacyControls.writePermissionMessage(uiState.language.name))
    }
    LaunchedEffect(uiState.permissionHealthConnectEnabled, uiState.permissionSamsungHealthEnabled) {
        nativeHealth.refreshBackgroundStatus()
    }
    val googleConsent by nativeSettings.googleConsent.collectAsStateWithLifecycle()
    com.repforge.app.ui.settings.NativeGoogleConsentLauncher(googleConsent, nativeSettings::takeGoogleConsent,
        nativeSettings::completeGoogleConsent, nativeSettings::failGoogleConsent)
    val cloudInstallRevision by com.repforge.app.NativeCloudMergeGuard.localInstallRevision.collectAsStateWithLifecycle()
    LaunchedEffect(cloudInstallRevision) {
        if (cloudInstallRevision > 0) viewModel.refreshAfterCloudSync(context)
    }
    val activity = context as? android.app.Activity
    val liveWorkoutHealth = com.example.ui.components.StudioHealthRootEffects(viewModel, uiState, nativeHealth, health, activity)
    var showLiveHealth by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val canNavigateBack = uiState.currentSubScreen != SubScreen.NONE ||
        uiState.currentTab != MainTab.HOME ||
        uiState.backStack.isNotEmpty()

    BackHandler(enabled = canNavigateBack) {
        viewModel.navigateBack()
    }

    val bannerKind = uiState.currentOperationBanner?.kind ?: com.example.ui.components.OperationFeedbackKind.INFORMATION
    LaunchedEffect(uiState.statusBannerMessage, bannerKind) {
        if (uiState.statusBannerMessage != null && bannerKind != com.example.ui.components.OperationFeedbackKind.FAILED) {
            delay(3200)
            viewModel.clearBannerMessage()
        }
    }

    val chrome = com.example.ui.components.rememberMainChrome(uiState.currentTab, uiState.sheetHostState().currentSubScreen)
    CompositionLocalProvider(
        LocalTrainPilotStrings provides strings,
        com.example.ui.components.LocalToday provides com.example.ui.components.rememberToday(),
        com.example.ui.components.LocalPageLayoutRequest provides chrome.request,
        com.example.ui.components.LocalOpenWorkoutHealth provides { showLiveHealth = true },
        com.example.ui.components.LocalWorkoutHealthPreviews provides liveWorkoutHealth,
        com.example.ui.components.LocalRequestWorkoutHealthPermission provides { provider -> requestPlatformPermission(if (provider == com.repforge.app.HealthJournalStore.SAMSUNG) "samsung_permission" else "hc_permission") },
        com.example.ui.components.LocalSyncDailyHealth provides { provider -> requestPlatformPermission(if (provider == com.repforge.app.HealthJournalStore.SAMSUNG) "samsung" else "hc") },
        LocalOpenExerciseVideo provides { exTitle, exId ->
            viewModel.openExerciseVideoModal(exTitle, exId)
        },
        com.example.ui.components.LocalExerciseYouTubeAction provides { title, id ->
            val exercise = uiState.exercises.findExerciseForVideo(title, id)
            val url = if (exercise?.isCustom == true) null
                else com.example.ui.components.resolveExerciseYouTubeLink(exercise, id)?.externalUrl
            if (url == null) null
            else ({ com.example.ui.components.openExternalExerciseVideoUrl(context, url); Unit })
        }
    ) {
        if (showLiveHealth) com.example.ui.components.StudioLiveWorkoutHealthDialog(
            uiState.showConnectedWatch, uiState.permissionSamsungHealthEnabled
        ) { showLiveHealth = false }

        uiState.videoModalExerciseTitle?.let { exTitle ->
            ExerciseVideoModal(exTitle, uiState.videoModalExerciseId, uiState.exercises,
                onDismiss = viewModel::closeExerciseVideoModal)
        }

        // 1. 32 Color Palette Picker Bottom Sheet
        if (uiState.showPalettePickerSheet) {
            PalettePickerBottomSheet(
                selectedPaletteId = uiState.selectedPaletteId,
                selectedCategory = uiState.paletteFilterCategory,
                currentLanguage = uiState.language,
                fontScaleMultiplier = uiState.fontScaleMultiplier,
                compactPhoneMode = uiState.compactPhoneMode,
                onSelectPalette = { viewModel.selectPalette(it) },
                onSelectCategory = { viewModel.setPaletteFilterCategory(it) },
                onSelectLanguage = { viewModel.selectLanguage(it) },
                onSelectFontScale = { viewModel.setFontScaleMultiplier(it) },
                onToggleCompactMode = { viewModel.toggleCompactPhoneMode(it) },
                onDismiss = { viewModel.togglePalettePickerSheet(false) }
            )
        }

        // 2. Goals Edit Dialog (Célok beállítása)
        if (uiState.showGoalsDialog) {
            GoalsEditDialog(
                currentWorkouts = uiState.workoutGoalTarget,
                currentPeriod = uiState.workoutGoalPeriod,
                currentStepsGoal = uiState.stepsGoal,
                onSave = { workouts, period, steps -> viewModel.updateGoals(workouts, period, steps) },
                onDismiss = { viewModel.toggleGoalsDialog(false) }
            )
        }

        // 3. Personal Planner Modal Dialog (Kezdőprofil és egyéni terv A01)
        if (uiState.showPersonalPlannerModal) {
            com.example.ui.components.StudioPersonalPlannerDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.togglePersonalPlannerModal(false) }
            )
        }

        // One shared Studio editor for Settings/global and Workout/active-program modes.
        if (uiState.showProgressionModal && uiState.currentSubScreen != SubScreen.SETTINGS_MAIN) {
            val modeScope = "program"
            StudioWorkoutModesDialog(
                state = uiState,
                scope = modeScope,
                onDismiss = { viewModel.toggleProgressionModal(false) },
                onCycleRest = { viewModel.cycleDefaultRestTimer() },
                onToggleSound = { viewModel.toggleSoundAlert(it) },
                onToggleVibration = { viewModel.toggleVibrationAlert(it) },
                onPreview = { style, progression, inherit ->
                    viewModel.previewProgressionSettings(style, progression, modeScope, inherit)
                },
                onApprove = { viewModel.approveProgressionSettings() },
                onEditPreview = { viewModel.discardProgressionPreview() },
                onUndo = { viewModel.undoProgressionSettings(modeScope) }
            )
        }

        // 4. Quick Workout Sheet (Gyors edzés indítása)
        if (uiState.showQuickWorkoutSheet) {
            // 2772: one sheet, three tabs; the exercise picker is hosted 1:1 instead of a separate page.
            val library: @Composable (Boolean) -> Unit = { timed ->
                ExerciseLibraryScreen(
                    state = uiState,
                    onBack = { viewModel.toggleQuickWorkoutSheet(false) },
                    onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                    onSearchQueryChange = { viewModel.updateExerciseSearch(it) },
                    onSelectCategory = { viewModel.selectExerciseCategory(it) },
                    onSelectExercise = { exId ->
                        // Detail first: it records the open Quick workout sheet as the place to return to.
                        viewModel.openExerciseDetail(exId)
                        viewModel.toggleQuickWorkoutSheet(false)
                    },
                    onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true) },
                    onStartExerciseNow = { ex -> viewModel.toggleQuickWorkoutSheet(false); viewModel.selectLibraryExercise(ex) },
                    // 2779: the quick-workout queue never edits a program day.
                    onAddExerciseToQueue = viewModel::addExerciseToWorkoutQueue,
                    onRemoveExerciseFromQueue = viewModel::removeExerciseFromWorkoutQueue,
                    onStartQueuedWorkout = { viewModel.toggleQuickWorkoutSheet(false); viewModel.startQueuedWorkout() },
                    onToggleFavoritesOnly = viewModel::toggleFavoriteExercisesOnly,
                    onToggleFavorite = viewModel::toggleExerciseFavorite,
                    onDeleteCustomExercise = viewModel::deleteStudioCustomExercise,
                    onSaveMyEquipment = { place, items, done -> viewModel.saveMyEquipment(place, items, done) },
                    embedded = true,
                    timedOnly = timed
                )
            }
            com.example.ui.components.QuickWorkoutHubSheet(
                language = uiState.language,
                tab = uiState.quickWorkoutTab,
                onSelectTab = viewModel::selectQuickWorkoutTab,
                onDismiss = { viewModel.toggleQuickWorkoutSheet(false) },
                onStartOutdoor = { activity -> viewModel.startOutdoorWorkout(activity) },
                strengthContent = { library(false) },
                timedContent = { library(true) }
            )
        }

        // 5. Add Custom Exercise Modal Dialog (Új egyedi gyakorlat pl. Kör futás)
        if (uiState.showAddCustomExerciseDialog) {
            AddCustomExerciseModalDialog(
                programDayLabel = viewModel.customExerciseProgramTargetLabel(),
                onDismiss = { viewModel.toggleAddCustomExerciseDialog(false) },
                onSaveCustomExercise = { nameHu, category, equipmentHu, descriptionHu, videoUrl, isTimed, addToCurrentProgramDay ->
                    viewModel.addCustomExercise(
                        nameHu = nameHu,
                        category = category,
                        equipmentHu = equipmentHu,
                        descriptionHu = descriptionHu,
                        videoUrl = videoUrl,
                        isTimed = isTimed,
                        addToCurrentProgramDay = addToCurrentProgramDay
                    )
                }
            )
        }

        GlassAwareScaffold(uiState, palette,
            bottomBar = {
                if (chrome.navAtBottom)
                    com.example.ui.components.TrainPilotBottomTabBar(
                        currentTab = uiState.currentTab,
                        currentSubScreen = uiState.sheetHostState().currentSubScreen,
                        strings = strings,
                        onSelectTab = { tab -> viewModel.selectTab(tab) }
                    )
            },
            bottomBarShown = chrome.navAtBottom,
            topBar = {
                Column {
                TrainPilotGlobalTopHeaderAndNav(
                    currentTab = uiState.currentTab,
                    currentSubScreen = uiState.sheetHostState().currentSubScreen,
                    currentLanguage = uiState.language,
                    selectedPaletteId = uiState.selectedPaletteId,
                    strings = strings,
                    onSelectTab = { tab -> viewModel.selectTab(tab) },
                    onNavigateToSubScreen = { sub, tab -> viewModel.navigateToSubScreen(sub, tab) },
                    onSelectLanguage = { lang -> viewModel.selectLanguage(lang) },
                    onOpenPalettePicker = { viewModel.togglePalettePickerSheet(true) },
                    onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                    navAtBottom = chrome.navAtBottom,
                    customizeEnabled = chrome.customizablePage != null,
                    onCustomize = { chrome.customize(uiState.language) { viewModel.showBannerMessage(it) } }
                )
                    // #347: decided by the screen under an open sheet (e.g. the exercise library during a
                    // swap), so the workout bar stays in place instead of disappearing and jumping back.
                    if (com.example.ui.components.isActiveMeasurementScreen(uiState.sheetHostState().currentSubScreen)) {
                        com.example.ui.components.StudioWorkoutHandoverBar(uiState, strings) {
                            viewModel.toggleWatchControlMode(context as? android.app.Activity)
                        }
                    }
                }
            }
        ) { bodyPadding, glassCapture, glassTopInset, glassBottomInset ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.glassContentBackground(palette))
                .padding(bodyPadding)
                .then(glassCapture),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentMaxWidth = if (uiState.compactPhoneMode) 360.dp else 600.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = contentMaxWidth)
                    .padding(4.dp)
                    .trainPilotFrame(TrainPilotFrames.page(palette.cardBorder, palette.primary), SoftShape(24.dp))
                    .padding(1.dp)
            ) {
                // #347: same host rule, so Next keeps working and its state survives an open sheet.
                val nextWithFeedback = if (com.example.ui.components.isActiveMeasurementScreen(uiState.sheetHostState().currentSubScreen))
                    com.example.ui.components.rememberExerciseFeedbackNext(uiState,
                        onNext = viewModel::nextActiveExercise,
                        onEffort = { id, index -> viewModel.updateExerciseFeedback(id, index = index) },
                        onNote = { id, note -> viewModel.updateExerciseFeedback(id, note = note) })
                    else ({})
                // Inline program editor shared by the Programs list and the Home card: same
                // callbacks, drafts and persistence path as the retired separate editor page.
                val inlineProgramEditor: @Composable (
                    com.example.model.TrainingProgramModel,
                    androidx.compose.runtime.snapshots.SnapshotStateMap<Pair<String, String>, com.example.model.StudioProgramPrescriptionDraft>
                ) -> Unit = { program, pending ->
                    ProgramEditorContent(
                        state = uiState,
                        program = program,
                        pendingPrescriptions = pending,
                        showNameField = false,
                        onSelectDayIndex = { viewModel.selectEditingDayIndex(it) },
                        onToggleExpandExercise = { viewModel.toggleExpandedEditorExercise(it) },
                        onSaveExercisePrescription = { exId, sets, reps, kg, rest ->
                            viewModel.updateProgramExercisePrescription(exId, sets, reps, kg, rest)
                        },
                        onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
                        onOpenExerciseLibrary = { viewModel.openExerciseLibraryForProgramDay() },
                        onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true, fromProgramEditor = true) },
                        onMoveExercise = { fromIdx, toIdx -> viewModel.moveEditorExercise(fromIdx, toIdx) },
                        onCopyProgram = viewModel::copyEditorProgram,
                        onDeleteProgram = viewModel::deleteEditorProgram,
                        onAddDay = viewModel::addEditorDay,
                        onDeleteDay = viewModel::deleteEditorDay,
                        onRemoveExercise = viewModel::removeEditorExercise,
                        onRenameProgram = viewModel::renameEditorProgram,
                        onSaveProgram = viewModel::saveEditorProgram
                    )
                }
                // Sheet routes (#269) render over the screen they were opened from; the host keeps
                // its call site, saved state and scroll position while the sheet is open.
                val sheetRouteActive = uiState.currentSubScreen in com.example.ui.components.TrainPilotSheetRoutes
                val routeHostState = uiState.sheetHostState()
                var homeJournalFocus by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf<Pair<String, String>?>(null)
                }
                val renderRoute: @Composable (com.example.ui.viewmodel.TrainPilotUiState) -> Unit = { uiState ->
                when (uiState.currentSubScreen) {
                    SubScreen.PROGRAMS_LIST -> {
                        ProgramsListScreen(
                            state = uiState,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onToggleCustomTab = { viewModel.setProgramsTabCustomOnly(it) },
                            onActivateProgram = { viewModel.activateProgram(it) },
                            onOpenProgramEditor = { progId -> viewModel.openProgramEditor(progId, 0) },
                            onCopyProgram = { progId -> viewModel.copyProgram(progId) },
                            onDeleteProgram = { progId -> viewModel.deleteProgram(progId) },
                            onOpenExerciseLibrary = { viewModel.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY) },
                            onOpenPersonalPlanner = { viewModel.togglePersonalPlannerModal(true) },
                            onMoveProgramOrder = { fromIdx, toIdx -> viewModel.moveProgramOrder(fromIdx, toIdx) },
                            onCreateCustomProgram = { name, sub -> viewModel.createNewCustomProgram(name, sub) },
                            onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true) },
                            onToggleInlineEditor = { id, host -> viewModel.toggleInlineProgramEditor(id, 0, host) },
                            onSaveInlineDrafts = viewModel::saveEditorProgram,
                            onRenameProgram = viewModel::renameProgram,
                            inlineEditor = inlineProgramEditor
                        )
                    }

                    SubScreen.PROGRAM_EDITOR -> {
                        ProgramEditorScreen(
                            state = uiState,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectDayIndex = { viewModel.selectEditingDayIndex(it) },
                            onToggleExpandExercise = { viewModel.toggleExpandedEditorExercise(it) },
                            onSaveExercisePrescription = { exId, sets, reps, kg, rest ->
                                viewModel.updateProgramExercisePrescription(exId, sets, reps, kg, rest)
                            },
                            onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
                            onOpenExerciseLibrary = { viewModel.openExerciseLibraryForProgramDay() },
                            onMoveExercise = { fromIdx, toIdx -> viewModel.moveEditorExercise(fromIdx, toIdx) },
                            onCopyProgram = viewModel::copyEditorProgram,
                            onDeleteProgram = viewModel::deleteEditorProgram,
                            onAddDay = viewModel::addEditorDay,
                            onDeleteDay = viewModel::deleteEditorDay,
                            onRemoveExercise = viewModel::removeEditorExercise,
                            onRenameProgram = viewModel::renameEditorProgram,
                            onSaveProgram = viewModel::saveEditorProgram,
                            onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true, fromProgramEditor = true) }
                        )
                    }

                    SubScreen.CALENDAR_PLANNER -> {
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

                    SubScreen.EXERCISE_LIBRARY -> {
                        ExerciseLibraryScreen(
                            state = uiState,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSearchQueryChange = { viewModel.updateExerciseSearch(it) },
                            onSelectCategory = { viewModel.selectExerciseCategory(it) },
                            onSelectExercise = { exId -> viewModel.openExerciseDetail(exId) },
                            onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true) },
                            onStartExerciseNow = { ex -> viewModel.selectLibraryExercise(ex) },
                            onAddExerciseToQueue = { ex ->
                                viewModel.addExerciseToWorkoutQueue(ex)
                                viewModel.addExerciseToActiveProgramDay(ex)
                            },
                            onRemoveExerciseFromQueue = viewModel::removeExerciseFromWorkoutQueue,
                            onStartQueuedWorkout = { viewModel.startQueuedWorkout() },
                            onToggleFavoritesOnly = viewModel::toggleFavoriteExercisesOnly,
                            onToggleFavorite = viewModel::toggleExerciseFavorite,
                            onDeleteCustomExercise = viewModel::deleteStudioCustomExercise,
                            onRemoveActiveExercise = viewModel::removeCurrentExerciseFromWorkout,
                            onSaveMyEquipment = { place, items, done -> viewModel.saveMyEquipment(place, items, done) }
                        )
                    }

                    SubScreen.EXERCISE_DETAIL -> {
                        val currentDetailExercise = uiState.exercises.firstOrNull { it.id == uiState.selectedExerciseId }
                            ?: uiState.exercises.firstOrNull()
                        ExerciseDetailScreen(
                            state = uiState,
                            onToggleFavorite = viewModel::toggleExerciseFavorite,
                            onOpenAlternative = { alt -> viewModel.openExerciseDetail(alt.id) },
                            customExerciseActions = { currentDetailExercise?.takeIf { it.isCustom }?.let { ex ->
                                com.example.ui.components.StudioCustomExerciseActions(ex.id, uiState.language.name.lowercase(),
                                    beforeWrite = viewModel::awaitStudioProgramWrites,
                                    onChanged = { deleted ->
                                        if (deleted) {
                                            viewModel.onStudioCustomExerciseDeleted(ex.id)
                                            viewModel.navigateBack()
                                        }
                                        viewModel.refreshAfterCloudSync(context)
                                    })
                            } },
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onAddExerciseToWorkout = { ex ->
                                viewModel.addExerciseToWorkoutQueue(ex)
                                viewModel.addExerciseToActiveProgramDay(ex)
                            },
                            onStartDemoWithExercise = {
                                if (currentDetailExercise != null) viewModel.selectLibraryExercise(currentDetailExercise)
                                else viewModel.startPlannedWorkout()
                            }
                        )
                    }

                    SubScreen.ACTIVE_STRENGTH -> {
                        val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
                        val measurement: com.repforge.app.ui.workout.ActiveWorkoutViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                        val phoneWorkoutActive = uiState.isWorkoutSessionActive && uiState.phoneControlsWorkout
                        LaunchedEffect(lifecycle, uiState.activeWorkoutId, uiState.activeWorkoutGeneration, phoneWorkoutActive) {
                            if (phoneWorkoutActive) {
                                lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { measurement.onEditorVisible() }
                            }
                        }
                        ActiveStrengthWorkoutScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectMeasurementMode = { mode -> viewModel.navigateToSubScreen(mode, MainTab.WORKOUT) },
                            onToggleSetCompleted = { setNum -> viewModel.toggleSetCompleted(setNum) },
                            onAdjustSetValues = { setNum, dKg, dReps, dRir ->
                                viewModel.adjustSetValues(setNum, dKg, dReps, dRir)
                            },
                            onUndoLastSet = { viewModel.undoLastCompletedSet() },
                            onAdjustRestTimer = { delta -> viewModel.adjustRestTimer(delta) },
                            onToggleRestRunning = { viewModel.toggleRestTimerRunning() },
                            onSkipRest = { viewModel.skipRestTimer() },
                            onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
                            onUpdateSetValuesExact = { setNum, kg, reps, rir ->
                                viewModel.updateSetValuesExact(setNum, kg, reps, rir)
                            },
                            onDeleteSet = { setNum -> viewModel.deleteSet(setNum) },
                            onAddSet = { viewModel.addSet() },
                            onToggleAutoMode = { enabled -> viewModel.toggleAutoMode(enabled) },
                            onPreviousExercise = { viewModel.previousActiveExercise() },
                            onNextExercise = nextWithFeedback,
                            onFinishWorkout = { viewModel.navigateToSubScreen(SubScreen.WORKOUT_SUMMARY) },
                            onTakeBackWorkout = { viewModel.toggleWatchControlMode(context as? android.app.Activity) },
                            onResumeWorkout = { viewModel.resumeActiveWorkoutInPlace() },
                            onFinishRequestConsumed = { viewModel.consumeFinishWorkoutRequest() },
                            onDiscardWorkout = { viewModel.stopActiveWorkoutSession(uiState.activeWorkoutId, uiState.activeWorkoutGeneration) },
                            exerciseFeedback = { com.example.ui.components.StudioActiveExerciseFeedback(uiState,
                                onEffort = { id, index -> viewModel.updateExerciseFeedback(id, index = index) },
                                onNote = { id, note -> viewModel.updateExerciseFeedback(id, note = note) }) },
                            onSwitchExercise = { ex -> viewModel.switchCurrentActiveExercise(ex) },
                            onOpenExerciseLibrary = { viewModel.openActiveExerciseLibrary() }
                        )
                    }

                    SubScreen.ACTIVE_TIMED -> {
                        ActiveTimedWorkoutScreen(
                            uiState = uiState,
                            consumeIntervalStart = viewModel::consumeIntervalStart,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectMeasurementMode = { mode -> viewModel.navigateToSubScreen(mode, MainTab.WORKOUT) },
                            onPreviousExercise = { viewModel.previousActiveExercise() },
                            onNextExercise = nextWithFeedback,
                            onFinishWorkout = { viewModel.navigateToSubScreen(SubScreen.WORKOUT_SUMMARY) },
                            onTakeBackWorkout = { viewModel.toggleWatchControlMode(context as? android.app.Activity) },
                            onResumeWorkout = { viewModel.resumeActiveWorkoutInPlace() },
                            onFinishRequestConsumed = { viewModel.consumeFinishWorkoutRequest() },
                            onDiscardWorkout = { viewModel.stopActiveWorkoutSession(uiState.activeWorkoutId, uiState.activeWorkoutGeneration) },
                            exerciseFeedback = { com.example.ui.components.StudioActiveExerciseFeedback(uiState,
                                onEffort = { id, index -> viewModel.updateExerciseFeedback(id, index = index) },
                                onNote = { id, note -> viewModel.updateExerciseFeedback(id, note = note) }) },
                            onSwitchExercise = { ex -> viewModel.switchCurrentActiveExercise(ex) },
                            onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
                            onAdjustRestTimer = { delta -> viewModel.adjustRestTimer(delta) },
                            onToggleRestRunning = { viewModel.toggleRestTimerRunning() },
                            onSkipRest = { viewModel.skipRestTimer() },
                            onOpenExerciseLibrary = { viewModel.openActiveExerciseLibrary() }
                        )
                    }

                    SubScreen.ACTIVE_BILATERAL -> {
                        ActiveBilateralWorkoutScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectMeasurementMode = { mode -> viewModel.navigateToSubScreen(mode, MainTab.WORKOUT) },
                            onRecordBilateralSide = { isLeft, measuredSec, targetSetNum ->
                                viewModel.recordBilateralSideStop(isLeft, measuredSec, targetSetNum)
                            },
                            onUpdateBilateralSetExact = { setNum, lSec, rSec, rir ->
                                viewModel.updateBilateralSetExact(setNum, lSec, rSec, rir)
                            },
                            onToggleSetCompleted = { setNum -> viewModel.toggleSetCompleted(setNum) },
                            onAddSet = { viewModel.addSet() },
                            onAdjustRestTimer = { delta -> viewModel.adjustRestTimer(delta) },
                            onToggleRestRunning = { viewModel.toggleRestTimerRunning() },
                            onSkipRest = { viewModel.skipRestTimer() },
                            onPreviousExercise = { viewModel.previousActiveExercise() },
                            onNextExercise = nextWithFeedback,
                            onFinishWorkout = { viewModel.navigateToSubScreen(SubScreen.WORKOUT_SUMMARY) },
                            onTakeBackWorkout = { viewModel.toggleWatchControlMode(context as? android.app.Activity) },
                            onResumeWorkout = { viewModel.resumeActiveWorkoutInPlace() },
                            onFinishRequestConsumed = { viewModel.consumeFinishWorkoutRequest() },
                            onDiscardWorkout = { viewModel.stopActiveWorkoutSession(uiState.activeWorkoutId, uiState.activeWorkoutGeneration) },
                            exerciseFeedback = { com.example.ui.components.StudioActiveExerciseFeedback(uiState,
                                onEffort = { id, index -> viewModel.updateExerciseFeedback(id, index = index) },
                                onNote = { id, note -> viewModel.updateExerciseFeedback(id, note = note) }) },
                            onSwitchExercise = { ex -> viewModel.switchCurrentActiveExercise(ex) },
                            onOpenExerciseDetail = { exId -> viewModel.openExerciseDetail(exId) },
                            onOpenExerciseLibrary = { viewModel.openActiveExerciseLibrary() }
                        )
                    }

                    SubScreen.ACTIVE_OUTDOOR_GPS -> {
                        ActiveOutdoorGpsScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectMeasurementMode = { mode -> viewModel.navigateToSubScreen(mode, MainTab.WORKOUT) },
                            onUpdateOutdoorMetrics = { elapsed, dist, pace ->
                                viewModel.updateOutdoorWorkoutMetrics(elapsed, dist, pace)
                            },
                            onSelectOutdoorActivity = { activityName ->
                                viewModel.selectOutdoorActivityType(activityName)
                            },
                            onStartGpsTracking = { activityName, key -> viewModel.startGpsTrackingSession(activityName, key) },
                            onPauseMeasurement = { paused -> viewModel.pauseOutdoorMeasurement(paused) },
                            onAdjustRestTimer = { delta -> viewModel.adjustRestTimer(delta) },
                            onToggleRestRunning = { viewModel.toggleRestTimerRunning() },
                            onSkipRest = { viewModel.skipRestTimer() }
                        )
                    }

                    SubScreen.INTERVAL_SETTINGS -> StudioIntervalSettingsRoute(viewModel, uiState, strings)

                    SubScreen.WORKOUT_SUMMARY -> {
                        WorkoutSummaryScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onSelectMood = { viewModel.selectWorkoutSummaryMood(it) },
                            onExerciseEffort = { id, index -> viewModel.updateExerciseFeedback(id, index = index) },
                            onExerciseNote = { id, note -> viewModel.updateExerciseFeedback(id, note = note) },
                            onUpdateNote = { viewModel.updateWorkoutSummaryNote(it) },
                            onSaveWorkout = { viewModel.finishAndSaveWorkout() },
                            onPauseAndExit = {
                                if (viewModel.pauseActiveWorkout()) viewModel.selectTab(MainTab.HOME)
                            },
                            onDiscardWorkout = {
                                viewModel.stopActiveWorkoutSession(uiState.activeWorkoutId, uiState.activeWorkoutGeneration)
                            }
                        )
                    }

                    SubScreen.LOG_WORKOUT_DETAIL -> {
                        val workoutHealth = com.example.ui.components.studioWorkoutHealthContent(
                            workoutId = uiState.selectedLogWorkoutId,
                            language = uiState.language.name.lowercase(),
                            requestPermissions = { requestPlatformPermission("hc_permission") },
                            onSources = viewModel::updateLoggedWorkoutHealthSources
                        )
                        LogWorkoutDetailScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectDetailTab = { viewModel.selectLogDetailTab(it) },
                            onToggleExpandedExercise = { viewModel.toggleExpandedLogExercise(it) },
                            onOpenPhotos = { viewModel.openLogWorkoutPhotos() },
                            onOpenRouteMap = { viewModel.navigateToSubScreen(SubScreen.LOG_ROUTE_MAP) },
                            onOpenWatchSync = { viewModel.navigateToSubScreen(SubScreen.WATCH_AND_SYNC) },
                            onOpenHealthTab = { viewModel.openHealthAndExpand(connect = true) },
                            deleteActions = {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    com.example.ui.components.StudioLoggedWorkoutEditActions(uiState.selectedLogWorkoutId,
                                        uiState.language.name.lowercase(), onSaved = { viewModel.onLoggedWorkoutSaved(context) },
                                        modifier = Modifier.weight(1f))
                                    com.example.ui.components.StudioLoggedWorkoutDeleteActions(
                                        uiState.selectedLogWorkoutId, viewModel::onLoggedWorkoutDeleted, compactMenu = true)
                                }
                            },
                            workoutHealth = workoutHealth
                        )
                    }

                    SubScreen.LOG_ROUTE_MAP -> {
                        LogRouteMapScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() }
                        )
                    }

                    SubScreen.COACH_DETAIL -> {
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

                    SubScreen.SETTINGS_MAIN -> {
                        // Leaving the inline global editor must not open a program dialog
                        // or leave a global preview approvable on the next screen.
                        androidx.compose.runtime.DisposableEffect(viewModel) {
                            onDispose { viewModel.toggleProgressionModal(false) }
                        }
                        SettingsMainScreen(
                            uiState = uiState,
                            strings = strings,
                            themePanelState = settingsPanel ?: com.example.ui.screens.settings.rememberSettingsThemePanelState(),
                            onBack = { viewModel.navigateBack() },
                            onOpenPalettePicker = { viewModel.togglePalettePickerSheet(true) },
                            onSelectPalette = { viewModel.selectPalette(it) },
                            onSelectLanguage = { viewModel.selectLanguage(it) },
                            languageAuto = viewModel.languageAutoState.collectAsStateWithLifecycle().value, onSelectLanguageAuto = { viewModel.selectLanguageAuto(it) }, onSelectLanguageCode = { viewModel.selectLanguageCode(it) },
                            onCycleRestTimer = { viewModel.cycleDefaultRestTimer() },
                            onToggleSoundAlert = { viewModel.toggleSoundAlert(it) },
                            onToggleVibration = { viewModel.toggleVibrationAlert(it) },
                            onToggleProgressionModal = { viewModel.toggleProgressionModal(it) },
                            onSaveMyEquipment = { place, items -> viewModel.saveMyEquipment(place, items) },
                            onNavigateToSubScreen = { viewModel.navigateToSubScreen(it) },
                            onShowBanner = { viewModel.showBannerMessage(it) },
                            onCloudSyncCompleted = { viewModel.refreshAfterCloudSync(context) },
                            onPreviewProgression = { style, progression, inherit ->
                                viewModel.previewProgressionSettings(style, progression, "global", inherit)
                            },
                            onApproveProgression = { viewModel.approveProgressionSettings() },
                            onEditProgressionPreview = { viewModel.discardProgressionPreview() },
                            onUndoProgression = { viewModel.undoProgressionSettings("global") }
                        )
                    }

                    SubScreen.WATCH_AND_SYNC -> {
                        val watchSettingsView = androidx.compose.ui.platform.LocalView.current
                        LaunchedEffect(uiState.trainPilotWearEnabled) {
                            if (uiState.trainPilotWearEnabled) viewModel.requestWatchDeviceInfo()
                        }
                        WatchAndSyncScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onRefreshWatchInfo = viewModel::requestWatchDeviceInfo,
                            onToggleControlMode = { viewModel.toggleWatchControlMode(context as? android.app.Activity, watchSettingsView) },
                            onRequestPermission = requestPlatformPermission,
                            onShowBanner = { viewModel.showBannerMessage(it) }
                        )
                    }

                    SubScreen.BACKUP_RESTORE -> {
                        BackupRestoreScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onSelectFormat = { viewModel.selectBackupFormat(it) },
                            onToggleIncludeHealth = { viewModel.toggleIncludeHealthInBackup(it) },
                            onShowBanner = { viewModel.showBannerMessage(it) },
                            onExportBackup = { uri ->
                                viewModel.exportBackup(context, uri, uiState.selectedBackupFormat)
                            },
                            onImportBackup = { uri ->
                                viewModel.importBackup(context, uri)
                            },
                            onCloudSyncCompleted = { viewModel.refreshAfterCloudSync(context) }
                        )
                    }

                    SubScreen.PERMISSIONS_SCREEN -> {
                        PermissionsScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onTogglePermission = { key, enabled ->
                                requestPlatformPermission("${key}_${if (enabled) "on" else "off"}")
                            },
                            onManagePermission = requestPlatformPermission,
                            hcBackgroundEnabled = health.hcBackground,
                            hcBackgroundPermissionGranted = com.repforge.app.HealthBackgroundJob.permitted(context),
                            hcWorkoutWriteEnabled = nativeSettingsState.settings.autoWriteWorkoutToHealthConnect,
                            hcWorkoutWritePermissionGranted = android.os.Build.VERSION.SDK_INT >= 34 &&
                                context.checkSelfPermission(com.repforge.app.HealthConnectRepository.WRITE_EXERCISE_PERMISSION) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED,
                            onToggleHcBackground = { enabled ->
                                if (enabled && health.hcBackgroundBlock ==
                                        com.repforge.app.ui.health.BackgroundBlock.BACKGROUND_PERMISSION)
                                    hcBackgroundAccess.launch(com.repforge.app.HealthConnectRepository.BACKGROUND_READ_PERMISSION)
                                else nativeHealth.toggleHcBackground(enabled)
                            },
                            onToggleHcWorkoutWrite = { enabled ->
                                if (!enabled) nativeSettings.setAutoWriteHc(false)
                                else if (android.os.Build.VERSION.SDK_INT >= 34 &&
                                    com.repforge.app.HealthConnectRepository.isSupported(context)) {
                                    nativeSettings.setAutoWriteHc(true)
                                    if (context.checkSelfPermission(com.repforge.app.HealthConnectRepository.WRITE_EXERCISE_PERMISSION) !=
                                            android.content.pm.PackageManager.PERMISSION_GRANTED)
                                        hcWorkoutWriteAccess.launch(com.repforge.app.HealthConnectRepository.WRITE_EXERCISE_PERMISSION)
                                } else viewModel.showBannerMessage(
                                    com.repforge.app.HealthConnectSyncRecovery.failureMessage(
                                        UnsupportedOperationException("Health Connect unsupported"), uiState.language.name))
                            }
                        )
                    }

                    SubScreen.PRIVATE_PHOTOS -> {
                        PrivatePhotosScreen(
                            uiState = uiState,
                            strings = strings,
                            onBack = { viewModel.navigateBack() },
                            onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                            onShowBanner = { viewModel.showBannerMessage(it) },
                            onPhotosUpdated = viewModel::refreshPrivatePhotoCount
                        )
                    }

                    SubScreen.NONE -> {
                        when (uiState.currentTab) {
                            MainTab.HOME -> {
                                HomeScreen(
                                    state = uiState.copy(
                                        primaryHealthSourceSamsung = health.provider == com.repforge.app.HealthJournalStore.SAMSUNG,
                                        healthRefreshRevision = health.refreshRevision
                                    ),
                                    strings = strings,
                                    onDiscardWorkout = { id -> viewModel.stopActiveWorkoutSession(id, uiState.activeWorkoutGeneration) },
                                    onStartOrContinueWorkout = {
                                        if (uiState.isWorkoutSessionActive) {
                                            viewModel.returnToActiveWorkout()
                                        } else {
                                            viewModel.startPlannedWorkout()
                                        }
                                    },
                                    onOpenProgramDayDetails = {
                                        if (uiState.isWorkoutSessionActive) viewModel.returnToActiveWorkout()
                                        else {
                                            viewModel.openPlannedProgramDetails()
                                        }
                                    },
                                    inlineProgramEditor = {
                                        val program = uiState.programs.firstOrNull { it.id == uiState.inlineEditorProgramId }
                                        if (program != null) {
                                            val pending = androidx.compose.runtime.remember(program.id) {
                                                androidx.compose.runtime.mutableStateMapOf<Pair<String, String>, com.example.model.StudioProgramPrescriptionDraft>()
                                            }
                                            inlineProgramEditor(program, pending)
                                        }
                                    },
                                    onOpenQuickWorkout = { viewModel.openQuickWorkoutSheet(0) },
                                    onTriggerHealthSync = { nativeHealth.syncTodayFromHome(activity) },
                                    onOpenWeeklyGoals = { viewModel.openHealthAndExpand(weeklyGoals = true) },
                                    onOpenWatchAndSync = { viewModel.requestWatchDeviceInfo(); viewModel.navigateToSubScreen(SubScreen.WATCH_AND_SYNC) },
                                    onOpenHealthJournal = { focus ->
                                        homeJournalFocus = focus
                                        viewModel.openHealthAndExpand(journal = true)
                                    },
                                    onTogglePulseTrend = { viewModel.toggleHealthSection("pulse") },
                                    onOpenLoggedWorkout = viewModel::openLogWorkoutDetail,
                                    onNavigateFromToday = { viewModel.navigateToSubScreen(it) },
                                    onOpenCoachReadiness = {
                                        viewModel.navigateToSubScreen(SubScreen.COACH_DETAIL)
                                    },
                                    onOpenGoalsDialog = { viewModel.toggleGoalsDialog(true) },
                                    onOpenPersonalPlanner = { viewModel.togglePersonalPlannerModal(true) }
                                )
                            }

                            MainTab.PROGRAMS -> {
                                ProgramsListScreen(
                                    state = uiState,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                                    onToggleCustomTab = { viewModel.setProgramsTabCustomOnly(it) },
                                    onActivateProgram = { viewModel.activateProgram(it) },
                                    onOpenProgramEditor = { progId -> viewModel.openProgramEditor(progId, 0) },
                                    onCopyProgram = { progId -> viewModel.copyProgram(progId) },
                                    onDeleteProgram = { progId -> viewModel.deleteProgram(progId) },
                                    onOpenExerciseLibrary = { viewModel.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY) },
                                    onOpenPersonalPlanner = { viewModel.togglePersonalPlannerModal(true) },
                                    onMoveProgramOrder = { fromIdx, toIdx -> viewModel.moveProgramOrder(fromIdx, toIdx) },
                                    onCreateCustomProgram = { name, sub -> viewModel.createNewCustomProgram(name, sub) },
                                    onOpenAddCustomExercise = { viewModel.toggleAddCustomExerciseDialog(true) },
                                    onToggleInlineEditor = { id, host -> viewModel.toggleInlineProgramEditor(id, 0, host) },
                                    onSaveInlineDrafts = viewModel::saveEditorProgram,
                                    onRenameProgram = viewModel::renameProgram,
                                    inlineEditor = inlineProgramEditor
                                )
                            }

                            MainTab.WORKOUT -> {
                                WorkoutTabScreen(
                                    state = uiState,
                                    onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
                                    onOpenQuickWorkout = { viewModel.toggleQuickWorkoutSheet(true) },
                                    onOpenExerciseLibrary = { viewModel.openQuickWorkoutSheet(0) },
                                    onOpenOutdoorWorkout = { viewModel.openQuickWorkoutSheet(2) },
                                    onOpenProgramsList = { viewModel.navigateToSubScreen(SubScreen.PROGRAMS_LIST) },
                                    onOpenTimed = { viewModel.openQuickWorkoutSheet(1) },
                                    onOpenExerciseCatalog = { viewModel.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY) },
                                    onOpenProgramEditor = { progId, dayIdx -> viewModel.openProgramEditor(progId, dayIdx) },
                                    onStartWorkoutDay = { dayIdx ->
                                        viewModel.startPlannedWorkout(null, dayIdx)
                                    },
                                    onOpenCalendar = { viewModel.selectTab(MainTab.CALENDAR) },
                                    onOpenCoach = { viewModel.selectTab(MainTab.COACH) },
                                    onOpenProgressionModal = { viewModel.toggleProgressionModal(true) }
                                )
                            }

                            MainTab.CALENDAR -> {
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

                            MainTab.COACH -> {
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

                            MainTab.LOG -> {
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

                            MainTab.PROGRESS -> {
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

                            MainTab.HEALTH -> {
                                androidx.compose.runtime.DisposableEffect(activity) {
                                    nativeHealth.healthScreenVisible(activity)
                                    nativeHealth.refreshSamsungGrants(activity)
                                    onDispose { nativeHealth.healthScreenHidden(activity) }
                                }
                                HealthTabScreen(
                                    requestedJournalFocus = homeJournalFocus,
                                    onJournalFocusConsumed = { homeJournalFocus = null },
                                    onOpenLoggedWorkout = viewModel::openLogWorkoutDetail,
                                    uiState = uiState.copy(primaryHealthSourceSamsung = false,
                                        lastHealthSyncLabel = health.lastSyncByProvider[com.repforge.app.HealthJournalStore.HC] ?: "—", lastHealthReadLabel = com.repforge.app.HealthSyncText.readAt(health.lastReadAt),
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
                                    onTriggerHealthSync = { nativeHealth.syncAllHealth(activity) },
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
                        }
                    }
                }
                }
                CompositionLocalProvider(LocalGlassTopInset provides glassTopInset) {
                    CompositionLocalProvider(LocalGlassBottomInset provides glassBottomInset) {
                        com.example.ui.components.TrainPilotRouteContent(routeHostState) { renderRoute(routeHostState) }
                    }
                }
                if (sheetRouteActive) {
                    val sheetRoute = uiState.currentSubScreen
                    val sheetDepth = uiState.backStack.size
                    com.example.ui.components.TrainPilotRouteSheet(
                        routeKey = sheetRoute to sheetDepth,
                        // 2782: closes only this sheet; a second dismiss (system back + sheet) no longer
                        // pops further and lands on Home.
                        onDismiss = { viewModel.dismissSheetRoute(sheetRoute, sheetDepth) },
                        testTag = "route_sheet_${uiState.currentSubScreen.name.lowercase()}",
                        fillHeight = sheetRoute == SubScreen.LOG_WORKOUT_DETAIL ||
                            sheetRoute == SubScreen.EXERCISE_LIBRARY || sheetRoute == SubScreen.PRIVATE_PHOTOS
                    ) { renderRoute(uiState) } // retained browsing route content
                }
            }

            // Compact Flat Floating Active Workout Return Button/Bar (visible from ANY other screen/tab/settings while a workout is active)
            val isOnActiveWorkoutScreen = uiState.currentSubScreen == SubScreen.ACTIVE_STRENGTH ||
                uiState.currentSubScreen == SubScreen.ACTIVE_TIMED ||
                uiState.currentSubScreen == SubScreen.ACTIVE_BILATERAL ||
                uiState.currentSubScreen == SubScreen.ACTIVE_OUTDOOR_GPS ||
                uiState.currentSubScreen == SubScreen.WORKOUT_SUMMARY

            AnimatedVisibility(
                visible = uiState.isWorkoutSessionActive && !isOnActiveWorkoutScreen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = (if (uiState.statusBannerMessage != null) 66.dp else 14.dp) + glassBottomInset
                    )
            ) {
                // 2774: one compact bar over every page: elapsed time, running/paused, Finish, Continue.
                com.example.ui.components.ActiveWorkoutLiveBar(
                    state = uiState,
                    onContinue = { viewModel.returnToActiveWorkout() },
                    onFinish = { viewModel.navigateToSubScreen(SubScreen.WORKOUT_SUMMARY, MainTab.WORKOUT) },
                    onDiscard = { viewModel.stopActiveWorkoutSession(uiState.activeWorkoutId, uiState.activeWorkoutGeneration) },
                    modifier = Modifier.widthIn(max = contentMaxWidth),
                    onTakeBack = { viewModel.toggleWatchControlMode(context as? android.app.Activity) }
                )
            }

            // Status / Toast Banner Pill at bottom-top
            AnimatedVisibility(
                visible = uiState.statusBannerMessage != null && !com.example.ui.components.isActiveMeasurementScreen(uiState.currentSubScreen),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = glassBottomInset)
            ) {
                Surface(
                    shape = SoftShape(16.dp),
                    color = palette.glassOverlayFill(palette.surfaceElevated),
                    tonalElevation = if (palette.isLiquidGlass) 0.dp else 8.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .then(if (palette.isLiquidGlass) Modifier.trainPilotGlassRim(palette, SoftShape(16.dp), GlassMaterialRole.Overlay)
                            else Modifier.trainPilotBorder(1.5.dp, palette.primary, SoftShape(16.dp)))
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .trainPilotClickable(SoftShape(16.dp)) { viewModel.clearBannerMessage() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.ui.components.OperationFeedbackMark(
                            bannerKind
                        )
                        Text(
                            text = uiState.statusBannerMessage?.let { com.repforge.app.NativeStatusText.localize(it, uiState.language.code) }.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeAction,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

/** Shared production route: the form's callback cannot bypass durable canonical Start. */
@Composable
internal fun StudioIntervalSettingsRoute(
    viewModel: TrainPilotViewModel,
    uiState: com.example.ui.viewmodel.TrainPilotUiState,
    strings: com.example.localization.LocalizedStrings
) {
    IntervalSettingsScreen(uiState, strings,
        onBack = { viewModel.navigateBack() },
        onOpenSettings = { viewModel.navigateToSubScreen(SubScreen.SETTINGS_MAIN) },
        onSelectMeasurementMode = { viewModel.navigateToSubScreen(it, MainTab.WORKOUT) },
        onSaveAndStartIntervals = viewModel::saveAndStartIntervals)
}
