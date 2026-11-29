package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.ui.viewmodel.TrainPilotViewModel
import kotlinx.coroutines.launch
import com.example.ui.viewmodel.recommendStarterProgram
import com.example.ui.viewmodel.saveInitialProfileAndPlan

/** One planner and persistence path for first run and Home's Profile and new plan. */
@Composable
internal fun StudioPersonalPlannerDialog(
    viewModel: TrainPilotViewModel,
    onDismiss: () -> Unit,
    completeOnboarding: Boolean = false,
    onOnboardingSkip: (() -> Unit)? = null,
    onboardingHeader: (@Composable () -> Unit)? = null,
    onboardingBusy: Boolean = false,
    onboardingFailed: Boolean = false
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var trainingStyle by remember { mutableStateOf<String?>(null) }
    var progressionMode by remember { mutableStateOf<String?>(null) }
    fun save(recommended: Boolean): PersonalPlannerSave = { h, w, goal, exp, loc, eq, days, dur, muscles, exercises ->
        if (!saving && !onboardingBusy) {
            saving = true
            failed = false
            viewModel.saveInitialProfileAndPlan(h, w, goal, exp, loc, eq, days, dur, muscles, exercises,
                completeOnboarding = completeOnboarding, useRecommendedProgram = recommended,
                trainingStyle = trainingStyle, progressionMode = progressionMode,
                onSaveResult = { success -> scope.launch { saving = false; failed = !success } })
        }
    }
    CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(state.language)) {
        PersonalPlannerModalDialog(
            initialHeightCm = state.userHeightCm,
            initialWeightKg = state.userWeightKg,
            initialGoalHu = state.userFitnessGoalHu,
            initialExperienceHu = state.userExperienceLevelHu,
            initialLocationHu = state.userWorkoutLocationHu,
            initialEquipmentHu = state.userSelectedEquipmentHu,
            initialDaysPerWeek = state.userScheduleDaysPerWeek,
            initialDurationMin = state.userWorkoutDurationMin,
            initialExcludedMuscles = state.userExcludedMusclesHu,
            initialExcludedExercises = state.userExcludedExercisesHu,
            saving = saving || onboardingBusy,
            onOnboardingSkip = onOnboardingSkip,
            onboardingHeader = onboardingHeader,
            failed = failed || onboardingFailed,
            gentlerStart = com.example.model.suggestGentlerStarterPlan(state.todayRecoveryReading),
            trainingStyle = trainingStyle,
            progressionMode = progressionMode,
            onTrainingModesChange = { style, progression ->
                trainingStyle = style
                progressionMode = progression
            },
            onSaveAndOpenPlan = save(false),
            onUseRecommendedPlan = save(true),
            recommendProgram = { equipment, location, experience, goal, days, duration, muscles, exercises ->
                // Keep the recommendation current while the Room catalog is loading.
                if (state.programs.isEmpty()) null
                else viewModel.recommendStarterProgram(equipment, location, experience, goal, days, duration, muscles, exercises)
            },
            onDismiss = { if (!saving && !onboardingBusy) onDismiss() }
        )
    }
}
