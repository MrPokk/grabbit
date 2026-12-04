package com.grabbit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Cross-language parity for `app/src/main/i18n/<code>/`. Android lint `MissingTranslation`/`ExtraTranslation`
 * check each locale against `en`, but not key + placeholder parity; this test fills that gap.
 */
class I18nParityTest {
    private data class Entry(
        val kind: String,
        val translatable: Boolean,
        val raw: String,
    )

    private val elementRegex =
        Regex("""<(string|plurals|string-array)\s+name="([^"]+)"([^>]*)>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
    private val translatableFalseRegex = Regex("""translatable\s*=\s*"false"""")
    private val placeholderRegex = Regex("""%(?:\d+\$)?[a-zA-Z]""")

    private fun i18nRoot(): File {
        val candidates =
            listOf(
                File("src/main/i18n"),
                File("app/src/main/i18n"),
                File("../app/src/main/i18n"),
            )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("i18n root not found; tried ${candidates.map { it.absolutePath }}")
    }

    private fun parseLanguage(dir: File): Map<String, Entry> {
        val entries = mutableMapOf<String, Entry>()
        dir
            .listFiles { file -> file.isFile && file.extension == "xml" }
            .orEmpty()
            .sortedBy { it.name }
            .forEach { file ->
                elementRegex.findAll(file.readText()).forEach { match ->
                    val kind = match.groupValues[1]
                    val name = match.groupValues[2]
                    val attributes = match.groupValues[3]
                    val raw = match.groupValues[4]
                    val translatable = !translatableFalseRegex.containsMatchIn(attributes)
                    entries[name] = Entry(kind, translatable, raw)
                }
            }
        return entries
    }

    // Set, not multiset: CLDR lets a language repeat a placeholder in more `<item>`s (e.g. `one` vs `other`).
    private fun placeholders(raw: String): Set<String> = placeholderRegex.findAll(raw).map { it.value }.toSet()

    private fun languages(): Map<String, Map<String, Entry>> {
        val root = i18nRoot()
        val dirs = root.listFiles { file -> file.isDirectory }.orEmpty().sortedBy { it.name }
        assertTrue("no language directories under ${root.absolutePath}", dirs.isNotEmpty())
        return dirs.associate { it.name to parseLanguage(it) }
    }

    @Test
    fun `every language has the same keys as en`() {
        val byLang = languages()
        val reference = byLang[REFERENCE_LANGUAGE] ?: error("missing $REFERENCE_LANGUAGE catalog")
        val referenceKeys =
            reference
                .filterValues { it.translatable }
                .keys

        byLang.forEach { (code, entries) ->
            if (code == REFERENCE_LANGUAGE) return@forEach
            val keys = entries.filterValues { it.translatable }.keys
            val missing = referenceKeys - keys
            val extra = keys - referenceKeys
            assertEquals("$code: missing keys $missing", emptySet<String>(), missing)
            assertEquals("$code: keys not in $REFERENCE_LANGUAGE $extra", emptySet<String>(), extra)
        }
    }

    @Test
    fun `placeholders match across languages`() {
        val byLang = languages()
        val reference = byLang[REFERENCE_LANGUAGE] ?: error("missing $REFERENCE_LANGUAGE catalog")

        byLang.forEach { (code, entries) ->
            if (code == REFERENCE_LANGUAGE) return@forEach
            reference
                .filterValues { it.translatable }
                .forEach { (name, refEntry) ->
                    val other = entries[name] ?: return@forEach
                    assertEquals(
                        "$code: placeholder mismatch for '$name'",
                        placeholders(refEntry.raw),
                        placeholders(other.raw),
                    )
                }
        }
    }

    private companion object {
        const val REFERENCE_LANGUAGE = "en"
    }
}
