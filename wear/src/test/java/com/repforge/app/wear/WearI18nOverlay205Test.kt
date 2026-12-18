package com.repforge.app.wear

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 205 – Wear overlay guard: SHIPPED = asset tables = full catalog coverage,
 * the same rules tools/i18n/check_wear.py applies. Also pins the WearOverlay lookup
 * order (exact, then %s/%d template) and that built-in languages stay untouched.
 */
class WearI18nOverlay205Test {

    @After fun resetOverlay() {
        WearOverlay.install(null, null)
    }

    private fun jsonObject(file: File): Map<String, String> {
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val out = LinkedHashMap<String, String>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            out[key] = root.optString(key)
        }
        return out
    }

    private fun placeholders(text: String): List<String> =
        Regex("%[0-9]*\\$?[sd]|\\{count\\}").findAll(text).map { token ->
            when {
                token.value == "{count}" -> "{count}"
                token.value.endsWith("d") -> "%d"
                else -> "%s"
            }
        }.sorted().toList()

    @Test fun shippedLanguagesEqualAssetFiles() {
        val assets = File("src/main/assets/i18n").listFiles().orEmpty()
            .filter { it.name.startsWith("wear_") && it.extension == "json" }
            .map { it.nameWithoutExtension.removePrefix("wear_") }.sorted()
        assertEquals(WearOverlay.SHIPPED.sorted(), assets)
    }

    @Test fun everyShippedTableTranslatesTheWholeWearCatalog() {
        val source = jsonObject(File("src/i18n/source_wear.json")).keys
        assertTrue("catalog size", source.size > 400)
        WearOverlay.SHIPPED.forEach { code ->
            val table = jsonObject(File("src/main/assets/i18n/wear_$code.json"))
            val problems = mutableListOf<String>()
            source.forEach { key ->
                val value = table[key]
                when {
                    value.isNullOrBlank() -> problems += "missing: $key"
                    placeholders(value) != placeholders(key) -> problems += "placeholders: $key"
                    key.takeWhile { it.isWhitespace() } != value.takeWhile { it.isWhitespace() } ||
                        key.takeLastWhile { it.isWhitespace() } != value.takeLastWhile { it.isWhitespace() } ->
                        problems += "edge-whitespace: $key"
                    key.count { it == '\n' } != value.count { it == '\n' } -> problems += "line-breaks: $key"
                }
            }
            table.keys.filter { it !in source }.forEach { problems += "unknown-key: $it" }
            assertTrue("$code: ${problems.take(10)} (${problems.size})", problems.isEmpty())
        }
    }

    @Test fun overlayLookupIsExactThenTemplateAndScopedToItsLanguage() {
        WearOverlay.install("es", mapOf(
            "Mentés" to "Guardar",
            "%d/%d sorozat kész" to "%d/%d series listas",
            "Edzés: %s" to "Entrenamiento: %s",
        ))
        assertEquals("Guardar", WearOverlay.tr("Mentés", "es"))
        assertEquals("2/5 series listas", WearOverlay.tr("2/5 sorozat kész", "es"))
        assertEquals("Entrenamiento: 3 series", WearOverlay.tr("Edzés: 3 series", "es"))
        assertNull(WearOverlay.tr("Mentés", "de"))
        assertNull(WearOverlay.tr("Mentés", "hu"))
        assertNull(WearOverlay.tr("Ismeretlen szöveg", "es"))
    }

    @Test fun wearTextPrefersOverlayAndKeepsBuiltInLanguages() {
        WearOverlay.install("es", mapOf("Mentés" to "Guardar"))
        assertEquals("Guardar", wearText("Mentés", "es"))
        assertEquals("Save", wearText("Mentés", "en"))
        assertEquals("Speichern", wearText("Mentés", "de"))
        assertEquals("Mentés", wearText("Mentés", "hu"))
        // A key missing from the overlay falls back to the built-in English selection.
        assertEquals("Delete", wearText("Törlés", "es"))
    }
}
