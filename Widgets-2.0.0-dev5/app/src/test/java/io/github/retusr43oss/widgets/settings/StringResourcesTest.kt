package io.github.retusr43oss.widgets.settings

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Guards against missing translations and stray untranslated text. Unit tests run inside the app module. */
class StringResourcesTest {

    private data class Entry(val name: String, val value: String, val translatable: Boolean)

    private fun load(path: String): List<Entry> {
        val file = File(path)
        assertTrue("Missing resource file: ${file.absolutePath}", file.exists())
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { index ->
            val element = nodes.item(index) as Element
            Entry(
                name = element.getAttribute("name"),
                value = element.textContent.trim(),
                translatable = element.getAttribute("translatable") != "false",
            )
        }
    }

    private val russian get() = load("src/main/res/values/strings.xml")
    private val english get() = load("src/main/res/values-en/strings.xml")

    @Test
    fun englishHasEveryTranslatableRussianKeyAndNothingElse() {
        val expected = russian.filter { it.translatable }.map { it.name }.toSet()
        val actual = english.map { it.name }.toSet()
        assertEquals("Keys differ between values and values-en", expected, actual)
    }

    @Test
    fun noStringIsEmpty() {
        for (entry in russian + english) {
            assertTrue("Empty string: ${entry.name}", entry.value.isNotEmpty())
        }
    }

    @Test
    fun russianTextContainsCyrillicAndEnglishDoesNot() {
        for (entry in russian.filter { it.translatable }) {
            if (entry.name.startsWith("about_version")) continue
            assertTrue("Russian string without Cyrillic: ${entry.name}", entry.value.any { it in 'А'..'я' || it == 'ё' || it == 'Ё' })
        }
        for (entry in english) {
            assertTrue("Cyrillic in English string: ${entry.name}", entry.value.none { it in 'А'..'я' || it == 'ё' || it == 'Ё' })
        }
    }

    @Test
    fun placeholdersMatchBetweenLanguages() {
        val placeholder = Regex("%\\d+\\$[sd]")
        val ru = russian.associateBy { it.name }
        for (entry in english) {
            val original = ru.getValue(entry.name)
            assertEquals(
                "Placeholders differ in ${entry.name}",
                placeholder.findAll(original.value).map { it.value }.toList(),
                placeholder.findAll(entry.value).map { it.value }.toList(),
            )
        }
    }
}
