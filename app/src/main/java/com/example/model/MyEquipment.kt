package com.example.model

import com.repforge.app.NativePlannerPolicy

/** How well an exercise fits the user's saved equipment. UNKNOWN is never hidden or guessed. */
internal enum class EquipmentFit { YES, NO, UNKNOWN }

/**
 * "Az eszközeim": the equipment list lives in the training profile (`settings.profile.gear`
 * / `location`), the same data the personal planner edits. No separate store.
 */
internal object MyEquipment {
    // One vocabulary for both profile editors and the exercise filters.
    private val labelByKey = linkedMapOf(
        "bodyweight" to "Saját testsúly",
        "dumbbell" to "Egykezes kézisúlyzó (1 db)",
        "dumbbells" to "Kézisúlyzó pár (2 db)",
        "barbell" to "Kétkezes rúd (Súlyzórúd)",
        "bench" to "Pad / Szék / Kanapé",
        "lifting-bench" to "Fekvenyomó pad",
        "incline-bench" to "Állítható fekvenyomó pad",
        "rack" to "Biztonsági állvány",
        "support" to "Stabil támaszték / Fal / Szék",
        "step" to "Fellépő / Doboz / Lépcső",
        "pullupbar" to "Húzódzkodó rúd",
        "dipbars" to "Tolódzkodó korlát",
        "bands" to "Gumiszalag / Ellenállás-szalag",
        "kettlebell" to "Kettlebell",
        "machines" to "Edzőtermi gépek / Csigás gépek",
        "low-bar" to "Alacsony stabil rúd",
        "band-anchor" to "Biztonságos szalagrögzítő"
    )
    val labels = labelByKey.values.toList()
    private val keyByLabel = labelByKey.entries.associate { it.value.lowercase() to it.key }
    val locations: List<String> = listOf("Otthon", "Edzőterem", "Vegyes (Otthon + Terem)", "Szabadtér / Street workout")

    val presetBodyweight: List<String> = listOf("Saját testsúly")
    val presetHome: List<String> = listOf("Saját testsúly", "Egykezes kézisúlyzó (1 db)", "Kézisúlyzó pár (2 db)",
        "Pad / Szék / Kanapé", "Stabil támaszték / Fal / Szék", "Húzódzkodó rúd", "Gumiszalag / Ellenállás-szalag")
    val presetGym: List<String> = labels

    private val splitLowBar = Regex("""(^|,)\s*alacsony\s*,\s*stabil rúd(?=\s*(,|$))""", RegexOption.IGNORE_CASE)
    private fun keys(vararg values: String) = values.map { labelByKey.getValue(it) }

    // Only expand recognized presets. In particular a machines-only profile has no rack.
    private val presets = mapOf(
        "teljes edzőterem" to presetGym,
        "teljes edzőtermi géppark" to keys("machines"),
        "otthoni alap" to presetHome,
        "csak saját testsúly" to presetBodyweight,
        "kézisúlyzó és pad" to keys("bodyweight", "dumbbell", "dumbbells", "bench", "support"),
        "kézisúlyzó (pad nélkül)" to keys("bodyweight", "dumbbell", "dumbbells"),
        "gumiszalag és rúd" to keys("bodyweight", "bands", "pullupbar", "barbell"),
        "kettlebell és saját testsúly" to keys("bodyweight", "kettlebell"),
        "1 kézisúlyzó" to keys("dumbbell"),
        "2 kézisúlyzó" to keys("dumbbells"),
        "kézisúlyzó" to keys("dumbbells"),
        "kézi súlyzó" to keys("dumbbells"),
        "kétkezes rúd" to keys("barbell"),
        "gumiszalag" to keys("bands")
    )

    fun selectedLabels(equipmentHu: String): List<String> {
        val repaired = splitLowBar.replace(equipmentHu) { it.groupValues[1] + labelByKey.getValue("low-bar") }
        val selected = linkedSetOf<String>()
        for (raw in repaired.split(',')) {
            val label = raw.trim()
            if (label.isEmpty()) continue
            val lower = label.lowercase()
            val preset = presets[lower]
            if (preset != null) selected.addAll(preset)
            else selected.add(labelByKey[keyByLabel[lower] ?: lower] ?: label)
        }
        return selected.toList()
    }

    fun parseGearKeys(equipmentHu: String): Pair<Set<String>, Boolean> {
        val selected = selectedLabels(equipmentHu)
        val gear = linkedSetOf<String>()
        for (label in selected) {
            val key = keyByLabel[label.lowercase()] ?: continue
            if (key == "bodyweight") continue
            gear.add(key)
            when (key) {
                "dumbbells" -> gear.add("dumbbell")
                "bench" -> gear.add("support")
                "lifting-bench" -> gear.add("bench")
                "incline-bench" -> gear.addAll(listOf("bench", "lifting-bench"))
            }
        }
        return gear to (selected.isEmpty() || labelByKey.getValue("bodyweight") in selected)
    }

    fun gearKeys(equipmentHu: String): Set<String> = parseGearKeys(equipmentHu).first

    /** Keep raw keys for custom exercise requirements, resolve saved labels for built-ins. */
    fun profileGearKeys(profile: org.json.JSONObject): Set<String> {
        val rows = profile.optJSONArray("gear") ?: return emptySet()
        val raw = (0 until rows.length()).map { rows.optString(it) }.filter(String::isNotBlank)
        return raw.toSet() + gearKeys(raw.joinToString(","))
    }

    fun fit(exerciseId: String, isCustom: Boolean, equipmentHu: String): EquipmentFit =
        fit(exerciseId, isCustom, gearKeys(equipmentHu))

    fun fit(exerciseId: String, isCustom: Boolean, gear: Set<String>): EquipmentFit {
        if (isCustom) return EquipmentFit.UNKNOWN
        val needs = NativePlannerPolicy.equipmentNeeds(exerciseId) ?: return EquipmentFit.UNKNOWN
        return if (NativePlannerPolicy.hasEquipment(exerciseId, needs, gear)) EquipmentFit.YES else EquipmentFit.NO
    }

    /** Empty gear means "not set up yet": callers must not narrow any list. */
    fun isConfigured(equipmentHu: String): Boolean = selectedLabels(equipmentHu).isNotEmpty()

    fun toggled(current: List<String>, label: String): List<String> =
        if (label in current) current - label else current + label
}
