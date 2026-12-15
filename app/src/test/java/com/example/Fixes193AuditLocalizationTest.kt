package com.example

import com.repforge.app.NativeStatusText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 193: the native workout engine states its refusals in Hungarian (its own tests pin that exact text), and the
 * screens show them through NativeStatusText. The guard below keeps that table complete: a new Hungarian sentence in
 * the engine files fails here until it has an English, German and Romanian row. Plain JVM, working directory app/.
 */
class Fixes193AuditLocalizationTest {
    private val engineFiles = listOf(
        "com/repforge/app/NativeWorkoutEditing.kt",
        "com/repforge/app/ui/workout/ActiveWorkoutViewModel.kt"
    )
    private val hungarianAccents = "áéíóöőúüűÁÉÍÓÖŐÚÜŰ"
    /** Default title of a saved workout, data and not a message. */
    private val notMessages = setOf("Edzés")
    private val stringLiteral = Regex("\"((?:[^\"\\\\\\n]|\\\\.)*)\"")

    private fun source(path: String): String = File("src/main/java/$path").readText()
    private fun count(text: String, needle: String): Int = Regex(Regex.escape(needle)).findAll(text).count()

    private fun accentedLiterals(path: String): List<String> =
        stringLiteral.findAll(source(path)).map { it.groupValues[1] }.filter { text -> text.any { it in hungarianAccents } }.toList()

    @Test fun everyHungarianSentenceOfTheEngineFilesHasATranslation() {
        val exact = NativeStatusText.exactKeys()
        val leads = NativeStatusText.leadKeys()
        val missing = ArrayList<String>()
        var scanned = 0
        for (path in engineFiles) {
            for (text in accentedLiterals(path)) {
                scanned++
                if (text in notMessages) continue
                // A message with a dynamic tail is known by the text in front of the first template.
                val known = if (text.contains('$')) text.substringBefore('$') in leads else text in exact
                if (!known) missing.add("$path: $text")
            }
        }
        assertTrue("the scan found no Hungarian literals, the guard is blind", scanned > 50)
        assertTrue("Hungarian sentences without English, German and Romanian text:\n" + missing.joinToString("\n"), missing.isEmpty())
    }

    @Test fun everyRowHasEnglishGermanAndRomanianText() {
        assertEquals("a key written twice would hide a row", NativeStatusText.rowCount(),
            NativeStatusText.exactKeys().size + NativeStatusText.leadKeys().size)
        for (hungarian in NativeStatusText.exactKeys() + NativeStatusText.leadKeys()) {
            for (code in listOf("en", "de", "ro")) {
                val text = NativeStatusText.localize(hungarian, code)
                assertTrue("$code text of '$hungarian' is blank", text.isNotBlank())
                assertTrue("$code text of '$hungarian' is still Hungarian", text != hungarian)
            }
        }
    }

    @Test fun localizeTranslatesKnownTextAndKeepsEverythingElse() {
        val sentence = "Nincs előkészített natív edzés."
        assertEquals("There is no prepared workout.", NativeStatusText.localize(sentence, "en"))
        assertEquals("Es ist kein Training vorbereitet.", NativeStatusText.localize(sentence, "DE"))
        assertEquals("Nu există niciun antrenament pregătit.", NativeStatusText.localize(sentence, "ro"))
        assertEquals(sentence, NativeStatusText.localize(sentence, "hu"))
        assertEquals(sentence, NativeStatusText.localize(sentence, "xx"))
        assertEquals("a new or system text is never hidden or guessed", "Valami új, ismeretlen üzenet",
            NativeStatusText.localize("Valami új, ismeretlen üzenet", "en"))
        assertEquals("", NativeStatusText.localize("", "en"))
        // The dynamic tail of a message stays as the engine wrote it.
        assertEquals("The background timer did not start: timeout",
            NativeStatusText.localize("A háttéridőzítő nem indult: timeout", "en"))
        assertEquals("Der Hintergrund-Timer wurde nicht gestartet: timeout",
            NativeStatusText.localize("A háttéridőzítő nem indult: timeout", "de"))
    }

    @Test fun finishWorkoutBannersAreLocalisedWhereTheyAreWritten() {
        val text = source("com/example/ui/viewmodel/VmFinishWorkout.kt")
        val banners = Regex("statusBannerMessage\\s*=\\s*(\\S+)").findAll(text).map { it.groupValues[1] }.toList()
        assertEquals(4, banners.size)
        banners.forEach { assertTrue("banner is not localised: $it", it.startsWith("tr(")) }
        // The reason of a refusal comes from the engine in Hungarian and is translated for the banner.
        assertTrue(text.contains("com.repforge.app.NativeStatusText.localize(it, st.language.code)"))
    }

    @Test fun statusSinksShowTheLocalisedText() {
        val sink = "com.repforge.app.NativeStatusText.localize(it, uiState.language.code)"
        assertEquals(2, count(source("com/example/ui/screens/measure/ActiveBilateralWorkoutScreen.kt"), sink))
        assertEquals(2, count(source("com/example/ui/screens/measure/ActiveTimedWorkoutScreen.kt"), sink))
        assertEquals(1, count(source("com/example/MainActivity.kt"), sink))
    }
}
