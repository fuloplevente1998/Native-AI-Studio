package com.repforge.app.localization

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * FIXES 205 – extra app languages on top of English.
 *
 * Hungarian, English, German and Romanian stay built in. Every other language is a table
 * `assets/i18n/<code>.json` that maps the English source text (app/src/i18n/source_en.json, made by
 * tools/i18n/extract_en.py) to the translation. While such a language is selected the app runs in English
 * and every English text passes through [en]: an exact match first, then a template whose {n} parts hold
 * numbers or names, otherwise the English text stays. Android string resources use the generated
 * values-<code> folders (tools/i18n/gen_res.py) through [resourceLanguage].
 *
 * The active table is Compose snapshot state, so composables that showed a text recompose when it changes.
 */
object I18nOverlay {
    /** Shipped overlay languages; equal to the asset files (Fixes205I18nOverlayTest). */
    val SHIPPED: List<String> = listOf("es", "fr", "it", "pt", "pl", "nl", "cs", "sk", "hr", "sv", "tr", "uk", "ja", "ko", "zh", "id")

    private val active = mutableStateOf<Table?>(null)
    private val loadLock = Mutex()

    // FIXES 209 (#601): bumped by every select/deactivate, so a table load that finishes late
    // cannot resurrect a language the user has already left.
    @Volatile private var generation: Long = 0L

    /** Code of the active overlay language, or null while a built-in language is shown. */
    val code: String? get() = active.value?.code

    /** The English [text] in the active overlay language; unchanged without an overlay or translation. */
    fun en(text: String): String = active.value?.translate(text) ?: text

    /**
     * Exercise steps are the English notes split into sentences; the catalog holds the whole notes text,
     * so the joined text is translated and split again. Otherwise each step is translated on its own.
     */
    fun enSteps(steps: List<String>): List<String> {
        val table = active.value ?: return steps
        val joined = steps.joinToString(" ")
        val whole = table.translate(joined)
        if (whole == joined) return steps.map(table::translate)
        return whole.split(SENTENCE).map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { steps }
    }

    /** Locale tag for Android resources of the base language [language] ("en" shows the overlay's resources). */
    fun resourceLanguage(language: String): String = if (language == "en") code ?: "en" else language

    /** Activates [overlay] (a [SHIPPED] code) or clears it (null/unknown). A table that cannot be read clears it. */
    suspend fun select(context: Context, overlay: String?) = loadLock.withLock {
        val ticket = ++generation
        if (overlay == null || overlay !in SHIPPED) { active.value = null; return@withLock }
        if (active.value?.code == overlay) return@withLock
        val loaded = try {
            withContext(Dispatchers.IO) {
                context.applicationContext.assets.open("i18n/$overlay.json").bufferedReader(Charsets.UTF_8).use { parse(overlay, it.readText()) }
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            null
        }
        // A deactivate() or a newer select() during the load wins; this result is already stale.
        if (ticket == generation) active.value = loaded
    }

    /**
     * FIXES 209 (#601): immediate clear when a built-in language is picked, so the UI flips in one
     * step with the table already gone; a load still in flight cannot bring the table back.
     */
    fun deactivate() {
        generation++
        active.value = null
    }

    internal fun install(table: Table?) { active.value = table }

    fun parse(code: String, json: String): Table {
        val root = Json.parseToJsonElement(json) as JsonObject
        val entries = HashMap<String, String>(root.size * 2)
        for ((key, value) in root) {
            val text = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
            if (!text.isNullOrBlank()) entries[key] = text
        }
        return Table(code, entries)
    }

    class Table(val code: String, entries: Map<String, String>) {
        private val exact = HashMap<String, String>()
        private val templates: List<Template>
        private val cache = object : LinkedHashMap<String, String>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 768
        }

        init {
            val found = ArrayList<Template>()
            for ((key, value) in entries) {
                if (PLACEHOLDER.containsMatchIn(key)) Template.of(key, value)?.let(found::add) else exact[key] = value
            }
            // The most specific template (most fixed text) wins: "Set {0} of {1}" before "{0} of {1}".
            templates = found.sortedByDescending { it.fixedLength }
        }

        val size: Int get() = exact.size + templates.size

        fun translate(text: String): String {
            if (text.isEmpty()) return text
            exact[text]?.let { return it }
            if (templates.isEmpty() || text.length > 600) return text
            synchronized(cache) { cache[text] }?.let { return it }
            val result = templates.firstNotNullOfOrNull { it.apply(text) } ?: text
            synchronized(cache) { cache[text] = result }
            return result
        }
    }

    class Template private constructor(private val pattern: Regex, private val groups: List<Int>,
        private val value: String, val fixedLength: Int) {
        fun apply(text: String): String? {
            val match = pattern.matchEntire(text) ?: return null
            val parts = HashMap<Int, String>()
            groups.forEachIndexed { index, number -> parts.putIfAbsent(number, match.groupValues[index + 1]) }
            return PLACEHOLDER.replace(value) { parts[it.groupValues[1].toInt()] ?: it.value }
        }

        companion object {
            fun of(key: String, value: String): Template? {
                val fixed = PLACEHOLDER.split(key)
                // A template needs some fixed words; "{0}" or "{0}%" alone would match everything.
                if (fixed.none { part -> part.any { it.isLetter() } }) return null
                val numbers = PLACEHOLDER.findAll(key).map { it.groupValues[1].toInt() }.toList()
                val regex = buildString {
                    fixed.forEachIndexed { index, part ->
                        append(Regex.escape(part))
                        if (index < numbers.size) append("(.+?)")
                    }
                }
                return Template(Regex(regex, RegexOption.DOT_MATCHES_ALL), numbers, value, fixed.sumOf { it.length })
            }
        }
    }

    private val PLACEHOLDER = Regex("""\{(\d+)\}""")
    private val SENTENCE = Regex("""(?<=[.!?])\s+|(?<=[。！？])|\n+""")
}
