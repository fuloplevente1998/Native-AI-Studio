package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.repforge.app.data.store.AppLanguagePreference
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.localization.AppLanguageOptions
import com.repforge.app.localization.I18nOverlay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/**
 * FIXES 205 – extra app languages as an overlay on English (approved picker mockup A).
 * Lookup rules, shipped tables complete against the English catalog, generated Android resources equal to
 * values-en, the stored language pair, backups, and a guard that no English branch bypasses the overlay.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes205I18nOverlayTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun store() = TrainPilotSettingsStore(context, publishTheme = {})
    private val placeholder = Regex("""\{\d+\}""")

    @After fun clearOverlay() = I18nOverlay.install(null)

    private fun table(code: String, vararg pairs: Pair<String, String>) = I18nOverlay.Table(code, mapOf(*pairs))

    private fun jsonObject(file: File): JsonObject = Json.parseToJsonElement(file.readText(Charsets.UTF_8)) as JsonObject

    @Test fun exactMatchThenMostSpecificTemplateElseEnglish() {
        I18nOverlay.install(table("es", "Home" to "Inicio", "{0} of {1}" to "{0} de {1}",
            "Set {0} of {1}" to "Serie {0} de {1}", "{1} kg × {0}" to "{0} × {1} kg", "{0}%" to "{0} %"))
        assertEquals("es", I18nOverlay.code)
        assertEquals("Inicio", I18nOverlay.en("Home"))
        assertEquals("Serie 2 de 5", I18nOverlay.en("Set 2 of 5"))
        assertEquals("3 de 4", I18nOverlay.en("3 of 4"))
        assertEquals("8 × 60 kg", I18nOverlay.en("60 kg × 8"))
        // A template without fixed words would match everything, so it is ignored.
        assertEquals("50%", I18nOverlay.en("50%"))
        assertEquals("Untranslated text", I18nOverlay.en("Untranslated text"))
        assertEquals("", I18nOverlay.en(""))
        I18nOverlay.install(null)
        assertNull(I18nOverlay.code)
        assertEquals("Home", I18nOverlay.en("Home"))
        assertEquals("en", I18nOverlay.resourceLanguage("en"))
        assertEquals("hu", I18nOverlay.resourceLanguage("hu"))
    }

    @Test fun exerciseStepsUseTheWholeNotesTranslationOrEachStep() {
        I18nOverlay.install(table("fr", "Brace. Lift slowly." to "Gainez-vous. Montez lentement.", "Breathe." to "Respirez."))
        assertEquals(listOf("Gainez-vous.", "Montez lentement."), I18nOverlay.enSteps(listOf("Brace.", "Lift slowly.")))
        assertEquals(listOf("Respirez.", "Rest."), I18nOverlay.enSteps(listOf("Breathe.", "Rest.")))
        assertEquals("fr", I18nOverlay.resourceLanguage("en"))
        assertEquals("de", I18nOverlay.resourceLanguage("de"))
    }

    @Test fun selectLoadsAShippedTableAndClearsForBuiltInOrUnknownCodes() = runBlocking {
        I18nOverlay.select(context, "es")
        assertEquals("es", I18nOverlay.code)
        assertFalse(I18nOverlay.en("Home") == "Home" && I18nOverlay.en("Settings") == "Settings")
        I18nOverlay.select(context, "xx")
        assertNull(I18nOverlay.code)
        I18nOverlay.select(context, "pl")
        I18nOverlay.select(context, null)
        assertNull(I18nOverlay.code)
    }

    @Test fun deactivateClearsAtOnceAndALaterSelectStillLoads() = runBlocking {
        // FIXES 209 (#601): switching to a built-in language clears the table synchronously, and the
        // generation guard keeps a superseded load from resurrecting the old language afterwards.
        I18nOverlay.select(context, "es")
        assertEquals("es", I18nOverlay.code)
        I18nOverlay.deactivate()
        assertNull(I18nOverlay.code)
        assertEquals("Home", I18nOverlay.en("Home"))
        I18nOverlay.select(context, "fr")
        assertEquals("fr", I18nOverlay.code)
        I18nOverlay.deactivate()
        assertNull(I18nOverlay.code)
    }

    @Test fun shippedLanguagesEqualAssetsResourcesPickerAndSystemMenu() {
        val assets = File("src/main/assets/i18n").listFiles().orEmpty().filter { it.extension == "json" }
            .map { it.nameWithoutExtension }.sorted()
        assertEquals(I18nOverlay.SHIPPED.sorted(), assets)
        I18nOverlay.SHIPPED.forEach { code ->
            val qualifier = if (code == "id") "in" else code
            assertTrue("values-$qualifier", File("src/main/res/values-$qualifier/strings.xml").isFile)
            assertTrue(code, AppLanguageOptions.available.any { it.code == code })
        }
        assertEquals(AppLanguageOptions.BUILT_IN + I18nOverlay.SHIPPED, AppLanguagePreference.SUPPORTED)
        assertEquals("fr", AppLanguagePreference.fromLocale(Locale.forLanguageTag("fr-CA")))
        assertEquals("pt", AppLanguagePreference.fromLocale(Locale.forLanguageTag("pt-BR")))
        assertEquals("en", AppLanguagePreference.fromLocale(Locale.forLanguageTag("fi-FI")))
    }

    @Test fun everyShippedTableTranslatesTheWholeEnglishCatalog() {
        val source = jsonObject(File("src/i18n/source_en.json")).keys
        assertTrue("catalog size", source.size > 2000)
        I18nOverlay.SHIPPED.forEach { code ->
            val table = jsonObject(File("src/main/assets/i18n/$code.json"))
            val problems = mutableListOf<String>()
            source.forEach { key ->
                val value = (table[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
                when {
                    value.isNullOrBlank() -> problems += "missing: $key"
                    placeholder.findAll(value).map { it.value }.sorted().toList() !=
                        placeholder.findAll(key).map { it.value }.sorted().toList() -> problems += "placeholders: $key"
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

    @Test fun generatedResourcesMatchEnglishNamesAndFormatSpecifiers() {
        val format = Regex("""%(\d+\$)?[-#+ 0,(]*\d*(\.\d+)?[sdfxXc%]""")
        fun strings(file: File): Map<String, String> = Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""",
            RegexOption.DOT_MATCHES_ALL).findAll(file.readText(Charsets.UTF_8)).associate { it.groupValues[1] to it.groupValues[2] }
        val english = strings(File("src/main/res/values-en/strings.xml"))
        assertTrue(english.size > 500)
        I18nOverlay.SHIPPED.forEach { code ->
            val translated = strings(File("src/main/res/values-${if (code == "id") "in" else code}/strings.xml"))
            assertEquals(code, english.keys, translated.keys)
            english.forEach { (name, text) ->
                assertEquals("$code/$name", format.findAll(text).map { it.value }.sorted().toList(),
                    format.findAll(translated.getValue(name)).map { it.value }.sorted().toList())
                assertFalse("$code/$name unescaped apostrophe", Regex("""(?<!\\)'""").containsMatchIn(translated.getValue(name)))
            }
        }
    }

    @Test fun overlayChoiceIsStoredAsEnglishBasePlusCodeAndSurvivesBackups() = runBlocking {
        val store = store()
        store.resetAllSettingsForEraseLocal()
        store.setLanguage("it")
        var settings = store.current()
        assertEquals("en", settings.language)
        assertEquals("it", settings.languageCode)
        assertFalse(settings.languageAuto)
        store.setLanguage("de")
        settings = store.current()
        assertEquals("de", settings.language)
        assertEquals("de", settings.languageCode)
        store.setLanguage("xx")
        assertEquals("de", store.current().languageCode)
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("language", "en")
            .put(AppLanguagePreference.EXPORT_CODE_KEY, "pl")))
        assertEquals("pl", store.current().languageCode)
        assertEquals("en", store.current().language)
        store.importPortableSettings(JSONObject().put("settings", JSONObject().put("language", "ro")))
        assertEquals("ro", store.current().languageCode)
        val migrator = File("src/main/java/com/repforge/app/data/migration/LegacyWebViewMigrator.kt").readText()
        assertTrue(migrator.contains("AppLanguagePreference.EXPORT_CODE_KEY, settings.languageCode)"))
    }

    @Test fun pickerAndActivityAreWiredToTheOverlay() {
        val selector = File("src/main/java/com/example/ui/components/StudioLanguageSelector.kt").readText()
        assertTrue(selector.contains("testTag(\"\${tag}_row\")"))
        assertTrue(selector.contains("testTag(\"\${tag}_search\")"))
        assertTrue(selector.contains("AppLanguageOptions.available.filter"))
        val activity = File("src/main/java/com/repforge/app/MainActivity.kt").readText()
        assertTrue(activity.contains("I18nOverlay.select(applicationContext,") &&
            activity.contains("LaunchedEffect(settings.languageCode) {"))
        val example = File("src/main/java/com/example/MainActivity.kt").readText()
        assertTrue(example.contains("onSelectLanguageCode = { viewModel.selectLanguageCode(it) }"))
    }

    /** Every English branch of a four-language `when` goes through the overlay, else it stays English. */
    @Test fun noEnglishBranchBypassesTheOverlay() {
        val allowed = setOf("TrainPilotStrings.kt:\"\$nextWorkoutLabel: \$dayLabel\"")
        val branch = Regex("""AppLanguage\.EN\s*->\s*("(?:[^"\\]|\\.)*")""")
        val offenders = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines().flatMap { line ->
                branch.findAll(line).map { "${file.name}:${it.groupValues[1]}" }.toList()
            }
        }.filter { it !in allowed }.toList()
        assertTrue("unhooked English branches: ${offenders.take(20)}", offenders.isEmpty())
    }
}
