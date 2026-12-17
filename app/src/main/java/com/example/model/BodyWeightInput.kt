package com.example.model
import com.repforge.app.localization.I18nOverlay

/**
 * Body-weight text input. One rule serves the entry sheet (field error, Save enabled) and the
 * ViewModel (last guard before the durable write). An unreadable or out-of-range value is never
 * replaced by 0 or by the previous weight: it simply cannot be saved.
 */
object BodyWeightInput {
    const val MIN_EXCLUSIVE_KG: Float = 20f
    const val MAX_EXCLUSIVE_KG: Float = 350f

    /** Plain decimal only: no exponent, hex, NaN/Infinity or unit suffix that Kotlin's parser would accept. */
    private val plainDecimal = Regex("^\\d+(?:[.,]\\d+)?$")

    enum class Problem { NONE, EMPTY, FORMAT, RANGE }

    data class Parsed(val kg: Float?, val problem: Problem) {
        val valid: Boolean get() = problem == Problem.NONE && kg != null
    }

    fun isAccepted(kg: Float): Boolean = kg.isFinite() && kg > MIN_EXCLUSIVE_KG && kg < MAX_EXCLUSIVE_KG

    fun parse(raw: String): Parsed {
        val text = raw.trim()
        if (text.isEmpty()) return Parsed(null, Problem.EMPTY)
        if (!plainDecimal.matches(text)) return Parsed(null, Problem.FORMAT)
        val kg = text.replace(',', '.').toFloatOrNull() ?: return Parsed(null, Problem.FORMAT)
        return if (isAccepted(kg)) Parsed(kg, Problem.NONE) else Parsed(null, Problem.RANGE)
    }

    /** Field error text; null while the field is empty or valid (an empty field only disables Save). */
    fun errorText(problem: Problem, language: AppLanguage): String? = when (problem) {
        Problem.NONE, Problem.EMPTY -> null
        Problem.FORMAT -> when (language) {
            AppLanguage.HU -> "Számot adj meg, pl. 72,5"
            AppLanguage.EN -> I18nOverlay.en("Enter a number, e.g. 72.5")
            AppLanguage.DE -> "Gib eine Zahl ein, z. B. 72,5"
            AppLanguage.RO -> "Introdu un număr, de ex. 72,5"
        }
        Problem.RANGE -> when (language) {
            AppLanguage.HU -> "A testsúly 20 és 350 kg között lehet."
            AppLanguage.EN -> I18nOverlay.en("Body weight must be between 20 and 350 kg.")
            AppLanguage.DE -> "Das Körpergewicht muss zwischen 20 und 350 kg liegen."
            AppLanguage.RO -> "Greutatea trebuie să fie între 20 și 350 kg."
        }
    }
}
