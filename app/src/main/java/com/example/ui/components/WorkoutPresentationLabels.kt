package com.example.ui.components

import com.repforge.shared.WeightUnit
import com.repforge.app.localization.I18nOverlay
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem

/** Display-only labels; no load, repetitions, side count or volume conversion. */
internal data class StrengthColumnLabels(val weight: String, val repetitions: String)

/** Visiting an exercise, or completing just one set, is not completion. */
internal fun exerciseFullyCompleted(sets: List<ExerciseSetItem>?): Boolean =
    !sets.isNullOrEmpty() && sets.all { it.completed }

internal fun strengthColumnLabels(exercise: ExerciseItem?, language: AppLanguage, unit: WeightUnit = WeightUnit.KG): StrengthColumnLabels {
    fun word(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    val weight = when (exercise?.loadType) {
        "per_hand" -> word("${unit.symbol}/kar", "${unit.symbol}/hand", "${unit.symbol}/Hand", "${unit.symbol}/braț")
        "bodyweight" -> word("Saját súly", "Bodyweight", "Körpergewicht", "Greutate proprie")
        "assisted" -> word("${unit.symbol} segítség", "${unit.symbol} assist", "${unit.symbol} Hilfe", "${unit.symbol} asist.")
        else -> unit.symbol // total and single_dumbbell are the actual entered load, not a derived sum.
    }
    val timed = exercise?.measurementType == "time" || exercise?.repUnit?.trim()?.startsWith("mp") == true
    return StrengthColumnLabels(weight, if (timed) word("mp", "sec", "Sek.", "sec")
        else word("ism.", "reps", "Wdh.", "rep."))
}

/** Keep the canonical active snapshot's units through restore, even if the catalog differs. */
internal fun withNativeStrengthUnits(catalog: ExerciseItem, loadType: String?, repUnit: String?): ExerciseItem =
    catalog.copy(loadType = loadType?.takeIf { it.isNotBlank() } ?: catalog.loadType,
        repUnit = repUnit ?: catalog.repUnit)

/** Suppress only a repeated day code; a user's distinct title remains visible. */
internal fun secondaryWorkoutDayTitle(code: String, title: String): String? {
    fun normalized(value: String) = value.trim().lowercase(java.util.Locale.ROOT)
        .replace(Regex("\\b(nap|day|tag|ziua|zi)\\b"), "")
        .replace(Regex("[\\s.·:–—-]+"), "")
    return title.takeIf { it.isNotBlank() && normalized(it) != normalized(code) }
}
