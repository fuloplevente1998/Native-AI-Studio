package com.example

import com.repforge.app.NativeStatusText
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * FIXES 202 (user feedback: Hungarian text on an English phone). A ratchet against new hard-coded Hungarian
 * text in the phone, watch and shared sources. A string literal with Hungarian-only accents (á é í ó ő ú ű)
 * in its own text counts as localized when it is
 *  - one of four or more literals of one call (tr/word/pick/row style: hu, en, de, ro),
 *  - the HU branch of a language `when`, a `hu =`/`nameHu =` argument or a `"hu" to listOf(en, de, ro)` key,
 *  - a `when` match key, a comparison operand or a matcher argument (contains, equals, Regex, …),
 *  - wrapped in wearText/wearFormat/localize, or a sentence the NativeStatusText or Wear table translates.
 * Everything else must already be listed in the baseline; the baseline may only shrink. Fixing an entry does
 * not require editing the baseline, adding a new unlocalized literal fails here with its file and text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Fixes202HungarianLiteralGuardTest {
    private data class Literal(val text: String, val start: Int, val end: Int, val static: String)

    private val hungarian = "áéíóőúűÁÉÍÓŐÚŰ"
    private val roots = listOf("src/main/java" to "app/src/main/java", "../wear/src/main/java" to "wear/src/main/java",
        "../shared/src/main/java" to "shared/src/main/java")
    private val huBranch = Regex("""(\bHU|"hu")\s*->\s*$""")
    private val namedHu = Regex("""\b\w*(hu|Hu)\s*=\s*$""")
    private val toList = Regex("""^\s*to\s+listOf\(""")
    private val callName = Regex("""([A-Za-z_][A-Za-z0-9_.]*)\s*$""")
    private val whenBefore = Regex("""^\s*("[^"\n]*"\s*,\s*)*$""")
    private val whenAfter = Regex("""^\s*(,\s*"[^"\n]*"\s*)*->""")
    private val cmpBefore = Regex("""(==|!=)\s*$""")
    private val cmpAfter = Regex("""^\s*(==|!=)""")
    private val wrappers = setOf("wearText", "wearFormat", "localize")
    private val matchers = setOf("contains", "equals", "startsWith", "endsWith", "removeSuffix", "removePrefix", "Regex", "matches", "replace")

    private fun literals(src: String): List<Literal> {
        val out = ArrayList<Literal>()
        var i = 0
        val n = src.length
        while (i < n) {
            if (src.startsWith("//", i)) { val j = src.indexOf('\n', i); i = if (j < 0) n else j; continue }
            if (src.startsWith("/*", i)) { val j = src.indexOf("*/", i + 2); i = if (j < 0) n else j + 2; continue }
            if (src.startsWith("\"\"\"", i)) {
                val j = src.indexOf("\"\"\"", i + 3)
                if (j < 0) break
                val text = src.substring(i + 3, j)
                out.add(Literal(text, i, j + 3, text)); i = j + 3; continue
            }
            if (src[i] == '"') {
                var j = i + 1
                val buf = StringBuilder(); val static = StringBuilder()
                while (j < n && src[j] != '"') {
                    if (src[j] == '\\') {
                        val piece = src.substring(j, minOf(n, j + 2)); buf.append(piece); static.append(piece); j += 2; continue
                    }
                    if (src.startsWith("\${", j)) {
                        var depth = 1; var k = j + 2
                        while (k < n && depth > 0) { if (src[k] == '{') depth++ else if (src[k] == '}') depth--; k++ }
                        buf.append(src, j, k); j = k; continue
                    }
                    if (src[j] == '\n') break
                    buf.append(src[j]); static.append(src[j]); j++
                }
                out.add(Literal(buf.toString(), i, j + 1, static.toString())); i = j + 1; continue
            }
            if (src[i] == '\'') {
                val j = src.indexOf('\'', i + 1)
                if (j > i && j - i <= 4) { i = j + 1; continue }
            }
            i++
        }
        return out
    }

    private fun localized(src: String, lit: Literal, exact: Set<String>, leads: Collection<String>, wear: Set<String>): Boolean {
        val n = src.length
        val lineStart = src.lastIndexOf('\n', lit.start - 1) + 1
        val lineEnd = src.indexOf('\n', lit.end).let { if (it < 0) n else it }
        val before = src.substring(lineStart, lit.start)
        val after = if (lit.end <= lineEnd) src.substring(lit.end, lineEnd) else ""
        if (huBranch.containsMatchIn(before) || namedHu.containsMatchIn(before)) return true
        if (toList.containsMatchIn(after)) return true
        if (whenBefore.containsMatchIn(before) && whenAfter.containsMatchIn(after)) return true
        if (cmpBefore.containsMatchIn(before) || cmpAfter.containsMatchIn(after)) return true
        if (lit.text in exact || lit.text in wear || leads.any { lit.text.startsWith(it) }) return true
        var depth = 0
        var k = lit.start - 1
        while (k >= 0) {
            val c = src[k]
            if (c == ')') depth++
            else if (c == '(') { if (depth == 0) break; depth-- }
            k--
        }
        if (k >= 0) {
            val name = callName.find(src.substring(maxOf(0, k - 80), k))?.groupValues?.get(1)?.substringAfterLast('.') ?: ""
            if (name in wrappers || name in matchers) return true
            depth = 0
            var m = k
            var close = -1
            while (m < n) {
                if (src[m] == '(') depth++
                else if (src[m] == ')') { depth--; if (depth == 0) { close = m; break } }
                m++
            }
            if (close >= 0 && literals(src.substring(k, close)).size >= 4) return true
        }
        return false
    }

    private fun wearKeys(): Set<String> {
        val source = File("../wear/src/main/java/com/repforge/app/wear/WearLocalizedText.kt").readText()
        return Regex("""^\s*"((?:[^"\\]|\\.)*)"\s+to\s+listOf\(""", RegexOption.MULTILINE).findAll(source).map { it.groupValues[1] }.toSet()
    }

    private fun scan(): Pair<Int, Set<String>> {
        val exact = NativeStatusText.exactKeys()
        val leads = NativeStatusText.leadKeys()
        val wear = wearKeys()
        val found = HashSet<String>()
        var scanned = 0
        for ((root, label) in roots) {
            val base = File(root)
            base.walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }.forEach { file ->
                val src = file.readText()
                val rel = "$label/" + file.relativeTo(base).invariantSeparatorsPath
                for (lit in literals(src)) {
                    if (lit.static.none { it in hungarian }) continue
                    scanned++
                    if (localized(src, lit, exact, leads, if (rel.startsWith("wear/")) wear else emptySet())) continue
                    found.add(rel + "\t" + lit.text.replace("\n", "\\n").replace("\t", "\\t").trimEnd(' '))
                }
            }
        }
        return scanned to found
    }

    @Test fun noNewHardCodedHungarianText() {
        val baseline = File("src/test/resources/fixes202_hungarian_baseline.tsv").readLines(Charsets.UTF_8)
            .filter { it.isNotBlank() }.toSet()
        val (scanned, found) = scan()
        assertTrue("the scan found too few Hungarian literals, the guard is blind: $scanned", scanned > 2000)
        assertTrue("the baseline is unexpectedly empty", baseline.size > 100)
        val added = (found - baseline).sorted()
        assertTrue("New hard-coded Hungarian text (use tr(hu, en, de, ro), a language when, or a NativeStatusText " +
            "row; never add it to the baseline):\n" + added.joinToString("\n"), added.isEmpty())
    }

    @Test fun theGuardSeesTheLanguagePatternsTheAppUses() {
        val src = """
            val a = tr("Mentés kész", "Saved", "Gespeichert", "Salvat")
            val b = when (lang) { AppLanguage.HU -> "Kész"; else -> "Done" }
            val c = "Ez még magyarul maradt"
            val d = "${'$'}{tr("Igen", "Yes", "Ja", "Da")}: ${'$'}count"
            fun x() = when (key) {
                "hát", "lats" -> 1
                else -> 0
            }
        """.trimIndent()
        val flagged = literals(src).filter { lit -> lit.static.any { it in hungarian } && !localized(src, lit, emptySet(), emptyList(), emptySet()) }
            .map { it.text }
        assertTrue(flagged.toString(), flagged == listOf("Ez még magyarul maradt"))
    }
}
