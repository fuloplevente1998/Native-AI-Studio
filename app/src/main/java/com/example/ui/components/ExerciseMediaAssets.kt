package com.example.ui.components

import com.example.model.ExerciseItem

private val builtinMediaId = Regex("[a-z0-9-]+")

internal class ExerciseMediaAssets private constructor(private val id: String) {
    val still = "$id.webp"
    val clip = "exercise-videos/$id/clip.mp4"
    val poster = "exercise-videos/$id/poster.webp"

    companion object {
        fun forExercise(id: String?, isCustom: Boolean): ExerciseMediaAssets? =
            id?.takeIf { !isCustom && builtinMediaId.matches(it) }?.let(::ExerciseMediaAssets)
    }
}

internal fun List<ExerciseItem>.findExerciseForVideo(title: String, id: String?): ExerciseItem? {
    if (!id.isNullOrBlank()) return firstOrNull { it.id == id }
    return filter { exercise ->
        listOf(exercise.nameHu, exercise.nameEn, exercise.nameDe, exercise.nameRo)
            .any { it.equals(title.trim(), ignoreCase = true) }
    }.singleOrNull()
}
