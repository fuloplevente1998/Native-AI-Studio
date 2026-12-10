package com.example.model

import com.repforge.app.NativePlannerPolicy

/** How well an exercise fits the user's saved equipment. UNKNOWN is never hidden or guessed. */
internal enum class EquipmentFit { YES, NO, UNKNOWN }

/**
 * "Az eszközeim": the equipment list lives in the training profile (`settings.profile.gear`
 * / `location`), the same data the personal planner edits. No separate store.
 */
internal object MyEquipment {
    /** Canonical (Hungarian) labels, identical to the personal planner's equipment list. */
    val labels: List<String> = listOf(
        "Saját testsúly", "Egykezes kézisúlyzó (1 db)", "Kézisúlyzó pár (2 db)", "Kétkezes rúd (Súlyzórúd)",
        "Pad / Szék / Kanapé", "Fekvenyomó pad", "Állítható fekvenyomó pad", "Biztonsági állvány",
        "Stabil támaszték / Fal / Szék", "Fellépő / Doboz / Lépcső", "Húzódzkodó rúd", "Tolódzkodó korlát",
        "Gumiszalag / Ellenállás-szalag", "Kettlebell", "Edzőtermi gépek / Csigás gépek",
        "Alacsony stabil rúd", "Biztonságos szalagrögzítő"
    )
    val locations: List<String> = listOf("Otthon", "Edzőterem", "Vegyes (Otthon + Terem)", "Szabadtér / Street workout")

    val presetBodyweight: List<String> = listOf("Saját testsúly")
    val presetHome: List<String> = listOf("Saját testsúly", "Egykezes kézisúlyzó (1 db)", "Kézisúlyzó pár (2 db)",
        "Pad / Szék / Kanapé", "Stabil támaszték / Fal / Szék", "Húzódzkodó rúd", "Gumiszalag / Ellenállás-szalag")
    val presetGym: List<String> = labels

    /** Comma-joined profile `gear` text -> planner gear keys (+ whether bodyweight is allowed). */
    /** The legacy label "Alacsony, stabil rúd" contains a comma and would split into two tokens. */
    private fun normalized(text: String) = text.replace(Regex("alacsony,\\s*stabil rúd", RegexOption.IGNORE_CASE), "Alacsony stabil rúd")

    fun parseGearKeys(equipmentHu: String): Pair<Set<String>, Boolean> {
        val tokens = normalized(equipmentHu).split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }
        val gear = linkedSetOf<String>()
        var includeBodyweight = tokens.isEmpty()
        tokens.forEach { t ->
            if (t.contains("saját testsúly") || t == "bodyweight") {
                includeBodyweight = true
            }
            if (t.contains("egykezes") || t.contains("1 db") || t.contains("1 kézisúlyzó") || t == "dumbbell") {
                gear.add("dumbbell")
            }
            if (t.contains("kézisúlyzó") || t.contains("kézi súlyzó") || t.contains("2 db") || t == "dumbbells") {
                gear.add("dumbbell")
                if (!t.contains("egykezes") && !t.contains("1 db") && !t.contains("1 kézisúlyzó")) {
                    gear.add("dumbbells")
                }
            }
            if (t.contains("kétkezes rúd") || t.contains("súlyzórúd") || t == "barbell") {
                gear.add("barbell")
            }
            if (t == "pad / szék / kanapé" || t == "bench") {
                gear.add("bench")
                gear.add("support")
            }
            if ((t.contains("stabil") && !t.contains("alacsony")) || t.contains("támasz") || t.contains("fal") || t == "support") {
                gear.add("support")
            }
            if (t == "fekvenyomó pad" || t == "lifting-bench") gear.addAll(listOf("bench", "lifting-bench"))
            if (t == "állítható fekvenyomó pad" || t == "incline-bench") {
                gear.addAll(listOf("bench", "lifting-bench", "incline-bench"))
            }
            if (t == "biztonsági állvány" || t == "rack") gear.add("rack")
            if (t == "alacsony stabil rúd" || t == "alacsony, stabil rúd" || t == "low-bar") gear.add("low-bar")
            if (t == "biztonságos szalagrögzítő" || t == "band-anchor") gear.add("band-anchor")
            if (t.contains("fellépő") || t.contains("doboz") || t.contains("lépcső") || t == "step") {
                gear.add("step")
            }
            if (t.contains("húzódzkodó") || t == "pullupbar") {
                gear.add("pullupbar")
            }
            if (t.contains("tolódzkodó") || t == "dipbars") {
                gear.add("dipbars")
            }
            if (t.contains("gumiszalag") || t.contains("ellenállás") || t == "bands") {
                gear.add("bands")
            }
            if (t.contains("kettlebell")) {
                gear.add("kettlebell")
            }
            if (t.contains("edzőtermi") || t.contains("csigás") || t.contains("gépek") || t == "machines") {
                gear.add("machines")
            }
            if (t.contains("teljes edzőterem")) {
                includeBodyweight = true
                gear.addAll(listOf("dumbbell", "dumbbells", "barbell", "bench", "support", "step", "pullupbar", "dipbars", "bands", "kettlebell", "machines"))
            }
            if (t.contains("otthoni alap")) {
                includeBodyweight = true
                gear.addAll(listOf("dumbbell", "dumbbells", "bands", "pullupbar", "support", "bench"))
            }
        }
        return gear to includeBodyweight
    }

    fun gearKeys(equipmentHu: String): Set<String> = parseGearKeys(equipmentHu).first

    /** Selected labels from the stored `gear` text; legacy tokens are kept as typed. */
    fun selectedLabels(equipmentHu: String): List<String> =
        normalized(equipmentHu).split(',').map(String::trim).filter(String::isNotBlank)

    fun fit(exerciseId: String, isCustom: Boolean, equipmentHu: String): EquipmentFit {
        if (isCustom) return EquipmentFit.UNKNOWN
        val needs = NativePlannerPolicy.equipmentNeeds(exerciseId) ?: return EquipmentFit.UNKNOWN
        val (gear, _) = parseGearKeys(equipmentHu)
        return if (NativePlannerPolicy.hasEquipment(exerciseId, needs, gear)) EquipmentFit.YES else EquipmentFit.NO
    }

    /** Empty gear means "not set up yet": callers must not narrow any list. */
    fun isConfigured(equipmentHu: String): Boolean = selectedLabels(equipmentHu).isNotEmpty()

    fun toggled(current: List<String>, label: String): List<String> =
        if (label in current) current - label else current + label
}
