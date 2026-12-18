package com.repforge.app.wear

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/**
 * FIXES 205 – Wear overlay languages on top of the built-in hu/en/de/ro texts.
 *
 * The phone ships its extra languages as `assets/i18n/<code>.json` tables keyed by the
 * English source text (see I18nOverlay in the app module). The watch keeps its own,
 * smaller system: the Hungarian text is the key, the table lives in
 * `assets/i18n/wear_<code>.json`, and every existing Wear text mechanism asks [tr]
 * before its built-in hu/en/de/ro selection. The watch follows its own system locale;
 * no phone sync protocol is involved. While an overlay language is active a missing
 * entry falls back to the previous behaviour of the owning mechanism.
 *
 * Lookup order in [tr]: exact match, then a `%s`/`%d` template match (the composed
 * UI strings built with String.format, e.g. "3/5 sorozat kész" against
 * "%d/%d sorozat kész").
 */
internal object WearOverlay {
    /** Shipped overlay languages; equal to the wear_<code>.json asset files. */
    val SHIPPED: List<String> = listOf(
        "es", "fr", "it", "pt", "pl", "nl", "cs", "sk", "hr", "sv", "tr", "uk", "ja", "ko", "zh", "id"
    )

    @Volatile
    private var table: Map<String, String>? = null

    @Volatile
    private var templates: List<Template> = emptyList()

    /** Code of the active overlay language, or null while a built-in language is shown. */
    @Volatile
    var code: String? = null
        private set

    /** Loads the overlay table for the watch system language, if it is a shipped one. */
    fun init(context: Context) {
        if (table != null) return
        val language = Locale.getDefault().language
        if (language !in SHIPPED) return
        val entries = try {
            val json = context.applicationContext.assets.open("i18n/wear_$language.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            parse(json)
        } catch (error: Exception) {
            null
        }
        if (entries != null) install(language, entries)
    }

    internal fun parse(json: String): Map<String, String> {
        val root = JSONObject(json)
        val entries = HashMap<String, String>(root.length() * 2)
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = root.optString(key)
            if (value.isNotBlank()) entries[key] = value
        }
        return entries
    }

    internal fun install(code: String?, entries: Map<String, String>?) {
        this.code = code
        table = entries
        templates = entries.orEmpty().entries
            .filter { it.key.contains("%s") || it.key.contains("%d") }
            .mapNotNull { Template.of(it.key, it.value) }
            .sortedByDescending { it.fixedLength }
    }

    /** The Hungarian [hu] text in the active overlay language, or null when not covered. */
    fun tr(hu: String, language: String = Locale.getDefault().language): String? {
        val active = table ?: return null
        if (language.substringBefore('-').substringBefore('_') != code) return null
        if (hu.isEmpty()) return null
        active[hu]?.let { return it }
        if (templates.isEmpty() || hu.length > 600) return null
        return templates.firstNotNullOfOrNull { it.apply(hu) }
    }

    private class Template private constructor(
        private val pattern: Regex,
        private val kinds: List<Char>,
        private val value: String,
        val fixedLength: Int,
    ) {
        fun apply(text: String): String? {
            val match = pattern.matchEntire(text) ?: return null
            val out = StringBuilder()
            var group = 1
            var i = 0
            while (i < value.length) {
                if (value[i] == '%' && i + 1 < value.length && (value[i + 1] == 's' || value[i + 1] == 'd')) {
                    if (group > kinds.size) return null
                    out.append(match.groupValues[group])
                    group++
                    i += 2
                } else {
                    out.append(value[i])
                    i++
                }
            }
            return out.toString()
        }

        companion object {
            fun of(key: String, value: String): Template? {
                val parts = key.split(Regex("%[sd]"))
                val kinds = Regex("%([sd])").findAll(key).map { it.groupValues[1][0] }.toList()
                // A template needs some fixed text; "%s" alone would match everything.
                if (parts.none { part -> part.any { it.isLetter() } }) return null
                val regex = buildString {
                    parts.forEachIndexed { index, part ->
                        append(Regex.escape(part))
                        if (index < kinds.size) {
                            append(if (kinds[index] == 'd') "([0-9]+(?:[.,][0-9]+)?)" else "(.+?)")
                        }
                    }
                }
                return Template(Regex(regex, RegexOption.DOT_MATCHES_ALL), kinds, value, parts.sumOf { it.length })
            }
        }
    }
}
