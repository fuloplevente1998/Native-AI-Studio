package com.example.model

/** Alternatív gyakorlatok szűrői (kódtérkép: gyakorlatválasztó, csere mód). */
internal enum class AlternativeFilter { SAME_MUSCLE, NO_EQUIPMENT, SAME_EQUIPMENT, MY_EQUIPMENT }

private fun ExerciseItem.primaryKey(): String =
    catalogMuscleKeys.firstOrNull()?.lowercase()?.takeIf { it.isNotBlank() }
        ?: primaryMusclesHu.trim().lowercase()

/**
 * A katalógus adataiból (fő izom, eszköz, idő/ismétlés típus) számolt alternatívák; nincs kitalált
 * erősség/nehézség. A jelenlegi gyakorlat és a már az edzésben lévők kimaradnak, az idő alapú és az
 * ismétlés alapú gyakorlat nem keveredik. Sorrend: több közös izom, azonos eszköz, majd név szerint.
 */
internal fun exerciseAlternatives(
    current: ExerciseItem,
    pool: List<ExerciseItem>,
    excludeIds: Set<String>,
    filter: AlternativeFilter,
    limit: Int = 8,
    myGearText: String = ""
): List<ExerciseItem> {
    val gear = if (filter == AlternativeFilter.MY_EQUIPMENT) MyEquipment.gearKeys(myGearText) else emptySet()
    val key = current.primaryKey()
    val currentKeys = current.catalogMuscleKeys.map { it.lowercase() }.toSet()
    fun sameEquipment(ex: ExerciseItem) = ex.equipmentHu.trim().equals(current.equipmentHu.trim(), ignoreCase = true)
    return pool.asSequence()
        .filter { it.id != current.id && it.id !in excludeIds && it.isTimed == current.isTimed }
        .filter { it.primaryKey() == key && key.isNotBlank() }
        .filter {
            when (filter) {
                AlternativeFilter.SAME_MUSCLE -> true
                AlternativeFilter.NO_EQUIPMENT -> ExerciseEquipmentFilter.BODYWEIGHT.matches(it.equipmentHu)
                AlternativeFilter.SAME_EQUIPMENT -> sameEquipment(it)
                // Unknown equipment is kept (never guessed away); only a known mismatch is dropped.
                AlternativeFilter.MY_EQUIPMENT -> MyEquipment.fit(it.id, it.isCustom, gear) != EquipmentFit.NO
            }
        }
        .sortedWith(
            compareByDescending<ExerciseItem> { ex -> ex.catalogMuscleKeys.count { it.lowercase() in currentKeys } }
                .thenByDescending { sameEquipment(it) }
                .thenBy { it.nameHu }
        )
        .take(limit)
        .toList()
}
