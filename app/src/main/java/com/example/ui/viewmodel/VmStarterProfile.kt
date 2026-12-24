package com.example.ui.viewmodel

import com.example.model.AppLanguage
import com.example.model.TrainingProgramModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal fun TrainPilotViewModel.parseEquipmentSelectionToGearKeys(equipmentHu: String): Pair<Set<String>, Boolean> =
    com.example.model.MyEquipment.parseGearKeys(equipmentHu)

internal fun TrainPilotViewModel.starterPlan(equipment: String, location: String, experience: String, duration: Int,
    muscles: Set<String>, exercises: Set<String>, gentlerStart: Boolean = false): com.example.model.StudioStarterPlan {
    val (gear, bodyweight) = parseEquipmentSelectionToGearKeys(equipment)
    return com.example.model.StudioStarterPlan(gear, bodyweight, location, experience, duration, muscles, exercises, gentlerStart)
}

internal fun TrainPilotViewModel.recommendStarterProgram(equipment: String, location: String, experience: String,
    goal: String, daysPerWeek: Int, duration: Int, muscles: Set<String>, exercises: Set<String>): String? {
    val state = _uiState.value
    return starterPlan(equipment, location, experience, duration, muscles, exercises)
        .recommend(state.programs, goal, daysPerWeek)?.localizedName(state.language)
}

