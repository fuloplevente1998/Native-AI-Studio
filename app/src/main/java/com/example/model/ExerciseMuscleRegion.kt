package com.example.model

/** Curated UI metadata for the built-in catalog. No changes to stored exercise or workload data. */
internal enum class ExerciseMuscleRegion(
    val category: ExerciseCategory,
    private val hu: String,
    private val en: String,
    private val de: String,
    private val ro: String,
    private vararg val exerciseIds: String
) {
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
        AppLanguage.EN -> en
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }

    fun matches(exercise: ExerciseItem) =
        !exercise.isCustom && exercise.category == category && exercise.id in exerciseIds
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
        AppLanguage.EN -> en
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }

    fun matches(equipment: String) = keywords.any { equipment.contains(it, ignoreCase = true) }
}
