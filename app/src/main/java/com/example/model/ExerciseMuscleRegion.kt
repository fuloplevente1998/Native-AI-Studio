package com.example.model
import com.repforge.app.localization.I18nOverlay

/** Library filters for catalog muscle roles and curated exercise-level regions. */
internal enum class ExerciseMuscleRegion(
    val category: ExerciseCategory,
    private val hu: String,
    private val en: String,
    private val de: String,
    private val ro: String,
    private vararg val exerciseIds: String,
    private val catalogKey: String? = null
) {
    CHEST(ExerciseCategory.CHEST, "Mell", "Chest", "Brust", "Piept", catalogKey = "chest"),
    BACK(ExerciseCategory.BACK, "Hát", "Back", "Rücken", "Spate", catalogKey = "back"),
    SHOULDERS(ExerciseCategory.SHOULDERS, "Váll", "Shoulders", "Schultern", "Umeri", catalogKey = "shoulders"),
    ARMS(ExerciseCategory.ARMS, "Kar", "Arms", "Arme", "Brațe", catalogKey = "arms"),
    BICEPS(ExerciseCategory.ARMS, "Bicepsz", "Biceps", "Bizeps", "Biceps", catalogKey = "biceps"),
    TRICEPS(ExerciseCategory.ARMS, "Tricepsz", "Triceps", "Trizeps", "Triceps", catalogKey = "triceps"),
    FOREARMS(ExerciseCategory.ARMS, "Alkar", "Forearms", "Unterarme", "Antebrațe", catalogKey = "forearms"),
    CORE(ExerciseCategory.CORE, "Törzs", "Core", "Rumpf", "Trunchi", catalogKey = "core"),
    ABS(ExerciseCategory.CORE, "Has", "Abs", "Bauch", "Abdomen", catalogKey = "abs"),
    LEGS(ExerciseCategory.LEGS, "Láb", "Legs", "Beine", "Picioare", catalogKey = "legs"),
    CALVES(ExerciseCategory.LEGS, "Vádli", "Calves", "Waden", "Gambe",
        "calf-raise", "leg-press-calf", "standing-calf-raise", "seated-calf-raise"),
    UPPER_CHEST(ExerciseCategory.CHEST, "Felső mell", "Upper chest", "Obere Brust", "Piept superior",
        "incline-db-press", "single-arm-incline-press", "incline-bench-press", "decline-pushup"),
    LOWER_CHEST(ExerciseCategory.CHEST, "Alsó mell", "Lower chest", "Untere Brust", "Piept inferior",
        "dip", "incline-pushup"),
    FRONT_DELTOID(ExerciseCategory.SHOULDERS, "Első delta", "Front deltoid", "Vordere Schulter", "Deltoid anterior",
        "db-ohp", "single-arm-db-ohp", "machine-shoulder-press", "pike-pushup", "band-overhead-press",
        "kb-press", "barbell-overhead-press", "arnold-press", "db-front-raise"),
    SIDE_DELTOID(ExerciseCategory.SHOULDERS, "Oldalsó delta", "Side deltoid", "Seitliche Schulter", "Deltoid lateral",
        "lateral-raise", "cable-lateral-raise"),
    REAR_DELTOID(ExerciseCategory.SHOULDERS, "Hátsó delta", "Rear deltoid", "Hintere Schulter", "Deltoid posterior",
        "db-reverse-fly", "face-pull", "band-face-pull"),
    LATS(ExerciseCategory.BACK, "Széles hátizom", "Lats", "Breiter Rückenmuskel", "Marele dorsal",
        "lat-pulldown", "pullup", "chinup", "negative-pullup", "assisted-pullup-machine",
        "band-lat-pulldown", "one-arm-row", "kb-row"),
    UPPER_BACK(ExerciseCategory.BACK, "Felső hát", "Upper back", "Oberer Rücken", "Spate superior",
        "barbell-row", "seated-cable-row", "inverted-row", "band-row", "chest-supported-db-row",
        "t-bar-row", "pendlay-row", "scapular-pullup"),
    QUADS(ExerciseCategory.LEGS, "Combfeszítő", "Quadriceps", "Quadrizeps", "Cvadriceps",
        "db-squat", "goblet-squat", "leg-press", "bodyweight-squat", "leg-extension", "prisoner-squat",
        "single-leg-squat", "db-front-squat", "single-leg-press", "kb-goblet-squat",
        "barbell-back-squat", "barbell-front-squat", "hack-squat"),
    HAMSTRINGS(ExerciseCategory.LEGS, "Combhajlító", "Hamstrings", "Beinbeuger", "Ischiogambieri",
        "rdl", "leg-curl", "db-rdl", "seated-leg-curl", "single-leg-seated-curl", "barbell-good-morning",
        "single-leg-db-rdl", "stiff-leg-deadlift"),
    GLUTES(ExerciseCategory.LEGS, "Farizom", "Glutes", "Gesäß", "Fesieri",
        "glute-bridge", "barbell-hip-thrust", "single-leg-glute-bridge", "hip-abduction-machine");

    fun label(language: AppLanguage) = when (language) {
        AppLanguage.HU -> hu
        AppLanguage.EN -> I18nOverlay.en(en)
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }

    fun matches(exercise: ExerciseItem): Boolean {
        if (this == ARMS) return exercise.category == category
        if (catalogKey == null) return !exercise.isCustom && exercise.category == category && exercise.id in exerciseIds
        if ((this == ABS || this == CORE) &&
            exercise.primaryMusclesHu.split(',', '/').any { canonicalMuscleKey(it) == "abs" }) return true
        if (exercise.catalogMuscleKeys.isNotEmpty()) return exercise.catalogMuscleKeys.any {
            val key = canonicalMuscleKey(it)
            key == catalogKey || (this == CORE && key == "abs")
        }
        return catalogKey in categoryMuscleKeys && exercise.category == category
    }

    companion object {
        fun forCategory(category: ExerciseCategory): ExerciseMuscleRegion? = entries.firstOrNull { it.category == category }

        private val categoryMuscleKeys = setOf("chest", "back", "shoulders", "core", "legs")

        fun catalogLabel(key: String, language: AppLanguage): String =
            entries.firstOrNull { it.catalogKey == canonicalMuscleKey(key) }?.label(language)
                ?: translateSingleMuscleLabel(key.replaceFirstChar { it.uppercase() }, language)
    }
}