fun TrainPilotViewModel.saveInitialProfileAndPlan(
    heightCm: Int,
    weightKg: Float,
    goalHu: String,
    experienceHu: String,
    locationHu: String,
    equipmentHu: String,
    daysPerWeek: Int,
    durationMin: Int,
    excludedMuscles: Set<String>,
    excludedExercises: Set<String>,
    completeOnboarding: Boolean = false,
    useRecommendedProgram: Boolean = false,
    trainingStyle: String? = null,
    progressionMode: String? = null,
    onSaveResult: ((Boolean) -> Unit)? = null
) {
    val state = _uiState.value
    val gearLabels = com.example.model.MyEquipment.selectedLabels(equipmentHu)
    val planner = starterPlan(equipmentHu, locationHu, experienceHu, durationMin, excludedMuscles, excludedExercises,
        gentlerStart = com.example.model.suggestGentlerStarterPlan(state.todayRecoveryReading))
    val recommended = if (useRecommendedProgram) planner.recommend(state.programs, goalHu, daysPerWeek) else null
    val draft = if (useRecommendedProgram) null
        else planner.buildFromTemplates(state.exercises, state.programs, goalHu, daysPerWeek)
    val newProgram = if (useRecommendedProgram) {
        recommended ?: run { onSaveResult?.invoke(false); return }
    } else {
        val planned = draft ?: run { onSaveResult?.invoke(false); return }
        val source = state.programs.firstOrNull { it.id == planned.sourceId }
        val generatedProgramId = "custom_plan_" + java.util.UUID.randomUUID()
        val gearSummaryTokens = gearLabels
        val shortGearTag = when {
            gearSummaryTokens.size > 2 -> "${gearSummaryTokens.take(2).joinToString(" + ")} (+${gearSummaryTokens.size - 2})"
            gearSummaryTokens.isNotEmpty() -> gearSummaryTokens.joinToString(" + ")
            else -> locationHu
        }

        val goalEn = com.example.localization.StudioProfileOptionLabels.goal(goalHu, AppLanguage.EN)
        val goalDe = com.example.localization.StudioProfileOptionLabels.goal(goalHu, AppLanguage.DE)
        val goalRo = com.example.localization.StudioProfileOptionLabels.goal(goalHu, AppLanguage.RO)
        val locEn = com.example.localization.StudioProfileOptionLabels.location(locationHu, AppLanguage.EN)
        val locDe = com.example.localization.StudioProfileOptionLabels.location(locationHu, AppLanguage.DE)
        val locRo = com.example.localization.StudioProfileOptionLabels.location(locationHu, AppLanguage.RO)
        val expEn = com.example.localization.StudioProfileOptionLabels.experience(experienceHu, AppLanguage.EN)
        val expDe = com.example.localization.StudioProfileOptionLabels.experience(experienceHu, AppLanguage.DE)
        val expRo = com.example.localization.StudioProfileOptionLabels.experience(experienceHu, AppLanguage.RO)

        TrainingProgramModel(
            id = generatedProgramId,
            nameHu = "Egyéni $goalHu Terv ($locationHu)",
            nameEn = "Personalized $goalEn Plan ($locEn)",
            subtitleHu = "$experienceHu • Heti $daysPerWeek nap • $durationMin perc • $shortGearTag",
            subtitleEn = "$expEn • $daysPerWeek days/week • $durationMin min",
            tagsHu = listOf(goalHu, locationHu, shortGearTag, "Egyéni").distinct(),
            isCustom = true,
            isActive = true,
            days = planned.days.mapIndexed { index, exercises ->
                val letter = 'A' + index
                val templateDay = source?.days?.getOrNull(index)
                com.example.model.ProgramDayModel(
                    id = "${generatedProgramId}_day$letter",
                    dayCode = "$letter nap",
                    titleHu = templateDay?.titleHu ?: "$letter nap",
                    titleEn = templateDay?.titleEn ?: "Day $letter",
                    durationMinutes = durationMin,
                    exercises = exercises,
                    titleDe = templateDay?.titleDe ?: "Tag $letter",
                    titleRo = templateDay?.titleRo ?: "Ziua $letter"
                )
            },
            nameDe = "Individueller $goalDe-Plan ($locDe)",
            nameRo = "Plan personalizat $goalRo ($locRo)",
            subtitleDe = "$expDe • $daysPerWeek Tage/Woche • $durationMin Min.",
            subtitleRo = "$expRo • $daysPerWeek zile/săpt. • $durationMin min",
            tagsEn = listOf(goalEn, locEn, "Custom").distinct(),
            tagsDe = listOf(goalDe, locDe, "Individuell").distinct(),
            tagsRo = listOf(goalRo, locRo, "Personalizat").distinct()
        )

    }
    val updatedPrograms = if (recommended == null) {
        listOf(newProgram) + state.programs.map { it.copy(isActive = false) }
    } else {
        state.programs.map { it.copy(isActive = it.id == newProgram.id) }
    }
    persistProgramsToRoomAsync(JSONObject()
        .put("height", heightCm).put("weight", weightKg.toDouble())
        .put("goal", goalHu).put("experience", experienceHu).put("location", locationHu)
        .put("gear", JSONArray(gearLabels))
        .put("daysPerWeek", daysPerWeek).put("minutes", durationMin)
        .put("avoidAreas", JSONArray(excludedMuscles.toList()))
        .put("excluded", JSONArray(excludedExercises.toList())),
        completeOnboarding = completeOnboarding,
        proposedPrograms = updatedPrograms,
        profileProgramToWrite = newProgram.id.takeIf { recommended == null },
        profileSourceTemplateId = draft?.sourceId,
        trainingStyle = trainingStyle,
        progressionMode = progressionMode,
        onSaveResult = { success ->
            if (success) _uiState.update {
                it.copy(userHeightCm = heightCm, userWeightKg = weightKg, userFitnessGoalHu = goalHu,
                    userExperienceLevelHu = experienceHu, userWorkoutLocationHu = locationHu,
                    userSelectedEquipmentHu = gearLabels.joinToString(", "), userGearConfigured = gearLabels.isNotEmpty(),
                    userScheduleDaysPerWeek = daysPerWeek,
                    workoutGoalTarget = if (it.workoutGoalSaved) it.workoutGoalTarget else daysPerWeek.coerceIn(1, 7),
                    weeklyGoalTarget = if (it.workoutGoalSaved) it.weeklyGoalTarget else daysPerWeek.coerceIn(1, 7),
                    userWorkoutDurationMin = durationMin, userExcludedMusclesHu = excludedMuscles,
                    userExcludedExercisesHu = excludedExercises,
                    programs = if (recommended == null) listOf(newProgram) +
                        it.programs.filterNot { program -> program.id == newProgram.id }
                            .map { program -> program.copy(isActive = false) }
                    else it.programs.map { program -> program.copy(isActive = program.id == newProgram.id) },
                    editingProgramId = newProgram.id)
            }
            onSaveResult?.invoke(success)
        })
}