private fun canonicalMuscleKey(key: String): String = when (val normalized = key.trim().lowercase()) {
    "mell", "mellkas", "push" -> "chest"
    "hát", "pull", "lats" -> "back"
    "váll", "delts" -> "shoulders"
    "bicepsz" -> "biceps"
    "tricepsz" -> "triceps"
    "alkar" -> "forearms"
    "törzs" -> "core"
    "has", "hasizom", "hasizmok", "oldalsó hasizom", "abdominals", "rectus abdominis", "obliques" -> "abs"
    "láb", "comb", "quads", "hamstrings", "glutes", "calves", "farizom", "vádli" -> "legs"
    else -> normalized
}

internal enum class ExerciseEquipmentFilter(
    private val hu: String, private val en: String, private val de: String, private val ro: String,
    private vararg val keywords: String
) {
    DUMBBELL("Kézisúlyzó", "Dumbbell", "Kurzhantel", "Ganteră", "kézisúlyzó", "dumbbell"),
    BARBELL("Kétkezes rúd", "Barbell", "Langhantel", "Bară", "kétkezes rúd", "súlyzórúd", "barbell"),
    CABLE("Csiga", "Cable", "Kabelzug", "Scripete", "csig", "cable"),
    BODYWEIGHT("Testsúly", "Bodyweight", "Körpergewicht", "Greutate corporală", "testsúly", "bodyweight"),
    KETTLEBELL("Kettlebell", "Kettlebell", "Kettlebell", "Kettlebell", "kettlebell"),
    BAND("Gumiszalag", "Resistance band", "Widerstandsband", "Bandă elastică", "gumiszalag", "resistance band"),
    MACHINE("Gép", "Machine", "Maschine", "Aparat", "gép", "machine");

    fun label(language: AppLanguage) = when (language) {
        AppLanguage.HU -> hu
        AppLanguage.EN -> I18nOverlay.en(en)
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }

    fun matches(equipment: String) = keywords.any { equipment.contains(it, ignoreCase = true) }
}
